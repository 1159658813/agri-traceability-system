import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';

// Exercise actual Vue component list methods with controlled API responses.
function component(name, apiName, api) {
  const source = readFileSync(new URL('../src/views/' + name + '.vue', import.meta.url), 'utf8');
  const script = source.match(/<script>([\s\S]*?)<\/script>/)[1]
    .replace(/^import .*;\s*$/gm, '').replace('export default', 'return');
  const options = new Function(apiName, 'window', 'LOGISTICS_TYPES', script)(
    api, { innerWidth: 1200, removeEventListener() {} }, []);
  const vm = options.data();
  vm.requestId = 0;
  for (const [key, method] of Object.entries(options.methods)) vm[key] = method.bind(vm);
  if (options.computed.pages) Object.defineProperty(vm, 'pages', { get: options.computed.pages.bind(vm) });
  return { vm, options };
}

const basePage = (records, total) => ({ data: { data: { records, total } } });
test('种植基地：旧请求成功不得覆盖新页数据，旧请求失败不得清空新数据', async () => {
  const calls = [];
  const { vm } = component('Bases', 'getBasePage',
    () => new Promise((resolve, reject) => calls.push({ resolve, reject })));
  const old = vm.load();
  vm.pageNum = 2;
  const newer = vm.load();
  calls[1].resolve(basePage([{ id: 2 }], 20));
  await newer;
  calls[0].resolve(basePage([{ id: 1 }], 20));
  await old;
  assert.deepEqual(vm.records, [{ id: 2 }]);
  const stale = vm.load();
  const latest = vm.load();
  calls[3].resolve(basePage([{ id: 3 }], 20));
  await latest;
  calls[2].reject(new Error('旧请求失败'));
  await stale;
  assert.deepEqual(vm.records, [{ id: 3 }]);
  assert.equal(vm.error, '');
});
test('种植基地：页面销毁后忽略尚未返回的请求', async () => {
  let resolve;
  const { vm, options } = component('Bases', 'getBasePage', () => new Promise(r => { resolve = r; }));
  const pending = vm.load();
  options.beforeDestroy.call(vm);
  resolve(basePage([{ id: 1 }], 1));
  await pending;
  assert.deepEqual(vm.records, []);
});
test('档案监管：未提交搜索词不能改变翻页和刷新使用的已应用条件', async () => {
  const calls = [];
  const { vm } = component('AdminArchives', 'getAdminArchives', async (...args) => {
    calls.push(args);
    return { records: [{ id: 1 }], total: 30 };
  });
  vm.kind = 'PRODUCT';
  vm.keyword = '苹果';
  vm.status = 'ENABLED';
  await vm.search();
  vm.keyword = '梨';
  await vm.changePage(2);
  await vm.load();
  assert.deepEqual(calls.map(x => [x[1], x[2], x[3]]), [
    ['苹果', 'ENABLED', 1], ['苹果', 'ENABLED', 2], ['苹果', 'ENABLED', 2]
  ]);
  await vm.search();
  assert.deepEqual(calls.at(-1).slice(1, 4), ['梨', 'ENABLED', 1]);
  await vm.reset();
  assert.deepEqual(calls.at(-1).slice(1, 4), ['', '', 1]);
});
for (const [name, apiName, pageField, rowField, pageIndex] of [
  ['Bases', 'getBasePage', 'pageNum', 'records', 0],
  ['AdminArchives', 'getAdminArchives', 'page', 'rows', 3],
  ['AdminLogistics', 'getAdminLogistics', 'pageNum', 'records', 1]
]) {
  test(name + '：末页失效时自动回退，避免有数据却显示空列表', async () => {
    const pages = [];
    const { vm } = component(name, apiName, async (...args) => {
      const page = args[pageIndex];
      pages.push(page);
      const records = page === 1 ? [{ id: 1 }] : [];
      return name === 'Bases' ? basePage(records, 1) : { records, total: 1 };
    });
    vm[pageField] = 3;
    await vm.load();
    assert.deepEqual(pages, [3, 1]);
    assert.equal(vm[pageField], 1);
    assert.deepEqual(vm[rowField], [{ id: 1 }]);
    assert.equal(vm.total, 1);
    assert.equal(vm.loading, false);
  });
}
