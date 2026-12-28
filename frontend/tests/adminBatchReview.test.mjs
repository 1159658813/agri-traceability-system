import test from 'node:test';
import assert from 'node:assert/strict';
import { reviewBatch } from '../src/api/adminBatches.js';

test('发布请求传递显式材料确认以及 CSRF，默认不确认', async () => {
  const original = globalThis.fetch;
  const requests = [];
  globalThis.fetch = async (path, options) => {
    requests.push({ path, options });
    return { ok: true, json: async () => ({ code: 200, data: null }) };
  };
  try {
    await reviewBatch(7, 'APPROVE', '已核对', 'csrf-token', true);
    await reviewBatch(7, 'REJECT', '缺少凭证', 'csrf-token');
    assert.equal(requests[0].path, '/api/admin/batches/7/review');
    assert.equal(requests[0].options.headers['X-CSRF-Token'], 'csrf-token');
    assert.deepEqual(JSON.parse(requests[0].options.body), { decision: 'APPROVE', comment: '已核对', materialsChecked: true });
    assert.equal(JSON.parse(requests[1].options.body).materialsChecked, false);
  } finally {
    globalThis.fetch = original;
  }
});
