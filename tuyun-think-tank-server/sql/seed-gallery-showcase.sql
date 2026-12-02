-- 个人图库展示数据：20 张新素材、不同审批状态与审批历史
-- 账号：图云管理员 2120003086187171842

INSERT INTO picture (
  id, url, name, introduction, category, tags, picSize, picWidth, picHeight, picScale, picFormat,
  userId, createTime, editTime, updateTime, isDelete, reviewStatus, reviewMessage, reviewerId, reviewTime,
  thumbnailUrl, spaceId, spaceType, isDraft, revision, riskLevel, detectionStatus, detectionReason, detectionAt,
  autoReviewed
) VALUES
(2127901202000000001,'/gallery/25.jpg','峡湾深蓝','蓝色峡湾从陡峭岩壁之间穿过，远处雪山与云层形成清晰的空间层次。','自然','["自然","峡湾","水面","山脉","蓝色"]',177113,1200,800,1.5,'JPG',2120003086187171842,NOW(),NOW(),NOW(),0,1,'空间精选作品，审核通过。',2120003086187171842,DATE_SUB(NOW(), INTERVAL 41 DAY),'/gallery/25.jpg',NULL,NULL,0,0,'LOW',1,'AI 内容安全检测通过。',DATE_SUB(NOW(), INTERVAL 42 DAY),0),
(2127901202000000002,'/gallery/26.jpg','赤岩落日','落日把红色岩层照得通透，荒野纹理与暖色天空构成强烈的自然力量感。','自然','["自然","岩石","落日","暖色","荒野"]',185799,1200,800,1.5,'JPG',2120003086187171842,NOW(),NOW(),NOW(),0,1,'色彩层次完整，审核通过。',2120003086187171842,DATE_SUB(NOW(), INTERVAL 33 DAY),'/gallery/26.jpg',NULL,NULL,0,0,'LOW',1,'AI 内容安全检测通过。',DATE_SUB(NOW(), INTERVAL 34 DAY),0),
(2127901202000000003,'/gallery/27.jpg','高地公路','蜿蜒公路穿过绿色高地，远处山体被云雾轻轻遮住，适合旅行与探索主题。','自然','["自然","高地","公路","绿地","远山"]',127895,1200,800,1.5,'JPG',2120003086187171842,NOW(),NOW(),NOW(),0,1,'画面开阔，适合专题使用。',2120003086187171842,DATE_SUB(NOW(), INTERVAL 26 DAY),'/gallery/27.jpg',NULL,NULL,0,0,'LOW',1,'AI 内容安全检测通过。',DATE_SUB(NOW(), INTERVAL 27 DAY),0),
(2127901202000000004,'/gallery/28.jpg','风暴海面','乌云压住深色海面，冷光从云缝中落下，画面安静又带有压迫感。','自然','["自然","海洋","风暴","乌云","冷色"]',68899,1200,800,1.5,'JPG',2120003086187171842,NOW(),NOW(),NOW(),0,1,'冷色氛围突出，审核通过。',2120003086187171842,DATE_SUB(NOW(), INTERVAL 19 DAY),'/gallery/28.jpg',NULL,NULL,0,0,'MEDIUM',1,'AI 初审通过，风险等级较低。',DATE_SUB(NOW(), INTERVAL 20 DAY),0),
(2127901202000000005,'/gallery/29.jpg','雪原棕熊','棕熊在雪原与岩石之间缓慢行走，远景留出大片空间，适合自然纪实主题。','自然','["自然","动物","雪地","荒野","棕熊"]',153327,1200,800,1.5,'JPG',2120003086187171842,NOW(),NOW(),NOW(),0,1,'主体清晰，审核通过。',2120003086187171842,DATE_SUB(NOW(), INTERVAL 12 DAY),'/gallery/29.jpg',NULL,NULL,0,0,'LOW',1,'AI 内容安全检测通过。',DATE_SUB(NOW(), INTERVAL 13 DAY),0),
(2127901202000000006,'/gallery/30.jpg','雾岭层林','灰白雾气一层层遮住山林，树影从近处淡入远处，画面接近黑白摄影。','自然','["自然","雾","森林","山岭","黑白"]',67168,1200,800,1.5,'JPG',2120003086187171842,NOW(),NOW(),NOW(),0,1,'留白与层次符合图库标准。',2120003086187171842,DATE_SUB(NOW(), INTERVAL 54 DAY),'/gallery/30.jpg',NULL,NULL,0,0,'LOW',1,'AI 内容安全检测通过。',DATE_SUB(NOW(), INTERVAL 55 DAY),0),
(2127901202000000007,'/gallery/31.jpg','极光孤树','绿色极光在夜空中展开，孤独树影让画面形成明确的视觉中心，冷色氛围浓郁。','自然','["自然","极光","星空","树","夜景"]',69913,1200,800,1.5,'JPG',2120003086187171842,NOW(),NOW(),NOW(),0,1,'夜景氛围完整，审核通过。',2120003086187171842,DATE_SUB(NOW(), INTERVAL 16 DAY),'/gallery/31.jpg',NULL,NULL,0,0,'LOW',1,'AI 内容安全检测通过。',DATE_SUB(NOW(), INTERVAL 17 DAY),0),
(2127901202000000008,'/gallery/32.jpg','穹顶雄鹰','雄鹰张开双翼穿过云层，羽翼细节与大面积天空形成清楚的动静对比。','自然','["自然","动物","飞鸟","天空","力量"]',72562,1200,800,1.5,'JPG',2120003086187171842,NOW(),NOW(),NOW(),0,1,'主体突出，审核通过。',2120003086187171842,DATE_SUB(NOW(), INTERVAL 29 DAY),'/gallery/32.jpg',NULL,NULL,0,0,'LOW',1,'AI 内容安全检测通过。',DATE_SUB(NOW(), INTERVAL 30 DAY),0),
(2127901202000000009,'/gallery/33.jpg','林间小憩','一只裹着毛毯的小狗坐在林间小路上，画面温和安静，适合生活方式内容。','人文','["动物","狗","森林","休息","温暖"]',140462,1200,800,1.5,'JPG',2120003086187171842,NOW(),NOW(),NOW(),0,1,'构图稳定，主体清晰，符合图库收录标准。',2120003086187171842,DATE_SUB(NOW(), INTERVAL 17 DAY),'/gallery/33.jpg',NULL,NULL,0,0,'LOW',1,'AI 安全检测通过，未发现风险。',DATE_SUB(NOW(), INTERVAL 18 DAY),0),
(2127901202000000010,'/gallery/34.jpg','瀑布虹光','瀑布从高处落下，水雾中形成彩虹，人物剪影让自然尺度更直观。','自然','["自然","瀑布","彩虹","水雾","阳光"]',99572,1200,800,1.5,'JPG',2120003086187171842,NOW(),NOW(),NOW(),0,1,'AI 初审通过，自动进入图库。',NULL,DATE_SUB(NOW(), INTERVAL 13 DAY),'/gallery/34.jpg',NULL,NULL,0,0,'LOW',1,'AI 初审通过，画面明亮清晰。',DATE_SUB(NOW(), INTERVAL 13 DAY),1),
(2127901202000000011,'/gallery/35.jpg','雪峰营地','雪山、裸岩与低矮植被围住一片安静营地，适合户外与探索主题。','自然','["自然","雪山","岩石","营地","远景"]',131515,1200,800,1.5,'JPG',2120003086187171842,NOW(),NOW(),NOW(),0,0,NULL,NULL,NULL,'/gallery/35.jpg',NULL,NULL,1,0,'LOW',0,'草稿尚未提交安全检测。',NULL,0),
(2127901202000000012,'/gallery/36.jpg','绿谷飞瀑','瀑布穿过浓绿森林与苔藓岩壁，水汽让画面保持清新的层次。','自然','["自然","瀑布","森林","溪流","绿色"]',209959,1200,800,1.5,'JPG',2120003086187171842,NOW(),NOW(),NOW(),0,0,NULL,NULL,NULL,'/gallery/36.jpg',NULL,NULL,1,0,'LOW',0,'草稿尚未提交安全检测。',NULL,0),
(2127901202000000013,'/gallery/37.jpg','云上城堡','山间城堡从云层中露出，草地与森林把建筑托在画面中部，适合旅行叙事。','建筑','["建筑","城堡","山景","云层","旅行"]',130983,1200,800,1.5,'JPG',2120003086187171842,NOW(),NOW(),NOW(),0,0,NULL,NULL,NULL,'/gallery/37.jpg',NULL,NULL,1,0,'MEDIUM',0,'草稿尚未提交安全检测。',NULL,0),
(2127901202000000014,'/gallery/38.jpg','蓝色巨浪','巨大海浪在冷色天空下翻卷，水面的纹理和方向感适合表达力量与变化。','自然','["自然","海洋","波浪","蓝色","动感"]',109148,1200,800,1.5,'JPG',2120003086187171842,NOW(),NOW(),NOW(),0,0,NULL,NULL,NULL,'/gallery/38.jpg',NULL,NULL,1,0,'LOW',0,'草稿尚未提交安全检测。',NULL,0),
(2127901202000000015,'/gallery/39.jpg','星轨漩涡','长时间曝光留下环形星轨，人物剪影位于画面下方，呈现安静而有力量的夜景。','自然','["自然","星空","星轨","夜景","黑白"]',233051,1200,800,1.5,'JPG',2120003086187171842,NOW(),NOW(),NOW(),0,0,'画面元素较多，等待人工复核。',NULL,NULL,'/gallery/39.jpg',NULL,NULL,0,0,'MEDIUM',1,'画面细节较复杂，建议人工确认使用场景。',DATE_SUB(NOW(), INTERVAL 4 DAY),0),
(2127901202000000016,'/gallery/40.jpg','峡谷森林','峡谷、森林和溪流形成清晰的纵深，阳光从树梢落下，适合自然与旅行专题。','自然','["自然","峡谷","森林","河流","阳光"]',234878,1200,800,1.5,'JPG',2120003086187171842,NOW(),NOW(),NOW(),0,0,'已完成 AI 初审，等待人工复核。',NULL,NULL,'/gallery/40.jpg',NULL,NULL,0,0,'LOW',1,'AI 安全检测通过，等待人工复核。',DATE_SUB(NOW(), INTERVAL 2 DAY),0),
(2127901202000000017,'/gallery/41.jpg','雾河远行','雾气贴着河面流动，人物在石滩上缓慢前行，画面安静且有故事感。','自然','["自然","河流","雾","森林","人"]',206347,1200,800,1.5,'JPG',2120003086187171842,NOW(),NOW(),NOW(),0,3,'亮度已改善，标题留白仍不足，请扩大上方空间。',2120003086187171842,DATE_SUB(NOW(), INTERVAL 15 DAY),'/gallery/41.jpg',NULL,NULL,0,1,'LOW',1,'AI 安全检测通过，画面适合入库。',DATE_SUB(NOW(), INTERVAL 16 DAY),0),
(2127901202000000018,'/gallery/42.jpg','红砖街巷','红砖建筑夹出一条细长街巷，人物和绿植沿纵深分布，适合城市人文主题。','城市','["城市","街巷","红砖","建筑","纵深"]',197291,1200,800,1.5,'JPG',2120003086187171842,NOW(),NOW(),NOW(),0,3,'连续三次补交仍未满足版式要求，流程已结束。',2120003086187171842,DATE_SUB(NOW(), INTERVAL 6 DAY),'/gallery/42.jpg',NULL,NULL,0,2,'LOW',1,'AI 安全检测通过，建议人工确认构图。',DATE_SUB(NOW(), INTERVAL 7 DAY),0),
(2127901202000000019,'/gallery/43.jpg','玻璃天井','仰视玻璃建筑形成对称的几何天井，冷灰线条适合空间、科技与极简主题。','建筑','["建筑","几何","玻璃","城市","对称"]',182178,1200,800,1.5,'JPG',2120003086187171842,NOW(),NOW(),NOW(),0,2,'主体与当前专题方向不符，审核拒绝。',2120003086187171842,DATE_SUB(NOW(), INTERVAL 8 DAY),'/gallery/43.jpg',NULL,NULL,0,0,'LOW',1,'AI 安全检测通过，建议人工确认主题适配度。',DATE_SUB(NOW(), INTERVAL 8 DAY),0),
(2127901202000000020,'/gallery/44.jpg','海上孤岛','孤岛停留在平静海面，倒影与大面积留白形成极简而安静的视觉秩序。','自然','["自然","海洋","岛屿","倒影","留白"]',62579,1200,800,1.5,'JPG',2120003086187171842,NOW(),NOW(),NOW(),0,0,'审批引擎连接异常，等待重新同步。',NULL,NULL,'/gallery/44.jpg',NULL,NULL,0,0,'LOW',1,'AI 安全检测通过，等待审批引擎创建复核任务。',DATE_SUB(NOW(), INTERVAL 1 DAY),0);
-- @@STATEMENT@@

