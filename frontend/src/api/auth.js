import { requestJson, markSessionChanged } from './request.js';

export function currentUser(config = {}) {
  return requestJson('/api/auth/me', {}, config);
}

export async function login(username, password) {
  const account = await requestJson('/api/auth/login', {
    method:'POST', headers:{'Content-Type':'application/json'}, body:JSON.stringify({ username, password })
  }, {fallback:'登录失败，请检查账号密码', notifySession:false});
  markSessionChanged();
  return account;
}

export async function logout(csrfToken) {
  const result = await requestJson('/api/auth/logout', {
    method:'POST', headers:{'X-CSRF-Token':csrfToken}
  }, {fallback:'退出登录失败'});
  markSessionChanged();
  return result;
}
