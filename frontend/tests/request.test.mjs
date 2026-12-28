import test from 'node:test';
import assert from 'node:assert/strict';
import { requestJson, setSessionExpiredHandler, markSessionChanged } from '../src/api/request.js';

function mock(status, body) {
  return { status, ok: status < 400, json: async () => body };
}
test('私有接口401只通知当前登录会话；公共查询、登录和403不触发', async () => {
  const original = globalThis.fetch;
  let notices = 0;
  setSessionExpiredHandler(() => notices++);
  try {
    globalThis.fetch = async () => mock(401, {code:401,message:'登录已失效'});
    await assert.rejects(requestJson('/api/admin/batches'), e => e.status === 401);
    await assert.rejects(requestJson('/api/public/traces/AB'));
    await assert.rejects(requestJson('/api/auth/login'));
    await assert.rejects(requestJson('/api/auth/me', {}, {notifySession:false}));
    assert.equal(notices, 1);
    globalThis.fetch = async () => mock(403, {code:403,message:'无权限'});
    await assert.rejects(requestJson('/api/farmer/batches'), e => e.status === 403);
    assert.equal(notices, 1);
    let resolve;
    globalThis.fetch = () => new Promise(r => { resolve = r; });
    const pending = requestJson('/api/admin/batches');
    markSessionChanged();
    resolve(mock(401, {code:401}));
    await assert.rejects(pending);
    assert.equal(notices, 1);
  } finally { globalThis.fetch = original; setSessionExpiredHandler(null); }
});
test('非JSON网关错误、上传超限和错误响应结构均返回可读提示', async () => {
  const original = globalThis.fetch;
  try {
    globalThis.fetch = async () => ({status:502,ok:false,json:async()=>{throw new SyntaxError('<html>');}});
    await assert.rejects(requestJson('/api/public/notices'), /暂时不可用/);
    globalThis.fetch = async () => ({status:413,ok:false,json:async()=>{throw new SyntaxError('<html>');}});
    await assert.rejects(requestJson('/api/farmer/photos',{method:'POST'}), /上传文件超过/);
    globalThis.fetch = async () => mock(200,null);
    await assert.rejects(requestJson('/api/public/notices'), /数据格式不正确/);
    globalThis.fetch = async () => mock(200,{code:200});
    await assert.rejects(requestJson('/api/public/notices'), /数据格式不正确/);
  } finally { globalThis.fetch = original; }
});
test('写请求保留CSRF和FormData，不自动重试；超时终止读取', async () => {
  const original = globalThis.fetch;
  try {
    const data = new FormData(); data.append('name','证件');
    let count = 0;
    globalThis.fetch = async (url, options) => {
      count++; assert.equal(options.body,data);
      assert.equal(options.headers['X-CSRF-Token'],'token');
      assert.equal(options.credentials,'same-origin');
      throw new TypeError('network');
    };
    await assert.rejects(requestJson('/api/farmer/photos',{method:'POST',body:data,headers:{'X-CSRF-Token':'token'}}), /请求未确认/);
    assert.equal(count,1);
    globalThis.fetch = async (url, options) => new Promise((resolve,reject) => options.signal.addEventListener('abort',()=>reject(new Error('abort'))));
    await assert.rejects(requestJson('/api/public/notices',{}, {timeoutMs:10}), /无法连接服务/);
  } finally { globalThis.fetch = original; }
});
