export const PHOTO_TYPES = [
  { value: 'BATCH', label: '农产品照片' },
  { value: 'FARM', label: '农事过程照片' },
  { value: 'HARVEST', label: '采收照片' },
  { value: 'QUALITY', label: '质检凭证图片' }
];

export const MAX_PHOTOS = 20;
export const MAX_PHOTO_BYTES = 5 * 1024 * 1024;

export function photoLabel(type) {
  return PHOTO_TYPES.find(item => item.value === type)?.label || '批次照片';
}

export function photoEndpoint(mode, identifier) {
  const id = encodeURIComponent(String(identifier));
  switch (mode) {
    case 'farmer': return `/api/farmer/batches/${id}/photos`;
    case 'admin': return `/api/admin/batches/${id}/photos`;
    case 'public': return `/api/public/traces/${id}/photos`;
    default: throw new Error('未知的照片访问类型');
  }
}

export function photoUrl(endpoint, id) {
  return `${endpoint}/${encodeURIComponent(String(id))}`;
}

export function validatePhoto(file, type, recordId) {
  if (!file || file.size <= 0) return '请选择一张照片';
  if (file.size > MAX_PHOTO_BYTES) return '照片不能超过5MB';
  // 客户端提示仅用于改善体验；真实内容由服务端解码验证。
  if (!/\.(jpe?g|png)$/i.test(file.name)) return '请选择 JPG 或 PNG 图片';
  if (!PHOTO_TYPES.some(item => item.value === type)) return '请选择照片类别';
  if (type !== 'BATCH' && (!recordId || !/^[1-9]\d*$/.test(String(recordId)))) {
    return '请先登记并选择对应的过程记录';
  }
  return '';
}

export function buildPhotoForm(file, type, recordId, publicVisible) {
  const data = new FormData();
  data.append('file', file);
  data.append('relatedType', type);
  if (type !== 'BATCH') data.append('relatedId', String(recordId));
  data.append('publicVisible', publicVisible === true ? 'true' : 'false');
  return data;
}
