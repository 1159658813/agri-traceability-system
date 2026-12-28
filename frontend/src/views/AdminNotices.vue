<template>
  <section class="notice-page">
    <div class="page-heading">
      <div><h1>公告管理</h1><p>维护公众门户的通知、平台说明及维护公告。</p></div>
      <button class="primary" type="button" :disabled="saving" @click="openEditor()">新增公告</button>
    </div>
    <div class="panel">
      <form class="filters" @submit.prevent="search">
        <label>标题<input v-model.trim="keyword" maxlength="100" placeholder="搜索公告标题" /></label>
        <label>公告类型<select v-model="type"><option value="">全部类型</option><option v-for="(name,key) in types" :key="key" :value="key">{{name}}</option></select></label>
        <label>状态<select v-model="status"><option value="">全部状态</option><option v-for="(name,key) in statuses" :key="key" :value="key">{{name}}</option></select></label>
        <button class="primary" type="submit" :disabled="saving">查询</button>
        <button type="button" @click="reset" :disabled="saving">重置</button>
      </form>
      <p v-if="error" role="alert" class="error">{{error}}</p>
      <p v-if="message" role="status" class="success">{{message}}</p>
      <div v-loading="loading" class="table-wrap">
        <table>
          <thead><tr><th>公告标题</th><th>类型</th><th>状态 / 可见性</th><th>首次发布时间</th><th>有效期至</th><th>操作</th></tr></thead>
          <tbody>
            <tr v-for="row in rows" :key="row.id">
              <td class="title-cell"><span v-if="row.top" class="tag pin">置顶</span><button class="link title-link" type="button" @click="openDetail(row)">{{row.title}}</button><small>更新于 {{dateText(row.updatedAt)}}</small></td>
              <td>{{types[row.noticeType] || '—'}}</td>
              <td><span class="tag" :class="row.status.toLowerCase()">{{statuses[row.status]}}</span><small>{{visibility[row.visibility] || '—'}}</small></td>
              <td>{{dateText(row.publishedAt)}}</td>
              <td>{{row.expiresAt ? dateText(row.expiresAt) : '长期有效'}}</td>
              <td class="actions">
                <button class="link" type="button" :disabled="saving" @click="openDetail(row)">查看</button>
                <template v-if="canEdit(row)">
                  <button class="link" type="button" :disabled="saving" @click="openEditor(row)">编辑</button>
                  <button class="link publish" type="button" :disabled="saving" @click="changeStatus(row,'publish')">{{row.status === 'WITHDRAWN' ? '重新发布' : '发布'}}</button>
                </template>
                <button v-else-if="row.status === 'PUBLISHED'" class="link danger" type="button" :disabled="saving" @click="changeStatus(row,'withdraw')">撤回</button>
              </td>
            </tr>
            <tr v-if="!rows.length && !loading"><td colspan="6" class="empty">{{error ? '暂时无法读取公告' : '暂无符合条件的公告'}}</td></tr>
          </tbody>
        </table>
      </div>
      <div class="pager"><span>共 {{total}} 条</span><el-pagination background layout="prev, pager, next" :total="total" :page-size="pageSize" :current-page="page" @current-change="turnPage"/></div>
    </div>

    <div v-if="editing" class="overlay" @click.self="closeEditor">
      <div class="dialog" role="dialog" aria-modal="true" aria-labelledby="notice-edit-heading">
        <header><h2 id="notice-edit-heading">{{editId ? '编辑公告' : '新增公告'}}</h2><button type="button" :disabled="saving" @click="closeEditor">关闭</button></header>
        <form @submit.prevent="save">
          <label>公告标题<input v-model="form.title" required maxlength="150" placeholder="请输入公告标题" /></label>
          <div class="form-grid">
            <label>公告类型<select v-model="form.noticeType" required><option v-for="(name,key) in types" :key="key" :value="key">{{name}}</option></select></label>
            <label>有效期至（选填）<input type="datetime-local" v-model="form.expiresAt" step="1" /><small>使用系统业务时间，留空表示长期有效。</small></label>
          </div>
          <label>公告正文<textarea required v-model="form.content" rows="8" maxlength="10000" placeholder="填写对外公开的公告内容"></textarea><small>{{form.content.length}} / 10000</small></label>
          <label class="checkbox"><input type="checkbox" v-model="form.top" />在公众公告列表中置顶</label>
          <p v-if="formError" role="alert" class="error">{{formError}}</p>
          <footer><button type="button" :disabled="saving" @click="closeEditor">取消</button><button class="primary" type="submit" :disabled="saving">{{saving ? '正在保存…' : editId ? '保存修改' : '保存草稿'}}</button></footer>
        </form>
      </div>
    </div>
    <div v-if="detail" class="overlay" @click.self="detail=null">
      <div class="dialog" role="dialog" aria-modal="true" aria-labelledby="notice-detail-heading">
        <header><h2 id="notice-detail-heading">公告详情</h2><button type="button" @click="detail=null">关闭</button></header>
        <h3 class="detail-title">{{detail.title}}</h3>
        <p class="detail-meta">{{types[detail.noticeType]}} · {{statuses[detail.status]}} · {{visibility[detail.visibility]}}</p>
        <p class="detail-meta">首次发布：{{dateText(detail.publishedAt)}}　有效期：{{detail.expiresAt ? dateText(detail.expiresAt) : '长期有效'}}</p>
        <div class="detail-body">{{detail.content}}</div>
        <footer><span class="detail-meta">创建：管理员 #{{detail.createdBy}}　最近修改：管理员 #{{detail.updatedBy || detail.createdBy}}</span><button type="button" @click="detail=null">关闭</button></footer>
      </div>
    </div>
  </section>
