import axios from 'axios';

const http = axios.create({
  baseURL: '/',
  timeout: 10000
});

// 开发期利用 vue.config.js 的 /api 代理避免跨域。
// 登录会话由后端维护。业务接口统一使用 request.js；此实例保留供旧代码兼容。
export default http;
