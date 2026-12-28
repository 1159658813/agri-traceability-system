<template>
  <section class="logistics-panel">
    <div class="section-heading">
      <div>
        <h2><i class="el-icon-truck" aria-hidden="true"></i> 发布后物流</h2>
        <p>仅追加实际物流节点，不修改已审核的产地及历史记录。</p>
      </div>
      <button v-if="!editing" class="primary" type="button" @click="openForm">新增物流节点</button>
    </div>

    <p v-if="notice" class="notice" role="status">{{ notice }}</p>
    <form v-if="editing" class="logistics-form" @submit.prevent="save">
      <div class="form-heading">
        <h3>本次物流更新</h3>
        <button type="button" :disabled="saving" @click="closeForm">取消</button>
      </div>
      <div class="form-grid">
        <label>物流事件
          <select v-model="form.eventType" :disabled="saving" required>
            <option value="" disabled>请选择</option>
            <option v-for="type in eventTypes" :key="type" :value="type">{{ type }}</option>
          </select>
        </label>
        <label>事件发生时间
          <input v-model="form.eventAt" type="datetime-local" :disabled="saving" required />
        </label>
        <label class="full-width">公开物流城市
          <input v-model.trim="form.publicCity" type="text" maxlength="24" :disabled="saving"
                 placeholder="例如：济南市" required />
          <small>会展示给消费者，只填写城市、自治州、盟或地区名称。不填街道、门牌或个人信息。</small>
        </label>
      </div>
      <details class="internal-fields">
        <summary>内部信息（选填，不公开）</summary>
        <label>具体地点
          <input v-model.trim="form.detailPlace" maxlength="150" :disabled="saving" placeholder="例如：中转仓" />
        </label>
        <label>物流单号
          <input v-model.trim="form.logisticsNo" maxlength="100" :disabled="saving" placeholder="有真实单号时填写" />
        </label>
        <label>备注
          <textarea v-model.trim="form.remark" rows="3" maxlength="500" :disabled="saving" placeholder="填写物流相关补充说明；样例记录保留标识"></textarea>
        </label>
      </details>
      <p class="form-note">保存后不可编辑或删除。如有录入错误，应保留旧节点并追加正确记录。录入账号与时间由系统记录。</p>
      <p v-if="formError" class="alert" role="alert">{{ formError }}</p>
      <button class="primary submit" type="submit" :disabled="saving">{{ saving ? '正在保存…' : '确认追加物流' }}</button>
    </form>

    <div class="history-heading">
      <h3>历史物流节点</h3>
      <button type="button" :disabled="loading || saving" @click="load">刷新</button>
    </div>
    <p v-if="loadError" class="alert" role="alert">{{ loadError }}</p>
    <p v-if="loading" class="empty">正在读取物流记录…</p>
    <p v-else-if="!loadError && !records.length" class="empty">暂无发布后物流记录</p>
    <ol v-else-if="records.length" class="history">
      <li v-for="item in records" :key="item.id">
        <div class="event-heading">
          <strong>{{ item.eventType }} · {{ item.publicCity }}</strong>
          <time>{{ displayTime(item.eventAt) }}</time>
        </div>
        <p v-if="item.detailPlace">内部地点：{{ item.detailPlace }}</p>
        <p v-if="item.logisticsNo">物流单号：{{ item.logisticsNo }}</p>
        <p v-if="item.remark" class="remark">{{ item.remark }}</p>
        <div class="audit">录入账号：{{ item.recorderName || ('#' + item.createdBy) }} · {{ displayTime(item.createdAt) }}</div>
      </li>
    </ol>
    <p v-if="more" class="form-note">仅展示最近 {{ limit }} 条，历史记录仍保存在数据库中。</p>
  </section>
</template>

<script>
import { getPublishedLogistics, appendPublishedLogistics } from '../../api/farmerSupplementalRecords';
import { LOGISTICS_TYPES, LOGISTICS_LIMIT, localMinute, createRequestKey, isPublicCity } from '../../utils/publishedLogistics';