</template>

<script>
import { currentUser } from '../api/auth';
import { getAdminNotices, createNotice, updateNotice, publishNotice, withdrawNotice } from '../api/adminNotices';
import { NOTICE_TYPES, NOTICE_STATUSES, NOTICE_VISIBILITY, editableNotice, noticePayload } from '../utils/noticeManagement';

const emptyForm = () => ({ title:'', content:'', noticeType:'GENERAL', top:false, expiresAt:'' });
export default {
  name: 'AdminNotices',
  data() { return {
    types:NOTICE_TYPES, statuses:NOTICE_STATUSES, visibility:NOTICE_VISIBILITY,
    status:'', type:'', keyword:'', applied:{status:'',type:'',keyword:''}, page:1, pageSize:10,
    rows:[], total:0, loading:false, saving:false, requestId:0, active:true,
    error:'', message:'', editing:false, editId:null, form:emptyForm(), formError:'', detail:null
  }; },
  mounted() { this.load(); },
  beforeDestroy() { this.active=false; this.requestId++; },
  methods: {
    canEdit:editableNotice,
    dateText(v) { return v ? String(v).replace('T',' ').slice(0,16) : '—'; },
    search() { this.applied={status:this.status,type:this.type,keyword:this.keyword}; this.page=1; this.message=''; this.load(); },
    reset() { this.status=''; this.type=''; this.keyword=''; this.search(); },
    turnPage(page) { this.page=page; this.message=''; this.load(); },
    async load() {
      const id=++this.requestId;
      this.loading=true; this.error='';
      try {
        const {status,type,keyword}=this.applied;
        const data=await getAdminNotices(status,type,keyword,this.page,this.pageSize);
        if (id!==this.requestId || !this.active) return;
        this.rows=data.records; this.total=data.total;
        const last=Math.max(1,Math.ceil(this.total/this.pageSize));
        if (this.page>last) { this.page=last; return this.load(); }
      } catch(e) {
        if (id===this.requestId && this.active) {this.rows=[]; this.total=0; this.error=e.message || '公告读取失败';}
      } finally { if (id===this.requestId && this.active) this.loading=false; }
    },
    openDetail(row) { this.detail=row; },
    openEditor(row) {
      if (row && !this.canEdit(row)) return;
      this.editId=row ? row.id : null;
      this.form=row ? {title:row.title,content:row.content,noticeType:row.noticeType,top:row.top,
        expiresAt:row.expiresAt ? String(row.expiresAt).slice(0,19) : ''} : emptyForm();
      this.formError=''; this.editing=true;
    },
    closeEditor() { if (!this.saving) this.editing=false; },
    async token() {
      const user=await currentUser();
      if (user.roleCode!=='ADMIN' || !user.csrfToken) throw new Error('请使用管理员账号登录');
      return user.csrfToken;
    },
    async save() {
      if (this.saving) return;
      this.formError=''; this.message=''; this.saving=true;
      try {
        const payload=noticePayload(this.form);
        const token=await this.token();
        if (this.editId) await updateNotice(this.editId,payload,token);
        else await createNotice(payload,token);
        if (!this.active) return;
        this.message=this.editId ? '公告修改已保存' : '公告草稿已保存，可在列表中发布';
        if (!this.editId) { this.status='DRAFT'; this.type=''; this.keyword=''; this.applied={status:'DRAFT',type:'',keyword:''}; }
        this.editing=false; this.page=1; await this.load();
      } catch(e) { if (this.active) this.formError=e.message || '公告保存失败'; }
      finally { this.saving=false; }
    },
    async changeStatus(row,action) {
      if (this.saving || (action==='publish' && !this.canEdit(row)) || (action==='withdraw' && row.status!=='PUBLISHED')) return;
      if (!window.confirm(action==='publish' ? '确认将此公告发布到公众门户？' : '确认撤回此公告？公众将无法继续访问该公告。')) return;
      this.saving=true; this.error=''; this.message='';
      try {
        const token=await this.token();
        if (action==='publish') await publishNotice(row.id,token); else await withdrawNotice(row.id,token);
        if (!this.active) return;
        this.message=action==='publish' ? '公告已发布' : '公告已撤回';
        await this.load();
      } catch(e) { if (this.active) this.error=e.message || '公告状态更新失败'; }
      finally { this.saving=false; }
    }
  }
};
</script>

