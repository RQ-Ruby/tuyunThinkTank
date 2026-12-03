package com.RQ.tuyunthinktank.agent.application.service;

import com.RQ.tuyunthinktank.agent.api.vo.AgentChatVO;
import com.RQ.tuyunthinktank.agent.api.vo.AgentChatDetailVO;
import com.RQ.tuyunthinktank.agent.api.vo.AgentFollowupVO;
import com.RQ.tuyunthinktank.agent.api.vo.AgentMessageVO;
import com.RQ.tuyunthinktank.agent.domain.enums.AgentTurnStatus;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentChat;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentFollowup;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentMessage;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentTurn;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentChatMapper;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentFollowupMapper;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentMessageMapper;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentTurnMapper;
import com.RQ.tuyunthinktank.exception.BusinessException;
import com.RQ.tuyunthinktank.exception.ErrorCode;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Agent 会话、轮次、消息和追问的持久化入口。 */
@Service
public class AgentChatService {
    private static final List<String> GENERIC_CHAT_TITLES = List.of(
            "新的图库对话", "New archive conversation", "Untitled", "未命名对话", "新的对话", "新会话");

    @Resource
    private AgentChatMapper chatMapper;

    @Resource
    private AgentTurnMapper turnMapper;

    @Resource
    private AgentMessageMapper messageMapper;

    @Resource
    private AgentFollowupMapper followupMapper;

    @Resource
    private ObjectMapper objectMapper;

    @Resource
    private com.RQ.tuyunthinktank.service.PicturePermissionService picturePermissionService;

    @Resource
    private com.RQ.tuyunthinktank.service.UserService userService;

    public AgentChat createChat(Long userId, String title, Long contextSpaceId) {
        validateContextSpace(contextSpaceId, userId);
        AgentChat chat = new AgentChat();
        chat.setUserId(userId);
        chat.setTitle(limit(title, 128, "新的图库对话"));
        chat.setContextSpaceId(contextSpaceId);
        chat.setStatus(1);
        chat.setLastTurnNo(0);
        chat.setLastMessageAt(new Date());
        chat.setIsDelete(0);
        chatMapper.insert(chat);
        return chat;
    }

    public List<AgentChatVO> listChats(Long userId) {
        List<AgentChat> chats = chatMapper.selectList(new QueryWrapper<AgentChat>()
                .eq("userId", userId).eq("isDelete", 0)
                .orderByDesc("lastMessageAt").orderByDesc("id"));
        List<AgentChatVO> result = new ArrayList<>();
        for (AgentChat chat : chats) result.add(toVO(chat));
        return result;
    }

