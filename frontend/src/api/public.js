import { requestJson } from './request.js';

function request(url, params) {
  const query = params ? '?' + new URLSearchParams(params) : '';
  return requestJson(url + query, {}, {fallback:'数据读取失败'});
}

export const getOverview = () => request('/api/public/stats/overview');
export const getTrend = () => request('/api/public/stats/trend');
export const getCategories = () => request('/api/public/stats/categories');
export const getRegions = () => request('/api/public/stats/regions');
export const getNotices = (limit = 5) => request('/api/public/notices', { limit });
export const getNotice = id => request(`/api/public/notices/${id}`);

export const getNoticePage = (pageNum = 1, pageSize = 10) => request('/api/public/notices/page', { pageNum, pageSize });
