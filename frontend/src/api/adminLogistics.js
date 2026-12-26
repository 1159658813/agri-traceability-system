export function buildLogisticsQuery(filters = {}, pageNum = 1, pageSize = 20) {
  const query = new URLSearchParams({ pageNum: String(pageNum), pageSize: String(pageSize) });
  for (const key of ['batchId', 'keyword', 'farmer', 'eventType', 'fromDate', 'toDate']) {
    const value = typeof filters[key] === 'string' ? filters[key].trim() : '';
    if (value) query.set(key, value);
  }
  return query;
}

export async function getAdminLogistics(filters, pageNum, pageSize) {
  const query = buildLogisticsQuery(filters, pageNum, pageSize);
  const response = await fetch(`/api/admin/logistics?${query}`, {
    method: 'GET',
    credentials: 'same-origin',
    cache: 'no-store'
  });
  let result;
  try {
    result = await response.json();
  } catch (error) {
    throw new Error('物流监管服务暂时不可用');
  }
  if (!response.ok || result.code !== 200) {
    throw new Error(result.message || '读取物流监管记录失败');
  }
  return result.data;
}
