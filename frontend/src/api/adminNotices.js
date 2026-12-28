const BASE = '/api/admin/notices';

async function request(path = '', method = 'GET', body, csrfToken) {
  const options = { method, credentials: 'same-origin', cache: 'no-store' };
  if (method !== 'GET') {
    if (!csrfToken) throw new Error('登录校验已失效，请重新登录');
    options.headers = { 'X-CSRF-Token': csrfToken };
    if (body !== undefined) {
      options.headers['Content-Type'] = 'application/json';
      options.body = JSON.stringify(body);
    }
  }
  const response = await fetch(BASE + path, options);
  const result = await response.json();
  if (!response.ok || result.code !== 200) throw new Error(result.message || '公告操作失败');
  return result.data;
}

function noticePath(id) {
  if (!/^[1-9][0-9]*$/.test(String(id))) throw new Error('公告编号无效');
  return '/' + id;
}

export function getAdminNotices(status = '', type = '', keyword = '', pageNum = 1, pageSize = 10) {
  const params = new URLSearchParams({ status, type, keyword, pageNum: String(pageNum), pageSize: String(pageSize) });
  return request('?' + params);
}
export const createNotice = (form, token) => request('', 'POST', form, token);
export const updateNotice = (id, form, token) => request(noticePath(id), 'PUT', form, token);
export const publishNotice = (id, token) => request(noticePath(id) + '/publish', 'POST', undefined, token);
export const withdrawNotice = (id, token) => request(noticePath(id) + '/withdraw', 'POST', undefined, token);
