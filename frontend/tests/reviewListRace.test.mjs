import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';

// Execute the actual component's isolated list methods with injected API stubs.
// Vue rendering and browser interaction are covered separately by manual acceptance.
function component(name, apiName, api) {
  const source = readFileSync(new URL('../src/views/' + name + '.vue', import.meta.url), 'utf8');
  const script = source.match(/<script>([\s\S]*?)<\/script>/)[1]
    .replace(/^import .*;\s*$/gm, '').replace('export default', 'return');
  const options = new Function(apiName, 'AdminBatchHistory', 'TracePhotoPanel', script)(api, {}, {});
  const vm = options.data();
  for (const [key, method] of Object.entries(options.methods)) vm[key] = method.bind(vm);
  Object.defineProperty(vm, 'pages', {get:options.computed.pages.bind(vm)});
  return vm;
}
for (const [name,apiName] of [['AdminBatchReview','getAdminBatches'],['FarmerReview','getApplications']]) {
  test(name + '：旧列表请求不能覆盖新状态或错误信息', async () => {
    const calls=[];
    const vm=component(name,apiName,()=>new Promise((resolve,reject)=>calls.push({resolve,reject})));
    const old=vm.load();
    vm.status='ALL';
    const newer=vm.load();
    calls[1].resolve({records:[{id:2}],total:1});
    await newer;
    calls[0].resolve({records:[{id:1}],total:12});
    await old;
    assert.deepEqual(vm.records,[{id:2}]);
    assert.equal(vm.total,1);
    assert.equal(vm.loading,false);
    assert.equal(vm.error,'');
  });
  test(name + '：末页记录减少时回退至有效页', async () => {
    const pages=[];
    const vm=component(name,apiName,async(status,page)=>{pages.push(page);return {records:page===1?[{id:1}]:[],total:1};});
    vm.pageNum=2;
    vm.editingId=123;
    await vm.load();
    assert.deepEqual(pages,[2,1]);
    assert.equal(vm.pageNum,1);
    assert.equal(vm.editingId,null);
    assert.deepEqual(vm.records,[{id:1}]);
  });
}
