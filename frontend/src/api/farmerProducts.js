import { requestJson } from './request.js';
import { currentUser } from './auth';

async function request(path, options = {}) {
  return requestJson(`/api/farmer/products${path}`, options, {fallback:'产品操作失败'});
}

async function write(path, method, payload) {
  const user = await currentUser();
  return request(path, {
    method,
    headers: { 'Content-Type': 'application/json', 'X-CSRF-Token': user.csrfToken },
    body: JSON.stringify(payload)
  });
}

export const listProductCategories = () => request('/categories');
export const listFarmerProducts = (pageNum = 1, pageSize = 10) =>
    request(`?pageNum=${pageNum}&pageSize=${pageSize}`);
export const getFarmerProduct = id => request(`/${id}`);
export const createFarmerProduct = form => write('', 'POST', form);
export const updateFarmerProduct = (id, form) => write(`/${id}`, 'PUT', form);
export const setFarmerProductStatus = (id, status) => write(`/${id}/status`, 'PUT', { status });
