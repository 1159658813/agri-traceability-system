import test from 'node:test';
import assert from 'node:assert/strict';
import { validateOverview, validateTrend, batchStatusItems } from '../src/utils/adminStatistics.js';
import { getAdminStatistics, getAdminPublishedTrend } from '../src/api/adminStatistics.js';

function overview() {
  return {
    counts: {
      farmerCount: 3, activeFarmerCount: 2, baseCount: 2, activeBaseCount: 1,
      productCount: 4, activeProductCount: 3, batchCount: 5, draftCount: 1,
      submittedCount: 2, rejectedCount: 1, publishedCount: 1, pendingApplicationCount: 1
    },
    categories: [{ name: '水果', value: 3 }, { name: '蔬菜', value: 1 }],
    logisticsCount: 2, logisticsTypes: [{ name: '运输', value: 2 }]
  };
}

test('接受完整汇总并保留停用数与四种状态', () => {
  const value = overview();
  assert.equal(validateOverview(value), value);
  assert.deepEqual(batchStatusItems(value.counts).map(x => [x.name, x.value]),
    [['草稿', 1], ['待审核', 2], ['已驳回', 1], ['已发布', 1]]);
});

test('真正的空库统计仍为零，不将空数据误判为接口错误', () => {
  const value = overview();
  for (const key of Object.keys(value.counts)) value.counts[key] = 0;
  value.categories = [];
  value.logisticsCount = 0;
  value.logisticsTypes = [];
  assert.equal(validateOverview(value), value);
});

test('拒绝缺失、负数、错误类型或汇总不一致的接口结果', () => {
  assert.throws(() => validateOverview(null));
  for (const changes of [{ batchCount: 9 }, { activeFarmerCount: 4 }, { farmerCount: -1 }, { baseCount: '2' }]) {
    const value = overview();
    Object.assign(value.counts, changes);
    assert.throws(() => validateOverview(value));
  }
  const value = overview();
  value.logisticsCount = 0;
  assert.throws(() => validateOverview(value));
  const invalidCategory = overview();
  invalidCategory.categories = [];
  assert.throws(() => validateOverview(invalidCategory));
});

test('趋势跨年连续，允许空月份零值且校验长度', () => {
  const rows = [{ name: '2026-11', value: 2 }, { name: '2026-12', value: 0 }, { name: '2027-01', value: 3 }];
  assert.equal(validateTrend(rows, 3), rows);
  assert.throws(() => validateTrend(rows, 6));
  assert.throws(() => validateTrend([rows[0], rows[2], rows[1]], 3));
  assert.throws(() => validateTrend([{ name: '2026-13', value: 0 }, rows[1], rows[2]], 3));
});

test('统计请求仅走管理员只读接口并使用同源会话及禁用缓存', async () => {
  const original = globalThis.fetch;
  const calls = [];
  globalThis.fetch = async (url, options) => {
    calls.push([url, options]);
    return { ok: true, json: async () => ({ code: 200, data: [] }) };
  };
  try {
    await getAdminStatistics();
    await getAdminPublishedTrend(12);
    assert.deepEqual(calls.map(item => item[0]), ['/api/admin/statistics/overview', '/api/admin/statistics/trend?months=12']);
    for (const [, options] of calls) {
      assert.equal(options.method, 'GET');
      assert.equal(options.credentials, 'same-origin');
      assert.equal(options.cache, 'no-store');
    }
    assert.throws(() => getAdminPublishedTrend(4));
    assert.equal(calls.length, 2);
  } finally { globalThis.fetch = original; }
});

test('拒绝未授权、应用层错误及非 JSON 响应', async () => {
  const original = globalThis.fetch;
  try {
    globalThis.fetch = async () => ({ ok: false, json: async () => ({ code: 403, message: '没有管理员操作权限' }) });
    await assert.rejects(getAdminStatistics(), /没有管理员操作权限/);
    globalThis.fetch = async () => ({ ok: true, json: async () => ({ code: 500 }) });
    await assert.rejects(getAdminStatistics(), /读取统计数据失败/);
    globalThis.fetch = async () => ({ ok: true, json: async () => { throw new Error('bad json'); } });
    await assert.rejects(getAdminStatistics(), /暂时不可用/);
  } finally { globalThis.fetch = original; }
});
