import { requestJson } from './request.js';
async function request(path, options = {}) {
  return requestJson(`/api/admin/batches${path}`, options, {fallback:'批次审核请求失败'});
}

export function getAdminBatches(status, pageNum = 1, pageSize = 10) {
  const query = new URLSearchParams({ status, pageNum, pageSize });
  return request(`?${query}`);
}
export function getAdminBatchCompleteness(batchId) {
  const query = new URLSearchParams({ completenessBatchId: String(batchId) });
  return request(`?${query}`);
}

export function reviewBatch(id, decision, comment, csrfToken, materialsChecked = false) {
  return request(`/${id}/review`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'X-CSRF-Token': csrfToken
    },
    body: JSON.stringify({ decision, comment, materialsChecked })
  });
}
