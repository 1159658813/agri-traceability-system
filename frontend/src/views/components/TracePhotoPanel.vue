<template>
  <section class="photo-panel" :class="{ 'public-photos': mode === 'public' }">
    <div class="photo-heading">
      <div>
        <h2>{{ mode === 'public' ? '批次实拍与资料图片' : '批次照片与质检凭证' }}</h2>
        <p v-if="mode === 'public'">仅展示农户选择公开并随批次发布的图片，不代表独立质量认证。</p>
        <p v-else-if="mode === 'admin'">查看农户提交的图片，核对记录关联与公开范围。</p>
        <p v-else-if="editable">上传农产品或已登记过程记录的照片，默认仅农户和管理员可见。</p>
        <p v-else>批次照片已锁定，仅可查看。</p>
      </div>
      <button type="button" :disabled="loading || saving" @click="load">刷新</button>
    </div>
    <p v-if="error" class="photo-error" role="alert">{{ error }}</p>
    <p v-if="notice" class="photo-notice" role="status">{{ notice }}</p>

    <form v-if="mode === 'farmer' && editable" class="upload-form" @submit.prevent="upload">
      <div class="form-grid">
        <label>照片类别
          <select v-model="type" :disabled="saving" @change="changeType">
            <option v-for="item in types" :key="item.value" :value="item.value">{{ item.label }}</option>
          </select>
        </label>
        <label v-if="type !== 'BATCH'">关联记录
          <select v-model="relatedId" :disabled="saving" required>
            <option value="" disabled>请选择已保存的记录</option>
            <option v-for="item in relatedOptions" :key="item.id" :value="String(item.id)">{{ item.label }}</option>
          </select>
          <small v-if="!relatedOptions.length">请先在下方保存对应类别的记录。</small>
        </label>
        <label class="file-field">选择照片
          <input ref="fileInput" type="file" accept=".jpg,.jpeg,.png,image/jpeg,image/png"
                 :disabled="saving" @change="chooseFile" required />
          <small>每张不超过 5MB，JPG/PNG；每批次最多 {{ limit }} 张（已有 {{ photos.length }} 张）。</small>
        </label>
      </div>
      <label class="visibility">
        <input v-model="publicVisible" type="checkbox" :disabled="saving" />
        批次审核发布后允许消费者查看此图片
      </label>
      <p class="privacy">公开前请确认图片没有身份证、联系方式、人脸、详细住址或未脱敏的报告信息。系统不核验照片真实性。</p>
      <button class="primary" type="submit" :disabled="saving || loading || photos.length >= limit || (type !== 'BATCH' && !relatedOptions.length)">
        {{ saving ? '正在上传…' : '上传照片' }}
      </button>
      <p v-if="formError" class="photo-error" role="alert">{{ formError }}</p>
    </form>

    <p v-if="loading" class="photo-empty">正在读取照片…</p>
    <p v-else-if="!error && !photos.length" class="photo-empty">暂无{{ mode === 'public' ? '公开' : '' }}照片</p>
    <div v-else-if="photos.length" class="photo-grid">
      <article v-for="photo in photos" :key="photo.id" class="photo-card">
        <div class="picture">
          <a v-if="!broken[photo.id]" :href="imageUrl(photo.id)" target="_blank" rel="noopener noreferrer"
             :aria-label="'打开' + photoLabel(photo.relatedType)">
            <img :src="imageUrl(photo.id)" :alt="photoLabel(photo.relatedType)" loading="lazy"
                 @error="$set(broken, photo.id, true)" />
          </a>
          <span v-else class="missing">照片暂不可读取</span>
        </div>
        <div class="photo-info">
          <strong>{{ photoLabel(photo.relatedType) }}</strong>
          <template v-if="mode !== 'public'">
            <span v-if="photo.relatedId">关联记录 #{{ photo.relatedId }}</span>
            <span :class="{ visible: photo.publicVisible }">{{ photo.publicVisible ? '发布后公开' : '仅内部查看' }}</span>
            <span>{{ dateText(photo.createdAt) }}</span>
          </template>
          <button v-if="mode === 'farmer' && editable" class="remove" type="button"
                  :disabled="saving" @click="remove(photo)">删除照片</button>
        </div>
      </article>
    </div>
  </section>
</template>

<script>
import { listTracePhotos, uploadTracePhoto, deleteTracePhoto } from '../../api/tracePhotos';
import { PHOTO_TYPES, MAX_PHOTOS, photoLabel, photoEndpoint, photoUrl, validatePhoto, buildPhotoForm } from '../../utils/tracePhotos';

