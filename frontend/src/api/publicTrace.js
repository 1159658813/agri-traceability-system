import { requestJson } from './request.js';
export async function getPublicTrace(traceCode) {
  return requestJson(`/api/public/traces/${encodeURIComponent(traceCode)}`, {
    method:'GET', credentials:'omit', headers:{Accept:'application/json'}
  }, {fallback:'查询失败，请稍后再试', statusMessages:{404:'未找到已发布的溯源批次，请检查溯源码'}});
}
