import { requestJson } from './request.js';
import { currentUser } from './auth';

async function request(path, options = {}) {
  return requestJson(`/api/farmer/bases${path}`, options, {fallback:'基地操作失败'});
}

async function write(path, method, payload) {
  const user = await currentUser();
  return request(path, {
    method,
    headers: { 'Content-Type': 'application/json', 'X-CSRF-Token': user.csrfToken },
    body: JSON.stringify(payload)
  });
}

export function listFarmerBases(pageNum = 1, pageSize = 10) {
  return request(`?pageNum=${pageNum}&pageSize=${pageSize}`);
}

export function getFarmerBase(id) { return request(`/${id}`); }
export function createFarmerBase(form) { return write('', 'POST', form); }
export function updateFarmerBase(id, form) { return write(`/${id}`, 'PUT', form); }
export function setFarmerBaseStatus(id, status) {
  return write(`/${id}/status`, 'PUT', { status });
}
