package com.RQ.tuyunthinktank.agent.application.service;

import cn.hutool.core.util.StrUtil;
import com.RQ.tuyunthinktank.agent.api.dto.AgentTurnRequest;
import com.RQ.tuyunthinktank.agent.api.vo.AgentTurnStartVO;
import com.RQ.tuyunthinktank.agent.domain.enums.AgentTurnStatus;
import com.RQ.tuyunthinktank.agent.domain.model.AgentActor;
import com.RQ.tuyunthinktank.agent.domain.react.AgentTurnContext;
import com.RQ.tuyunthinktank.agent.domain.tool.AgentTool;
import com.RQ.tuyunthinktank.agent.domain.react.ReActEngine;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentAttachment;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentChat;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentTurn;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentTurnMapper;
import com.RQ.tuyunthinktank.agent.infrastructure.sse.AgentEventPublisher;
import com.RQ.tuyunthinktank.config.TuyunProperties;
import com.RQ.tuyunthinktank.model.entity.User;
import com.RQ.tuyunthinktank.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import javax.annotation.Resource;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Date;
import java.util.List;
import java.util.concurrent.Executor;

/** 轮次启动、SSE 订阅、取消、候选选择和附件入口。 */
@Service
public class AgentTurnService {
    @Resource private AgentChatService chatService;
    @Resource private AgentAttachmentService attachmentService;
    @Resource private AgentToolRegistry toolRegistry;
    @Resource private AgentCandidateService candidateService;
    @Resource private ReActEngine reActEngine;
    @Resource private AgentEventPublisher eventPublisher;
    @Resource private AgentConfirmationService confirmationService;
    @Resource private UserService userService;
    @Resource private TuyunProperties properties;
    @Resource private AgentTurnMapper turnMapper;
    @Resource private AgentImageEditService imageEditService;
    @Resource(name = "agentExecutor") private Executor agentExecutor;

    public AgentTurnStartVO start(Long chatId, AgentTurnRequest request, User user) {
        if (request == null || StrUtil.isBlank(request.getMessage())) throw new IllegalArgumentException("消息不能为空");
        if (request.getMessage().length() > 4000) throw new IllegalArgumentException("消息不能超过 4000 字");
        AgentChat chat = chatService.getOwnedChat(chatId, user.getId());
        List<String> attachmentIds = request.getAttachmentIds() == null ? List.of() : request.getAttachmentIds();
        List<AgentAttachment> attachments = attachmentService.getOwned(attachmentIds, user.getId());
        AgentTurn turn = chatService.createTurn(chatId, user.getId(), request.getClientRequestId(),
                request.getContextSpaceId(), request.getMessage());
        if (AgentTurnStatus.SUCCEEDED.equals(turn.getStatus()) || AgentTurnStatus.RUNNING.equals(turn.getStatus())) {
            return toStart(turn);
        }
        turn.setStatus(AgentTurnStatus.RUNNING); turn.setStartedAt(new Date()); turn.setUpdateTime(new Date());
        turnMapper.updateById(turn);
        AgentActor actor = AgentActor.builder().userId(user.getId()).user(user).admin("admin".equals(user.getUserRole())).build();
        List<AgentTool> tools = toolRegistry.enabledTools(actor);
        AgentTurnContext context = AgentTurnContext.builder().actor(actor).chat(chat).turn(turn)
                .userMessage(request.getMessage()).attachments(attachments).tools(tools)
                .eventPublisher(eventPublisher).selections(candidateService.activeSelections(chatId))
                .lastBatchSummary(candidateService.lastBatchSummary(chatId)).build();
        agentExecutor.execute(() -> reActEngine.run(context));
        return toStart(turn);
    }

    public SseEmitter events(Long turnId, Long userId, Integer afterSeq) {
        AgentTurn turn = chatService.getOwnedTurn(turnId, userId);
        return eventPublisher.subscribe(turn.getId(), afterSeq == null ? 0 : afterSeq);
    }

    public void cancel(Long turnId, Long userId) {
        AgentTurn turn = chatService.getOwnedTurn(turnId, userId);
        if (AgentTurnStatus.SUCCEEDED.equals(turn.getStatus()) || AgentTurnStatus.FAILED.equals(turn.getStatus())) return;
        turn.setStatus(AgentTurnStatus.CANCELLED); turn.setFinishedAt(new Date());
        chatService.markTurn(turn, AgentTurnStatus.CANCELLED);
        eventPublisher.publish(turnId, "turn.cancelled", java.util.Map.of("message", "用户已停止本轮对话"));
        eventPublisher.complete(turnId);
    }

    public void confirm(Long toolCallId, Long userId, String token, boolean confirmed) {
        confirmationService.confirm(toolCallId, userId, token, confirmed);
    }

    public void select(Long chatId, Long batchId, Long itemId, boolean selected, Long userId) {
        chatService.getOwnedChat(chatId, userId);
        candidateService.select(chatId, batchId, itemId, selected, userId);
    }

    public byte[] preview(Long taskId, Long userId) throws Exception {
        com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentEditTask task = imageEditService.getOwned(taskId, userId);
        return Files.readAllBytes(imageEditService.previewPath(task));
    }

    private AgentTurnStartVO toStart(AgentTurn turn) {
        return AgentTurnStartVO.builder().chatId(turn.getChatId()).turnId(turn.getId())
                .turnNo(turn.getTurnNo()).status(turn.getStatus()).build();
    }
}