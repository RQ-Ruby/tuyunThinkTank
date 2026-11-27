package com.RQ.tuyunthinktank.review.domain;

/**
 * 图片审批流程的业务投影状态。
 */
public enum ReviewWorkflowStatus {
    STARTING("流程启动中"),
    WAITING_REVIEW("等待人工复核"),
    WAITING_RESUBMIT("等待作者补交"),
    SYNC_FAILED("流程同步失败"),
    AUTO_APPROVED("AI 初审自动通过"),
    APPROVED("审核通过"),
    REJECTED("审核拒绝"),
    RETURN_LIMIT("补交次数用尽");

    private final String text;

    ReviewWorkflowStatus(String text) {
        this.text = text;
    }

    public String getText() {
        return text;
    }
}
