<template>
  <div class="farmer-shell">
    <aside class="sidebar">
      <router-link class="brand" to="/">
        <span class="brand-mark">田</span>
        <span><strong>田野档案</strong><small>农户工作台</small></span>
      </router-link>
      <nav aria-label="农户工作台导航">
        <router-link class="nav-current" to="/farmer">工作台概览</router-link>
        <router-link to="/farmer/bases">种植基地</router-link>
        <router-link to="/farmer/products">农产品档案</router-link>
        <router-link to="/farmer/batches">溯源批次</router-link>
        <router-link to="/farmer/scan">扫码录入</router-link>
      </nav>
    </aside>

    <div class="workspace">
      <header class="topbar">
        <strong>农户工作台</strong>
        <div class="account">
          <span v-if="account">{{ account.displayName || account.username }}</span>
          <router-link to="/">公众首页</router-link>
          <button type="button" :disabled="loggingOut" @click="signOut">退出登录</button>
        </div>
      </header>
      <main class="content">
        <div class="intro">
          <div>
            <h1>{{ account ? (account.displayName || account.username) + '，欢迎回来' : '农户工作台' }}</h1>
            <p>管理种植档案、审核进度和已发布批次的物流动态。</p>
          </div>
          <div class="quick-actions">
            <router-link to="/farmer/batches">管理批次</router-link>
            <router-link to="/farmer/scan">扫码录入</router-link>
          </div>
        </div>

        <div class="section-heading overview-heading">
          <h2>业务概览</h2>
          <button type="button" :disabled="loading" @click="loadOverview">刷新数据</button>
        </div>
        <p v-if="error" class="error" role="alert">{{ error }}</p>
        <div v-if="loading" class="empty">正在读取个人业务数据...</div>
        <template v-else-if="overview">
          <div class="asset-grid">
            <router-link to="/farmer/bases">种植基地 <strong>{{ overview.baseCount }}</strong></router-link>
            <router-link to="/farmer/products">农产品档案 <strong>{{ overview.productCount }}</strong></router-link>
            <router-link :to="batchListLocation('ALL')">全部批次 <strong>{{ overview.batchCount }}</strong></router-link>
          </div>
          <div class="stat-grid">
            <router-link v-for="card in statCards" :key="card.status"
                         :to="batchListLocation(card.status)" :class="['stat-card', card.status.toLowerCase()]">
              <span>{{ card.label }}</span>
              <strong>{{ card.value }}</strong>
              <small>{{ card.action }} →</small>
            </router-link>
          </div>

          <section class="panel">
            <div class="section-heading">
              <div><h2>最近更新的批次</h2><p>按批次资料更新时间排列，最多 10 条</p></div>
              <router-link :to="batchListLocation('ALL')">查看全部</router-link>
            </div>
            <div v-if="!overview.recentBatches.length" class="empty">暂无溯源批次，请先创建批次。</div>
            <div v-else class="table-wrap">
              <table>
                <thead><tr><th>产品 / 批次编号</th><th>种植基地</th><th>状态</th><th>资料更新时间</th><th>操作</th></tr></thead>
                <tbody>
                <tr v-for="batch in overview.recentBatches" :key="batch.id">
                  <td><strong>{{ batch.productName }}</strong><small class="batch-no">{{ batch.batchNo }}</small></td>
                  <td>{{ batch.baseName }}</td>
                  <td><span :class="['status', batch.status.toLowerCase()]">{{ statusText(batch.status) }}</span></td>
                  <td>{{ dateText(batch.updatedAt) }}</td>
                  <td class="table-actions">
                    <router-link :to="batchRecordsLocation(batch.id)">查看记录</router-link>
                    <router-link v-if="batch.status === 'PUBLISHED'" :to="batchRecordsLocation(batch.id, true)">更新物流</router-link>
                  </td>
                </tr>
                </tbody>
              </table>
            </div>
          </section>

          <section class="panel">
            <div class="section-heading">
              <div><h2>最近物流动态</h2><p>已发布批次最近登记的 5 条物流记录</p></div>
              <router-link :to="batchListLocation('PUBLISHED')">已发布批次</router-link>
            </div>
            <div v-if="!overview.recentLogistics.length" class="empty">暂无发布后的物流记录。</div>
            <ul v-else class="logistics-list">
              <li v-for="event in overview.recentLogistics" :key="event.id">
                <div class="event-main">
                  <strong>{{ event.eventType }} · {{ event.publicCity || '未填写城市' }}</strong>
                  <span>{{ event.productName }} · {{ event.batchNo }}</span>
                </div>
                <div class="event-time">
                  <span>物流发生：{{ dateText(event.eventAt) }}</span>
                  <span>系统登记：{{ dateText(event.recordedAt) }}</span>
                </div>
                <router-link :to="batchRecordsLocation(event.batchId, true)">更新物流 →</router-link>
              </li>
            </ul>
          </section>
        </template>
      </main>
    </div>
  </div>
