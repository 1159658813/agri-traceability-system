<template>
  <section class="logistics-page">
    <header class="page-heading">
      <div>
        <h1>物流监管</h1>
        <p>查阅已发布批次的物流节点，核对发生时间、登记时间及录入账号。</p>
      </div>
      <button class="plain-button" type="button" :disabled="loading" @click="load">
        <i class="el-icon-refresh" aria-hidden="true"></i> 刷新列表
      </button>
    </header>

    <form class="filter-panel" @submit.prevent="search">
      <div v-if="filters.batchId" class="batch-filter">
        <span>已限定批次 #{{ filters.batchId }}</span>
        <button type="button" class="detail-button" @click="clearBatch">取消限定</button>
      </div>
      <div class="filters">
        <label>批次检索
          <input v-model.trim="filters.keyword" maxlength="100" placeholder="批次编号、溯源码或产品名称" />
        </label>
        <label>所属农户
          <input v-model.trim="filters.farmer" maxlength="80" placeholder="农户姓名或账号" />
        </label>
        <label>物流类型
          <select v-model="filters.eventType">
            <option value="">全部类型</option>
            <option v-for="type in eventTypes" :key="type" :value="type">{{ type }}</option>
          </select>
        </label>
        <label>发生日期从
          <input v-model="filters.fromDate" type="date" :max="filters.toDate || null" />
        </label>
        <label>发生日期至
          <input v-model="filters.toDate" type="date" :min="filters.fromDate || null" />
        </label>
      </div>
      <div class="filter-actions">
        <button type="submit" class="primary-button">查询</button>
        <button type="button" class="plain-button" @click="reset">重置</button>
      </div>
    </form>

    <div class="records-panel">
      <div class="list-heading">
        <div>
          <h2>发布后物流记录 <span v-if="!loading && !error" class="record-count">共 {{ total }} 条</span></h2>
          <p>按系统登记时间从新到旧排列。历史节点仅供查阅，不能在此修改或删除。</p>
        </div>
        <label class="page-size-label">每页
          <select v-model.number="pageSize" :disabled="loading" @change="changePageSize">
            <option :value="10">10 条</option>
            <option :value="20">20 条</option>
            <option :value="50">50 条</option>
          </select>
        </label>
      </div>
      <p v-if="error" class="error" role="alert">{{ error }}</p>
      <div v-if="loading" class="empty" role="status">正在读取物流记录...</div>
      <div v-else-if="!error && !records.length" class="empty">未找到符合条件的物流记录</div>
      <div v-else-if="records.length" class="table-wrap">
        <table class="logistics-table">
          <thead>
            <tr>
              <th scope="col">农产品 / 批次</th>
              <th scope="col">所属农户</th>
              <th scope="col">物流节点 / 城市</th>
              <th scope="col">事件发生时间</th>
              <th scope="col">录入账号 / 登记时间</th>
              <th scope="col">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in records" :key="item.id">
              <td class="batch-cell"><strong>{{ item.productName }}</strong><small>{{ item.batchNo }}</small></td>
              <td><strong>{{ item.ownerName || item.ownerUsername }}</strong><small>{{ item.ownerUsername }}</small></td>
              <td><span class="event-type">{{ item.eventType }}</span><small>{{ item.publicCity }}</small></td>
              <td class="time-cell">{{ formatTime(item.eventAt) }}</td>
              <td><strong>{{ item.recorderName || item.recorderUsername }}</strong><small>{{ item.recorderUsername }} · {{ formatTime(item.recordedAt) }}</small></td>
              <td><button type="button" class="detail-button" @click="detail = item">查看详情</button></td>
            </tr>
          </tbody>
        </table>
      </div>
      <nav class="pager" aria-label="物流列表分页">
        <span>第 {{ pageNum }} / {{ pages }} 页</span>
        <div>
          <button type="button" class="plain-button" :disabled="loading || pageNum <= 1" @click="goPage(pageNum - 1)">上一页</button>
          <button type="button" class="plain-button" :disabled="loading || pageNum >= pages" @click="goPage(pageNum + 1)">下一页</button>
        </div>
      </nav>
    </div>

    <div v-if="detail" class="detail-overlay" @click.self="detail = null">
      <section class="detail-dialog" role="dialog" aria-modal="true" aria-labelledby="logistics-detail-title">
        <div class="dialog-heading">
          <div>
            <h2 id="logistics-detail-title">物流节点详情</h2>
            <p>记录 #{{ detail.id }} · {{ detail.eventType }}</p>
          </div>
          <button class="plain-button" type="button" @click="detail = null">关闭</button>
        </div>
        <dl class="detail-grid">
          <div><dt>农产品</dt><dd>{{ detail.productName }}</dd></div>
          <div><dt>批次编号</dt><dd>{{ detail.batchNo }}</dd></div>
          <div><dt>溯源码</dt><dd>{{ detail.traceCode }}</dd></div>
          <div><dt>所属农户</dt><dd>{{ detail.ownerName || detail.ownerUsername }}（{{ detail.ownerUsername }} · #{{ detail.ownerId }}）</dd></div>
          <div><dt>种植基地</dt><dd>{{ detail.baseName }}</dd></div>
          <div><dt>产地（基地登记）</dt><dd>{{ detail.originRegion || '未登记' }}</dd></div>
          <div class="logistics-field"><dt>物流事件</dt><dd>{{ detail.eventType }}</dd></div>
          <div class="logistics-field"><dt>公开物流城市</dt><dd>{{ detail.publicCity }}</dd></div>
          <div><dt>实际发生时间</dt><dd>{{ formatTime(detail.eventAt) }}</dd></div>
          <div><dt>系统登记时间</dt><dd>{{ formatTime(detail.recordedAt) }}</dd></div>
          <div class="whole-row"><dt>实际录入账号</dt><dd>{{ detail.recorderName || detail.recorderUsername }}（{{ detail.recorderUsername }} · #{{ detail.recordedBy }}）</dd></div>
        </dl>
        <h3 class="internal-heading">内部信息（不向消费者公开）</h3>
        <dl class="detail-grid">
          <div><dt>内部地点</dt><dd>{{ detail.detailPlace || '未填写' }}</dd></div>
          <div><dt>物流单号</dt><dd>{{ detail.logisticsNo || '未填写' }}</dd></div>
          <div class="whole-row"><dt>备注</dt><dd class="remark">{{ detail.remark || '未填写' }}</dd></div>
        </dl>
        <div class="dialog-actions">
          <button type="button" class="primary-button" @click="showBatch(detail)">查看同批次物流</button>
          <router-link class="plain-button" :to="{ name: 'public-search', query: { code: detail.traceCode } }"
                       target="_blank" rel="noopener">查看公众溯源</router-link>
        </div>
      </section>
    </div>
  </section>
