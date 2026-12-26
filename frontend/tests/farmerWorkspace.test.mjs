import test from 'node:test';
import assert from 'node:assert/strict';
import {
  BATCH_STATUS_OPTIONS, normalizeBatchStatus, statusText, batchListLocation,
  batchRecordsLocation, buildFarmerBatchQuery
} from '../src/utils/farmerWorkspace.js';

test('工作台卡片进入对应批次状态列表', () => {
  for (const { value, label } of BATCH_STATUS_OPTIONS) {
    assert.equal(statusText(value), label);
    assert.deepEqual(batchListLocation(value), {
      name: 'FarmerBatches', query: value === 'ALL' ? {} : { status: value }
    });
  }
});

test('无效或缺失的页面筛选恢复到全部批次', () => {
  for (const value of [undefined, null, '', 'INVALID', ['DRAFT', 'PUBLISHED']]) {
    assert.equal(normalizeBatchStatus(value), 'ALL');
    assert.deepEqual(batchListLocation(value).query, {});
  }
});

test('批次请求同时携带状态、分页参数', () => {
  const query = new URLSearchParams(buildFarmerBatchQuery(2, 10, 'REJECTED'));
  assert.equal(query.get('pageNum'), '2');
  assert.equal(query.get('pageSize'), '10');
  assert.equal(query.get('status'), 'REJECTED');
});

test('物流入口定位批次而非物流事件，且不冒充扫码模式', () => {
  assert.deepEqual(batchRecordsLocation(27, true), {
    name: 'FarmerRecords', params: { batchId: '27' }, query: { mode: 'logistics' }
  });
  assert.deepEqual(batchRecordsLocation(27), {
    name: 'FarmerRecords', params: { batchId: '27' }, query: {}
  });
});
