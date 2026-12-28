import { requestEnvelope } from './request.js';

export async function getBasePage(pageNum = 1, pageSize = 10) {
  const params = new URLSearchParams({pageNum:String(pageNum),pageSize:String(pageSize)});
  return { data: await requestEnvelope('/api/bases/page?' + params, {}, {fallback:'基地档案暂时无法读取'}) };
}
