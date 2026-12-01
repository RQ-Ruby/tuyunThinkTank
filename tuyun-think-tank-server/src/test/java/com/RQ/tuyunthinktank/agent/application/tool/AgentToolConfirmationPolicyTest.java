package com.RQ.tuyunthinktank.agent.application.tool;

import com.RQ.tuyunthinktank.agent.domain.tool.AgentTool;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AgentToolConfirmationPolicyTest {

    @Test
    void allUserVisibleWriteToolsRequireConfirmation() {
        List<AgentTool> tools = List.of(
                new EditMetadataTool(),
                new SetFavoriteTool(),
                new SubmitPictureTool(),
                new ImportToLibraryTool(),
                new UploadDraftTool(),
                new EditImagePreviewTool()
        );

        for (AgentTool tool : tools) {
            ToolDescriptor descriptor = tool.descriptor();
            assertFalse(descriptor.isReadOnly(), descriptor.getName());
            assertTrue(descriptor.isRequiresConfirmation(), descriptor.getName());
        }
    }

    @Test
    void followupsStayInternalWithoutConfirmation() {
        ToolDescriptor descriptor = new SetFollowupsTool().descriptor();

        assertTrue(descriptor.isInternal());
        assertFalse(descriptor.isRequiresConfirmation());
    }
}
