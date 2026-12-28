import { requestJson } from './request.js';
export const ARCHIVE_KINDS = ['PRODUCT', 'BATCH', 'FARM', 'HARVEST', 'QUALITY', 'CIRCULATION'];

export async function getAdminArchives(kind, keyword = '', status = '', pageNum = 1, pageSize = 10) {
  if (!ARCHIVE_KINDS.includes(kind)) throw new Error('档案类型不正确');
  const params = new URLSearchParams({ kind, keyword, status, pageNum: String(pageNum), pageSize: String(pageSize) });
  const data = await requestJson('/api/admin/archives?' + params, {}, {fallback:'档案读取失败'});
  const result = { data };
  if (!result.data || !Number.isSafeInteger(result.data.total) || result.data.total < 0 || !Array.isArray(result.data.records))
    throw new Error('档案数据格式不正确');
  return result.data;
}
