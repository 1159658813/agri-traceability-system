async function request(path) {
  const response = await fetch(path, {
    method: 'GET',
    credentials: 'same-origin',
    cache: 'no-store'
  });
  let result;
  try {
    result = await response.json();
  } catch (error) {
    throw new Error('管理员统计服务暂时不可用');
  }
  if (!response.ok || result.code !== 200) {
    throw new Error(result.message || '读取统计数据失败');
  }
  return result.data;
}

export function getAdminStatistics() {
  return request('/api/admin/statistics/overview');
}

export function getAdminPublishedTrend(months = 6) {
  if (![3, 6, 12].includes(months)) throw new Error('统计月份不正确');
  return request('/api/admin/statistics/trend?months=' + months);
}