export default {
  name: 'TracePhotoPanel',
  props: {
    mode: { type: String, required: true },
    identifier: { type: [String, Number], required: true },
    editable: { type: Boolean, default: false },
    farmRecords: { type: Array, default: () => [] },
    harvestRecords: { type: Array, default: () => [] },
    qualityRecords: { type: Array, default: () => [] }
  },
  data() {
    return {
      photos: [], types: PHOTO_TYPES, limit: MAX_PHOTOS, type: 'BATCH', relatedId: '',
      file: null, publicVisible: false, loading: false, saving: false, error: '',
      formError: '', notice: '', broken: {}, requestId: 0, active: true
    };
  },
  computed: {
    endpoint() { return photoEndpoint(this.mode, this.identifier); },
    relatedOptions() {
      if (this.type === 'FARM') {
        return this.farmRecords.map(row => ({ id: row.id, label: row.operationType + ' · ' + this.dateText(row.operatedAt) }));
      }
      if (this.type === 'HARVEST') {
        return this.harvestRecords.map(row => ({ id: row.id, label: row.quantityKg + ' kg · ' + this.dateText(row.harvestedAt) }));
      }
      if (this.type === 'QUALITY') {
        return this.qualityRecords.map(row => ({ id: row.id, label: row.inspectionItem + ' · ' + this.dateText(row.inspectedAt) }));
      }
      return [];
    }
  },
  mounted() { this.load(); },
  beforeDestroy() { this.active = false; this.requestId++; },
  methods: {
    photoLabel,
    imageUrl(id) { return photoUrl(this.endpoint, id); },
    dateText(value) { return value ? String(value).replace('T', ' ').slice(0, 16) : '—'; },
    changeType() {
      this.relatedId = '';
      this.publicVisible = false;
      this.formError = '';
    },
    chooseFile(event) {
      this.file = event.target.files[0] || null;
      this.publicVisible = false;
      this.formError = '';
    },
    async load() {
      const current = ++this.requestId;
      this.loading = true;
      this.error = '';
      try {
        const data = await listTracePhotos(this.endpoint);
        if (current !== this.requestId) return;
        this.photos = data || [];
        this.broken = {};
      } catch (error) {
        if (current === this.requestId) {
          this.photos = [];
          this.error = error.message || '读取照片失败';
        }
      } finally {
        if (current === this.requestId) this.loading = false;
      }
    },
    async upload() {
      if (this.saving || this.loading || !this.editable || this.mode !== 'farmer') return;
      this.formError = validatePhoto(this.file, this.type, this.relatedId);
      if (this.formError) return;
      this.saving = true;
      this.notice = '';
      try {
        await uploadTracePhoto(this.endpoint, buildPhotoForm(this.file, this.type, this.relatedId, this.publicVisible));
        if (!this.active) return;
        this.file = null;
        this.publicVisible = false;
        if (this.$refs.fileInput) this.$refs.fileInput.value = '';
        this.notice = '照片上传成功';
        this.$emit('changed');
        await this.load();
      } catch (error) {
        if (this.active) this.formError = error.message || '照片上传失败';
      } finally {
        if (this.active) this.saving = false;
      }
    },
    async remove(photo) {
      if (this.saving || !this.editable || this.mode !== 'farmer') return;
      if (!window.confirm('确定删除这张照片？删除后无法恢复。')) return;
      this.saving = true;
      this.error = '';
      this.notice = '';
      try {
        await deleteTracePhoto(this.endpoint, photo.id);
        if (!this.active) return;
        this.notice = '照片已删除';
        this.$emit('changed');
        await this.load();
      } catch (error) {
        if (this.active) this.error = error.message || '删除照片失败';
      } finally {
        if (this.active) this.saving = false;
      }
    }
  }
};
</script>

<style scoped>
.photo-panel { border:1px solid #e1e9e0; border-radius:12px; padding:20px; margin:18px 0; color:#234a3c; background:#fff; }
.photo-heading { display:flex; justify-content:space-between; align-items:flex-start; gap:14px; }
.photo-heading h2 { margin:0; font-size:18px; }.photo-heading p { margin:7px 0 0; color:#748778; font-size:13px; line-height:1.5; }
.photo-panel button { background:#fff; color:#345d48; border:1px solid #d5e0d4; border-radius:7px; padding:8px 13px; white-space:nowrap; cursor:pointer; }
.photo-panel button:disabled { opacity:.55; cursor:not-allowed; }.photo-panel button.primary { color:#fff; background:#2d634b; border-color:#2d634b; }
.upload-form { margin:17px 0; padding:15px; background:#f5f8f3; border-radius:9px; }.form-grid { display:grid; grid-template-columns:repeat(2,minmax(0,1fr)); gap:12px; }.form-grid label { display:flex; flex-direction:column; gap:6px; font-size:13px; min-width:0; }.form-grid select,.form-grid input { box-sizing:border-box; max-width:100%; padding:8px; background:#fff; border:1px solid #d6e1d5; border-radius:6px; font:inherit; }.file-field { grid-column:1/-1; }.form-grid small { color:#718578; line-height:1.5; }.visibility { display:flex; align-items:center; gap:8px; margin:13px 0 0; font-size:14px; }.privacy { color:#846c43; font-size:12px; line-height:1.6; }.photo-error,.photo-notice { padding:10px 12px; font-size:13px; border-radius:7px; background:#fff0ec; color:#99483a; }.photo-notice { background:#e8f2e8; color:#2b644a; }.photo-empty { text-align:center; color:#7b8b80; padding:18px 0; font-size:13px; }
.photo-grid { display:grid; grid-template-columns:repeat(auto-fill,minmax(150px,1fr)); gap:12px; margin-top:16px; }.photo-card { min-width:0; border:1px solid #e2eae1; border-radius:9px; overflow:hidden; }.picture { height:145px; background:#edf0eb; display:flex; align-items:center; justify-content:center; }.picture a { display:block; width:100%; height:100%; }.picture img { display:block; width:100%; height:100%; object-fit:contain; }.missing { color:#76877b; font-size:12px; }.photo-info { padding:9px; display:flex; flex-direction:column; gap:5px; overflow-wrap:anywhere; }.photo-info strong { font-size:13px; }.photo-info span { color:#718679; font-size:12px; }.photo-info span.visible { color:#347452; }.photo-info .remove { align-self:flex-start; color:#97493c; padding:5px 8px; font-size:12px; }
.public-photos { border:none; border-top:1px solid #e8ede6; border-radius:0; padding:20px 0; margin:0; }
@media(max-width:650px) { .photo-panel { padding:14px; }.public-photos { padding:18px 0; }.form-grid { grid-template-columns:1fr; }.photo-grid { grid-template-columns:repeat(2,minmax(0,1fr)); }.picture { height:120px; } }
</style>
