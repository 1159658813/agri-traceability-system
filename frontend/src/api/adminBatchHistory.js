import { requestJson } from './request.js';
export async function getAdminBatchHistory(batchId) {
  return requestJson(`/api/admin/batches/${encodeURIComponent(String(batchId))}/history`, {}, {fallback:'读取审核历史失败'});
}
