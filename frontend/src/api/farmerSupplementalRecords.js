import { requestJson } from './request.js';
import { currentUser } from './auth';

async function request(batchId, suffix, options = {}) {
  return requestJson(`/api/farmer/batches/${encodeURIComponent(batchId)}/records${suffix}`, options, {fallback:'质检或流通记录操作失败'});
}

async function save(batchId, suffix, method, form) {
  const account = await currentUser();
  return request(batchId, suffix, {
    method,
    headers: { 'Content-Type': 'application/json', 'X-CSRF-Token': account.csrfToken },
    body: JSON.stringify(form)
  });
}

export const getSupplementalRecords = batchId => request(batchId, '/extended');
export const addQuality = (batchId, form) => save(batchId, '/quality', 'POST', form);
export const editQuality = (batchId, id, form) => save(batchId, `/quality/${id}`, 'PUT', form);
export const addCirculation = (batchId, form) => save(batchId, '/circulation', 'POST', form);
export const editCirculation = (batchId, id, form) => save(batchId, `/circulation/${id}`, 'PUT', form);
export const getPublishedLogistics = batchId => request(batchId, '/logistics');
export const appendPublishedLogistics = (batchId, form) => save(batchId, '/logistics', 'POST', form);
