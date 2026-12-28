import test from 'node:test';
import assert from 'node:assert/strict';
import { safeReturnPath, protectedHome, checkManageAccess } from '../src/router/authGuard.js';

test('回跳仅接受当前角色的站内路径并保留查询参数', () => {
  assert.equal(safeReturnPath('/manage/records?batchId=12#details','ADMIN'),'/manage/records?batchId=12#details');
  assert.equal(safeReturnPath('/farmer/batches/2/records','FARMER'),'/farmer/batches/2/records');
  for (const path of ['https://example.org/manage','//example.org/manage','/manage/../farmer','/manage/%2e%2e/farmer','/manage/%2ffarmer','/manage\\..\\farmer','/manage-other','/farmer','/manage\n/abc', [' /manage']]) {
    assert.equal(safeReturnPath(path,'ADMIN'),'/manage');
  }
  assert.equal(safeReturnPath('/manage','GUEST'),null);
  assert.equal(protectedHome('/farmer-apply'),null);
});
test('路由守卫区分会话过期、网络异常和账号角色', async () => {
  const original=globalThis.fetch;
  const to={path:'/manage/records',fullPath:'/manage/records?batchId=5'};
  const guard=async()=>{let target;await checkManageAccess(to,{},x=>{target=x});return target;};
  try {
    globalThis.fetch=async()=>({status:200,ok:true,json:async()=>({code:200,data:{roleCode:'ADMIN'}})});
    assert.equal(await guard(),undefined);
    globalThis.fetch=async()=>({status:200,ok:true,json:async()=>({code:200,data:{roleCode:'FARMER'}})});
    assert.equal((await guard()).path,'/farmer');
    globalThis.fetch=async()=>({status:401,ok:false,json:async()=>({code:401})});
    assert.deepEqual((await guard()).query,{redirect:to.fullPath,reason:'session'});
    globalThis.fetch=async()=>{throw new Error('offline')};
    assert.equal((await guard()).query.reason,'unavailable');
  } finally {globalThis.fetch=original;}
});
