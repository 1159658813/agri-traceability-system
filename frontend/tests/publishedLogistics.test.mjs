import test from 'node:test';
import assert from 'node:assert/strict';
import { localMinute, createRequestKey, isPublicCity, LOGISTICS_TYPES } from '../src/utils/publishedLogistics.js';

test('物流发生时间使用本地时间而非 UTC', () => {
  assert.equal(localMinute(new Date(2026, 11, 26, 8, 5)), '2026-12-26T08:05');
});

test('公开城市只接受约定的中文城市等地区名称格式', () => {
  for (const city of ['济南市', '上海市', '延边朝鲜族自治州', '阿拉善盟', '阿里地区']) {
    assert.equal(isPublicCity(city), true, city);
  }
  for (const city of ['', '济南市解放路1号', '13800138000', '济南市 某街道', '<script>', null]) {
    assert.equal(isPublicCity(city), false, String(city));
  }
});

test('请求编号由 16 字节随机数生成固定长度小写十六进制', () => {
  const source = { getRandomValues(bytes) { bytes.set([0, 15, 16, 255]); return bytes; } };
  assert.equal(createRequestKey(source), '000f10ff' + '00'.repeat(12));
});

test('使用与后端一致的物流类型', () => {
  assert.deepEqual(LOGISTICS_TYPES, ['包装', '出库', '运输', '到达', '签收', '其他']);
});
