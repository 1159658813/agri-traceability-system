import test from 'node:test';
import assert from 'node:assert/strict';
import { ADMIN_GROUPS, adminTitle, legacyAdminRoute } from '../src/utils/adminNavigation.js';
import { getAdminArchives } from '../src/api/adminArchives.js';

test('所有导航均为真实路由，审核入口高亮名称一致',()=>{
  const items=ADMIN_GROUPS.flatMap(x=>x.items);
  assert.equal(new Set(items.map(x=>x.name)).size,items.length);
  assert.ok(items.every(x=>x.path.startsWith('/manage')&&!x.path.includes('/module/')));
  assert.equal(adminTitle('AdminBatchReviews'),'批次审核与评分');
  assert.equal(adminTitle('FarmerApplications'),'农户入驻审核');
});
test('旧占位链接重定向对应档案或审核页面',()=>{
  assert.equal(legacyAdminRoute('products'),'/manage/products');
  assert.equal(legacyAdminRoute('completeness'),'/manage/batch-reviews');
  assert.deepEqual(legacyAdminRoute('quality'),{path:'/manage/records',query:{kind:'QUALITY'}});
  assert.equal(legacyAdminRoute('unknown'),'/manage');
  assert.equal(legacyAdminRoute('__proto__'),'/manage');
});
test('档案 API 使用编码后的参数和同源只读会话',async()=>{
  const original=globalThis.fetch;
  globalThis.fetch=async(url,options)=>{
    const q=new URL(url,'http://local').searchParams;
    assert.equal(q.get('keyword'),'草莓&%');
    assert.equal(q.get('kind'),'BATCH');
    assert.equal(q.get('pageNum'),'2');
    assert.equal(options.credentials,'same-origin');
    assert.equal(options.cache,'no-store');
    return {ok:true,json:async()=>({code:200,data:{total:0,records:[]}})};
  };
  try {assert.deepEqual(await getAdminArchives('BATCH','草莓&%','DRAFT',2,10),{total:0,records:[]});}
  finally {globalThis.fetch=original;}
});
test('未知类型和未授权响应拒绝',async()=>{
  const original=globalThis.fetch;
  globalThis.fetch=async()=>({ok:false,json:async()=>({code:403,message:'无权访问'})});
  try{await assert.rejects(getAdminArchives('BOGUS'),/档案类型/);await assert.rejects(getAdminArchives('QUALITY'),/无权访问/);}
  finally {globalThis.fetch=original;}
});
