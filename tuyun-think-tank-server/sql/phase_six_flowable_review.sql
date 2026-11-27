-- 六期：Flowable 图片审批流程业务投影
-- 目标库：tuyun_think_tank（个人测试库）
-- 说明：Flowable 自己的 ACT_* 表全部位于本地 Docker PostgreSQL，不写入业务库。

CREATE TABLE IF NOT EXISTS picture_review_workflow (
  id bigint NOT NULL AUTO_INCREMENT COMMENT '流程申请编号',
  pictureId bigint NOT NULL COMMENT '图片 id',
  processInstanceId varchar(64) DEFAULT NULL COMMENT 'Flowable 流程实例 id',
  processDefinitionKey varchar(64) NOT NULL DEFAULT 'pictureApproval' COMMENT 'Flowable 流程定义 key',
  currentSubmissionId bigint DEFAULT NULL COMMENT '当前关联的提交版本',
  submitterId bigint NOT NULL COMMENT '当前提交人',
  status varchar(24) NOT NULL DEFAULT 'STARTING' COMMENT '业务投影状态',
  syncStatus varchar(16) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/OK/FAILED',
  currentTaskId varchar(64) DEFAULT NULL COMMENT '当前 Flowable 任务 id',
  currentTaskKey varchar(64) DEFAULT NULL COMMENT '当前节点 key',
  currentTaskName varchar(128) DEFAULT NULL COMMENT '当前节点名称',
  currentTaskStartedAt datetime DEFAULT NULL COMMENT '当前任务开始时间',
  roundNo int NOT NULL DEFAULT 1 COMMENT '当前提交轮次',
  resubmitCount int NOT NULL DEFAULT 0 COMMENT '已补交次数',
  maxResubmitCount int NOT NULL DEFAULT 3 COMMENT '最大补交次数',
  activeKey tinyint DEFAULT 1 COMMENT '活动流程固定为1，结束后置空',
  lastError varchar(1024) DEFAULT NULL COMMENT '最近一次同步错误',
  startedAt datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '流程开始时间',
  endedAt datetime DEFAULT NULL COMMENT '流程结束时间',
  createTime datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updateTime datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_review_workflow_process (processInstanceId),
  UNIQUE KEY uk_review_workflow_active (pictureId, activeKey),
  KEY idx_review_workflow_status (activeKey, status, currentTaskStartedAt),
  KEY idx_review_workflow_submitter (submitterId, status),
  KEY idx_review_workflow_submission (currentSubmissionId)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='图片审批流程业务投影';
