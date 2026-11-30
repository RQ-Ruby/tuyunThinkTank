# 图云智库前端

Vue 3 + TypeScript + Vite + Ant Design Vue。完整项目说明、环境和启动顺序见仓库根目录 `README.md`。

## 开发

```powershell
npm ci
npm run dev
```

默认 `http://localhost:5173`；端口被占用时使用 `npx vite --host=127.0.0.1 --port=5174 --strictPort`。

## 构建

```powershell
npm run build
```

## 设计基线

- 默认英文，导航提供 `EN / 中文` 即时切换并持久化语言选择。
- 中性灰阶纸面、黑灰文字和低饱和状态色，不使用米黄、蓝紫或高饱和渐变。
- 公共图库采用大字号编辑设计与真实影像拼贴。
- 管理后台使用统一的控制台标题、筛选带、平直表格和黑白状态标签。
- Agent 采用右侧策展工作台抽屉，工具调用以中文动作摘要呈现。