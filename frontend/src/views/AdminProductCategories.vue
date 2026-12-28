<template>
  <section class="categories-page">
    <header class="page-heading">
      <div><h1>农产品分类</h1><p>维护农户登记产品时使用的分类字典。</p></div>
      <el-button icon="el-icon-refresh" :loading="loading" :disabled="saving" @click="load">刷新</el-button>
    </header>
    <section class="panel">
      <h2>新增分类</h2>
      <form class="add-form" @submit.prevent="save">
        <label>分类名称
          <el-input v-model.trim="form.categoryName" maxlength="60" placeholder="请输入分类名称" :disabled="saving" />
        </label>
        <label>排序值
          <el-input-number v-model="form.sortOrder" :min="0" :max="9999" :precision="0" :disabled="saving" />
        </label>
        <el-button type="primary" native-type="submit" :loading="saving" :disabled="loading || saving">新增</el-button>
      </form>
      <p v-if="saveError" class="error" role="alert">{{ saveError }}</p>
      <p v-if="success" class="success" role="status">{{ success }}</p>
      <p class="note">新增分类即可用于农户产品登记；数值越小，排序越靠前。</p>
    </section>
    <section class="panel">
      <div class="list-head">
        <h2>分类字典 <small>共 {{ rows.length }} 项</small></h2>
        <el-input v-model.trim="keyword" clearable placeholder="搜索分类" prefix-icon="el-icon-search" />
      </div>
      <p v-if="loadError" class="error" role="alert">{{ loadError }}</p>
      <el-table :data="visibleRows" v-loading="loading" :empty-text="loadError ? '暂无法读取分类' : '暂无符合条件的分类'" style="width:100%">
        <el-table-column prop="categoryName" label="分类名称" min-width="155" />
        <el-table-column prop="sortOrder" label="排序" width="90" />
        <el-table-column prop="productCount" label="关联产品数" width="125" />
        <el-table-column label="状态" width="100">
          <template slot-scope="scope"><el-tag :type="scope.row.status === 1 ? 'success' : 'info'" size="small">{{ scope.row.status === 1 ? '启用' : '停用' }}</el-tag></template>
        </el-table-column>
      </el-table>
      <p class="note">已有分类关联产品和历史溯源档案，当前不提供删除、停用或合并操作。</p>
    </section>
  </section>
</template>

<script>
import { getProductCategories, createProductCategory } from '../api/adminProductCategories';
export default {
  name:'AdminProductCategories',
  data(){return {rows:[],keyword:'',form:{categoryName:'',sortOrder:500},loading:false,saving:false,loadError:'',saveError:'',success:'',serial:0};},
  computed:{
    visibleRows(){return this.rows.filter(row=>row.categoryName.toLowerCase().includes(this.keyword.toLowerCase()));}
  },
  mounted(){this.load();},
  beforeDestroy(){this.serial++;},
  methods:{
    async load(){
      const id=++this.serial;
      this.loading=true;this.loadError='';
      try{const rows=await getProductCategories();if(id===this.serial)this.rows=rows;}
      catch(error){if(id===this.serial){this.rows=[];this.loadError=error.message||'读取分类失败';}}
      finally{if(id===this.serial)this.loading=false;}
    },
    async save(){
      if(this.saving||this.loading)return;
      this.saveError='';this.success='';
      const name=this.form.categoryName.trim();
      if(!name){this.saveError='请填写分类名称';return;}
      this.saving=true;
      try{
        await createProductCategory({categoryName:name,sortOrder:this.form.sortOrder});
        this.form={categoryName:'',sortOrder:500};
        this.keyword='';
        this.success='分类已新增';
        await this.load();
      }catch(error){this.saveError=error.message||'新增分类失败';}
      finally{this.saving=false;}
    }
  }
};
</script>

<style scoped>
.categories-page{color:#294839}.page-heading,.list-head{display:flex;align-items:center;justify-content:space-between;gap:12px;flex-wrap:wrap}.page-heading{margin-bottom:22px}.page-heading h1{margin:0 0 8px;font-size:28px}.page-heading p,.note{font-size:14px;color:#718776;line-height:1.7;margin:0}.panel{background:#fff;border:1px solid #e2e9df;border-radius:12px;padding:20px;margin-bottom:20px;min-width:0}.panel h2{font-size:18px;margin:0 0 16px}.list-head h2{margin:0}.list-head{margin-bottom:16px}.list-head .el-input{max-width:260px}.add-form{display:flex;align-items:flex-end;gap:12px;flex-wrap:wrap}.add-form label{display:grid;gap:8px;font-size:13px;color:#516e59}.add-form label:first-child{flex:1;max-width:360px;min-width:180px}.note{margin:14px 0 0;font-size:13px}.list-head small{font-size:13px;color:#718776;font-weight:400}.error,.success{padding:10px 12px;border-radius:7px;font-size:14px}.error{background:#fff0ee;color:#a13c34}.success{background:#e7f1e7;color:#32694c}@media(max-width:520px){.panel{padding:14px}.add-form label:first-child{max-width:none;min-width:100%}.list-head .el-input{max-width:none}}
</style>
