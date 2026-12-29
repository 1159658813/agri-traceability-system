// 统一处理同源接口响应、登录失效及网络异常；不自动重试写请求。
let sessionGeneration = 0;
let expiredHandler = null;

export class ApiError extends Error {
  constructor(message, status = 0) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
  }
}

export function setSessionExpiredHandler(handler) {
  expiredHandler = typeof handler === 'function' ? handler : null;
}

export function markSessionChanged() {
  sessionGeneration++;
}

function sessionPath(url) {
  const path = String(url).split('?')[0];
  return path === '/api/auth/me' || path === '/api/auth/logout' ||
    path.startsWith('/api/admin/') || path.startsWith('/api/farmer/') ||
    path.startsWith('/api/bases/');
}

function notifyExpired(url, generation, notify) {
  if (notify && generation === sessionGeneration && sessionPath(url) && expiredHandler) {
    try { expiredHandler(); } catch (_) { /* 保留原始接口错误 */ }
  }
}

function errorMessage(status, body, fallback) {
  // 仅采用约定 JSON 结构中的业务提示，不展示网关 HTML 或原生异常文本。
  if (body && typeof body.message === 'string' && body.message.trim() && body.message.length <= 500
      && status >= 400 && status < 500) return body.message;
  if (status === 401) return '登录状态已失效，请重新登录';
  if (status === 403) return '当前账号没有操作权限，或请求校验失败';
  if (status === 404) return '请求的记录不存在或不可查看';
  if (status === 409) return '记录状态已变化，请刷新后重试';
  if (status === 413) return '上传文件超过允许大小';
  if (status === 400) return '请求参数不正确，请检查填写内容';
  return fallback;
}

export async function requestEnvelope(url, options = {}, config = {}) {
  const { fallback = '请求失败，请稍后重试', notifySession = true, statusMessages = {}, allowMissingData = false } = config;
  const method = String(options.method || 'GET').toUpperCase();
  const write = !['GET', 'HEAD'].includes(method);
  const generation = sessionGeneration;
  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), config.timeoutMs || (write ? 60000 : 15000));
  try {
    let response;
    try {
      response = await fetch(url, { credentials: 'same-origin', cache: 'no-store', ...options, signal: controller.signal });
    } catch (_) {
      throw new ApiError(write ? '请求未确认，请检查网络并刷新记录确认结果后再操作。' :
        '无法连接服务，请检查网络或稍后重试');
    }
    const httpStatus = Number(response.status) || 0;
    if (httpStatus === 401) notifyExpired(url, generation, notifySession);
    let body;
    try { body = await response.json(); }
    catch (_) {
      const specific = statusMessages[httpStatus];
      if (specific || (httpStatus >= 400 && httpStatus < 500))
        throw new ApiError(specific || errorMessage(httpStatus, null, fallback), httpStatus);
      throw new ApiError(write ? '服务响应异常，操作结果未确认，请先刷新核对记录。' :
        '查询服务暂时不可用，请稍后重试', httpStatus);
    }
    if (!body || typeof body !== 'object' || Array.isArray(body) || typeof body.code !== 'number') {
      throw new ApiError(write ? '服务响应异常，操作结果未确认，请先刷新核对记录。' :
        '服务返回的数据格式不正确，请稍后重试', httpStatus);
    }
    const status = httpStatus >= 400 ? httpStatus : body.code >= 400 ? body.code : httpStatus;
    if (status === 401 && httpStatus !== 401) notifyExpired(url, generation, notifySession);
    if (!response.ok || body.code !== 200) {
      const message = statusMessages[status] || errorMessage(status, body, fallback);
      throw new ApiError(write && status >= 500 ? message + '。请先刷新核对操作结果，再决定是否重试。' : message, status);
    }
    if (!allowMissingData && !Object.prototype.hasOwnProperty.call(body, "data")) {
      throw new ApiError(write ? "服务响应异常，操作结果未确认，请先刷新核对记录。" :
        "服务返回的数据格式不正确，请稍后重试", httpStatus);
    }
    return body;
  } finally {
    clearTimeout(timeout);
  }
}

export async function requestJson(url, options = {}, config = {}) {
  return (await requestEnvelope(url, options, config)).data;
}
