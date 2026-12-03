package com.rq.tuyunthinktank.agent.application.tool;

import com.rq.tuyunthinktank.agent.application.service.AgentImageEditService;
import com.rq.tuyunthinktank.agent.domain.enums.AgentResultStatus;
import com.rq.tuyunthinktank.agent.domain.model.AgentActor;
import com.rq.tuyunthinktank.agent.domain.tool.ToolContext;
import com.rq.tuyunthinktank.agent.domain.tool.ToolResult;
import com.rq.tuyunthinktank.agent.infrastructure.persistence.entity.AgentEditTask;
import com.rq.tuyunthinktank.model.entity.User;
import com.rq.tuyunthinktank.model.vo.PictureVO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EditImagePreviewToolTest {

    @Mock private AgentImageEditService editService;
    @Mock private AgentToolSupport support;
    @InjectMocks private EditImagePreviewTool tool;

    @Test
    void cropPreviewIsReturnedToFrontendAndSavedAsDraftAutomatically() throws Exception {
        User user = new User();
        user.setId(7L);
        AgentActor actor = AgentActor.builder().user(user).userId(7L).admin(false).build();
        ToolContext context = ToolContext.builder().actor(actor).build();
        AgentEditTask task = new AgentEditTask();
        task.setId(15L);
        task.setOperation("crop");
        task.setStatus("SUCCEEDED");
        task.setPreviewUrl("/api/agent/edit/preview/15");
        PictureVO draft = new PictureVO();
        draft.setId(99L);
        when(editService.create(eq(user), eq(42L), eq("crop"), any())).thenReturn(task);
        when(editService.saveDraft(eq(user), eq(15L), isNull())).thenReturn(draft);
        Map<String, Object> args = new LinkedHashMap<>();
        args.put("pictureId", 42L);
        args.put("operation", "crop");
        args.put("width", 1600);
        args.put("height", 200);

        ToolResult result = tool.execute(context, args);

        assertEquals(AgentResultStatus.OK, result.getStatus());
        assertEquals("/api/agent/edit/preview/15", result.getData().get("previewUrl"));
        assertEquals("8:1", result.getData().get("ratio"));
        assertEquals(true, result.getData().get("savedToDraft"));
        assertEquals(99L, result.getData().get("draftPictureId"));
        assertEquals("/picture/99", result.getData().get("draftDetailUrl"));
        assertTrue(result.getMessage().contains("自动保存为草稿"));
    }
}