export default {
  name: 'PublishedLogistics',
  props: {
    batchId: { type: [String, Number], required: true },
    startOpen: { type: Boolean, default: false }
  },
  data() {
    return {
      eventTypes: LOGISTICS_TYPES, limit: LOGISTICS_LIMIT,
      records: [], more: false, editing: false, loading: false, saving: false,
      notice: '', formError: '', loadError: '', form: null, loadId: 0, active: true
    };
  },
  mounted() {
    this.load();
    if (this.startOpen) this.openForm();
  },
  beforeDestroy() { this.active = false; this.loadId++; },
  methods: {
    displayTime(value) { return value ? String(value).replace('T', ' ').slice(0, 16) : '—'; },
    async load() {
      const current = ++this.loadId;
      this.loading = true;
      this.loadError = '';
      try {
        const rows = await getPublishedLogistics(this.batchId);
        if (current !== this.loadId) return;
        const data = rows || [];
        this.more = data.length > this.limit;
        this.records = data.slice(0, this.limit);
      } catch (error) {
        if (current === this.loadId) this.loadError = error.message || '读取物流失败';
      } finally {
        if (current === this.loadId) this.loading = false;
      }
    },
    openForm() {
      if (this.saving) return;
      this.notice = '';
      this.formError = '';
      try {
        this.form = {
          eventType: '', eventAt: localMinute(), publicCity: '',
          detailPlace: '', logisticsNo: '', remark: '',
          requestKey: createRequestKey(window.crypto)
        };
        this.editing = true;
      } catch (error) {
        this.loadError = '当前浏览器无法生成录入编号，请更换浏览器后重试';
      }
    },
    closeForm() {
      if (this.saving) return;
      this.editing = false;
      this.formError = '';
      this.form = null;
    },
    async save() {
      if (this.saving || !this.editing) return;
      this.formError = '';
      if (!this.form.eventType || !this.form.eventAt || !isPublicCity(this.form.publicCity)) {
        this.formError = '请选择事件、时间，并填写公开城市名称（如济南市）';
        return;
      }
      if (this.form.eventAt > localMinute()) {
        this.formError = '事件时间不能晚于当前时间';
        return;
      }
      this.saving = true;
      try {
        await appendPublishedLogistics(this.batchId, this.form);
        if (!this.active) return;
        this.notice = '物流节点已保存，公开查询将在刷新后展示新记录';
        this.editing = false;
        this.form = null;
        await this.load();
      } catch (error) {
        if (this.active) {
          this.formError = (error.message || '物流记录保存失败') + '。若网络中断，请保留本表单并重试，或先刷新历史核对。';
        }
      } finally {
        this.saving = false;
      }
    }
  }
};
</script>

<style scoped>
.logistics-panel { background:#fff; border:1px solid #d6e5d6; border-radius:13px; margin:20px 0; padding:24px; color:#234a3c; }
.section-heading,.form-heading,.history-heading,.event-heading { display:flex; align-items:center; justify-content:space-between; gap:12px; }
h2 { margin:0; font-size:21px; }
h2 i { color:#527f5d; }
h3 { margin:0; font-size:16px; }
.section-heading p { margin:7px 0 0; color:#728779; font-size:13px; line-height:1.6; }
button { border:1px solid #cfe0cf; border-radius:8px; background:#fff; color:#345d43; padding:10px 14px; font:inherit; cursor:pointer; white-space:nowrap; }
button.primary { background:#234a3c; color:#fff; border-color:#234a3c; }
button:disabled { opacity:.65; cursor:not-allowed; }
.logistics-form { margin-top:18px; padding:18px; border:1px solid #dce7db; border-radius:10px; background:#f7faf6; }
.form-grid { display:grid; grid-template-columns:1fr 1fr; gap:0 16px; }
.full-width { grid-column:1 / -1; }
label { display:block; min-width:0; margin-top:16px; font-size:14px; font-weight:600; }
input,select,textarea { box-sizing:border-box; width:100%; display:block; min-height:43px; margin-top:7px; padding:10px; border:1px solid #ccdbce; border-radius:7px; color:#234a3c; background:#fff; font:inherit; font-weight:400; }
textarea { resize:vertical; }
small,.form-note { display:block; margin:6px 0; font-size:12px; color:#718475; font-weight:400; line-height:1.65; }
.internal-fields { margin:18px 0 12px; }
.internal-fields summary { cursor:pointer; color:#4f7058; font-size:14px; }
.submit { width:100%; margin-top:12px; }
.notice,.alert { border-radius:8px; padding:12px; font-size:13px; line-height:1.6; }
.notice { color:#346647; background:#edf5ec; }
.alert { color:#a53b32; background:#fcefeb; }
.history-heading { margin-top:25px; }
.history { list-style:none; padding:0 0 0 14px; margin:18px 0 0; border-left:2px solid #d9e6d9; }
.history li { position:relative; margin:0 0 13px 9px; padding:14px; border:1px solid #e3ebe2; border-radius:9px; overflow-wrap:anywhere; }
.history li::before { content:''; position:absolute; width:9px; height:9px; left:-30px; top:18px; border:2px solid #fff; border-radius:50%; background:#427456; }
.event-heading time,.audit { color:#7c8f80; font-size:12px; }
.history p { margin:8px 0; font-size:13px; line-height:1.6; }
.remark { white-space:pre-wrap; }
.audit { margin-top:10px; }
.empty { color:#7c8f80; text-align:center; padding:20px 0; font-size:14px; }
@media(max-width:600px) {
  .logistics-panel { padding:16px; }
  .section-heading { align-items:flex-start; flex-direction:column; }
  .section-heading button { width:100%; }
  .logistics-form { padding:14px; }
  .form-grid { grid-template-columns:1fr; }
  .event-heading { align-items:flex-start; flex-direction:column; gap:4px; }
}
</style>
