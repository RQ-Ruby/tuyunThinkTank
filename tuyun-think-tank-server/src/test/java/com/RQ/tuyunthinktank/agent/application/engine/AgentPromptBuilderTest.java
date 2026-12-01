package com.RQ.tuyunthinktank.agent.application.engine;

import com.RQ.tuyunthinktank.agent.domain.model.AgentActor;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentChat;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class AgentPromptBuilderTest {

    @Test
    void includesPictureIdAndConfirmationPolicy() {
        AgentPromptBuilder builder = new AgentPromptBuilder();
        AgentActor actor = AgentActor.builder().userId(1L).admin(false).build();
        AgentChat chat = new AgentChat();
        chat.setContextSpaceId(9L);

        String prompt = builder.build(actor, chat, "看看这张", List.of(), null, 55L, List.of());

        assertTrue(prompt.contains("当前上下文图片编号：55"));
        assertTrue(prompt.contains("set_followups 不需要用户确认"));
        assertTrue(prompt.contains("编辑资料、收藏、提交入库、导入图库、上传草稿、生成编辑预览"));
    }
}
