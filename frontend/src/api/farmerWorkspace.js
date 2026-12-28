import { requestJson } from './request.js';
export async function getFarmerOverview() {
  return requestJson('/api/farmer/overview', {}, {fallback:'无法读取工作台数据'});
}
