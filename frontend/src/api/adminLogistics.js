import { requestJson } from './request.js';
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
  return requestJson(`/api/admin/logistics?${query}`, {method:'GET'}, {fallback:'读取物流监管记录失败'});
}
