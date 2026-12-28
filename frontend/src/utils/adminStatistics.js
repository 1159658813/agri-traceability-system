const COUNT_KEYS = [
  'farmerCount', 'activeFarmerCount', 'baseCount', 'activeBaseCount',
  'productCount', 'activeProductCount', 'batchCount', 'draftCount',
  'submittedCount', 'rejectedCount', 'publishedCount', 'pendingApplicationCount'
];

function validCount(value) {
  return Number.isSafeInteger(value) && value >= 0;
}

function validItems(items) {
  return Array.isArray(items) && items.every(item => item &&
    typeof item.name === 'string' && item.name.length > 0 && validCount(item.value)) &&
    new Set(items.map(item => item.name)).size === items.length;
}

export function validateOverview(data) {
  if (!data || !data.counts || !COUNT_KEYS.every(key => validCount(data.counts[key])) ||
      !validItems(data.categories) || !validItems(data.logisticsTypes) || !validCount(data.logisticsCount)) {
    throw new Error('统计数据结构不正确，请检查后端版本');
  }
  const c = data.counts;
  if (c.activeFarmerCount > c.farmerCount || c.activeBaseCount > c.baseCount ||
      c.activeProductCount > c.productCount ||
      c.draftCount + c.submittedCount + c.rejectedCount + c.publishedCount !== c.batchCount ||
      data.categories.reduce((n, item) => n + item.value, 0) !== c.productCount ||
      data.logisticsTypes.reduce((n, item) => n + item.value, 0) !== data.logisticsCount) {
    throw new Error('统计汇总口径不一致，请刷新数据');
  }
  return data;
}

export function validateTrend(items, months) {
  if (![3, 6, 12].includes(months) || !validItems(items) || items.length !== months) {
    throw new Error('发布趋势数据结构不正确');
  }
  let previous = null;
  for (const item of items) {
    if (!/^\d{4}-(0[1-9]|1[0-2])$/.test(item.name)) throw new Error('发布月份格式不正确');
    const [year, month] = item.name.split('-').map(Number);
    const ordinal = year * 12 + month;
    if (previous !== null && ordinal !== previous + 1) throw new Error('发布月份不连续');
    previous = ordinal;
  }
  return items;
}

export function batchStatusItems(counts) {
  return [
    { name: '草稿', value: counts.draftCount, itemStyle: { color: '#a5b5a7' } },
    { name: '待审核', value: counts.submittedCount, itemStyle: { color: '#c6a159' } },
    { name: '已驳回', value: counts.rejectedCount, itemStyle: { color: '#bb806c' } },
    { name: '已发布', value: counts.publishedCount, itemStyle: { color: '#39795a' } }
  ];
}
