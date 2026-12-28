import test from 'node:test';
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {getProductCategories,createProductCategory} from '../src/api/adminProductCategories.js';
import {adminTitle,ADMIN_GROUPS} from '../src/utils/adminNavigation.js';

test('分类管理有明确独立入口',()=>{
  assert.equal(adminTitle('AdminProductCategories'),'农产品分类');
  assert.ok(ADMIN_GROUPS.flatMap(g=>g.items).some(i=>i.path==='/manage/product-categories'));
});
test('管理员新增正式分类使用真实会话及CSRF，不发送身份字段',async()=>{
  const original=globalThis.fetch;
  const calls=[];
  globalThis.fetch=async(url,options)=>{
    calls.push({url,options});
    return {status:200,ok:true,json:async()=>({code:200,data:url==='/api/auth/me'?{roleCode:'ADMIN',csrfToken:'token'}:options.method==='POST'?null:[{id:1,categoryName:'谷物类'}]})};
  };
  try{
    assert.deepEqual(await getProductCategories(),[{id:1,categoryName:'谷物类'}]);
    await createProductCategory({categoryName:'食用菌类',sortOrder:240,ownerId:999});
    assert.equal(calls.length,3);
    const {url,options}=calls[2];
    assert.equal(url,'/api/admin/product-categories');
    assert.equal(options.headers['X-CSRF-Token'],'token');
    assert.equal(options.credentials,'same-origin');
    assert.deepEqual(JSON.parse(options.body),{categoryName:'食用菌类',sortOrder:240});
  }finally{globalThis.fetch=original;}
});
test('非管理员不能由API模块发送新增请求',async()=>{
  const original=globalThis.fetch;
  let calls=0;
  globalThis.fetch=async()=>{calls++;return {ok:true,status:200,json:async()=>({code:200,data:{roleCode:'FARMER',csrfToken:'token'}})};};
  try{await assert.rejects(createProductCategory({categoryName:'食用菌类',sortOrder:240}),/权限/);assert.equal(calls,1);}
  finally{globalThis.fetch=original;}
});
test('正式字典30项并包含原四类及主要种植产品，迁移不删除或重关联产品',()=>{
  const sql=readFileSync(new URL('../../sql/09_formal_product_categories.sql',import.meta.url),'utf8');
  const names=[...sql.matchAll(/SELECT '([^']+)'(?: AS category_name)?, \d+/g)].map(m=>m[1]);
  assert.equal(names.length,30);
  assert.equal(new Set(names).size,30);
  for(const name of ['浆果类','柑橘类','仁果类','茶叶类','谷物类','豆类','油料类','叶菜类','食用菌类','其他种植农产品'])
    assert.ok(names.includes(name));
  assert.ok(sql.includes('ROLLBACK')&&sql.includes('SIGNAL SQLSTATE')&&sql.includes('WHERE NOT EXISTS'));
  assert.doesNotMatch(sql,/DELETE\s+FROM|UPDATE\s+agri_product|TRUNCATE|FOREIGN_KEY_CHECKS/i);
});
