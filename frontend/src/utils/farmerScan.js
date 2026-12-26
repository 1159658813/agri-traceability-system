const TRACE_CODE = /^[A-Za-z0-9_-]{4,80}$/;

export function normalizeTraceCode(value) {
  if (typeof value !== 'string') return '';
  const code = value.trim();
  return TRACE_CODE.test(code) ? code : '';
}

export function scanRecordLocation(batchId) {
  if (!Number.isSafeInteger(batchId) || batchId < 1) {
    throw new Error('批次编号异常');
  }
  return { name: 'FarmerRecords', params: { batchId: String(batchId) }, query: { scan: '1' } };
}
