// 四期：Neo4j 图片知识图谱初始化脚本
// 说明：只创建约束和索引，不写入业务数据；初始化脚本可重复执行。
// 执行方式示例：
// docker exec -i tuyun-think-tank-neo4j cypher-shell -u neo4j -p <password> --file /import/neo4j_phase_four.cypher

CREATE CONSTRAINT picture_id IF NOT EXISTS
FOR (picture:Picture) REQUIRE picture.id IS UNIQUE;

CREATE CONSTRAINT tag_key IF NOT EXISTS
FOR (tag:Tag) REQUIRE tag.key IS UNIQUE;

CREATE CONSTRAINT category_key IF NOT EXISTS
FOR (category:Category) REQUIRE category.key IS UNIQUE;

CREATE INDEX picture_scope IF NOT EXISTS
FOR (picture:Picture) ON (picture.published, picture.spaceId);

CREATE INDEX picture_orientation IF NOT EXISTS
FOR (picture:Picture) ON (picture.published, picture.orientation);

CREATE INDEX picture_updated_at IF NOT EXISTS
FOR (picture:Picture) ON (picture.updatedAt);

CREATE INDEX picture_owner IF NOT EXISTS
FOR (picture:Picture) ON (picture.ownerId);

CREATE INDEX tag_name IF NOT EXISTS
FOR (tag:Tag) ON (tag.name);

CREATE INDEX category_name IF NOT EXISTS
FOR (category:Category) ON (category.name);
