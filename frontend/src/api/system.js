import { requestEnvelope } from './request.js';

export async function getSystemStatus() {
  return {data:await requestEnvelope('/api/system/status', {}, {fallback:'系统状态暂时无法读取'})};
}
