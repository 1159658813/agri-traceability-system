export const BATCH_STATUS_OPTIONS = [
  { value: 'ALL', label: '全部批次' },
  { value: 'DRAFT', label: '草稿' },
  { value: 'SUBMITTED', label: '待审核' },
  { value: 'REJECTED', label: '已驳回' },
  { value: 'PUBLISHED', label: '已发布' }
];

export function normalizeBatchStatus(value) {
  return BATCH_STATUS_OPTIONS.some(option => option.value === value) ? value : 'ALL';
}

export function statusText(value) {
  const option = BATCH_STATUS_OPTIONS.find(item => item.value === value);
  return option ? option.label : value;
}

export function batchListLocation(value) {
  const status = normalizeBatchStatus(value);
  return { name: 'FarmerBatches', query: status === 'ALL' ? {} : { status } };
}

export function batchRecordsLocation(batchId, updateLogistics = false) {
  return {
    name: 'FarmerRecords',
    params: { batchId: String(batchId) },
    query: updateLogistics ? { mode: 'logistics' } : {}
  };
}

export function buildFarmerBatchQuery(pageNum, pageSize, status) {
  return new URLSearchParams({ pageNum, pageSize, status }).toString();
}
