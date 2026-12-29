<template>
  <section class="archive-page">
    <header class="archive-header">
      <div><h1>{{ title }}</h1><p>{{ description }}</p></div>
      <el-button icon="el-icon-refresh" :loading="loading" @click="load">刷新</el-button>
    </header>
    <div class="archive-panel">
      <el-tabs v-if="mode === 'records'" v-model="kind" @tab-click="changeKind">
        <el-tab-pane v-for="item in recordKinds" :key="item.value" :name="item.value" :label="item.label"/>
      </el-tabs>
      <form class="filters" @submit.prevent="search">
        <el-input v-model.trim="keyword" maxlength="100" clearable placeholder="产品 / 农户 / 批次 / 基地 / 项目" prefix-icon="el-icon-search" />
        <el-select v-model="status" placeholder="全部状态" clearable @change="search">
          <el-option v-for="item in statuses" :key="item.value" :label="item.label" :value="item.value"/>
        </el-select>
        <el-button native-type="submit" type="primary">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </form>
      <el-alert v-if="error" :title="error" type="error" :closable="false" show-icon />
      <el-table :data="rows" v-loading="loading" :empty-text="error ? '暂无法读取数据' : '没有符合条件的记录'" style="width: 100%">
        <el-table-column v-if="kind !== 'PRODUCT'" prop="batchNo" label="批次编号" min-width="170"/>
        <el-table-column prop="productName" label="农产品" min-width="150"/>
        <el-table-column prop="farmerName" label="所属农户" min-width="130"/>
        <el-table-column v-if="kind !== 'PRODUCT'" prop="baseName" label="种植基地" min-width="150"/>
        <el-table-column prop="subject" :label="subjectLabel" min-width="155"/>
        <el-table-column prop="status" :label="kind === 'QUALITY' ? '检测结论' : kind === 'PRODUCT' ? '档案状态' : '批次状态'" width="110">
          <template slot-scope="scope"><el-tag size="small" :type="tagType(scope.row.status)">{{ statusLabel(scope.row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column :label="mode === 'records' ? '记录时间' : '创建时间'" min-width="155">
          <template slot-scope="scope">{{ dateText(scope.row.eventAt) }}</template>
        </el-table-column>
        <el-table-column label="详情" width="90" fixed="right">
          <template slot-scope="scope"><el-button type="text" @click="showDetail(scope.row)">查看</el-button></template>
        </el-table-column>
      </el-table>
      <div class="page-footer"><span>共 {{ error ? '—' : total }} 条</span>
        <el-pagination background layout="prev, pager, next" :current-page="page" :page-size="10" :total="total" :disabled="loading" @current-change="changePage"/>
      </div>
    </div>
    <el-dialog title="档案详情" :visible.sync="detailOpen" :width="dialogWidth" append-to-body>
      <dl v-if="selected" class="detail-grid">
        <dt>农产品</dt><dd>{{ selected.productName }}</dd>
        <dt>所属农户</dt><dd>{{ selected.farmerName || '未登记' }}</dd>
        <template v-if="kind !== 'PRODUCT'"><dt>批次编号</dt><dd>{{ selected.batchNo }}</dd><dt>种植基地</dt><dd>{{ selected.baseName }}</dd></template>
        <dt>{{ subjectLabel }}</dt><dd>{{ selected.subject || '未登记' }}</dd>
        <dt>状态</dt><dd>{{ statusLabel(selected.status) }}</dd>
        <dt>时间</dt><dd>{{ dateText(selected.eventAt) }}</dd>
        <dt>{{ kind === 'PRODUCT' ? '品种' : '记录说明' }}</dt><dd>{{ selected.detail || '未填写' }}</dd>
      </dl>
    </el-dialog>
  </section>
</template>
<script>
import { getAdminArchives } from '../api/adminArchives';
const RECORDS = [{value:'FARM',label:'农事记录'},{value:'HARVEST',label:'采收记录'},{value:'QUALITY',label:'质量检测'},{value:'CIRCULATION',label:'发布前流通'}];
const LABELS = { ENABLED:'启用', DISABLED:'停用', DRAFT:'草稿', SUBMITTED:'待审核', PUBLISHED:'已发布', REJECTED:'已驳回', PENDING:'待检测', PASS:'通过', FAIL:'不通过' };
export default {
  name:'AdminArchives',
  props:{mode:{type:String,required:true}},
  data(){return {kind:'BATCH',keyword:'',status:'',applied:{keyword:'',status:''},page:1,total:0,rows:[],loading:false,error:'',detailOpen:false,selected:null,recordKinds:RECORDS,windowWidth:window.innerWidth};},
  computed:{
    title(){return {products:'农产品档案',batches:'溯源批次',records:'生产与流通记录'}[this.mode];},
    description(){return {products:'查看各农户登记的产品档案。',batches:'查看所有状态的溯源批次，包括草稿。审核操作请进入批次审核与评分。',records:'按记录类型查询各批次的生产及发布前流通信息。'}[this.mode];},
    subjectLabel(){return {PRODUCT:'产品类别',BATCH:'溯源码',FARM:'农事项目',HARVEST:'采收数量',QUALITY:'检测项目',CIRCULATION:'流通事件'}[this.kind];},
    statuses(){return (this.kind==='PRODUCT'?['ENABLED','DISABLED']:this.kind==='QUALITY'?['PENDING','PASS','FAIL']:['DRAFT','SUBMITTED','PUBLISHED','REJECTED']).map(value=>({value,label:LABELS[value]}));},
    dialogWidth(){return this.windowWidth<600?'92%':'540px';}
  },
  watch:{'$route.fullPath'(){this.initialize();}},
  created(){this.requestId=0;this.initialize();},
  mounted(){window.addEventListener('resize',this.resize);},
  beforeDestroy(){this.requestId++;window.removeEventListener('resize',this.resize);},
  methods:{
    resize(){this.windowWidth=window.innerWidth;},
    initialize(){this.kind=this.mode==='products'?'PRODUCT':this.mode==='batches'?'BATCH':RECORDS.some(x=>x.value===this.$route.query.kind)?this.$route.query.kind:'FARM';this.reset();},
    changeKind(){this.requestId++;this.rows=[];this.total=0;this.loading=true;this.error='';this.status='';this.page=1;this.detailOpen=false;const kind=this.kind;if(this.$route.query.kind!==kind)this.$router.replace({path:'/manage/records',query:{kind}}).catch(()=>this.initialize());else return this.search();},
    search(){this.applied={keyword:this.keyword,status:this.status};this.page=1;return this.load();},
    reset(){this.keyword='';this.status='';return this.search();},
    changePage(page){if(this.loading||page===this.page)return;this.page=page;return this.load();},
    async load(){const id=++this.requestId;this.loading=true;this.error='';this.rows=[];this.detailOpen=false;this.selected=null;try{
      const {keyword,status}=this.applied;
      const data=await getAdminArchives(this.kind,keyword,status,this.page,10);
      if(id!==this.requestId)return;
      this.total=data.total;
      const last=Math.max(1,Math.ceil(this.total/10));
      if(this.page>last){this.page=last;return this.load();}
      this.rows=data.records;
    }catch(e){if(id===this.requestId){this.error=e.message||'读取失败';this.total=0;}}finally{if(id===this.requestId)this.loading=false;}},
    showDetail(row){this.selected=row;this.detailOpen=true;},
    statusLabel(value){return LABELS[value]||value||'未登记';},
    tagType(value){return ['ENABLED','PUBLISHED','PASS'].includes(value)?'success':['REJECTED','FAIL','DISABLED'].includes(value)?'danger':['SUBMITTED','PENDING'].includes(value)?'warning':'info';},
    dateText(value){return value?String(value).replace('T',' ').slice(0,16):'—';}
  }
};
</script>
<style scoped>
.archive-page{color:#294839}.archive-header{display:flex;align-items:center;justify-content:space-between;gap:12px;margin-bottom:22px}.archive-header h1{font-size:28px;margin:0 0 8px}.archive-header p{font-size:14px;color:#718776;margin:0}.archive-panel{background:white;border:1px solid #e2e9df;border-radius:12px;padding:20px;min-width:0}.filters{display:flex;flex-wrap:wrap;gap:10px;margin-bottom:16px}.filters .el-input{max-width:310px}.filters .el-select{width:150px}.page-footer{display:flex;align-items:center;justify-content:space-between;gap:12px;margin-top:18px;color:#6b8170;font-size:14px}.detail-grid{display:grid;grid-template-columns:100px minmax(0,1fr);gap:12px 16px}.detail-grid dt{color:#6d8171}.detail-grid dd{margin:0;overflow-wrap:anywhere;white-space:pre-wrap}@media(max-width:600px){.archive-header{align-items:flex-start}.archive-header h1{font-size:23px}.archive-panel{padding:12px}.filters .el-input{max-width:none}.page-footer{flex-wrap:wrap}.detail-grid{grid-template-columns:80px minmax(0,1fr)}}
</style>
