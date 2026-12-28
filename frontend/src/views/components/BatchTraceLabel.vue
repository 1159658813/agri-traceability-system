<template>
  <el-dialog title="溯源二维码" :visible="true" width="min(620px, calc(100% - 24px))"
             :close-on-click-modal="false" append-to-body @close="$emit('close')">
    <div class="label-dialog">
      <p class="intro">同一批次共用一个二维码。后续信息更新无需重新打印，公开结果以扫码页面为准。</p>
      <div class="status-note" :class="{ published: batch.status === 'PUBLISHED' }">
        {{ batch.status === 'PUBLISHED'
          ? '批次已发布；关联资料有效时，消费者可直接扫码查询。'
          : '当前批次尚未发布，可以预先打印标签，游客在审核发布前无法查询详情。' }}
      </div>

      <div v-if="generating" class="empty">正在生成二维码…</div>
      <div v-else-if="qrDataUrl" class="preview">
        <article ref="label" class="trace-label">
          <header class="label-brand">
            <strong>田野档案</strong><span>农产品溯源标签</span>
          </header>
          <h3 class="label-product">{{ batch.productName }}</h3>
          <dl class="label-meta">
            <dt>种植基地</dt><dd>{{ batch.baseName }}</dd>
            <dt>批次编号</dt><dd>{{ batch.batchNo }}</dd>
          </dl>
          <figure class="label-qr">
            <img :src="qrDataUrl" alt="农产品批次溯源二维码" />
            <figcaption>微信扫一扫 · 查询溯源信息</figcaption>
          </figure>
          <code class="label-code">{{ batch.traceCode }}</code>
          <p class="label-foot">{{ batch.sampleBatch ? '样例溯源标签' : '溯源信息标签' }} · 非品质认证标签</p>
        </article>
      </div>

      <div v-if="traceLink" class="access-link">
        <span>扫码访问地址</span>
        <a :href="traceLink" target="_blank" rel="noopener noreferrer">{{ traceLink }}</a>
      </div>
      <p v-if="localOnly" class="local-warning" role="status">
        当前二维码指向本机地址，手机无法访问。请通过电脑的局域网 IP 打开工作台，再生成用于手机扫码的标签。
      </p>
      <p v-if="error" class="error" role="alert">{{ error }}</p>

      <div class="print-controls">
        <label class="quantity">打印数量
          <input v-model.number="copies" type="number" min="1" :max="maxCopies" step="1" />
        </label>
        <span class="paper-note">A4 纸张，每页自动排列标签</span>
      </div>
      <div class="label-actions">
        <el-button :disabled="!qrDataUrl" @click="download">下载二维码 PNG</el-button>
        <el-button type="primary" icon="el-icon-printer" :disabled="!canPrint"
                   :loading="printing" @click="printLabel">打印标签</el-button>
      </div>
    </div>
  </el-dialog>
</template>

<script>
import QRCode from 'qrcode';
import Dialog from 'element-ui/lib/dialog';
import 'element-ui/lib/theme-chalk/dialog.css';
import { buildTraceLink, isLocalOnlyLink, MAX_PRINT_COPIES, printTraceLabels } from '../../utils/traceLabel';

