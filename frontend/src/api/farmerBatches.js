import { requestJson } from './request.js';
import { currentUser } from './auth';
import { buildFarmerBatchQuery } from '../utils/farmerWorkspace';

async function request(path, options = {}) {
  return requestJson(`/api/farmer/batches${path}`, options, {fallback:'批次操作失败'});
}

async function write(path, method, data) {
  const account = await currentUser();
  return request(path, {
    method,
    headers: {
      'X-CSRF-Token': account.csrfToken,
      ...(data === undefined ? {} : { 'Content-Type': 'application/json' })
    },
    ...(data === undefined ? {} : { body: JSON.stringify(data) })
  });
}

export const listBatchOptions = () => request('/options');
export const listFarmerBatches = (pageNum = 1, pageSize = 10, status = 'ALL') =>
    request(`?${buildFarmerBatchQuery(pageNum, pageSize, status)}`);
export const findFarmerBatchIdByTraceCode = traceCode =>
    request(`/by-trace-code?${new URLSearchParams({ traceCode })}`);
export const createFarmerBatch = form => write('', 'POST', form);
export const updateFarmerBatch = (id, form) => write(`/${id}`, 'PUT', form);
export const submitFarmerBatch = id => write(`/${id}/submit`, 'POST');
