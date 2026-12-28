import { requestJson } from './request.js';
import { currentUser } from './auth';

async function request(batchId, suffix = '', options = {}) {
  return requestJson(`/api/farmer/batches/${encodeURIComponent(batchId)}/records${suffix}`, options, {fallback:'生产记录操作失败'});
}

async function save(batchId, suffix, method, form) {
  const account = await currentUser();
  return request(batchId, suffix, {
    method,
    headers: { 'Content-Type': 'application/json', 'X-CSRF-Token': account.csrfToken },
    body: JSON.stringify(form)
  });
}

export const getBatchRecords = batchId => request(batchId);
export const addFarmWork = (batchId, form) => save(batchId, '/farm', 'POST', form);
export const editFarmWork = (batchId, recordId, form) => save(batchId, `/farm/${recordId}`, 'PUT', form);
export const addHarvest = (batchId, form) => save(batchId, '/harvest', 'POST', form);
export const editHarvest = (batchId, recordId, form) => save(batchId, `/harvest/${recordId}`, 'PUT', form);