</template>

<script>
import { currentUser, logout } from '../api/auth';
import { getFarmerOverview } from '../api/farmerWorkspace';
import { statusText, batchListLocation, batchRecordsLocation } from '../utils/farmerWorkspace';

export default {
  name: 'FarmerWorkspace',
  data() {
    return { account: null, overview: null, loading: true, loggingOut: false, error: '', loadId: 0 };
  },
  computed: {
    statCards() {
      const stats = this.overview;
      if (!stats) return [];
      return [
        { status: 'DRAFT', label: '草稿', value: stats.draftCount, action: '补全批次资料' },
        { status: 'SUBMITTED', label: '待审核', value: stats.pendingCount, action: '查看审核进度' },
        { status: 'REJECTED', label: '已驳回', value: stats.rejectedCount, action: '查看待整改批次' },
        { status: 'PUBLISHED', label: '已发布', value: stats.publishedCount, action: '查看已发布批次' }
      ];
    }
  },
  mounted() { this.loadOverview(); },
  beforeDestroy() { this.loadId++; },
  methods: {
    statusText,
    batchListLocation,
    batchRecordsLocation,
    dateText(value) { return value ? String(value).replace('T', ' ').slice(0, 16) : '—'; },
    async loadOverview() {
      const loadId = ++this.loadId;
      this.loading = true;
      this.error = '';
      this.overview = null;
      try {
        const account = await currentUser();
        if (loadId !== this.loadId) return;
        this.account = account;
        if (account.roleCode !== 'FARMER') {
          await this.$router.replace('/manage');
          return;
        }
        const overview = await getFarmerOverview();
        if (loadId === this.loadId) this.overview = overview;
      } catch (error) {
        if (loadId === this.loadId) this.error = error.message || '工作台加载失败';
      } finally {
        if (loadId === this.loadId) this.loading = false;
      }
    },
    async signOut() {
      if (this.loggingOut) return;
      this.loggingOut = true;
      this.error = '';
      try {
        const user = this.account || await currentUser();
        await logout(user.csrfToken);
        await this.$router.replace('/login');
      } catch (error) {
        this.error = error.message || '退出失败';
      } finally {
        this.loggingOut = false;
      }
    }
  }
};
</script>

