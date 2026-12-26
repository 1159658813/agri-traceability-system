import { currentUser } from './auth';
import { photoUrl } from '../utils/tracePhotos';

async function request(url, options = {}) {
  const response = await fetch(url, { credentials: 'same-origin', cache: 'no-store', ...options });
  let result;
  try {
    result = await response.json();
  } catch (_) {
    throw new Error(response.status === 413 ? '照片不能超过5MB' : '照片请求失败，请检查后端服务');
  }
  if (!response.ok || result.code !== 200) {
    throw new Error(result.message || '照片操作失败');
  }
  return result.data;
}

export const listTracePhotos = endpoint => request(endpoint);

export async function uploadTracePhoto(endpoint, data) {
  const account = await currentUser();
  return request(endpoint, {
    method: 'POST',
    headers: { 'X-CSRF-Token': account.csrfToken },
    body: data
  });
}

export async function deleteTracePhoto(endpoint, id) {
  const account = await currentUser();
  return request(photoUrl(endpoint, id), {
    method: 'DELETE',
    headers: { 'X-CSRF-Token': account.csrfToken }
  });
}
