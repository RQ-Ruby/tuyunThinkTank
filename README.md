# 图云智库

面向企业视觉资产团队的图库平台。当前版本覆盖公共图库、团队空间、个人收藏、上传与审批、像素相似检索、Neo4j 主题关系、pgvector 多模态向量、Flowable 审批编排，以及基于 ReAct 架构的图库策展助手。

## 代码结构

```text
tuyun-think-tank-web/       Vue 3 + Vite 前端
tuyun-think-tank-server/    Spring Boot 后端
docs/                       毕业设计与阶段验收文档（本地保留）
.agents/skills/             本项目专属运维与启动说明（不进 Git）
.local/                     Docker、备份与本地运行数据（不进 Git）
```

前端默认英文，右上角 `EN / 中文` 可即时切换并记住选择。`src/stores/useLocaleStore.ts` 统一管理语言、页面标题与图片/分类/标签的英文显示。

前端按职责拆分：

```text
src/
  api/          OpenAPI 生成接口与请求封装
  components/   公共组件、图库卡片、审核工作流、Agent 抽屉
  layouts/      公共布局与管理控制台壳层
  router/       路由与权限元数据
  stores/       登录用户、Agent 会话等 Pinia 状态
  styles/       全局设计令牌与 Ant Design 主题覆盖
  views/        公共图库、个人工作台、空间与后台页面
```

## 本地启动

1. 加载私有环境变量：

```powershell
. C:\Users\DRC99\.codex\secrets\tuyun-think-tank\env.ps1
```

2. 启动本地 Docker Desktop，并按需启动 Neo4j 与 Flowable：

```powershell
cd D:\project\tuyunThinkTank\.local\neo4j
docker compose up -d

cd D:\project\tuyunThinkTank\.local\flowable
docker compose up -d
```

3. 启动后端：

```powershell
$env:JAVA_HOME = "C:\Users\DRC99\.jdks\ms-21.0.12.1"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
cd D:\project\tuyunThinkTank\tuyun-think-tank-server
D:\software\develop\IntelliJ IDEA 2026.2.3\plugins\maven-plugin\lib\maven3\bin\mvn.cmd -DskipTests spring-boot:run
```

后端：`http://127.0.0.1:8123/api`

4. 启动前端：

```powershell
cd D:\project\tuyunThinkTank\tuyun-think-tank-web
npm ci
npm run dev
```

默认前端：`http://localhost:5173`。若 5173 已被其他项目占用，使用：

```powershell
npx vite --host=127.0.0.1 --port=5174 --strictPort
```

前端：`http://127.0.0.1:5174`

## 数据与素材

- 业务数据保存在远程 MySQL `tuyun_think_tank`。
- 展示图片保存在 `tuyun-think-tank-web/public/gallery/`，数据库 URL 使用 `/gallery/NN.jpg`，不依赖已欠费的 COS。
- 像素向量使用云端 pgvector，图谱使用本地 Neo4j，审批事实数据使用本地 Flowable PostgreSQL。
- 本项目为个人测试环境，允许按需增删改查；变更前保留可恢复备份。

## 验证

```powershell
cd D:\project\tuyunThinkTank\tuyun-think-tank-web
npm run build
```

```powershell
cd D:\project\tuyunThinkTank\tuyun-think-tank-server
mvn -DskipTests compile
```

当前前端生产构建与后端编译均已通过。