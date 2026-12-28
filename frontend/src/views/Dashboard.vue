<template>
  <div class="dashboard">
    <header class="dashboard-header">
      <div>
        <h1>概览工作台</h1>
        <p>管理农户、生产批次与物流溯源，掌握系统业务动态。</p>
      </div>
      <div class="header-actions">
        <span class="service-state"><i :class="['state-dot', { down: !statusOk }]"></i>
          {{ statusLoading ? '检测中' : statusOk ? '后端连接正常' : '后端未连接' }}</span>
        <el-button type="primary" icon="el-icon-refresh" :loading="refreshing" @click="refresh">刷新数据</el-button>
      </div>
    </header>

    <section class="overview-section" aria-label="系统数据概览">
      <div class="section-heading">
        <h2>系统数据</h2>
        <span>全量档案统计 · 含停用记录</span>
      </div>
      <el-alert v-if="overviewError" :title="overviewError" type="error" :closable="false" show-icon />
      <div class="metric-grid" v-loading="overviewLoading">
        <article v-for="item in metrics" :key="item.key" class="metric-card">
          <div class="metric-top"><span>{{ item.label }}</span><i :class="item.icon"></i></div>
          <strong>{{ count(item.key) }}</strong>
          <p>{{ item.activeKey ? '其中启用 ' + count(item.activeKey) : '包含草稿、待审、驳回、已发布' }}</p>
        </article>
      </div>
      <div class="summary-grid">
        <article class="summary-card published-summary">
          <i class="el-icon-circle-check"></i>
          <div><span>已发布批次</span><strong>{{ count('publishedCount') }}</strong></div>
          <router-link to="/manage/batch-reviews">批次审核 <i class="el-icon-right"></i></router-link>
        </article>
        <article class="summary-card logistics-summary">
          <i class="el-icon-truck"></i>
          <div><span>发布后物流节点</span><strong>{{ overview ? format(overview.logisticsCount) : '—' }}</strong></div>
          <router-link to="/manage/logistics">物流监管 <i class="el-icon-right"></i></router-link>
        </article>
      </div>
    </section>

    <section aria-label="待处理事项" class="tasks">
      <div class="section-heading"><h2>待处理事项</h2><span>进入已有审核流程</span></div>
      <div class="task-grid">
        <router-link to="/manage/farmer-applications" class="task-card">
          <div class="task-icon"><i class="el-icon-user"></i></div>
          <div class="task-copy"><h3>农户入驻审核</h3><p>待审核申请</p></div>
          <strong>{{ count('pendingApplicationCount') }}</strong><i class="el-icon-arrow-right"></i>
        </router-link>
        <router-link to="/manage/batch-reviews" class="task-card">
          <div class="task-icon"><i class="el-icon-document-checked"></i></div>
          <div class="task-copy"><h3>批次发布审核</h3><p>待审核批次</p></div>
          <strong>{{ count('submittedCount') }}</strong><i class="el-icon-arrow-right"></i>
        </router-link>
      </div>
    </section>

    <section class="analysis-section" aria-label="业务统计图表">
      <div class="section-heading"><h2>业务统计与分析</h2><span>依据数据库实际业务记录</span></div>
      <div class="chart-grid">
        <article class="panel trend-panel">
          <div class="panel-heading trend-heading">
            <div><h3>批次发布趋势</h3><p>按发布时间统计 · 含本月</p></div>
            <el-radio-group v-model="months" size="small" @change="loadTrend">
              <el-radio-button :label="3">近3月</el-radio-button>
              <el-radio-button :label="6">近6月</el-radio-button>
              <el-radio-button :label="12">近12月</el-radio-button>
            </el-radio-group>
          </div>
          <div v-loading="trendLoading" class="chart-body">
            <div v-if="trendError" class="chart-empty error">{{ trendError }} <el-button type="text" @click="loadTrend">重试</el-button></div>
            <AdminStatisticsChart v-else-if="trend.length" :option="trendOption" label="按月份统计的批次发布趋势" :height="280"/>
            <div v-else class="chart-empty">{{ trendLoading ? '正在读取趋势…' : '暂无趋势数据' }}</div>
          </div>
          <div v-if="trend.length && !trendError" class="chart-foot">所选期间共发布 {{ format(trendTotal) }} 个批次，空月份按 0 计。</div>
        </article>
        <article class="panel">
          <div class="panel-heading"><div><h3>批次状态分布</h3><p>全量批次 · 包含所有四种状态</p></div></div>
          <div v-loading="overviewLoading" class="chart-body">
            <AdminStatisticsChart v-if="overview && overview.counts.batchCount > 0" :option="batchOption" label="批次状态环形图" :height="215"/>
            <div v-else class="chart-empty short">{{ overviewError ? '数据暂无法读取' : overviewLoading ? '正在统计…' : '暂无批次记录' }}</div>
            <div v-if="overview" class="status-list">
              <div v-for="item in statusItems" :key="item.name"><i :style="{ background: item.itemStyle.color }"></i>{{ item.name }} <b>{{ format(item.value) }}</b></div>
            </div>
          </div>
        </article>
        <article class="panel">
          <div class="panel-heading"><div><h3>农产品类别分布</h3><p>按产品档案统计，包含停用档案</p></div></div>
          <div v-loading="overviewLoading" class="chart-body category-scroll">
            <AdminStatisticsChart v-if="overview && overview.categories.length" :option="categoryOption" label="农产品类别数量柱状图" :height="categoryHeight"/>
            <div v-else class="chart-empty">{{ overviewError ? '数据暂无法读取' : overviewLoading ? '正在统计…' : '暂无产品档案' }}</div>
          </div>
        </article>
        <article class="panel">
          <div class="panel-heading"><div><h3>发布后物流类型</h3><p>仅统计已发布批次追加的物流节点</p></div></div>
          <div v-loading="overviewLoading" class="chart-body">
            <AdminStatisticsChart v-if="overview && overview.logisticsCount > 0" :option="logisticsOption" label="发布后物流事件类型柱状图"/>
            <div v-else class="chart-empty">{{ overviewError ? '数据暂无法读取' : overviewLoading ? '正在统计…' : '暂无发布后物流记录' }}</div>
          </div>
        </article>
      </div>
    </section>

    <section class="panel recent-panel">
      <div class="panel-heading"><div><h3>最近登记的基地</h3><p>保留基地档案快捷入口</p></div><router-link to="/manage/bases">查看全部 <i class="el-icon-right"></i></router-link></div>
      <div v-if="basesLoading" class="chart-empty short">正在读取基地档案…</div>
      <div v-else-if="basesError" class="chart-empty short error">基地档案读取失败 <el-button type="text" @click="loadBases">重试</el-button></div>
      <div v-else-if="!recentBases.length" class="chart-empty short">暂无基地档案</div>
      <div v-else class="recent-list">
        <router-link v-for="item in recentBases" :key="item.id" to="/manage/bases" class="recent-row">
          <i class="el-icon-location-outline"></i><div><b>{{ item.baseName || '未命名基地' }}</b><small>{{ region(item) }}</small></div>
          <span>{{ item.areaMu == null ? '面积未录入' : item.areaMu + ' 亩' }}</span><i class="el-icon-arrow-right"></i>
        </router-link>
      </div>
    </section>
    <footer class="dashboard-footer">
      <span>统计范围为系统现有档案，以当前数据库记录为准。</span>
      <router-link to="/search">查看公众溯源 <i class="el-icon-right"></i></router-link>
    </footer>
  </div>