</template>

<script>
import { getAdminLogistics } from '../api/adminLogistics';
import { LOGISTICS_TYPES } from '../utils/publishedLogistics';

function emptyFilters(batchId = '') {
  return { batchId, keyword: '', farmer: '', eventType: '', fromDate: '', toDate: '' };
}

export default {
  name: 'AdminLogistics',
  data() {
    return {
      filters: emptyFilters(), applied: emptyFilters(), eventTypes: LOGISTICS_TYPES,
      pageNum: 1, pageSize: 20, total: 0, records: [], loading: false, error: '',
      detail: null, requestId: 0
    };
  },
  computed: {
    pages() { return Math.max(1, Math.ceil(this.total / this.pageSize)); }
  },
  mounted() { this.readRoute(); },
  watch: {
    '$route.query.batchId'() { this.readRoute(); }
  },
  beforeDestroy() { this.requestId++; },
  methods: {
    formatTime(value) {
      return value ? String(value).replace('T', ' ').slice(0, 19) : '—';
    },
    readRoute() {
      const id = this.$route.query.batchId;
      this.filters = emptyFilters(typeof id === 'string' && /^[1-9]\d{0,18}$/.test(id) ? id : '');
      this.search();
    },
    search() {
      if (this.filters.fromDate && this.filters.toDate && this.filters.fromDate > this.filters.toDate) {
        this.requestId++;
        this.loading = false;
        this.records = [];
        this.total = 0;
        this.pageNum = 1;
        this.error = '开始日期不能晚于结束日期';
        return;
      }
      this.applied = { ...this.filters };
      this.pageNum = 1;
      this.load();
    },
    reset() {
      this.filters = emptyFilters();
      if (this.$route.query.batchId) {
        this.$router.replace({ name: 'AdminLogistics' });
      } else {
        this.search();
      }
    },
    clearBatch() {
      this.reset();
    },
    goPage(page) {
      if (page < 1 || page > this.pages) return;
      this.pageNum = page;
      this.load();
    },
    changePageSize() {
      this.pageNum = 1;
      this.load();
    },
    showBatch(item) {
      this.detail = null;
      const id = String(item.batchId);
      if (this.$route.query.batchId === id) {
        this.filters = emptyFilters(id);
        this.search();
      } else {
        this.$router.push({ name: 'AdminLogistics', query: { batchId: id } });
      }
    },
    async load() {
      const current = ++this.requestId;
      this.loading = true;
      this.error = '';
      this.detail = null;
      this.records = [];
      try {
        const page = await getAdminLogistics(this.applied, this.pageNum, this.pageSize);
        if (current !== this.requestId) return;
        this.total = page.total || 0;
        if (this.pageNum > this.pages) { this.pageNum = this.pages; return this.load(); }
        this.records = page.records || [];
      } catch (error) {
        if (current === this.requestId) {
          this.error = error.message || '读取物流监管列表失败';
          this.total = 0;
        }
      } finally {
        if (current === this.requestId) this.loading = false;
      }
    }
  }
};
</script>

