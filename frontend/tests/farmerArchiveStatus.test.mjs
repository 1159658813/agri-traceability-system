import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';

// Exercise actual component methods with controlled asynchronous API responses.
function component(name, api) {
  const source = readFileSync(new URL('../src/views/' + name + '.vue', import.meta.url), 'utf8');
  const script = source.match(/<script>([\s\S]*?)<\/script>/)[1]
    .replace(/^import\s+[\s\S]*?\sfrom\s+['"][^'"]+['"];\s*$/gm, '')
    .replace('export default', 'return');
  const areaList = { province_list: {}, city_list: {}, county_list: {} };
  const opts = new Function('areaList', 'window', 'setFarmerBaseStatus', 'setFarmerProductStatus', script)(
    areaList, { confirm: () => true }, api, api);
  const vm = opts.data();
  for (const [key, method] of Object.entries(opts.methods)) vm[key] = method.bind(vm);
  vm.loading = false;
  vm.load = async () => {};
  return { vm, source };
}
test('已停用基地不能打开编辑表单，但有效基地仍可正常编辑', () => {
  const {vm, source} = component('FarmerBases', async () => {});
  const base = {id: 1, baseName: '基地', status: 0};
  vm.openEdit(base);
  assert.equal(vm.editing, false);
  assert.match(source, /:disabled="[^"]*base\.status !== 1[^"]*" @click="openEdit\(base\)"/);
  vm.openEdit({...base, status: 1});
  assert.equal(vm.editing, true);
  assert.equal(vm.editId, 1);
});
for (const name of ['FarmerBases', 'FarmerProducts']) {
  test(name + '：状态变更进行中禁止重复提交，完成后恢复', async () => {
    const requests = [];
    const {vm} = component(name, (...args) => new Promise(resolve => requests.push({args, resolve})));
    const item = {id: 1, status: 1, baseName: '基地', productName: '产品'};
    const first = vm.switchStatus(item);
    const repeat = vm.switchStatus(item);
    const count = requests.length;
    // Resolve even the unexpected request on the original implementation.
    requests.forEach(r => r.resolve());
    await Promise.all([first, repeat]);
    assert.equal(count, 1);
    assert.deepEqual(requests[0].args, [1, 0]);
    assert.equal(vm.statusChanging, false);
    const next = vm.switchStatus({...item, status: 0});
    requests[1].resolve();
    await next;
    assert.deepEqual(requests[1].args, [1, 1]);
  });
  test(name + '：接口失败显示错误并释放操作锁', async () => {
    const {vm} = component(name, async () => { throw new Error('网络失败'); });
    await vm.switchStatus({id: 1, status: 1, baseName: '基地', productName: '产品'});
    assert.equal(vm.error, '网络失败');
    assert.equal(vm.statusChanging, false);
  });
}
