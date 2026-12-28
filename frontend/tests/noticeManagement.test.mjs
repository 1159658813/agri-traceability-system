import test from 'node:test';
import assert from 'node:assert/strict';
import { adminTitle, legacyAdminRoute } from '../src/utils/adminNavigation.js';
import { noticePayload, editableNotice } from '../src/utils/noticeManagement.js';
import { getAdminNotices, createNotice, updateNotice, publishNotice, withdrawNotice } from '../src/api/adminNotices.js';

test('公告管理为真实管理员导航',()=>{
  assert.equal(adminTitle('AdminNotices'),'公告管理');
  assert.equal(legacyAdminRoute('notices'),'/manage/notices');
});
test('仅草稿和已撤回允许修改',()=>{
  assert.equal(editableNotice({status:'DRAFT'}),true);
  assert.equal(editableNotice({status:'WITHDRAWN'}),true);
  assert.equal(editableNotice({status:'PUBLISHED'}),false);
});
test('公告表单校验并保留业务时区原值',()=>{
  const form={title:' 标题 ',content:' 正文 ',noticeType:'GENERAL',top:true,expiresAt:'2027-01-09T10:30'};
  assert.deepEqual(noticePayload(form),{title:'标题',content:'正文',noticeType:'GENERAL',top:true,expiresAt:'2027-01-09T10:30:00'});
  assert.equal(noticePayload({...form,expiresAt:''}).expiresAt,null);
  assert.throws(()=>noticePayload({...form,title:' '}),/标题/);
  assert.throws(()=>noticePayload({...form,noticeType:'__proto__'}),/类型/);
});
test('管理员公告 API 正确编码查询及 CSRF，状态操作无伪造身份',async()=>{
  const original=globalThis.fetch;
  const calls=[];
  globalThis.fetch=async(path,options)=>{calls.push({path,options});return {ok:true,json:async()=>({code:200,data:null})};};
  try {
    await getAdminNotices('DRAFT','GENERAL','农业&%',2,10);
    await createNotice({title:'标题'},'token');
    await updateNotice(1,{title:'标题'},'token');
    await publishNotice(1,'token');
    await withdrawNotice(1,'token');
    const params=new URL(calls[0].path,'http://local').searchParams;
    assert.equal(params.get('keyword'),'农业&%');
    assert.equal(params.get('pageNum'),'2');
    assert.ok(calls.every(c=>c.options.credentials==='same-origin'&&c.options.cache==='no-store'));
    assert.deepEqual(calls.slice(1).map(c=>c.options.method),['POST','PUT','POST','POST']);
    assert.ok(calls.slice(1).every(c=>c.options.headers['X-CSRF-Token']==='token'));
    assert.equal(calls[3].path,'/api/admin/notices/1/publish');
    assert.equal(calls[4].path,'/api/admin/notices/1/withdraw');
    assert.equal(calls[3].options.body,undefined);
    await assert.rejects(publishNotice(1,''),/登录校验/);
    assert.throws(()=>withdrawNotice('../1','token'),/编号/);
  } finally {globalThis.fetch=original;}
});
