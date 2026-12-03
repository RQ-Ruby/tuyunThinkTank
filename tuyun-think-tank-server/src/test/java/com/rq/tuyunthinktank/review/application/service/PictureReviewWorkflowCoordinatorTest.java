package com.rq.tuyunthinktank.review.application.service;

import com.rq.tuyunthinktank.config.TuyunProperties;
import com.rq.tuyunthinktank.exception.BusinessException;
import com.rq.tuyunthinktank.mapper.PictureSubmissionMapper;
import com.rq.tuyunthinktank.review.domain.ReviewWorkflowStatus;
import com.rq.tuyunthinktank.review.infrastructure.client.FlowableRestClient;
import com.rq.tuyunthinktank.review.infrastructure.persistence.entity.PictureReviewWorkflow;
import com.rq.tuyunthinktank.review.infrastructure.persistence.mapper.PictureReviewWorkflowMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PictureReviewWorkflowCoordinatorTest {

    @Mock
    private PictureReviewWorkflowMapper workflowMapper;
    @Mock
    private PictureSubmissionMapper submissionMapper;
    @Mock
    private FlowableRestClient flowableRestClient;

    private PictureReviewWorkflowCoordinator coordinator;

    @BeforeEach
    void setUp() {
        TuyunProperties properties = new TuyunProperties();
        properties.getFlowable().setMaxResubmitCount(3);
        coordinator = new PictureReviewWorkflowCoordinator(workflowMapper, submissionMapper, flowableRestClient, properties);
    }

    @Test
    void blocksNewVersionWhileManualReviewIsActive() {
        when(workflowMapper.selectOne(any())).thenReturn(workflow(ReviewWorkflowStatus.WAITING_REVIEW, 0));
        assertThrows(BusinessException.class, () -> coordinator.assertSubmissionAllowed(1L));
    }

    @Test
    void blocksResubmitAfterLimit() {
        when(workflowMapper.selectOne(any())).thenReturn(workflow(ReviewWorkflowStatus.WAITING_RESUBMIT, 3));
        assertThrows(BusinessException.class, () -> coordinator.assertSubmissionAllowed(1L));
    }

    @Test
    void allowsResubmitBeforeLimit() {
        when(workflowMapper.selectOne(any())).thenReturn(workflow(ReviewWorkflowStatus.WAITING_RESUBMIT, 2));
        assertDoesNotThrow(() -> coordinator.assertSubmissionAllowed(1L));
    }

    private PictureReviewWorkflow workflow(ReviewWorkflowStatus status, int resubmitCount) {
        PictureReviewWorkflow workflow = new PictureReviewWorkflow();
        workflow.setStatus(status.name());
        workflow.setSyncStatus("OK");
        workflow.setMaxResubmitCount(3);
        workflow.setResubmitCount(resubmitCount);
        return workflow;
    }
}
