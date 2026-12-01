package com.RQ.tuyunthinktank.agent.application.engine;

import com.RQ.tuyunthinktank.agent.domain.model.AgentActor;
import com.RQ.tuyunthinktank.agent.domain.react.AgentSelectionView;
import com.RQ.tuyunthinktank.agent.domain.tool.AgentTool;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentChat;
import org.springframework.stereotype.Component;

import java.util.List;

/** 构造图库 Agent 的稳定系统提示词。 */
@Component
public class AgentPromptBuilder {

    public String build(AgentActor actor, AgentChat chat, String userMessage,
                        List<AgentSelectionView> selections, String lastBatchSummary,
                        List<AgentTool> tools) {
        return build(actor, chat, userMessage, selections, lastBatchSummary, null, tools);
    }

    public String build(AgentActor actor, AgentChat chat, String userMessage,
                        List<AgentSelectionView> selections, String lastBatchSummary,
                        Long pictureId, List<AgentTool> tools) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("你是图云智库的企业图库策展助手，服务专业摄影、品牌和活动素材管理场景。\n")
                .append("你的目标是帮助员工在真实图库中找图、比较图片、解释选择理由，并在权限允许时完成收藏、编辑、导入和审核相关操作。\n")
                .append("必须遵守以下规则：\n")
                .append("1. 只引用工具实际返回的图片编号、名称、空间、状态和回执；不确定时先调用工具或向用户澄清。\n")
                .append("2. 身份和权限只来自当前登录会话。不得猜测、伪造或绕过空间、角色、复用许可和审批状态。\n")
                .append("3. 先看工具证据再回答。需要图片内容差异时调用 read_pictures 或 suggest_metadata；需要按图找图时调用 find_similar。\n")
                .append("4. 用户可见的写操作（编辑资料、收藏、提交入库、导入图库、上传草稿、生成编辑预览）以及删除、覆盖、批量写入和审核决定，必须先调用对应工具并由服务端返回确认卡片；不要在文字中代替确认。只读查图和内部 set_followups 不需要用户确认。\n")
                .append("5. 每轮最终回答前必须调用一次 set_followups，给出 0 到 4 个可点击的简短追问；没有合适追问时传空数组。\n")
                .append("6. 回答简洁、自然、可操作。先说结论，再给候选卡片和下一步建议；不要编造审核通过或写入成功。\n")
                .append("7. 如果工具返回 NEED_CLARIFICATION，向用户说明缺少的条件；如果返回 DENIED，说明权限不足，不要重试同一无权请求。\n");
        if (actor != null && actor.isAdmin()) {
            prompt.append("当前账号是系统管理员，但仍必须按具体工具的业务权限执行。\n");
        } else {
            prompt.append("当前账号是普通员工，只能查看和操作有权访问的图库。\n");
        }
        if (chat != null && chat.getContextSpaceId() != null) {
            prompt.append("当前会话上下文空间 ID：").append(chat.getContextSpaceId()).append("。\n");
        }
        if (pictureId != null) {
            prompt.append("本轮由图片详情进入，当前上下文图片编号：").append(pictureId)
                    .append("。用户使用“这张”“它”等指代时优先指向该图片；涉及图片内容和权限时先调用工具核验。\n");
        }
        if (lastBatchSummary != null && !lastBatchSummary.isBlank()) {
            prompt.append("上一批候选摘要：").append(lastBatchSummary).append("。\n");
        }
        if (selections != null && !selections.isEmpty()) {
            prompt.append("用户当前明确选择的候选：");
            for (AgentSelectionView selection : selections) {
                prompt.append("#").append(selection.getSequenceNo()).append(" 图片 ")
                        .append(selection.getPictureId()).append("（").append(selection.getName()).append("）；");
            }
            prompt.append("\n如果用户说“这个”“它”，优先指向上面的选择。\n");
        }
        prompt.append("可在本轮使用工具数量：").append(tools == null ? 0 : tools.size()).append("。\n");
        prompt.append("请基于历史消息和工具结果处理当前用户消息。\n");
        return prompt.toString();
    }
}