<style scoped>
.logistics-page { color:#294d3b; }
.page-heading,.list-heading,.dialog-heading,.filter-actions,.pager,.dialog-actions {
  display:flex; align-items:center; justify-content:space-between; gap:16px;
}
.page-heading { margin-bottom:24px; }
h1 { margin:0 0 8px; font-size:30px; line-height:1.3; }
h2 { margin:0; font-size:20px; }
.page-heading p,.list-heading p,.dialog-heading p { margin:6px 0 0; color:#6e8273; font-size:14px; line-height:1.6; }
.filter-panel,.records-panel { background:#fff; border:1px solid #dfe7dd; border-radius:12px; padding:22px; margin-bottom:20px; }
.filters { display:grid; grid-template-columns:minmax(200px,1.45fr) minmax(160px,1fr) repeat(3,minmax(135px,1fr)); gap:14px; }
.filters label,.page-size-label { display:flex; flex-direction:column; gap:8px; min-width:0; color:#365747; font-size:13px; font-weight:600; }
input,select { box-sizing:border-box; width:100%; min-width:0; min-height:41px; padding:9px 10px; background:#fff; border:1px solid #cbdacd; border-radius:7px; color:#294d3b; font:inherit; font-weight:400; }
.batch-filter { display:flex; align-items:center; flex-wrap:wrap; gap:10px; margin-bottom:14px; font-size:13px; color:#34664a; }
.filter-actions { justify-content:flex-end; margin-top:18px; gap:10px; }
button,.plain-button,.primary-button { box-sizing:border-box; font:inherit; font-size:14px; border:1px solid #cddacd; border-radius:8px; background:#fff; color:#315943; padding:10px 15px; cursor:pointer; white-space:nowrap; text-decoration:none; }
.primary-button { background:#28523e; color:#fff; border-color:#28523e; }
button:disabled { opacity:.55; cursor:not-allowed; }
.list-heading { margin-bottom:18px; align-items:flex-start; }
.record-count { margin-left:10px; font-size:13px; color:#788b7b; font-weight:400; white-space:nowrap; }
.page-size-label { flex-direction:row; align-items:center; white-space:nowrap; }
.page-size-label select { width:90px; }
.table-wrap { overflow-x:auto; }
.logistics-table { border-collapse:collapse; width:100%; min-width:900px; font-size:13px; text-align:left; }
th { background:#edf2ec; padding:13px 12px; color:#55735e; font-size:12px; white-space:nowrap; }
td { padding:16px 12px; border-bottom:1px solid #ebefea; vertical-align:middle; overflow-wrap:anywhere; line-height:1.5; }
td strong,td small { display:block; }
td strong { font-weight:600; }
td small { margin-top:5px; color:#819184; font-size:12px; }
.batch-cell { max-width:230px; }
.time-cell { white-space:nowrap; font-size:12px; }
.event-type { display:inline-block; background:#e8f0e7; color:#34664a; border-radius:5px; padding:4px 8px; font-weight:600; }
.detail-button { padding:7px 10px; font-size:13px; }
.pager { margin-top:18px; color:#758979; font-size:13px; }
.pager div { display:flex; gap:8px; }
.empty { text-align:center; padding:50px 12px; color:#7e9180; }
.error { background:#faece8; color:#983d32; border-radius:8px; padding:12px 16px; }
.detail-overlay { position:fixed; z-index:40; inset:0; display:flex; align-items:center; justify-content:center; padding:18px; background:rgba(24,46,35,.48); }
.detail-dialog { width:min(760px,100%); max-height:calc(100vh - 36px); overflow:auto; box-sizing:border-box; background:#fff; padding:25px; border-radius:13px; }
.dialog-heading { border-bottom:1px solid #e4eae2; padding-bottom:15px; }
.detail-grid { display:grid; grid-template-columns:repeat(2,minmax(0,1fr)); gap:12px; margin:16px 0; }
.detail-grid div { padding:11px 12px; border:1px solid #e4eae2; border-radius:7px; min-width:0; }
.detail-grid dt { margin:0 0 5px; font-size:12px; color:#7a8d80; }
.detail-grid dd { margin:0; font-size:14px; line-height:1.6; overflow-wrap:anywhere; }
.detail-grid .logistics-field { background:#edf4ec; }
.whole-row { grid-column:1/-1; }
.internal-heading { font-size:16px; margin:20px 0 0; }
.remark { white-space:pre-wrap; }
.dialog-actions { justify-content:flex-end; flex-wrap:wrap; border-top:1px solid #e4eae2; padding-top:15px; }
@media(max-width:1260px) { .filters { grid-template-columns:repeat(3,minmax(0,1fr)); } }
@media(max-width:640px) {
  .page-heading,.list-heading { align-items:flex-start; flex-direction:column; }
  .filters { grid-template-columns:1fr; }
  .filter-panel,.records-panel,.detail-dialog { padding:16px; }
  .detail-grid { grid-template-columns:1fr; }
  .pager { flex-wrap:wrap; }
}
</style>
