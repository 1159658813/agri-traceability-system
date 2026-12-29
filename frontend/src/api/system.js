import { requestEnvelope } from './request.js';

export async function getSystemStatus() {
  // 状态探测接口仅返回 code/message，不包含普通业务接口的 data 字段。
  return {data:await requestEnvelope('/api/system/status', {}, {fallback:'系统状态暂时无法读取', allowMissingData:true})};
}