INSERT INTO picture_submission (
  id, pictureId, requestId, version, pictureRevision, status, snapshotName, snapshotUrl,
  snapshotIntroduction, snapshotCategory, snapshotTags, submittedBy, submittedAt, reviewerId,
  reviewedAt, reviewMessage, riskLevel, detectionStatus, detectionReason, detectionAt, autoReviewed
) VALUES
(2127901203000000001,2127901202000000009,'seed-33-v1',1,0,1,'林间小憩','/gallery/33.jpg','一只裹着毛毯的小狗坐在林间小路上，画面温和安静，适合生活方式内容。','人文','["动物","狗","森林","休息","温暖"]',2120003086187171842,DATE_SUB(NOW(), INTERVAL 18 DAY),2120003086187171842,DATE_SUB(NOW(), INTERVAL 17 DAY),'构图稳定，主体清晰，符合图库收录标准。','LOW',1,'AI 安全检测通过，未发现风险。',DATE_SUB(NOW(), INTERVAL 18 DAY),0),
(2127901203000000002,2127901202000000010,'seed-34-v1',1,0,1,'瀑布虹光','/gallery/34.jpg','瀑布从高处落下，水雾中形成彩虹，人物剪影让自然尺度更直观。','自然','["自然","瀑布","彩虹","水雾","阳光"]',2120003086187171842,DATE_SUB(NOW(), INTERVAL 13 DAY),NULL,DATE_SUB(NOW(), INTERVAL 13 DAY),'AI 初审通过，自动进入图库。','LOW',1,'AI 初审通过，画面明亮清晰。',DATE_SUB(NOW(), INTERVAL 13 DAY),1),
(2127901203000000003,2127901202000000015,'seed-39-v1',1,0,0,'星轨漩涡','/gallery/39.jpg','长时间曝光留下环形星轨，人物剪影位于画面下方，呈现安静而有力量的夜景。','自然','["自然","星空","星轨","夜景","黑白"]',2120003086187171842,DATE_SUB(NOW(), INTERVAL 4 DAY),NULL,NULL,NULL,'MEDIUM',1,'画面细节较复杂，建议人工确认使用场景。',DATE_SUB(NOW(), INTERVAL 4 DAY),0),
(2127901203000000004,2127901202000000016,'seed-40-v1',1,0,0,'峡谷森林','/gallery/40.jpg','峡谷、森林和溪流形成清晰的纵深，阳光从树梢落下，适合自然与旅行专题。','自然','["自然","峡谷","森林","河流","阳光"]',2120003086187171842,DATE_SUB(NOW(), INTERVAL 2 DAY),NULL,NULL,NULL,'LOW',1,'AI 安全检测通过，等待人工复核。',DATE_SUB(NOW(), INTERVAL 2 DAY),0),
(2127901203000000005,2127901202000000017,'seed-41-v1',1,0,3,'雾河远行','/gallery/41.jpg','雾气贴着河面流动，人物在石滩上缓慢前行，画面安静且有故事感。','自然','["自然","河流","雾","森林","人"]',2120003086187171842,DATE_SUB(NOW(), INTERVAL 21 DAY),2120003086187171842,DATE_SUB(NOW(), INTERVAL 20 DAY),'首版画面偏暗，建议提升河流与树林的层次。','LOW',1,'AI 安全检测通过。',DATE_SUB(NOW(), INTERVAL 21 DAY),0),
(2127901203000000006,2127901202000000017,'seed-41-v2',2,1,4,'雾河远行','/gallery/41.jpg','雾气贴着河面流动，人物在石滩上缓慢前行，画面安静且有故事感。','自然','["自然","河流","雾","森林","人"]',2120003086187171842,DATE_SUB(NOW(), INTERVAL 16 DAY),2120003086187171842,DATE_SUB(NOW(), INTERVAL 15 DAY),'亮度已改善，标题留白仍不足，请扩大上方空间。','LOW',1,'AI 安全检测通过。',DATE_SUB(NOW(), INTERVAL 16 DAY),0),
(2127901203000000007,2127901202000000018,'seed-42-v1',1,0,3,'红砖街巷','/gallery/42.jpg','红砖建筑夹出一条细长街巷，人物和绿植沿纵深分布，适合城市人文主题。','城市','["城市","街巷","红砖","建筑","纵深"]',2120003086187171842,DATE_SUB(NOW(), INTERVAL 35 DAY),2120003086187171842,DATE_SUB(NOW(), INTERVAL 34 DAY),'首版标题留白不足。','LOW',1,'AI 安全检测通过。',DATE_SUB(NOW(), INTERVAL 35 DAY),0),
(2127901203000000008,2127901202000000018,'seed-42-v2',2,1,3,'红砖街巷','/gallery/42.jpg','红砖建筑夹出一条细长街巷，人物和绿植沿纵深分布，适合城市人文主题。','城市','["城市","街巷","红砖","建筑","纵深"]',2120003086187171842,DATE_SUB(NOW(), INTERVAL 23 DAY),2120003086187171842,DATE_SUB(NOW(), INTERVAL 22 DAY),'第二次修改仍存在主体拥挤。','LOW',1,'AI 安全检测通过。',DATE_SUB(NOW(), INTERVAL 23 DAY),0),
(2127901203000000009,2127901202000000018,'seed-42-v3',3,2,4,'红砖街巷','/gallery/42.jpg','红砖建筑夹出一条细长街巷，人物和绿植沿纵深分布，适合城市人文主题。','城市','["城市","街巷","红砖","建筑","纵深"]',2120003086187171842,DATE_SUB(NOW(), INTERVAL 7 DAY),2120003086187171842,DATE_SUB(NOW(), INTERVAL 6 DAY),'第三次提交未达到版面要求，补交次数用尽。','LOW',1,'AI 安全检测通过。',DATE_SUB(NOW(), INTERVAL 7 DAY),0),
(2127901203000000010,2127901202000000019,'seed-43-v1',1,0,2,'玻璃天井','/gallery/43.jpg','仰视玻璃建筑形成对称的几何天井，冷灰线条适合空间、科技与极简主题。','建筑','["建筑","几何","玻璃","城市","对称"]',2120003086187171842,DATE_SUB(NOW(), INTERVAL 8 DAY),2120003086187171842,DATE_SUB(NOW(), INTERVAL 8 DAY),'主体与当前专题方向不符，审核拒绝。','LOW',1,'AI 安全检测通过。',DATE_SUB(NOW(), INTERVAL 8 DAY),0),
(2127901203000000011,2127901202000000020,'seed-44-v1',1,0,0,'海上孤岛','/gallery/44.jpg','孤岛停留在平静海面，倒影与大面积留白形成极简而安静的视觉秩序。','自然','["自然","海洋","岛屿","倒影","留白"]',2120003086187171842,DATE_SUB(NOW(), INTERVAL 1 DAY),NULL,NULL,NULL,'LOW',1,'AI 安全检测通过，等待审批引擎创建复核任务。',DATE_SUB(NOW(), INTERVAL 1 DAY),0);
-- @@STATEMENT@@

