package com.RQ.tuyunthinktank.agent.application.service;

import com.RQ.tuyunthinktank.agent.infrastructure.ai.AgentModelClient;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentChat;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;

/** 第一轮回答完成后，用小上下文模型生成便于识别的会话标题。 */
@Slf4j
@Service
public class AgentTitleService {

    private static final int MIN_TITLE_LENGTH = 4;
    private static final int MAX_TITLE_LENGTH = 16;
    private static final int TITLE_MAX_TOKENS = 128;

    @Resource
    private AgentModelClient modelClient;

    @Resource
    private AgentChatService chatService;

    @Resource(name = "agentTitleExecutor")
    private Executor titleExecutor;

    public void generateAfterFirstTurn(AgentChat chat, String userMessage, String assistantAnswer) {
        if (chat == null || chat.getId() == null || chat.getUserId() == null || userMessage == null
                || userMessage.isBlank()) {
            return;
        }
        try {
            titleExecutor.execute(() -> generateTitle(chat.getId(), chat.getUserId(), userMessage, assistantAnswer));
        } catch (Exception e) {
            log.warn("会话标题生成任务提交失败，chatId={}: {}", chat.getId(), e.getMessage());
        }
    }

    private void generateTitle(Long chatId, Long userId, String userMessage, String assistantAnswer) {
        String fallback = fallbackTitle(userMessage);
        try {
            AgentChat current = chatService.getOwnedChat(chatId, userId);
            if (!chatService.isGenericChatTitle(current.getTitle())) return;
            String modelTitle = modelClient.completeText(List.of(
                    Map.of("role", "system", "content",
                            "你是会话标题编辑。根据用户问题和助手回答生成一个 4 到 16 个汉字的简洁中文标题，"
                                    + "只输出标题本身，不要引号、句号、解释或前缀。"),
                    Map.of("role", "user", "content",
                            "用户问题：" + truncate(userMessage, 1000) + "\n助手回答："
                                    + truncate(assistantAnswer == null ? "" : assistantAnswer, 2000))
            ), TITLE_MAX_TOKENS);
            String title = normalizeTitle(modelTitle);
            if (!isValidTitle(title)) title = fallback;
            if (isValidTitle(title)) {
                chatService.updateAutoTitleIfGeneric(chatId, userId, title);
            }
        } catch (Exception e) {
            log.warn("会话标题生成失败，使用用户问题兜底，chatId={}: {}", chatId, e.getMessage());
            if (isValidTitle(fallback)) {
                chatService.updateAutoTitleIfGeneric(chatId, userId, fallback);
            }
        }
    }

    private String normalizeTitle(String raw) {
        if (raw == null) return "";
        String title = raw.replace("\r", " ").replace("\n", " ").trim();
        title = title.replaceFirst("^(标题|会话标题)\\s*[:：]\\s*", "");
        title = title.replaceAll("^[\"'“”‘’《》]+|[\"'“”‘’《》。！？!?：:；;，,、\\s]+$", "");
        title = title.replaceAll("\\s+", "");
        if (title.length() > MAX_TITLE_LENGTH) title = title.substring(0, MAX_TITLE_LENGTH);
        return trimEdgePunctuation(title);
    }

    private String trimEdgePunctuation(String value) {
        return value == null ? "" : value.replaceAll("^[\"'“”‘’《》]+|[\"'“”‘’《》。！？!?：:；;，,、\\s]+$", "");
    }

    private String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) return value == null ? "" : value;
        return value.substring(0, maxLength);
    }

    private String fallbackTitle(String userMessage) {
        String source = userMessage == null ? "" : userMessage.trim();
        int clauseEnd = firstClauseEnd(source);
        if (clauseEnd >= MIN_TITLE_LENGTH) source = source.substring(0, clauseEnd);
        String title = normalizeTitle(source);
        if (title.isBlank()) return "";
        if (title.length() < MIN_TITLE_LENGTH) title = title + "图片";
        if (title.length() > MAX_TITLE_LENGTH) title = title.substring(0, MAX_TITLE_LENGTH);
        return trimEdgePunctuation(title);
    }

    private int firstClauseEnd(String value) {
        for (int i = 0; i < value.length(); i++) {
            if ("，,。；;！？!?".indexOf(value.charAt(i)) >= 0) return i;
        }
        return -1;
    }

    private boolean isValidTitle(String title) {
        return title != null && title.length() >= MIN_TITLE_LENGTH && title.length() <= MAX_TITLE_LENGTH;
    }
}