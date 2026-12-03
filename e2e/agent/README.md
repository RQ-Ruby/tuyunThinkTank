# TUYUN Agent 回归测试

这套测试用于每次改动或部署后检查 Agent 的核心体验，重点验证：

- 首页与图库首屏可加载
- 未登录访问 `/agent` 会跳转登录
- 登录后的图片助手首屏、模式按钮、输入框可操作
- 流式搜索期间不提前展示候选图片
- 最终候选数量正确，自动标题成功更新
- 双击会话标题可改名，当前会话可删除并自动切换
- 无结果请求不会伪造结果，会返回友好说明
- 管理员审批入口、审核状态筛选和审批抽屉可操作
- 扩展场景：真实裁切并保存草稿、真实生图并保存草稿

## 环境要求

- Node.js 18 或更高版本
- 已安装 Google Chrome；测试默认使用本机 Chrome 的 `chrome` channel
- 本地前后端已启动，或使用公网站点
- 需要真实 Agent 场景时，准备一个专用测试账号，不要使用个人正式账号

## 安装

```powershell
cd D:\project\tuyunThinkTank\e2e\agent
npm install
Copy-Item .env.example .env
```

编辑 `.env`：

```text
AGENT_E2E_BASE_URL=http://127.0.0.1:5174
AGENT_E2E_ACCOUNT=专用测试账号
AGENT_E2E_PASSWORD=专用测试密码
AGENT_E2E_LIVE=1
```

`.env` 已被忽略，不会提交到 Git。

如果本机没有 Chrome，也可以把 `AGENT_E2E_BROWSER_CHANNEL` 改为 `msedge`，或安装 Playwright 浏览器后使用 `chromium`。

## 测试分层

```powershell
# 只跑无需真实模型的公共冒烟
npm run test:smoke

# 跑公共冒烟和会调用真实 Agent 的搜索、标题用例
npm run test:deploy

# 跑全部 Agent 用例
npm run test:agent

# 跑扩展裁切、生图用例
npm run test:extended
```

## 部署后检查

如果部署到公网，修改 `.env`：

```text
AGENT_E2E_BASE_URL=https://192.144.141.149
AGENT_E2E_LIVE=1
AGENT_E2E_ACCOUNT=专用测试账号
AGENT_E2E_PASSWORD=专用测试密码
```

然后执行：

```powershell
cd D:\project\tuyunThinkTank\e2e\agent
npm run test:deploy
```

`test:deploy` 包含：

1. 首页和图库首屏加载
2. 未登录跳转
3. 流式搜索期间候选区为 0
4. 本轮结束后候选区出现且候选数量为 3
5. 自动会话标题不再停留在通用占位名
6. 浏览器控制台没有错误

## 会话管理回归

会话改名和删除会修改数据，默认关闭。只在专用测试账号上执行：

```text
AGENT_E2E_ALLOW_MUTATION=1
```

然后运行：

```powershell
npm run test:agent -- --grep "改名|删除"
```

## 最近草稿场景

如果专用测试账号已有草稿，可以开启精确的最近草稿回归：

```text
AGENT_E2E_HAS_DRAFTS=1
```

该用例会检查请求“最近一张草稿”时只出现一张候选卡片，并且回答包含草稿名称、草稿状态和详情链接。

## 管理员与扩展场景

管理员审批回归需要单独配置：

```text
AGENT_E2E_ADMIN_ACCOUNT=管理员测试账号
AGENT_E2E_ADMIN_PASSWORD=管理员测试密码
```

运行审批回归：

```powershell
npm run test:agent -- --grep "管理员审批"
```

真实裁切和生图会创建草稿，必须显式开启：

```text
AGENT_E2E_EXTENDED=1
```

运行扩展回归：

```powershell
npm run test:extended
```

## 工具调用上限

单工具调用上限不是浏览器黑盒场景，因为它依赖模型连续发出超量工具请求，难以稳定复现。该部分由后端单元测试覆盖：

```powershell
cd D:\project\tuyunThinkTank\tuyun-think-tank-server
mvn test
```

重点测试：`AgentReActEngineTest`、`AgentTitleServiceTest`、`AgentChatServiceTest`。

## 产物

运行报告和失败截图会写入：

```text
e2e/agent/test-results/
e2e/agent/playwright-report/
```

这两个目录已被忽略，不会进入提交。