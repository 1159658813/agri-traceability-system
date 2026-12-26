export const LOGISTICS_TYPES = ['包装', '出库', '运输', '到达', '签收', '其他'];
export const LOGISTICS_LIMIT = 200;

const CITY = /^[\p{Script=Han}]{1,22}(?:市|州|盟|地区)$/u;

export function localMinute(date = new Date()) {
  const pad = value => String(value).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

export function createRequestKey(random) {
  const bytes = new Uint8Array(16);
  random.getRandomValues(bytes);
  return Array.from(bytes, value => value.toString(16).padStart(2, '0')).join('');
}

export function isPublicCity(value) {
  return typeof value === 'string' && value.trim().length <= 24 && CITY.test(value.trim());
}
