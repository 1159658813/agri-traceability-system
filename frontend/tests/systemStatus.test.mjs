import test from 'node:test';
import assert from 'node:assert/strict';
import { getSystemStatus } from '../src/api/system.js';
import { requestJson } from '../src/api/request.js';
import { readFileSync } from 'node:fs';

// Exercise the real Dashboard status method and real API wrapper together.
function dashboard() {
  const source = readFileSync(new URL('../src/views/Dashboard.vue', import.meta.url), 'utf8');
  const script = source.match(/<script>([\s\S]*?)<\/script>/)[1]
    .replace(/^import .*;\s*$/gm, '').replace('export default', 'return');
  const options = new Function('getSystemStatus', 'AdminStatisticsChart', script)(getSystemStatus, {});
  const vm = options.data();
  vm.loadStatus = options.methods.loadStatus.bind(vm);
  return vm;
}
function response(status, body) {
  return { status, ok: status >= 200 && status < 300, json: async () => body };
}
test('系统状态接口的 code/message 成功返回应显示连接正常', async t => {
  t.mock.method(globalThis, 'fetch', async (url, options) => {
    assert.equal(url, '/api/system/status');
    assert.equal(options.cache, 'no-store');
    return response(200, { code: 200, message: '后端服务运行正常' });
  });
  const vm = dashboard();
  await vm.loadStatus();
  assert.equal(vm.statusOk, true);
  assert.equal(vm.statusLoading, false);
});
test('后端离线、HTTP错误、业务错误或异常响应仍显示未连接', async t => {
  let next;
  t.mock.method(globalThis, 'fetch', async () => {
    if (next instanceof Error) throw next;
    return next;
  });
  const vm = dashboard();
  for (const value of [
    new TypeError('network offline'),
    response(503, { code: 200, message: '状态异常' }),
    response(200, { code: 500, message: '状态异常' }),
    response(200, { message: '缺少状态码' }),
    { status: 200, ok: true, json: async () => { throw new SyntaxError('not JSON'); } }
  ]) {
    next = value;
    vm.statusOk = true;
    await vm.loadStatus();
    assert.equal(vm.statusOk, false);
    assert.equal(vm.statusLoading, false);
  }
});
test('普通业务接口仍严格拒绝缺少 data 的成功响应', async t => {
  t.mock.method(globalThis, 'fetch', async () => response(200, { code: 200, message: '正常' }));
  await assert.rejects(requestJson('/api/admin/batches'), /数据格式不正确/);
});