</template>

<script>
import { getAdminStatistics, getAdminPublishedTrend } from '../api/adminStatistics';
import { validateOverview, validateTrend, batchStatusItems } from '../utils/adminStatistics';
import { getBasePage } from '../api/bases';
import { getSystemStatus } from '../api/system';
import AdminStatisticsChart from './components/AdminStatisticsChart.vue';

const METRICS = [
  { key: 'farmerCount', activeKey: 'activeFarmerCount', label: '农户账号', icon: 'el-icon-user' },
  { key: 'baseCount', activeKey: 'activeBaseCount', label: '种植基地', icon: 'el-icon-map-location' },
  { key: 'productCount', activeKey: 'activeProductCount', label: '农产品档案', icon: 'el-icon-collection' },
  { key: 'batchCount', label: '溯源批次', icon: 'el-icon-tickets' }
];

const axisStyle = { color: '#6b8473', fontSize: 12 };
const common = { animationDuration: 350, textStyle: { fontFamily: 'Microsoft YaHei, sans-serif' } };

function barOption(items, color) {
  return {
    ...common, tooltip: { trigger: 'axis', renderMode: 'richText', axisPointer: { type: 'shadow' } },
    grid: { left: 12, right: 42, top: 16, bottom: 18, containLabel: true },
    xAxis: { type: 'value', minInterval: 1, axisLabel: axisStyle, splitLine: { lineStyle: { color: '#edf1eb' } } },
    yAxis: { type: 'category', inverse: true, data: items.map(x => x.name), axisLabel: { ...axisStyle, width: 105, overflow: 'truncate' }, axisTick: { show: false } },
    series: [{ type: 'bar', barMaxWidth: 24, data: items.map(x => x.value),
      label: { show: true, position: 'right', color: '#426650' }, itemStyle: { color, borderRadius: [0, 4, 4, 0] } }]
  };
}