INSERT INTO picture_review_workflow (
  id, pictureId, processInstanceId, processDefinitionKey, currentSubmissionId, submitterId,
  status, syncStatus, currentTaskId, currentTaskKey, currentTaskName, currentTaskStartedAt,
  roundNo, resubmitCount, maxResubmitCount, activeKey, lastError, startedAt, endedAt, createTime, updateTime
) VALUES
(2127901204000000001,2127901202000000009,NULL,'pictureApproval',2127901203000000001,2120003086187171842,'APPROVED','SUCCESS',NULL,NULL,NULL,NULL,1,0,3,NULL,NULL,DATE_SUB(NOW(), INTERVAL 18 DAY),DATE_SUB(NOW(), INTERVAL 17 DAY),DATE_SUB(NOW(), INTERVAL 18 DAY),DATE_SUB(NOW(), INTERVAL 17 DAY)),
(2127901204000000002,2127901202000000010,NULL,'pictureApproval',2127901203000000002,2120003086187171842,'AUTO_APPROVED','SUCCESS',NULL,NULL,NULL,NULL,1,0,3,NULL,NULL,DATE_SUB(NOW(), INTERVAL 13 DAY),DATE_SUB(NOW(), INTERVAL 13 DAY),DATE_SUB(NOW(), INTERVAL 13 DAY),DATE_SUB(NOW(), INTERVAL 13 DAY)),
(2127901204000000003,2127901202000000015,NULL,'pictureApproval',2127901203000000003,2120003086187171842,'WAITING_REVIEW','SUCCESS',NULL,'manualReviewTask','人工复核',DATE_SUB(NOW(), INTERVAL 4 DAY),1,0,3,1,NULL,DATE_SUB(NOW(), INTERVAL 4 DAY),NULL,DATE_SUB(NOW(), INTERVAL 4 DAY),DATE_SUB(NOW(), INTERVAL 4 DAY)),
(2127901204000000004,2127901202000000016,NULL,'pictureApproval',2127901203000000004,2120003086187171842,'WAITING_REVIEW','SUCCESS',NULL,'manualReviewTask','人工复核',DATE_SUB(NOW(), INTERVAL 2 DAY),1,0,3,1,NULL,DATE_SUB(NOW(), INTERVAL 2 DAY),NULL,DATE_SUB(NOW(), INTERVAL 2 DAY),DATE_SUB(NOW(), INTERVAL 2 DAY)),
(2127901204000000005,2127901202000000017,NULL,'pictureApproval',2127901203000000006,2120003086187171842,'WAITING_RESUBMIT','SUCCESS',NULL,'authorResubmitTask','作者修改并重提',DATE_SUB(NOW(), INTERVAL 15 DAY),2,1,3,1,NULL,DATE_SUB(NOW(), INTERVAL 21 DAY),NULL,DATE_SUB(NOW(), INTERVAL 21 DAY),DATE_SUB(NOW(), INTERVAL 15 DAY)),
(2127901204000000006,2127901202000000018,NULL,'pictureApproval',2127901203000000009,2120003086187171842,'RETURN_LIMIT','SUCCESS',NULL,NULL,NULL,NULL,3,3,3,NULL,NULL,DATE_SUB(NOW(), INTERVAL 35 DAY),DATE_SUB(NOW(), INTERVAL 6 DAY),DATE_SUB(NOW(), INTERVAL 35 DAY),DATE_SUB(NOW(), INTERVAL 6 DAY)),
(2127901204000000007,2127901202000000019,NULL,'pictureApproval',2127901203000000010,2120003086187171842,'REJECTED','SUCCESS',NULL,NULL,NULL,NULL,1,0,3,NULL,NULL,DATE_SUB(NOW(), INTERVAL 8 DAY),DATE_SUB(NOW(), INTERVAL 8 DAY),DATE_SUB(NOW(), INTERVAL 8 DAY),DATE_SUB(NOW(), INTERVAL 8 DAY)),
(2127901204000000008,2127901202000000020,NULL,'pictureApproval',2127901203000000011,2120003086187171842,'SYNC_FAILED','FAILED',NULL,NULL,NULL,NULL,1,0,3,1,'审批引擎连接超时，请重新同步流程。',DATE_SUB(NOW(), INTERVAL 1 DAY),NULL,DATE_SUB(NOW(), INTERVAL 1 DAY),DATE_SUB(NOW(), INTERVAL 1 DAY));
-- @@STATEMENT@@