<style scoped>
.notice-page{color:#284738}.page-heading{display:flex;align-items:center;justify-content:space-between;gap:16px;margin-bottom:22px}.page-heading h1{font-size:27px;margin:0 0 8px}.page-heading p{margin:0;color:#738777;font-size:14px}.panel{background:#fff;border:1px solid #e1e9df;border-radius:13px;padding:22px}.filters{display:flex;align-items:flex-end;gap:12px;flex-wrap:wrap;margin-bottom:20px}.filters label{min-width:132px;flex:1}.filters label:first-child{min-width:190px;flex:2}label{display:flex;flex-direction:column;gap:6px;font-size:14px;font-weight:600}input,select,textarea{font:inherit;box-sizing:border-box;width:100%;border:1px solid #d4e1d3;border-radius:7px;padding:10px;color:#294c39;background:white;font-weight:400}textarea{resize:vertical;line-height:1.65}button{font:inherit;cursor:pointer;border:1px solid #d4e1d3;border-radius:7px;padding:9px 13px;background:#fff;color:#365c45;white-space:nowrap}button:disabled{opacity:.55;cursor:not-allowed}.primary{background:#2d634b;border-color:#2d634b;color:#fff}.table-wrap{overflow:auto;min-height:100px}table{width:100%;border-collapse:collapse;text-align:left;font-size:14px;min-width:780px}th{background:#f3f6ef;color:#607867;padding:13px 12px;font-weight:650}td{border-bottom:1px solid #e8eee5;padding:15px 12px;vertical-align:top}td small{display:block;color:#7c8f80;margin-top:5px;font-size:12px;white-space:nowrap}.title-cell{max-width:280px;min-width:145px}.link{border:0;padding:3px 6px;background:none;color:#39734f}.title-link{white-space:normal;text-align:left;overflow-wrap:anywhere;font-weight:650;padding-left:0}.actions{white-space:nowrap}.danger{color:#9b4e40}.tag{display:inline-block;border-radius:5px;background:#eef1e9;color:#697b6a;padding:3px 7px;font-size:12px;margin-right:5px}.published,.pin{background:#e0efe3;color:#39704b}.withdrawn{background:#f3e8de;color:#a16e42}.empty{text-align:center;color:#849487;padding:48px 10px}.pager{display:flex;align-items:center;justify-content:flex-end;gap:12px;margin-top:18px;color:#718575;font-size:13px}.error,.success{padding:10px 12px;border-radius:7px;font-size:14px;background:#fff0ec;color:#9b4e40}.success{background:#e9f4e9;color:#32654a}.overlay{position:fixed;inset:0;background:rgba(24,43,32,.45);display:flex;align-items:center;justify-content:center;padding:18px;z-index:1000}.dialog{background:#fff;max-width:690px;width:100%;max-height:calc(100vh - 36px);overflow:auto;border-radius:12px;padding:24px;box-sizing:border-box;box-shadow:0 15px 60px #173c2728}.dialog header,.dialog footer{display:flex;align-items:center;justify-content:space-between;gap:12px}.dialog h2{font-size:21px;margin:0}.dialog form{display:grid;gap:16px;margin-top:22px}.form-grid{display:grid;grid-template-columns:1fr 1fr;gap:12px}.dialog small,.detail-meta{font-size:12px;color:#75897b;font-weight:400}.checkbox{display:flex;flex-direction:row;align-items:center}.checkbox input{width:auto}.dialog footer{justify-content:flex-end;margin-top:10px}.detail-title{overflow-wrap:anywhere;font-size:23px}.detail-body{white-space:pre-wrap;overflow-wrap:anywhere;line-height:1.8;padding:16px 0;border-block:1px solid #e6eee5}.detail-meta{line-height:1.6}.detail-meta+button{margin-left:auto}@media(max-width:620px){.panel{padding:14px}.form-grid{grid-template-columns:1fr}.page-heading h1{font-size:23px}.page-heading{align-items:flex-start}.dialog{padding:18px}.pager{flex-wrap:wrap}}
</style>
