export const NOTICE_TYPES = Object.freeze({ GENERAL: '普通公告', POLICY: '平台说明', MAINTENANCE: '维护通知' });
export const NOTICE_STATUSES = Object.freeze({ DRAFT: '草稿', PUBLISHED: '已发布', WITHDRAWN: '已撤回' });
export const NOTICE_VISIBILITY = Object.freeze({ VISIBLE: '公开展示', EXPIRED: '已过期', SCHEDULED: '未到发布时间', HIDDEN: '未公开' });

export function editableNotice(row) {
  return !!row && (row.status === 'DRAFT' || row.status === 'WITHDRAWN');
}

export function noticePayload(form) {
  const title = String(form.title || '').trim();
  const content = String(form.content || '').trim();
  if (!title || title.length > 150 || !content || content.length > 10000)
    throw new Error('请填写标题（1–150字）和正文（1–10000字）');
  if (!Object.prototype.hasOwnProperty.call(NOTICE_TYPES, form.noticeType)) throw new Error('公告类型不正确');
  // datetime-local 使用服务器业务时区的墙上时间，不转换为 UTC。
  let expiresAt = form.expiresAt || null;
  if (expiresAt) {
    if (!/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}(:\d{2})?$/.test(expiresAt)) throw new Error('有效期格式不正确');
    if (expiresAt.length === 16) expiresAt += ':00';
  }
  return { title, content, noticeType: form.noticeType, top: Boolean(form.top), expiresAt };
}
