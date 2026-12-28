import { requestJson } from './request.js';
import { currentUser } from './auth';
import { photoUrl } from '../utils/tracePhotos';

async function request(url, options = {}) {
  return requestJson(url, options, {fallback:'照片操作失败',statusMessages:{413:'照片不能超过5MB'}});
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
