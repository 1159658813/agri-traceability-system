import test from 'node:test';
import assert from 'node:assert/strict';
import { recordSections, recordScrollTop, activeRecordSection } from '../src/utils/recordNavigation.js';

test('非发布状态保留六个独立模块及指定顺序', () => {
  const names = ['批次照片与质检凭证', '农事记录', '采收记录',
    '资料完整性预览', '质量检测记录', '流通事件时间线'];
  for (const status of ['DRAFT', 'SUBMITTED', 'REJECTED', null]) {
    const sections = recordSections(status);
    assert.deepEqual(sections.map(item => item.label), names);
    assert.equal(new Set(sections.map(item => item.id)).size, 6);
  }
});

test('已发布批次另有发布后物流目录，不混入发布前流通记录', () => {
  const sections = recordSections('PUBLISHED');
  assert.equal(sections.length, 7);
  assert.equal(sections[0].id, 'record-logistics');
  assert.equal(sections[6].id, 'record-circulation');
});

test('定位扣除桌面和移动端导航高度，并限制在实际页面范围内', () => {
  assert.equal(recordScrollTop(500, 100, 20, 2000), 580);
  assert.equal(recordScrollTop(500, 100, 64, 2000), 536);
  assert.equal(recordScrollTop(-100, 0, 20, 2000), 0);
  assert.equal(recordScrollTop(800, 1500, 20, 2000), 2000);
});

test('滚动位置高亮正确模块，最后一节在页尾仍能激活', () => {
  const positions = [
    { id: 'record-photos', top: -300 },
    { id: 'record-farm', top: -40 },
    { id: 'record-harvest', top: 180 },
    { id: 'record-circulation', top: 400 }
  ];
  assert.equal(activeRecordSection(positions, 20, false), 'record-farm');
  assert.equal(activeRecordSection(positions, 200, false), 'record-harvest');
  assert.equal(activeRecordSection(positions, 20, true), 'record-circulation');
  assert.equal(activeRecordSection([{ id: 'record-photos', top: 300 }], 20, false), 'record-photos');
  assert.equal(activeRecordSection([], 20, false), '');
});
