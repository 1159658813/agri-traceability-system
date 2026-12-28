import { requestJson } from './request.js';
export async function getBatchCompleteness(batchId) {
  return requestJson(`/api/farmer/batches/${encodeURIComponent(batchId)}/completeness`, {}, {fallback:'读取完整性评分失败'});
}
