<template>
  <div class="scan-page">
    <header class="scan-topbar">
      <router-link to="/farmer">田野档案</router-link>
      <router-link to="/farmer/batches">我的批次</router-link>
    </header>
    <main class="scan-content">
      <section class="scan-panel">
        <i class="el-icon-document-add scan-icon" aria-hidden="true"></i>
        <h1>扫码录入</h1>
        <p>扫描包装上的溯源二维码，或在这里输入溯源码，即可定位本人批次。</p>
        <form @submit.prevent="lookup">
          <label for="scan-code">溯源码</label>
          <input id="scan-code" v-model.trim="code" maxlength="80" type="text"
                 autocomplete="off" autocapitalize="off" spellcheck="false"
                 placeholder="输入批次溯源码" :disabled="loading" required />
          <p v-if="error" class="scan-error" role="alert">{{ error }}</p>
          <button type="submit" :disabled="loading">{{ loading ? '正在定位批次...' : '进入批次记录' }}</button>
        </form>
        <p class="privacy">仅可录入当前登录账号所属批次。扫码不会授予额外权限。</p>
        <div class="scan-links">
          <router-link :to="{ path: '/search', query: code ? { code } : {} }">公众查询</router-link>
          <router-link :to="{ path: '/login', query: { redirect: $route.fullPath } }">切换账号</router-link>
        </div>
      </section>
    </main>
  </div>
</template>

<script>
import { findFarmerBatchIdByTraceCode } from '../api/farmerBatches';
import { normalizeTraceCode, scanRecordLocation } from '../utils/farmerScan';

export default {
  name: 'FarmerScan',
  data() {
    return { code: '', loading: false, error: '', lookupId: 0 };
  },
  mounted() { this.readRouteCode(); },
  watch: {
    '$route.query.code'() { this.readRouteCode(); }
  },
  beforeDestroy() { this.lookupId++; },
  methods: {
    readRouteCode() {
      this.lookupId++;
      this.loading = false;
      this.error = '';
      this.code = typeof this.$route.query.code === 'string' ? this.$route.query.code.trim() : '';
      if (this.code) this.lookup();
    },
    async lookup() {
      if (this.loading) return;
      this.error = '';
      const code = normalizeTraceCode(this.code);
      if (!code) {
        this.error = '请输入 4～80 位字母、数字、连字符或下划线组成的溯源码';
        return;
      }
      const lookupId = ++this.lookupId;
      this.loading = true;
      try {
        const batchId = await findFarmerBatchIdByTraceCode(code);
        if (this.lookupId !== lookupId) return;
        await this.$router.replace(scanRecordLocation(batchId));
      } catch (error) {
        if (this.lookupId === lookupId) this.error = error.message || '批次定位失败，请稍后重试';
      } finally {
        if (this.lookupId === lookupId) this.loading = false;
      }
    }
  }
};
</script>

<style scoped>
.scan-page { min-height:100vh; color:#234a3c; background:#f7f8f4; }
.scan-topbar { background:#fff; border-bottom:1px solid #e1e9df; padding:18px 6%; display:flex; justify-content:space-between; align-items:center; gap:14px; }
.scan-topbar a { color:#234a3c; text-decoration:none; font-size:14px; }
.scan-topbar a:first-child { font-size:19px; font-weight:700; }
.scan-content { max-width:520px; margin:0 auto; padding:36px 18px; }
.scan-panel { background:#fff; border:1px solid #e0e8df; border-radius:14px; padding:30px; }
.scan-icon { font-size:32px; color:#4b805e; }.scan-panel h1 { margin:10px 0; font-size:26px; }
.scan-panel p { line-height:1.7; color:#728879; font-size:14px; }.scan-panel form { margin:26px 0 16px; }
.scan-panel label { display:block; margin-bottom:8px; font-size:14px; font-weight:600; }
.scan-panel input { box-sizing:border-box; width:100%; min-height:46px; border:1px solid #d0dfd2; border-radius:8px; padding:12px; color:#234a3c; font:inherit; }
.scan-panel button { width:100%; border:0; border-radius:8px; background:#234a3c; color:#fff; cursor:pointer; padding:13px; margin-top:14px; font:inherit; font-weight:600; }
.scan-panel button:disabled { opacity:.6; cursor:not-allowed; }
.scan-panel .scan-error { background:#fcefeb; color:#a53b32; padding:12px; border-radius:8px; }
.scan-panel .privacy { font-size:12px; }.scan-links { border-top:1px solid #e5ebe3; padding-top:14px; display:flex; justify-content:space-between; gap:12px; }
.scan-links a { color:#3f6a4d; font-size:13px; text-decoration:none; }
@media(max-width:560px) { .scan-content { padding:20px 14px; }.scan-panel { padding:24px 18px; } }
</style>