INSERT INTO picture_index_sync (picture_id, target_type, desired_revision, processed_revision, status, error_message, update_time, create_time) VALUES
(2127901202000000001,'VECTOR',0,NULL,'PENDING',NULL,NOW(3),NOW(3)),
(2127901202000000001,'GRAPH',0,NULL,'PENDING',NULL,NOW(3),NOW(3)),
(2127901202000000002,'VECTOR',0,NULL,'PENDING',NULL,NOW(3),NOW(3)),
(2127901202000000002,'GRAPH',0,NULL,'PENDING',NULL,NOW(3),NOW(3)),
(2127901202000000003,'VECTOR',0,NULL,'PENDING',NULL,NOW(3),NOW(3)),
(2127901202000000003,'GRAPH',0,NULL,'PENDING',NULL,NOW(3),NOW(3)),
(2127901202000000004,'VECTOR',0,NULL,'PENDING',NULL,NOW(3),NOW(3)),
(2127901202000000004,'GRAPH',0,NULL,'PENDING',NULL,NOW(3),NOW(3)),
(2127901202000000005,'VECTOR',0,NULL,'PENDING',NULL,NOW(3),NOW(3)),
(2127901202000000005,'GRAPH',0,NULL,'PENDING',NULL,NOW(3),NOW(3)),
(2127901202000000006,'VECTOR',0,NULL,'PENDING',NULL,NOW(3),NOW(3)),
(2127901202000000006,'GRAPH',0,NULL,'PENDING',NULL,NOW(3),NOW(3)),
(2127901202000000007,'VECTOR',0,NULL,'PENDING',NULL,NOW(3),NOW(3)),
(2127901202000000007,'GRAPH',0,NULL,'PENDING',NULL,NOW(3),NOW(3)),
(2127901202000000008,'VECTOR',0,NULL,'PENDING',NULL,NOW(3),NOW(3)),
(2127901202000000008,'GRAPH',0,NULL,'PENDING',NULL,NOW(3),NOW(3)),
(2127901202000000009,'VECTOR',0,NULL,'PENDING',NULL,NOW(3),NOW(3)),
(2127901202000000009,'GRAPH',0,NULL,'PENDING',NULL,NOW(3),NOW(3)),
(2127901202000000010,'VECTOR',0,NULL,'PENDING',NULL,NOW(3),NOW(3)),
(2127901202000000010,'GRAPH',0,NULL,'PENDING',NULL,NOW(3),NOW(3));
-- @@STATEMENT@@

