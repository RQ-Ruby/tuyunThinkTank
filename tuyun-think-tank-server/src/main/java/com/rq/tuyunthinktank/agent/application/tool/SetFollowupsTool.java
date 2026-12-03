package com.rq.tuyunthinktank.agent.application.tool;

import com.rq.tuyunthinktank.agent.application.service.AgentChatService;
import com.rq.tuyunthinktank.agent.domain.tool.AgentTool;
import com.rq.tuyunthinktank.agent.domain.tool.ToolContext;
import com.rq.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import com.rq.tuyunthinktank.agent.domain.tool.ToolResult;
import com.rq.tuyunthinktank.agent.infrastructure.sse.AgentEventPublisher;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A09：每轮结束时覆盖当前会话的建议追问。 */
@Component
public class SetFollowupsTool implements AgentTool {
    @Resource private AgentChatService chatService;
    @Resource private AgentEventPublisher eventPublisher;

    @Override public ToolDescriptor descriptor() {
        return ToolDescriptor.builder().name("set_followups").displayName("更新追问").category("对话")
                .description("覆盖当前会话的建议追问。必须在每轮最终回答前调用一次；没有合适追问时传空列表。")
                .inputSchema(AgentSchema.schema(Map.of("items", AgentSchema.array("0 到 4 个简短追问")), "items"))
                .readOnly(false).requiresConfirmation(false).internal(true).timeoutMs(5000).sortOrder(90).maxCallsPerTurn(1).build();
    }

    @Override public ToolResult execute(ToolContext context, Map<String, Object> args) {
        List<String> items = AgentToolArguments.strings(args, "items");
        if (items.size() > 4) items = items.subList(0, 4);
        chatService.saveFollowups(context.getChat().getId(), context.getTurn().getId(),
                context.getTurn().getTurnNo(), items);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("chatId", context.getChat().getId());
        payload.put("turnId", context.getTurn().getId());
        payload.put("items", items);
        eventPublisher.publish(context.getTurn().getId(), "followups.updated", payload);
        return ToolResult.ok("追问已更新", Map.of("items", items));
    }
}