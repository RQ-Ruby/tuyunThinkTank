-- 五期：企业图库 Agent
-- 目标库：tuyun_think_tank（个人测试库）
-- 说明：只新增五期表，不修改一期、二期已有数据。

CREATE TABLE IF NOT EXISTS `agent_chat` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '会话 ID',
  `userId` bigint NOT NULL COMMENT '会话所属用户',
  `title` varchar(128) NOT NULL DEFAULT '新会话' COMMENT '会话标题',
  `contextSpaceId` bigint DEFAULT NULL COMMENT '当前上下文空间',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '1-正常 0-停用',
  `lastTurnNo` int NOT NULL DEFAULT 0 COMMENT '最后轮次号',
  `lastMessageAt` datetime DEFAULT NULL COMMENT '最后消息时间',
  `createTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updateTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `isDelete` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_agent_chat_user` (`userId`, `isDelete`, `lastMessageAt`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Agent 会话';

CREATE TABLE IF NOT EXISTS `agent_turn` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '轮次 ID',
  `chatId` bigint NOT NULL,
  `turnNo` int NOT NULL COMMENT '会话内轮次号',
  `clientRequestId` varchar(64) NOT NULL COMMENT '客户端幂等键',
  `status` varchar(24) NOT NULL DEFAULT 'QUEUED' COMMENT 'QUEUED/RUNNING/WAITING_CONFIRMATION/SUCCEEDED/FAILED/CANCELLED',
  `stepCount` int NOT NULL DEFAULT 0,
  `modelCallCount` int NOT NULL DEFAULT 0,
  `model` varchar(64) DEFAULT NULL,
  `promptTokens` int NOT NULL DEFAULT 0,
  `completionTokens` int NOT NULL DEFAULT 0,
  `errorCode` varchar(64) DEFAULT NULL,
  `errorMessage` varchar(1024) DEFAULT NULL,
  `startedAt` datetime DEFAULT NULL,
  `finishedAt` datetime DEFAULT NULL,
  `createTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updateTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_agent_turn_no` (`chatId`, `turnNo`),
  UNIQUE KEY `uk_agent_turn_client` (`chatId`, `clientRequestId`),
  KEY `idx_agent_turn_status` (`status`, `createTime`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Agent 对话轮次';

CREATE TABLE IF NOT EXISTS `agent_message` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `chatId` bigint NOT NULL,
  `turnId` bigint DEFAULT NULL,
  `sequenceNo` int NOT NULL DEFAULT 0,
  `messageRole` varchar(16) NOT NULL COMMENT 'USER/ASSISTANT/TOOL/SYSTEM',
  `messageType` varchar(24) NOT NULL DEFAULT 'TEXT' COMMENT 'TEXT/ANSWER/PROGRESS/RECEIPT/ERROR',
  `content` mediumtext,
  `contentJson` mediumtext,
  `status` varchar(16) NOT NULL DEFAULT 'DONE',
  `clientRequestId` varchar(64) DEFAULT NULL,
  `createTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_agent_message_chat` (`chatId`, `id`),
  KEY `idx_agent_message_turn` (`turnId`, `sequenceNo`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Agent 消息';

CREATE TABLE IF NOT EXISTS `agent_candidate_batch` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `chatId` bigint NOT NULL,
  `turnId` bigint NOT NULL,
  `toolCallId` varchar(64) DEFAULT NULL,
  `batchNo` int NOT NULL DEFAULT 1 COMMENT '本轮内批次号',
  `sourceTool` varchar(64) NOT NULL,
  `queryDigest` char(64) DEFAULT NULL,
  `scopeJson` mediumtext,
  `title` varchar(128) DEFAULT NULL,
  `createTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_agent_batch_no` (`turnId`, `batchNo`),
  KEY `idx_agent_batch_chat` (`chatId`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Agent 候选批次';

CREATE TABLE IF NOT EXISTS `agent_candidate_item` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `batchId` bigint NOT NULL,
  `sequenceNo` int NOT NULL,
  `pictureId` bigint NOT NULL,
  `pictureRevision` int NOT NULL DEFAULT 0,
  `score` decimal(8,6) DEFAULT NULL,
  `matchReason` varchar(512) DEFAULT NULL,
  `snapshotJson` mediumtext NOT NULL COMMENT '候选生成时图片快照',
  `createTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_agent_candidate_seq` (`batchId`, `sequenceNo`),
  UNIQUE KEY `uk_agent_candidate_picture` (`batchId`, `pictureId`),
  KEY `idx_agent_candidate_picture` (`pictureId`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Agent 候选图片';

CREATE TABLE IF NOT EXISTS `agent_selection` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `chatId` bigint NOT NULL,
  `batchId` bigint NOT NULL,
  `itemId` bigint NOT NULL,
  `pictureId` bigint NOT NULL,
  `pictureRevision` int NOT NULL DEFAULT 0,
  `selectionMode` varchar(16) NOT NULL DEFAULT 'SINGLE' COMMENT 'SINGLE/MULTI',
  `selectionSource` varchar(16) NOT NULL DEFAULT 'CLICK' COMMENT 'CLICK/TEXT',
  `selectedBy` bigint NOT NULL,
  `isActive` tinyint NOT NULL DEFAULT 1,
  `selectedAt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_agent_selection_item` (`chatId`, `batchId`, `itemId`),
  KEY `idx_agent_selection_active` (`chatId`, `isActive`, `selectedAt`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Agent 候选选中项';

CREATE TABLE IF NOT EXISTS `agent_tool_call` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `chatId` bigint NOT NULL,
  `turnId` bigint NOT NULL,
  `stepNo` int NOT NULL DEFAULT 0,
  `callId` varchar(64) NOT NULL,
  `toolName` varchar(64) NOT NULL,
  `argumentJson` mediumtext,
  `argumentDigest` char(64) NOT NULL,
  `dedupeKey` char(64) NOT NULL,
  `idempotencyKey` varchar(128) DEFAULT NULL,
  `resultJson` mediumtext,
  `status` varchar(24) NOT NULL DEFAULT 'PENDING',
  `displayName` varchar(64) DEFAULT NULL,
  `summary` varchar(512) DEFAULT NULL,
  `requiresConfirmation` tinyint NOT NULL DEFAULT 0,
  `confirmationToken` varchar(64) DEFAULT NULL,
  `confirmationStatus` varchar(16) DEFAULT NULL,
  `confirmedBy` bigint DEFAULT NULL,
  `confirmedAt` datetime DEFAULT NULL,
  `businessResultId` bigint DEFAULT NULL,
  `retryCount` int NOT NULL DEFAULT 0,
  `errorCode` varchar(64) DEFAULT NULL,
  `errorMessage` varchar(1024) DEFAULT NULL,
  `startedAt` datetime DEFAULT NULL,
  `finishedAt` datetime DEFAULT NULL,
  `createTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updateTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_agent_tool_call_id` (`turnId`, `callId`),
  UNIQUE KEY `uk_agent_tool_dedupe` (`turnId`, `dedupeKey`),
  UNIQUE KEY `uk_agent_tool_idem` (`toolName`, `idempotencyKey`),
  KEY `idx_agent_tool_status` (`status`, `createTime`),
  KEY `idx_agent_tool_business` (`businessResultId`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Agent 工具调用审计';

CREATE TABLE IF NOT EXISTS `agent_tool_config` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `toolName` varchar(64) NOT NULL,
  `displayName` varchar(64) NOT NULL,
  `category` varchar(32) DEFAULT NULL,
  `description` varchar(512) DEFAULT NULL,
  `enabled` tinyint NOT NULL DEFAULT 1,
  `readOnly` tinyint NOT NULL DEFAULT 1,
  `requiresConfirmation` tinyint NOT NULL DEFAULT 0,
  `timeoutMs` int NOT NULL DEFAULT 20000,
  `maxResultSize` int NOT NULL DEFAULT 20,
  `sortOrder` int NOT NULL DEFAULT 0,
  `updatedBy` bigint DEFAULT NULL,
  `version` int NOT NULL DEFAULT 0,
  `createTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updateTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_agent_tool_config_name` (`toolName`),
  KEY `idx_agent_tool_config_enabled` (`enabled`, `sortOrder`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Agent 工具开关';

CREATE TABLE IF NOT EXISTS `agent_followup` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `chatId` bigint NOT NULL,
  `turnId` bigint NOT NULL,
  `turnNo` int NOT NULL,
  `itemsJson` text NOT NULL,
  `createTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updateTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_agent_followup_chat` (`chatId`),
  KEY `idx_agent_followup_turn` (`turnNo`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Agent 每轮追问';

CREATE TABLE IF NOT EXISTS `agent_turn_event` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `turnId` bigint NOT NULL,
  `seqNo` int NOT NULL,
  `eventType` varchar(40) NOT NULL,
  `payloadJson` mediumtext NOT NULL,
  `createTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_agent_event_seq` (`turnId`, `seqNo`),
  KEY `idx_agent_event_turn` (`turnId`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Agent SSE 可重放事件';

CREATE TABLE IF NOT EXISTS `picture_import_record` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `operatorId` bigint NOT NULL,
  `requestId` varchar(64) NOT NULL,
  `sourcePictureId` bigint NOT NULL,
  `sourceRevision` int NOT NULL DEFAULT 0,
  `sourceSpaceId` bigint DEFAULT NULL,
  `targetSpaceId` bigint NOT NULL,
  `targetPictureId` bigint DEFAULT NULL,
  `submissionId` bigint DEFAULT NULL,
  `status` varchar(24) NOT NULL DEFAULT 'DRAFT_CREATED' COMMENT 'DRAFT_CREATED/SUBMITTED/FAILED/REUSED',
  `errorMessage` varchar(1024) DEFAULT NULL,
  `createTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updateTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_import_operator_request` (`operatorId`, `requestId`),
  UNIQUE KEY `uk_import_target_source_version` (`targetSpaceId`, `sourcePictureId`, `sourceRevision`),
  KEY `idx_import_target_status` (`targetSpaceId`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='跨空间图片导入幂等记录';

CREATE TABLE IF NOT EXISTS `agent_edit_task` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `userId` bigint NOT NULL,
  `sourcePictureId` bigint NOT NULL,
  `sourceRevision` int NOT NULL DEFAULT 0,
  `operation` varchar(16) NOT NULL COMMENT 'ROTATE/CROP/EXPAND',
  `paramsJson` mediumtext,
  `externalTaskId` varchar(128) DEFAULT NULL,
  `previewUrl` varchar(512) DEFAULT NULL,
  `status` varchar(24) NOT NULL DEFAULT 'RUNNING',
  `errorMessage` varchar(1024) DEFAULT NULL,
  `createTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updateTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_agent_edit_user` (`userId`, `sourcePictureId`, `createTime`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Agent 图片编辑任务';

CREATE TABLE IF NOT EXISTS `agent_attachment` (
  `id` varchar(64) NOT NULL,
  `userId` bigint NOT NULL,
  `originalName` varchar(255) NOT NULL,
  `filePath` varchar(1024) NOT NULL,
  `contentType` varchar(128) DEFAULT NULL,
  `size` bigint NOT NULL,
  `status` varchar(16) NOT NULL DEFAULT 'UPLOADED',
  `createTime` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_agent_attachment_user` (`userId`, `status`, `createTime`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Agent 临时附件';