UPDATE picture
SET createTime = DATE_SUB(NOW(), INTERVAL FLOOR(11520 + RAND() * 244800) MINUTE)
WHERE isDelete = 0;
-- @@STATEMENT@@

UPDATE picture
SET editTime = createTime,
    updateTime = DATE_ADD(createTime, INTERVAL FLOOR(RAND() * 10080) MINUTE)
WHERE isDelete = 0;
-- @@STATEMENT@@

UPDATE picture
SET revision = CASE id
  WHEN 2127901202000000001 THEN 2
  WHEN 2127901202000000002 THEN 1
  WHEN 2127901202000000003 THEN 3
  WHEN 2127901202000000004 THEN 1
  WHEN 2127901202000000005 THEN 2
  WHEN 2127901202000000006 THEN 1
  WHEN 2127901202000000007 THEN 2
  WHEN 2127901202000000008 THEN 1
  WHEN 2127901202000000009 THEN 1
  WHEN 2127901202000000010 THEN 2
  WHEN 2127901202000000015 THEN 1
  WHEN 2127901202000000016 THEN 1
  WHEN 2127901202000000017 THEN 2
  WHEN 2127901202000000018 THEN 3
  WHEN 2127901202000000019 THEN 1
  WHEN 2127901202000000020 THEN 1
  ELSE revision
END
WHERE id BETWEEN 2127901202000000001 AND 2127901202000000020;

-- @@STATEMENT@@

UPDATE picture_submission s
JOIN picture p ON p.id = s.pictureId
SET s.pictureRevision = p.revision
WHERE p.id BETWEEN 2127901202000000001 AND 2127901202000000020;

-- @@STATEMENT@@

UPDATE picture_index_sync s
JOIN picture p ON p.id = s.picture_id
SET s.desired_revision = p.revision,
    s.processed_revision = NULL,
    s.status = 'PENDING',
    s.error_message = NULL,
    s.update_time = CURRENT_TIMESTAMP(3)
WHERE p.id BETWEEN 2127901202000000001 AND 2127901202000000020;
