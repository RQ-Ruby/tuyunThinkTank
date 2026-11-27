-- 一期：图库与团队协作
-- 说明：提交记录保存图片修订号；审核时只有修订号一致才允许发布对应版本。

ALTER TABLE `picture`
    ADD COLUMN `revision` int NOT NULL DEFAULT 0 COMMENT '图片内容修订号' AFTER `reviewTime`;

CREATE TABLE `picture_submission` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'id',
  `pictureId` bigint NOT NULL COMMENT '图片 id',
  `requestId` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '提交幂等键',
  `version` int NOT NULL COMMENT '提交轮次',
  `pictureRevision` int NOT NULL COMMENT '提交时的图片修订号',
  `status` int NOT NULL DEFAULT 0 COMMENT '状态：0-待审核; 1-通过; 2-拒绝; 3-已被新提交替代; 4-退回修改',
  `snapshotName` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '提交时图片名称快照',
  `snapshotUrl` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '提交时图片地址快照',
  `snapshotIntroduction` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '提交时简介快照',
  `snapshotCategory` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '提交时分类快照',
  `snapshotTags` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '提交时标签快照',
  `submittedBy` bigint NOT NULL COMMENT '提交人 id',
  `submittedAt` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
  `reviewerId` bigint NULL DEFAULT NULL COMMENT '审核人 id',
  `reviewedAt` datetime NULL DEFAULT NULL COMMENT '审核时间',
  `reviewMessage` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '审核意见',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_pictureId_version`(`pictureId` ASC, `version` ASC) USING BTREE,
  UNIQUE INDEX `uk_pictureId_requestId`(`pictureId` ASC, `requestId` ASC) USING BTREE,
  INDEX `idx_pictureId_status`(`pictureId` ASC, `status` ASC) USING BTREE,
  INDEX `idx_status_submittedAt`(`status` ASC, `submittedAt` ASC) USING BTREE,
  INDEX `idx_submittedBy`(`submittedBy` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '图片提交版本记录' ROW_FORMAT = Dynamic;
