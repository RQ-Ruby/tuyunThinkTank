package com.rq.tuyunthinktank.agent.infrastructure.sse;

import com.rq.tuyunthinktank.agent.infrastructure.persistence.entity.AgentTurn;
import com.rq.tuyunthinktank.agent.infrastructure.persistence.entity.AgentTurnEvent;
import com.rq.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentTurnEventMapper;
import com.rq.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentTurnMapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import javax.annotation.Resource;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 保存并广播一轮 Agent 事件，支持断线后按 afterSeq 补发。
 *
 * <p>首次发送与重放都使用统一信封：turnId、seq、type、payload、timestamp。
 * 当前部署按单实例设计；多实例部署时应把序号生成和广播迁移到 Redis 或消息总线。</p>
 */
@Slf4j
@Component
public class AgentEventPublisher {

    @Resource
    private AgentTurnEventMapper eventMapper;

    @Resource
    private AgentTurnMapper turnMapper;

    @Resource
    private ObjectMapper objectMapper;

    private final Map<Long, Object> locks = new ConcurrentHashMap<>();
    private final Map<Long, AtomicInteger> sequences = new ConcurrentHashMap<>();
    private final Map<Long, CopyOnWriteArrayList<SseEmitter>> emitters = new ConcurrentHashMap<>();
    private final ScheduledExecutorService heartbeatExecutor =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "agent-sse-heartbeat");
                t.setDaemon(true);
                return t;
            });

    @PostConstruct
    public void startHeartbeat() {
        heartbeatExecutor.scheduleAtFixedRate(this::heartbeat, 15, 15, TimeUnit.SECONDS);
    }

    @PreDestroy
    public void stopHeartbeat() {
        heartbeatExecutor.shutdownNow();
    }

    public SseEmitter subscribe(Long turnId, Integer afterSeq) {
        SseEmitter emitter = new SseEmitter(0L);
        emitter.onCompletion(() -> removeEmitter(turnId, emitter));
        emitter.onTimeout(() -> removeEmitter(turnId, emitter));
        emitter.onError(error -> removeEmitter(turnId, emitter));
        synchronized (lock(turnId)) {
            emitters.computeIfAbsent(turnId, key -> new CopyOnWriteArrayList<>()).add(emitter);
            replay(turnId, afterSeq == null ? 0 : afterSeq, emitter);
            AgentTurn turn = turnMapper.selectById(turnId);
            if (turn != null && isTerminal(turn.getStatus())) {
                emitter.complete();
            }
        }
        return emitter;
    }

    public int publish(Long turnId, String eventType, Object payload) {
        synchronized (lock(turnId)) {
            int seq = nextSeq(turnId);
            AgentTurnEvent event = new AgentTurnEvent();
            event.setTurnId(turnId);
            event.setSeqNo(seq);
            event.setEventType(eventType);
            event.setPayloadJson(toJson(payload));
            eventMapper.insert(event);
            String data = envelope(turnId, seq, eventType, payload);
            for (SseEmitter emitter : emitters.getOrDefault(turnId, new CopyOnWriteArrayList<>())) {
                send(emitter, turnId, seq, eventType, data);
            }
            return seq;
        }
    }

    public void complete(Long turnId) {
        CopyOnWriteArrayList<SseEmitter> list = emitters.remove(turnId);
        if (list != null) {
            for (SseEmitter emitter : list) {
                try {
                    emitter.complete();
                } catch (Exception ignored) {
                    // 客户端可能已关闭
                }
            }
        }
        locks.remove(turnId);
        sequences.remove(turnId);
    }

    private void replay(Long turnId, int afterSeq, SseEmitter emitter) {
        List<AgentTurnEvent> events = eventMapper.selectList(new QueryWrapper<AgentTurnEvent>()
                .eq("turnId", turnId)
                .gt("seqNo", afterSeq)
                .orderByAsc("seqNo"));
        for (AgentTurnEvent event : events) {
            Object payload = parsePayload(event.getPayloadJson());
            send(emitter, turnId, event.getSeqNo(), event.getEventType(),
                    envelope(turnId, event.getSeqNo(), event.getEventType(), payload));
        }
    }

    private void send(SseEmitter emitter, Long turnId, int seq, String eventType, String data) {
        try {
            emitter.send(SseEmitter.event()
                    .id(turnId + ":" + seq)
                    .name(eventType)
                    .data(data));
        } catch (Exception e) {
            removeEmitter(turnId, emitter);
        }
    }

    private void sendHeartbeat(Long turnId, SseEmitter emitter, String data) {
        try {
            emitter.send(SseEmitter.event().name("heartbeat").data(data));
        } catch (Exception e) {
            removeEmitter(turnId, emitter);
        }
    }

    private void heartbeat() {
        for (Map.Entry<Long, CopyOnWriteArrayList<SseEmitter>> entry : emitters.entrySet()) {
            String data = toJson(Map.of("timestamp", OffsetDateTime.now().toString()));
            for (SseEmitter emitter : entry.getValue()) {
                sendHeartbeat(entry.getKey(), emitter, data);
            }
        }
    }

    private int nextSeq(Long turnId) {
        AtomicInteger counter = sequences.computeIfAbsent(turnId, key -> {
            AgentTurnEvent last = eventMapper.selectOne(new QueryWrapper<AgentTurnEvent>()
                    .eq("turnId", key)
                    .orderByDesc("seqNo")
                    .last("LIMIT 1"));
            return new AtomicInteger(last == null || last.getSeqNo() == null ? 0 : last.getSeqNo());
        });
        return counter.incrementAndGet();
    }

    private Object lock(Long turnId) {
        return locks.computeIfAbsent(turnId, key -> new Object());
    }

    private boolean isTerminal(String status) {
        return "SUCCEEDED".equals(status) || "FAILED".equals(status) || "CANCELLED".equals(status);
    }

    private void removeEmitter(Long turnId, SseEmitter emitter) {
        CopyOnWriteArrayList<SseEmitter> list = emitters.get(turnId);
        if (list != null) {
            list.remove(emitter);
        }
    }

    private String envelope(Long turnId, int seq, String eventType, Object payload) {
        return toJson(Map.of(
                "turnId", turnId,
                "seq", seq,
                "type", eventType,
                "payload", payload,
                "timestamp", OffsetDateTime.now().toString()
        ));
    }

    private Object parsePayload(String payloadJson) {
        try {
            return objectMapper.readValue(payloadJson, Object.class);
        } catch (Exception e) {
            return payloadJson;
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            log.warn("Agent SSE 序列化失败", e);
            return "{\"error\":\"serialization_failed\"}";
        }
    }
}