    public AgentChat getOwnedChat(Long chatId, Long userId) {
        AgentChat chat = chatMapper.selectById(chatId);
        if (chat == null || !Integer.valueOf(0).equals(chat.getIsDelete()) || !userId.equals(chat.getUserId())) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "会话不存在或已被删除");
        }
        return chat;
    }

    public AgentTurn getOwnedTurn(Long turnId, Long userId) {
        AgentTurn turn = turnMapper.selectById(turnId);
        if (turn == null) throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "对话轮次不存在");
        getOwnedChat(turn.getChatId(), userId);
        return turn;
    }

    public AgentChatVO renameChat(Long chatId, Long userId, String title) {
        AgentChat chat = getOwnedChat(chatId, userId);
        String normalizedTitle = validateTitle(title);
        chat.setTitle(normalizedTitle);
        chat.setUpdateTime(new Date());
        chatMapper.updateById(chat);
        return toVO(chat);
    }

    /**
     * 删除只做逻辑删除，保留消息和轮次用于审计。会话仍在排队、处理中或等待确认时禁止删除。
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteChat(Long chatId, Long userId) {
        AgentChat chat = chatMapper.selectForUpdate(chatId);
        if (chat == null || !Integer.valueOf(0).equals(chat.getIsDelete()) || !userId.equals(chat.getUserId())) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "会话不存在或已被删除");
        }
        Long activeTurns = turnMapper.selectCount(new QueryWrapper<AgentTurn>()
                .eq("chatId", chatId)
                .in("status", List.of(AgentTurnStatus.QUEUED, AgentTurnStatus.RUNNING,
                        AgentTurnStatus.WAITING_CONFIRMATION)));
        if (activeTurns != null && activeTurns > 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "当前会话仍在处理，请停止本轮对话后再删除");
        }
        chatMapper.deleteById(chatId);
        return true;
    }

    /**
     * 自动标题只允许更新仍处于通用占位标题的会话，避免覆盖用户刚改过的标题。
     */
    public boolean updateAutoTitleIfGeneric(Long chatId, Long userId, String title) {
        if (chatId == null || userId == null || title == null || title.isBlank()) return false;
        String normalizedTitle = limit(title, 32, null);
        if (normalizedTitle == null || normalizedTitle.isBlank()) return false;
        UpdateWrapper<AgentChat> update = new UpdateWrapper<AgentChat>()
                .eq("id", chatId)
                .eq("userId", userId)
                .eq("isDelete", 0)
                .and(wrapper -> wrapper.isNull("title").or().eq("title", "").or().in("title", GENERIC_CHAT_TITLES))
                .set("title", normalizedTitle)
                .set("updateTime", new Date());
        return chatMapper.update(null, update) > 0;
    }

    public boolean isGenericChatTitle(String title) {
        if (title == null || title.isBlank()) return true;
        String normalized = title.trim();
        return GENERIC_CHAT_TITLES.stream().anyMatch(normalized::equals)
                || normalized.contains("新的图库对话") || normalized.contains("New archive conversation")
                || normalized.contains("Untitled") || normalized.contains("未命名对话")
                || normalized.contains("新的对话") || normalized.contains("新会话");
    }

    private String validateTitle(String title) {
        if (title == null || title.isBlank()) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "会话标题不能为空");
        }
        String normalized = title.trim();
        if (normalized.length() > 64) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "会话标题不能超过 64 个字符");
        }
        return normalized;
    }

    /**
     * 创建一轮对话并返回幂等结果。使用聊天行锁保证 turnNo 不并发跳号。
     */
    @Transactional(rollbackFor = Exception.class)
    public AgentTurn createTurn(Long chatId, Long userId, String clientRequestId, Long contextSpaceId,
                                String userMessage) {
        AgentChat chat = chatMapper.selectForUpdate(chatId);
        if (chat == null || !Integer.valueOf(0).equals(chat.getIsDelete()) || !userId.equals(chat.getUserId())) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "会话不存在或已被删除");
        }
        String requestId = clientRequestId == null || clientRequestId.isBlank()
                ? UUID.randomUUID().toString() : clientRequestId.trim();
        AgentTurn existing = turnMapper.selectOne(new QueryWrapper<AgentTurn>()
                .eq("chatId", chatId).eq("clientRequestId", requestId).last("LIMIT 1"));
        if (existing != null) return existing;
        validateContextSpace(contextSpaceId, userId);
        int turnNo = (chat.getLastTurnNo() == null ? 0 : chat.getLastTurnNo()) + 1;
        AgentTurn turn = new AgentTurn();
        turn.setChatId(chatId);
        turn.setTurnNo(turnNo);
        turn.setClientRequestId(requestId);
        turn.setStatus(AgentTurnStatus.QUEUED);
        turn.setStepCount(0);
        turn.setModelCallCount(0);
        turn.setPromptTokens(0);
        turn.setCompletionTokens(0);
        turn.setCreateTime(new Date());
        turn.setUpdateTime(new Date());
        turnMapper.insert(turn);
        chat.setLastTurnNo(turnNo);
        chat.setLastMessageAt(new Date());
        if (contextSpaceId != null) chat.setContextSpaceId(contextSpaceId);
        chatMapper.updateById(chat);
        appendMessage(chatId, turn.getId(), "USER", "TEXT", userMessage, null, requestId);
        return turn;
    }

    public AgentMessage appendMessage(Long chatId, Long turnId, String role, String type,
                                      String content, String contentJson, String clientRequestId) {
        AgentMessage message = new AgentMessage();
        message.setChatId(chatId);
        message.setTurnId(turnId);
        message.setSequenceNo(nextMessageSequence(chatId));
        message.setMessageRole(role);
        message.setMessageType(type);
        message.setContent(content);
        message.setContentJson(contentJson);
        message.setStatus("DONE");
        message.setClientRequestId(clientRequestId);
        messageMapper.insert(message);
        return message;
    }

    private void validateContextSpace(Long spaceId, Long userId) {
        if (spaceId == null) return;
        com.RQ.tuyunthinktank.model.entity.User user = userService.getById(userId);
        if (user == null) throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "用户不存在");
        picturePermissionService.assertCanViewSpace(spaceId, user);
    }

    private int nextMessageSequence(Long chatId) {
        AgentMessage last = messageMapper.selectOne(new QueryWrapper<AgentMessage>()
                .eq("chatId", chatId).orderByDesc("sequenceNo").last("LIMIT 1"));
        return last == null || last.getSequenceNo() == null ? 1 : last.getSequenceNo() + 1;
    }

    public List<AgentMessage> listMessages(Long chatId, Long userId) {
        getOwnedChat(chatId, userId);
        return messageMapper.selectList(new QueryWrapper<AgentMessage>()
                .eq("chatId", chatId).orderByAsc("id"));
    }

    public AgentChatDetailVO detail(Long chatId, Long userId) {
        AgentChat chat = getOwnedChat(chatId, userId);
        List<AgentMessageVO> messages = new ArrayList<>();
        for (AgentMessage message : listMessages(chatId, userId)) {
            messages.add(AgentMessageVO.builder()
                    .id(message.getId()).turnId(message.getTurnId())
                    .messageRole(message.getMessageRole()).messageType(message.getMessageType())
                    .content(message.getContent()).contentJson(message.getContentJson())
                    .createTime(message.getCreateTime()).build());
        }
        return AgentChatDetailVO.builder().chat(toVO(chat)).messages(messages).followups(followups(chatId, userId)).build();
    }

    public void markTurn(AgentTurn turn, String status) {
        turn.setStatus(status);
        turn.setUpdateTime(new Date());
        if (AgentTurnStatus.SUCCEEDED.equals(status) || AgentTurnStatus.FAILED.equals(status)
                || AgentTurnStatus.CANCELLED.equals(status)) {
            turn.setFinishedAt(new Date());
        }
        turnMapper.updateById(turn);
    }

    public void persistAssistant(Long chatId, Long turnId, String content) {
        appendMessage(chatId, turnId, "ASSISTANT", "ANSWER", content, null, null);
    }

    public void saveFollowups(Long chatId, Long turnId, Integer turnNo, List<String> items) {
        String json;
        try {
            json = objectMapper.writeValueAsString(items == null ? Collections.emptyList() : items);
        } catch (Exception e) {
            json = "[]";
        }
        AgentFollowup existing = followupMapper.selectOne(new QueryWrapper<AgentFollowup>()
                .eq("chatId", chatId).last("LIMIT 1"));
        if (existing == null) {
            existing = new AgentFollowup();
            existing.setChatId(chatId);
            existing.setTurnId(turnId);
            existing.setTurnNo(turnNo);
            existing.setItemsJson(json);
            followupMapper.insert(existing);
        } else if (turnNo != null && (existing.getTurnNo() == null || turnNo >= existing.getTurnNo())) {
            existing.setTurnId(turnId);
            existing.setTurnNo(turnNo);
            existing.setItemsJson(json);
            followupMapper.updateById(existing);
        }
    }

    public AgentFollowupVO followups(Long chatId, Long userId) {
        getOwnedChat(chatId, userId);
        AgentFollowup followup = followupMapper.selectOne(new QueryWrapper<AgentFollowup>()
                .eq("chatId", chatId).last("LIMIT 1"));
        if (followup == null) return AgentFollowupVO.builder().items(Collections.emptyList()).build();
        List<String> items = new ArrayList<>();
        try {
            for (String item : objectMapper.readValue(followup.getItemsJson(), String[].class)) {
                if (item != null && !item.isBlank()) items.add(item);
            }
        } catch (Exception ignored) {
            // 旧数据损坏时返回空列表，不阻塞会话刷新
        }
        return AgentFollowupVO.builder().turnId(followup.getTurnId()).turnNo(followup.getTurnNo()).items(items).build();
    }

    public List<Map<String, Object>> modelHistory(Long chatId, int maxMessages) {
        List<AgentMessage> messages = messageMapper.selectList(new QueryWrapper<AgentMessage>()
                .eq("chatId", chatId).in("messageRole", List.of("USER", "ASSISTANT"))
                .orderByDesc("id").last("LIMIT " + Math.max(1, maxMessages)));
        Collections.reverse(messages);
        List<Map<String, Object>> result = new ArrayList<>();
        for (AgentMessage message : messages) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("role", "USER".equals(message.getMessageRole()) ? "user" : "assistant");
            item.put("content", message.getContent() == null ? "" : message.getContent());
            result.add(item);
        }
        return result;
    }

    public AgentChatVO toVO(AgentChat chat) {
        return AgentChatVO.builder().id(chat.getId()).title(chat.getTitle())
                .contextSpaceId(chat.getContextSpaceId()).lastTurnNo(chat.getLastTurnNo())
                .lastMessageAt(chat.getLastMessageAt()).createTime(chat.getCreateTime()).build();
    }



    private String limit(String value, int max, String fallback) {
        if (value == null || value.isBlank()) return fallback;
        String text = value.trim();
        return text.length() <= max ? text : text.substring(0, max);
    }
}