<style scoped>
.farmer-shell { min-height:100vh; display:flex; color:#234a3c; background:#f7f8f4; }
.sidebar { width:220px; flex-shrink:0; background:#f3f5ef; border-right:1px solid #dfe7dd; padding:23px 16px; box-sizing:border-box; }
.brand { display:flex; align-items:center; gap:12px; color:#234a3c; text-decoration:none; margin-bottom:36px; }
.brand-mark { display:grid; place-items:center; width:42px; height:42px; background:#234a3c; color:#fff; border-radius:12px; }
.brand strong,.brand small { display:block; }.brand small { margin-top:3px; color:#819683; font-size:12px; }
.sidebar nav { display:grid; gap:5px; }.sidebar nav a { padding:13px 12px; border-radius:9px; color:#3f5c47; text-decoration:none; font-size:14px; }
.sidebar nav a:hover,.sidebar nav .nav-current { background:#dce9dd; color:#245641; }
.sidebar nav .nav-current { font-weight:600; }
.workspace { flex:1; min-width:0; }.topbar { display:flex; align-items:center; justify-content:space-between; padding:18px 34px; background:#fff; border-bottom:1px solid #e4e9e1; }
.account { display:flex; align-items:center; gap:18px; font-size:14px; }
.account a,.section-heading a,.table-actions a,.logistics-list a { color:#35684e; text-decoration:none; }
.account button,.section-heading button { border:1px solid #cddcd0; background:#fff; color:#315e47; border-radius:8px; padding:9px 14px; cursor:pointer; }
.content { max-width:1300px; padding:30px 34px; margin:0 auto; }
.intro { display:flex; justify-content:space-between; align-items:center; gap:24px; background:#234a3c; border-radius:15px; padding:30px; color:#fff; }
.intro h1 { font-size:29px; margin:0 0 12px; }.intro p { margin:0; font-size:14px; color:#e1ebe0; }
.quick-actions { display:flex; gap:10px; flex-wrap:wrap; }.quick-actions a { border:1px solid #a9c6b5; padding:11px 16px; color:#fff; text-decoration:none; border-radius:8px; white-space:nowrap; }.quick-actions a:last-child { background:#fff; color:#234a3c; }
.section-heading { display:flex; align-items:center; justify-content:space-between; gap:12px; }.section-heading h2 { font-size:18px; margin:0; }.section-heading p { color:#78897d; font-size:12px; margin:7px 0 0; }.section-heading a { font-size:13px; white-space:nowrap; }
.overview-heading { margin:24px 0 12px; }
.asset-grid,.stat-grid { display:grid; gap:12px; }.asset-grid { grid-template-columns:repeat(3,minmax(0,1fr)); margin-bottom:12px; }.asset-grid a { background:#fff; border:1px solid #e1e9e0; border-radius:9px; padding:15px; color:#526d59; text-decoration:none; display:flex; justify-content:space-between; align-items:center; gap:8px; font-size:13px; }.asset-grid strong { color:#234a3c; font-size:23px; }
.stat-grid { grid-template-columns:repeat(4,minmax(0,1fr)); }.stat-card { display:block; color:#234a3c; text-decoration:none; background:#fff; border:1px solid #e1e9e0; border-top:3px solid #a2b7a8; border-radius:10px; padding:18px; }.stat-card span { font-size:14px; }.stat-card strong { display:block; font-size:30px; margin:8px 0; }.stat-card small { color:#667f6d; font-size:12px; }
.stat-card.submitted { border-top-color:#b79955; }.stat-card.rejected { border-top-color:#b9705e; }.stat-card.published { border-top-color:#39795b; }
.stat-card:hover,.asset-grid a:hover { border-color:#7ba38d; }
.panel { margin-top:22px; border:1px solid #e1e9e0; border-radius:12px; background:#fff; padding:22px; }
.table-wrap { overflow-x:auto; margin-top:14px; }table { width:100%; border-collapse:collapse; text-align:left; font-size:13px; }th,td { padding:13px 10px; border-bottom:1px solid #edf2ec; white-space:nowrap; }th { color:#718578; font-weight:500; }.batch-no { display:block; margin-top:5px; color:#78897d; font-size:11px; }.table-actions a { margin-right:12px; }
.status { padding:4px 9px; border-radius:99px; background:#edf1ed; color:#55715d; }.status.published { background:#e2f0e5; color:#306349; }.status.submitted { background:#f4eedb; color:#866626; }.status.rejected { background:#f8e8e5; color:#9c4a40; }
.logistics-list { list-style:none; padding:0; margin:12px 0 0; }.logistics-list li { display:flex; align-items:center; gap:18px; padding:15px 0; border-bottom:1px solid #edf2ec; }.event-main { flex:1; min-width:0; overflow-wrap:anywhere; }.event-main span,.event-time span { display:block; color:#718578; margin-top:5px; font-size:12px; }.event-time { min-width:180px; }.logistics-list a { white-space:nowrap; font-size:13px; }
.empty { padding:38px 16px; text-align:center; color:#748778; }.error { color:#9d443a; background:#fff0ee; border-radius:8px; padding:12px; }
@media(max-width:1100px) { .stat-grid { grid-template-columns:repeat(2,minmax(0,1fr)); } }
@media(max-width:760px) {
  .farmer-shell { display:block; }.sidebar { width:auto; padding:14px; }.brand { margin-bottom:10px; }.sidebar nav { display:flex; overflow-x:auto; }.sidebar nav a { white-space:nowrap; padding:9px 11px; }
  .topbar { padding:14px; flex-wrap:wrap; gap:10px; }.account { flex-wrap:wrap; gap:10px; }.content { padding:16px; }.intro { display:block; padding:22px; }.intro h1 { font-size:23px; }.quick-actions { margin-top:18px; }
  .asset-grid a { flex-direction:column; align-items:flex-start; padding:12px; }.stat-card { padding:14px; }.panel { padding:16px; }.logistics-list li { flex-wrap:wrap; gap:7px 12px; }.event-main { flex-basis:100%; }.event-time { flex:1; min-width:0; }
}
</style>
