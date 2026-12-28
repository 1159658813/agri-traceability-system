const SECTIONS = [
  { id: 'record-photos', label: '批次照片与质检凭证', icon: 'el-icon-picture-outline' },
  { id: 'record-farm', label: '农事记录', icon: 'el-icon-notebook-2' },
  { id: 'record-harvest', label: '采收记录', icon: 'el-icon-s-management' },
  { id: 'record-completeness', label: '资料完整性评分', icon: 'el-icon-data-analysis' },
  { id: 'record-quality', label: '质量检测记录', icon: 'el-icon-circle-check' },
  { id: 'record-circulation', label: '流通事件时间线', icon: 'el-icon-time' }
];

const LOGISTICS = { id: 'record-logistics', label: '发布后物流', icon: 'el-icon-truck' };

export function recordSections(status) {
  return status === 'PUBLISHED' ? [LOGISTICS, ...SECTIONS] : SECTIONS.slice();
}

export function recordScrollTop(top, scrollY, offset, maxScroll) {
  return Math.max(0, Math.min(maxScroll, scrollY + top - offset));
}

// positions 按页面显示顺序排列，top 是模块相对于浏览器视口的位置。
export function activeRecordSection(positions, offset, atBottom) {
  if (!positions.length) return '';
  if (atBottom) return positions[positions.length - 1].id;
  let active = positions[0].id;
  for (const position of positions) {
    if (position.top > offset + 2) break;
    active = position.id;
  }
  return active;
}
