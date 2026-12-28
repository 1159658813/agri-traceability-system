import { requestJson } from './request.js';
async function request(path) {
  return requestJson(path, {method:'GET'}, {fallback:'读取统计数据失败'});
}

export function getAdminStatistics() {
  return request('/api/admin/statistics/overview');
}

export function getAdminPublishedTrend(months = 6) {
  if (![3, 6, 12].includes(months)) throw new Error('统计月份不正确');
  return request('/api/admin/statistics/trend?months=' + months);
}
