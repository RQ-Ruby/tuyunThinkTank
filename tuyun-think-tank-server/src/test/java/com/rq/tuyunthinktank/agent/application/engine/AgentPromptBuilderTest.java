package com.rq.tuyunthinktank.agent.application.engine;

import com.rq.tuyunthinktank.agent.domain.model.AgentActor;
import com.rq.tuyunthinktank.agent.infrastructure.persistence.entity.AgentChat;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AgentPromptBuilderTest {

    @Test
    void includesPictureIdAndAutomaticToolPolicy() {
        AgentPromptBuilder builder = new AgentPromptBuilder();
        AgentActor actor = AgentActor.builder().userId(1L).admin(false).build();
        AgentChat chat = new AgentChat();
        chat.setContextSpaceId(9L);

        String prompt = builder.build(actor, chat, "看看这张", List.of(), null, 55L, List.of());

        assertTrue(prompt.contains("当前上下文图片编号：55"));
        assertTrue(prompt.contains("所有工具都由系统在权限校验后立即执行"));
        assertTrue(prompt.contains("不要要求用户点击确认"));
        assertTrue(prompt.contains("search_pictures(mode=keyword)"));
        assertTrue(prompt.contains("search_pictures(mode=semantic)"));
        assertTrue(prompt.contains("rank_pictures"));
        assertTrue(prompt.contains("limit 必须严格等于该数量"));
        assertTrue(prompt.contains("说明执行结果、操作对象和影响范围"));
        assertTrue(prompt.contains("草稿用 drafts"));
        assertTrue(prompt.contains("必须回答名称、草稿状态和详情链接"));
        assertFalse(prompt.contains("必须先调用对应工具并由服务端返回确认卡片"));
    }

    @Test
    void generationModeForcesImageToolAndKeepsModelNamesPrivate() {
        AgentPromptBuilder builder = new AgentPromptBuilder();
        AgentActor actor = AgentActor.builder().userId(1L).admin(false).build();
        AgentChat chat = new AgentChat();

        String prompt = builder.build(actor, chat, "生成一张建筑图", List.of(), null, null, List.of(), List.of(), "studio");

        assertTrue(prompt.contains("本轮用户选择了图像创作模式：旗舰精绘"));
        assertTrue(prompt.contains("必须调用 generate_image 工具"));
        assertTrue(prompt.contains("mode 使用 studio"));
        assertFalse(prompt.contains("qwen-image"));
    }
}