export default {
  name: 'Dashboard',
  components: { AdminStatisticsChart },
  data() {
    return {
      metrics: METRICS, overview: null, trend: [], months: 6,
      overviewLoading: false, trendLoading: false, overviewError: '', trendError: '',
      recentBases: [], basesLoading: false, basesError: false,
      statusOk: false, statusLoading: false, refreshing: false
    };
  },
  computed: {
    statusItems() { return this.overview ? batchStatusItems(this.overview.counts) : []; },
    trendTotal() { return this.trend.reduce((total, item) => total + item.value, 0); },
    trendOption() {
      return {
        ...common, tooltip: { trigger: 'axis', renderMode: 'richText' },
        grid: { left: 10, right: 22, top: 22, bottom: 10, containLabel: true },
        xAxis: { type: 'category', boundaryGap: false, data: this.trend.map(x => x.name),
          axisLabel: { ...axisStyle, rotate: this.months === 12 ? 35 : 0, formatter: value => value.slice(2) } },
        yAxis: { type: 'value', min: 0, minInterval: 1, axisLabel: axisStyle, splitLine: { lineStyle: { color: '#edf1eb' } } },
        series: [{ type: 'line', data: this.trend.map(x => x.value), symbolSize: 7,
          lineStyle: { color: '#39795a', width: 3 }, itemStyle: { color: '#39795a' },
          areaStyle: { color: '#e5f0e7' } }]
      };
    },
    batchOption() {
      return { ...common, tooltip: { trigger: 'item', renderMode: 'richText', formatter: '{b}: {c} 个 ({d}%)' },
        series: [{ type: 'pie', radius: ['55%', '80%'], center: ['50%', '50%'],
          label: { show: false }, labelLine: { show: false }, data: this.statusItems }] };
    },
    categoryOption() { return barOption(this.overview ? this.overview.categories : [], '#6d9b78'); },
    categoryHeight() { return Math.max(270, (this.overview ? this.overview.categories.length : 0) * 34 + 48); },
    logisticsOption() { return barOption(this.overview ? this.overview.logisticsTypes : [], '#bd985a'); }
  },
  created() {
    this.trendRequest = 0;
    this.refresh();
  },
  beforeDestroy() { this.trendRequest++; this.dashboardDestroyed = true; },
  methods: {
    format(value) { return Number(value).toLocaleString('zh-CN'); },
    count(key) { return this.overview ? this.format(this.overview.counts[key]) : '—'; },
    region(item) { return [item.province, item.city, item.district].filter(Boolean).join(' · ') || '未设置地区'; },
    async loadOverview() {
      this.overviewLoading = true;
      this.overviewError = '';
      this.overview = null;
      try {
        const result = validateOverview(await getAdminStatistics());
        if (!this.dashboardDestroyed) this.overview = result;
      } catch (error) {
        if (!this.dashboardDestroyed) this.overviewError = error.message || '统计数据暂时无法读取';
      } finally { if (!this.dashboardDestroyed) this.overviewLoading = false; }
    },
    async loadTrend() {
      const request = ++this.trendRequest;
      const months = this.months;
      this.trendLoading = true;
      this.trendError = '';
      this.trend = [];
      try {
        const result = validateTrend(await getAdminPublishedTrend(months), months);
        if (request === this.trendRequest) this.trend = result;
      } catch (error) {
        if (request === this.trendRequest) this.trendError = error.message || '发布趋势暂时无法读取';
      } finally { if (request === this.trendRequest) this.trendLoading = false; }
    },
    async loadBases() {
      this.basesLoading = true;
      this.basesError = false;
      try {
        const response = await getBasePage(1, 5);
        const payload = response.data && response.data.data;
        if (!payload || !Array.isArray(payload.records)) throw new Error('基地分页数据异常');
        if (!this.dashboardDestroyed) this.recentBases = payload.records;
      } catch (error) {
        if (!this.dashboardDestroyed) { this.recentBases = []; this.basesError = true; }
      } finally { if (!this.dashboardDestroyed) this.basesLoading = false; }
    },
    async loadStatus() {
      this.statusLoading = true;
      try {
        const response = await getSystemStatus();
        if (!this.dashboardDestroyed) this.statusOk = !!(response.data && response.data.code === 200);
      } catch (error) {
        if (!this.dashboardDestroyed) this.statusOk = false;
      } finally { if (!this.dashboardDestroyed) this.statusLoading = false; }
    },
    async refresh() {
      if (this.refreshing) return;
      this.refreshing = true;
      try { await Promise.all([this.loadOverview(), this.loadTrend(), this.loadBases(), this.loadStatus()]); }
      finally { if (!this.dashboardDestroyed) this.refreshing = false; }
    }
  }
};
</script>

