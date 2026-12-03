package com.RQ.tuyunthinktank.agent.application.tool;

import com.RQ.tuyunthinktank.agent.domain.tool.AgentTool;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
    @Test
    void listMyPicturesExposesDraftFilter() {
        ToolDescriptor descriptor = new ListMyPicturesTool().descriptor();
        assertTrue(descriptor.getDescription().contains("drafts"));
        assertTrue(String.valueOf(descriptor.getInputSchema()).contains("drafts"));
    }

    @Test
    void sensitiveToolsHavePerTurnBudgets() {
        Map<String, Integer> expected = Map.ofEntries(
                Map.entry("generate_image", 2),
                Map.entry("edit_image_preview", 3),
                Map.entry("upload_draft", 3),
                Map.entry("delete_picture", 1),
                Map.entry("submit_picture", 3),
                Map.entry("record_review_decision", 1),
                Map.entry("batch_import", 1),
                Map.entry("set_followups", 1),
                Map.entry("save_image_edit", 3),
                Map.entry("import_to_library", 3)
        );
        List<AgentTool> tools = List.of(
                new GenerateImageTool(),
                new EditImagePreviewTool(),
                new UploadDraftTool(),
                new DeletePictureTool(),
                new SubmitPictureTool(),
                new RecordReviewDecisionTool(),
                new BatchImportTool(),
                new SetFollowupsTool(),
                new SaveImageEditTool(),
                new ImportToLibraryTool()
        );
        for (AgentTool tool : tools) {
            assertEquals(expected.get(tool.descriptor().getName()), tool.descriptor().getMaxCallsPerTurn(),
                    tool.descriptor().getName());
        }
    }}
