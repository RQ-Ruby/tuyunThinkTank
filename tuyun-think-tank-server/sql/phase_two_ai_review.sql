-- 二期：AI 识图与入库审核
-- 状态：riskLevel=LOW/MEDIUM/HIGH/UNKNOWN；detectionStatus=0未检测/1成功/2失败。

ALTER TABLE `picture`
    ADD COLUMN `riskLevel` varchar(16) NOT NULL DEFAULT 'UNKNOWN' COMMENT '最近一次内容风险级别' AFTER `revision`,
    ADD COLUMN `detectionStatus` int NOT NULL DEFAULT 0 COMMENT '内容安全检测状态' AFTER `riskLevel`,
    ADD COLUMN `detectionReason` varchar(512) NULL DEFAULT NULL COMMENT '内容安全检测原因' AFTER `detectionStatus`,
    ADD COLUMN `detectionAt` datetime NULL DEFAULT NULL COMMENT '内容安全检测时间' AFTER `detectionReason`,
    ADD COLUMN `autoReviewed` tinyint NOT NULL DEFAULT 0 COMMENT '是否AI自动初审通过' AFTER `detectionAt`,
    ADD INDEX `idx_riskLevel` (`riskLevel`);

ALTER TABLE `picture_submission`
    ADD COLUMN `riskLevel` varchar(16) NOT NULL DEFAULT 'UNKNOWN' COMMENT '内容风险级别' AFTER `reviewMessage`,
    ADD COLUMN `detectionStatus` int NOT NULL DEFAULT 0 COMMENT '内容安全检测状态' AFTER `riskLevel`,
    ADD COLUMN `detectionReason` varchar(512) NULL DEFAULT NULL COMMENT '内容安全检测原因' AFTER `detectionStatus`,
    ADD COLUMN `detectionAt` datetime NULL DEFAULT NULL COMMENT '内容安全检测时间' AFTER `detectionReason`,
    ADD COLUMN `autoReviewed` tinyint NOT NULL DEFAULT 0 COMMENT '是否AI自动初审通过' AFTER `detectionAt`,
    ADD INDEX `idx_riskLevel` (`riskLevel`);