export default {
  name: 'BatchTraceLabel',
  components: { ElDialog: Dialog },
  props: {
    batch: { type: Object, required: true }
  },
  data() {
    return {
      traceLink: '', qrDataUrl: '', generating: true, printing: false,
      copies: 1, maxCopies: MAX_PRINT_COPIES, error: ''
    };
  },
  computed: {
    localOnly() { return this.traceLink && isLocalOnlyLink(this.traceLink); },
    canPrint() {
      return !!this.qrDataUrl && !this.printing && Number.isInteger(this.copies) &&
          this.copies >= 1 && this.copies <= this.maxCopies;
    }
  },
  mounted() { this.generate(); },
  methods: {
    async generate() {
      this.generating = true;
      this.error = '';
      try {
        const baseUrl = process.env.VUE_APP_TRACE_BASE_URL || window.location.origin;
        this.traceLink = buildTraceLink(this.batch.traceCode, baseUrl);
        this.qrDataUrl = await QRCode.toDataURL(this.traceLink, {
          width: 512, margin: 4, errorCorrectionLevel: 'M'
        });
      } catch (error) {
        this.error = error.message || '二维码生成失败';
      } finally {
        this.generating = false;
      }
    },
    download() {
      if (!this.qrDataUrl) return;
      const link = document.createElement('a');
      link.href = this.qrDataUrl;
      link.download = `trace-${this.batch.traceCode}.png`;
      document.body.appendChild(link);
      link.click();
      link.remove();
    },
    async printLabel() {
      if (!this.canPrint) return;
      this.error = '';
      this.printing = true;
      try {
        await printTraceLabels(this.$refs.label, this.copies);
      } catch (error) {
        this.error = error.message || '打印失败，请稍后再试';
      } finally {
        this.printing = false;
      }
    }
  }
};
</script>

<style scoped>
.label-dialog { color: #315442; }
.intro { margin: 0 0 14px; line-height: 1.65; color: #708676; }
.status-note { border: 1px solid #e9dfc2; background: #f7f1e3; color: #82683e;
  padding: 10px 13px; border-radius: 8px; line-height: 1.55; font-size: 13px; }
.status-note.published { background: #eff5ed; color: #436b4c; border-color: #d6e5d6; }
.preview { padding: 22px 12px; margin: 15px 0; background: #eef1eb; border-radius: 10px; }
.empty { padding: 34px 0; text-align: center; color: #819482; }
.trace-label { box-sizing: border-box; max-width: 340px; margin: auto; background: #fff;
  color: #223e2e; border: 1px solid #b8c7b9; padding: 18px; border-radius: 8px;
  overflow-wrap: anywhere; }
.label-brand { display: flex; align-items: baseline; justify-content: space-between;
  flex-wrap: wrap; gap: 6px; border-bottom: 1px solid #dce6da; padding-bottom: 10px; }
.label-brand strong { font-size: 19px; color: #244b36; }
.label-brand span { font-size: 12px; color: #718676; }
.label-product { font-size: 18px; margin: 13px 0 10px; line-height: 1.45; }
.label-meta { display: grid; grid-template-columns: 62px minmax(0, 1fr); gap: 5px 8px;
  font-size: 12px; margin: 0; }
.label-meta dt { color: #708577; }.label-meta dd { margin: 0; font-weight: 600; }
.label-qr { text-align: center; margin: 14px 0 3px; }
.label-qr img { display: block; width: 156px; height: 156px; max-width: 100%; margin: auto; }
.label-qr figcaption { font-size: 12px; font-weight: 600; }
.label-code { display: block; font-size: 11px; text-align: center; margin: 6px 0; color: #4d6253; }
.label-foot { border-top: 1px solid #dce6da; margin: 12px 0 0; padding-top: 9px;
  font-size: 11px; text-align: center; line-height: 1.5; color: #6c8171; }
.access-link { display: grid; gap: 5px; font-size: 12px; color: #748b7a; margin: 12px 0; }
.access-link a { color: #416c4e; overflow-wrap: anywhere; }
.local-warning,.error { padding: 10px 12px; border-radius: 7px; line-height: 1.6;
  background: #f7f1e3; color: #82683e; font-size: 13px; }
.error { background: #fff0ee; color: #a13c34; }
.print-controls { display: flex; flex-wrap: wrap; align-items: center; gap: 10px 16px;
  padding: 12px 0; }
.quantity { display: flex; align-items: center; gap: 8px; font-size: 13px; }
.quantity input { width: 68px; box-sizing: border-box; border: 1px solid #d1ded1;
  border-radius: 6px; padding: 8px; color: #315442; }
.paper-note { color: #7b8e80; font-size: 12px; }
.label-actions { display: flex; flex-wrap: wrap; justify-content: flex-end; gap: 10px; }
.label-actions .el-button { margin: 0; }
</style>
