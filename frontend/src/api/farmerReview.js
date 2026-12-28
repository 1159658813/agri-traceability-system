import { requestJson } from './request.js';
async function request(path, options = {}) {
  return requestJson(`/api/admin/farmer-applications${path}`, options, {fallback:'入驻审核请求失败'});
}

export function getApplications(status, pageNum = 1, pageSize = 10) {
  const query = new URLSearchParams({ status, pageNum, pageSize });
  return request(`?${query.toString()}`);
}

export function reviewApplication(id, decision, comment, csrfToken) {
  return request(`/${id}/review`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'X-CSRF-Token': csrfToken
    },
    body: JSON.stringify({ decision, comment })
  });
}