<style scoped>
.dashboard { color: #294839; }
.dashboard-header, .section-heading, .panel-heading, .header-actions { display: flex; align-items: center; justify-content: space-between; gap: 14px; }
.dashboard-header { padding: 25px 28px; border-radius: 14px; background: #274c3b; color: #fff; margin-bottom: 24px; }
h1, h2, h3, p { margin: 0; }
h1 { font-size: 27px; font-weight: 700; }
.dashboard-header p { color: #d5e3d7; font-size: 14px; margin-top: 7px; }
.header-actions { flex-wrap: wrap; justify-content: flex-end; }
.service-state { font-size: 13px; white-space: nowrap; color: #e0eadb; }
.state-dot { display: inline-block; width: 8px; height: 8px; border-radius: 50%; margin-right: 6px; background: #9dce9d; }
.state-dot.down { background: #e6b091; }
.header-actions .el-button { background: #e6cc94; border-color: #e6cc94; color: #244838; font-weight: 650; }
.section-heading { margin: 22px 0 13px; }
.section-heading h2 { font-size: 19px; font-weight: 650; }
.section-heading span, .panel-heading p { font-size: 13px; color: #718776; }
.metric-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 14px; margin-top: 12px; }
.metric-card, .panel, .task-card, .summary-card { background: #fff; border: 1px solid #e2e9df; border-radius: 12px; min-width: 0; }
.metric-card { padding: 20px; }
.metric-top { display: flex; align-items: center; justify-content: space-between; gap: 8px; font-size: 14px; }
.metric-top i { display: grid; place-items: center; width: 36px; height: 36px; background: #e9f1e7; color: #548364; border-radius: 9px; font-size: 19px; flex-shrink: 0; }
.metric-card strong { display: block; font-size: 32px; font-weight: 700; line-height: 1.3; margin: 12px 0 5px; overflow-wrap: anywhere; }
.metric-card p { font-size: 12px; color: #788d7c; }
.summary-grid, .task-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 14px; margin-top: 14px; }
.summary-card { padding: 18px 20px; display: flex; gap: 14px; align-items: center; }
.summary-card > i { color: #52815e; font-size: 27px; }
.logistics-summary > i { color: #b58b43; }
.summary-card > div { flex: 1; display: flex; align-items: center; flex-wrap: wrap; gap: 10px; }
.summary-card span { font-size: 14px; color: #667e6b; }
.summary-card strong { font-size: 26px; }
a { color: #3f7450; text-decoration: none; }
.summary-card a, .panel-heading a, .dashboard-footer a { font-size: 13px; white-space: nowrap; }
.tasks { margin-top: 27px; }
.task-card { display: flex; align-items: center; padding: 17px 20px; gap: 13px; color: #355744; transition: border-color .15s, background .15s; }
.task-card:hover { background: #fafbf8; border-color: #9fba9c; }
.task-icon { display: grid; place-items: center; width: 42px; height: 42px; border-radius: 10px; background: #f6eddb; color: #a98243; font-size: 21px; flex-shrink: 0; }
.task-copy { flex: 1; min-width: 0; }
.task-copy h3 { font-size: 15px; }
.task-copy p { color: #788d7c; font-size: 12px; margin-top: 4px; }
.task-card strong { font-size: 25px; color: #9a6f2e; }
.task-card > i { color: #8eab91; }
.analysis-section { margin-top: 27px; }
.chart-grid { display: grid; grid-template-columns: minmax(0, 1.2fr) minmax(0, 1fr); gap: 15px; }
.panel { overflow: hidden; }
.panel-heading { padding: 18px 20px 8px; align-items: flex-start; flex-wrap: wrap; }
.panel-heading h3 { font-size: 17px; }
.panel-heading p { margin-top: 4px; }
.chart-body { padding: 6px 12px 10px; min-height: 110px; }
.chart-empty { display: flex; align-items: center; justify-content: center; min-height: 270px; gap: 8px; color: #7b8f7e; font-size: 14px; flex-wrap: wrap; text-align: center; }
.chart-empty.short { min-height: 130px; }
.chart-empty.error { color: #ac6754; }
.chart-foot { font-size: 12px; color: #788d7c; padding: 0 20px 15px; }
.status-list { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 8px 16px; padding: 0 14px 12px; font-size: 13px; }
.status-list > div { display: flex; align-items: center; gap: 7px; color: #667e6b; }
.status-list i { display: inline-block; width: 9px; height: 9px; border-radius: 50%; flex-shrink: 0; }
.status-list b { margin-left: auto; color: #355744; }
.category-scroll { max-height: 420px; overflow-y: auto; }
.recent-panel { margin-top: 22px; }
.recent-list { padding: 0 20px 10px; }
.recent-row { display: flex; align-items: center; gap: 12px; padding: 13px 0; border-bottom: 1px solid #eef1ed; }
.recent-row:last-child { border: 0; }
.recent-row div { flex: 1; display: flex; flex-direction: column; min-width: 0; overflow-wrap: anywhere; }
.recent-row small, .recent-row span { color: #788d7c; font-size: 13px; }
.dashboard-footer { display: flex; justify-content: space-between; gap: 12px; font-size: 12px; color: #788d7c; margin-top: 20px; }
@media (max-width: 1150px) {
  .metric-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .chart-grid { grid-template-columns: minmax(0, 1fr); }
}
@media (max-width: 650px) {
  .dashboard-header { align-items: flex-start; flex-direction: column; padding: 20px; }
  .header-actions { justify-content: flex-start; }
  .summary-grid, .task-grid { grid-template-columns: minmax(0, 1fr); }
  .metric-grid { gap: 10px; }
  .metric-card { padding: 14px; }
  .metric-card strong { font-size: 27px; }
  .section-heading { align-items: flex-start; flex-direction: column; gap: 3px; }
  .panel-heading { padding: 16px 15px 8px; }
  .dashboard-footer { flex-direction: column; }
}
</style>
