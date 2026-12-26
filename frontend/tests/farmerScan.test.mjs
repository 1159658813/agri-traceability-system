import test from 'node:test';
import assert from 'node:assert/strict';
import { normalizeTraceCode, scanRecordLocation } from '../src/utils/farmerScan.js';

test('保留扫码溯源码，去除手工输入的首尾空格', () => {
  assert.equal(normalizeTraceCode(' DEMO-TRACE_011 '), 'DEMO-TRACE_011');
  assert.equal(normalizeTraceCode('TR0FDEFC3C2A2F39544D9FE6F7'), 'TR0FDEFC3C2A2F39544D9FE6F7');
});

test('拒绝无效、重复查询参数和超长溯源码', () => {
  for (const value of [null, undefined, ['CODE1', 'CODE2'], 'abc', 'bad/code', 'bad?code', '中文123', 'X'.repeat(81)]) {
    assert.equal(normalizeTraceCode(value), '');
  }
});

test('根据服务器返回的批次主键进入已有记录页面的扫码模式', () => {
  assert.deepEqual(scanRecordLocation(27), {
    name: 'FarmerRecords', params: { batchId: '27' }, query: { scan: '1' }
  });
});

test('不得使用无效批次主键或外部地址做扫码跳转', () => {
  for (const value of [null, 0, -2, 2.3, Number.MAX_SAFE_INTEGER + 1, '27', 'https://example.org']) {
    assert.throws(() => scanRecordLocation(value), /批次编号异常/);
  }
});
