# 田野档案 · 前端

本目录是项目的 Vue 2 前端，包含公众门户、农户工作台及管理员后台。完整功能与从零部署流程请查看 [项目根目录 README](../README.md)。

在完成数据库初始化并启动后端（默认 8080）后，于本目录运行：

```bash
npm ci
npm run serve
```

访问 http://127.0.0.1:8081/。开发服务器会将 `/api` 请求代理到后端，不需要另外配置跨域。

```bash
node --test tests/*.test.mjs
npm run build
```

生产构建输出至 `dist/`，需要 Web 服务器提供 SPA 路由回退和 `/api` 反向代理。不要提交 `node_modules/` 或 `dist/`。
