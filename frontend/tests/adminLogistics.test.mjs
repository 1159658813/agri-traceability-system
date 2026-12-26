import test from 'node:test';
import assert from 'node:assert/strict';
import { buildLogisticsQuery, getAdminLogistics } from '../src/api/adminLogistics.js';

test('空筛选仅传分页参数', () => {
  const query = buildLogisticsQuery({ keyword: ' ', farmer: '', eventType: '' });
  assert.deepEqual(Object.fromEntries(query), { pageNum: '1', pageSize: '20' });
});

test('批次精确筛选与文字筛选使用独立参数', () => {
  const query = buildLogisticsQuery({
    batchId: '27', keyword: ' BT_%& ', farmer: '农户甲', eventType: '到达',
    fromDate: '2026-12-01', toDate: '2026-12-26', unknown: 'ignored'
  }, 2, 10);
  assert.deepEqual(Object.fromEntries(query), {
    pageNum: '2', pageSize: '10', batchId: '27', keyword: 'BT_%&', farmer: '农户甲',
    eventType: '到达', fromDate: '2026-12-01', toDate: '2026-12-26'
  });
  assert.match(query.toString(), /keyword=BT_%25%26/);
});

test('监管请求只使用 GET、Session 和不缓存读取', async t => {
  t.mock.method(globalThis, 'fetch', async (url, options) => {
    assert.equal(url, '/api/admin/logistics?pageNum=1&pageSize=20&batchId=27');
    assert.equal(options.method, 'GET');
    assert.equal(options.credentials, 'same-origin');
    assert.equal(options.cache, 'no-store');
    return { ok: true, json: async () => ({ code: 200, data: { total: 0, records: [] } }) };
  });
  assert.deepEqual(await getAdminLogistics({ batchId: '27' }), { total: 0, records: [] });
});

test('权限拒绝时返回后端提示而非监管数据', async t => {
  t.mock.method(globalThis, 'fetch', async () => ({
    ok: false, json: async () => ({ code: 403, message: '没有管理员操作权限' })
  }));
  await assert.rejects(getAdminLogistics({}), /没有管理员操作权限/);
});
