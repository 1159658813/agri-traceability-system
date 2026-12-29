import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { normalizeTraceCode } from '../src/utils/farmerScan.js';

function component(name, deps, route = { path: '/search', query: {} }) {
  const source = readFileSync(new URL('../src/views/public/' + name + '.vue', import.meta.url), 'utf8');
  const script = source.match(/<script>([\s\S]*?)<\/script>/)[1]
    .replace(/^import .*;\s*$/gm, '').replace(/echarts\.use\(\[[\s\S]*?\]\);/, '')
    .replace('export default', 'return');
  const options = new Function(...Object.keys(deps), script)(...Object.values(deps));
  const vm = { $route: route, $nextTick: callback => callback() };
  Object.assign(vm, options.data.call(vm));
  for (const [key, method] of Object.entries(options.methods)) vm[key] = method.bind(vm);
  return { vm, options };
}

test('公众手工查询后地址栏同步新溯源码，回退恢复上一批次', async () => {
  const requests = [];
  const { vm, options } = component('Search', {
    TracePhotoPanel: {}, normalizeTraceCode,
    getPublicTrace: async code => { requests.push(code); return { traceCode: code }; }
  }, { path: '/search', query: { code: 'BATCH-A' } });
  let routeLoad;
  vm.$router = { async push(target) {
    vm.$route = target;
    routeLoad = options.watch['$route.query.code'].call(vm, target.query.code);
  } };
  await vm.submit();
  vm.code = 'BATCH-B';
  await vm.submit();
  await routeLoad;
  assert.equal(vm.$route.query.code, 'BATCH-B');
  assert.equal(vm.result.traceCode, 'BATCH-B');
  assert.deepEqual(requests, ['BATCH-A', 'BATCH-B']);
  // Simulate browser back from B to A.
  vm.$route = { path: '/search', query: { code: 'BATCH-A' } };
  await options.watch['$route.query.code'].call(vm, 'BATCH-A');
  // Existing watcher or new watcher may start a promise immediately.
  await new Promise(setImmediate);
  assert.equal(vm.code, 'BATCH-A');
  assert.equal(vm.result.traceCode, 'BATCH-A');
});

function publicHome(getNotices, getOverview = async () => ({ publishedBatches: 1 })) {
  const { vm, options } = component('Home', {
    window: { removeEventListener() {} }, getOverview,
    getTrend: async () => [], getCategories: async () => [], getNotices
  });
  vm.renderCharts = () => {};
  return { vm, options };
}
test('公众首页旧公告响应不能覆盖最近一次刷新结果', async () => {
  const pending = [];
  const { vm } = publicHome(() => new Promise(resolve => pending.push(resolve)));
  const old = vm.load();
  await new Promise(setImmediate);
  const latest = vm.load();
  await new Promise(setImmediate);
  pending[1]([{ id: 2 }]);
  await latest;
  pending[0]([{ id: 1 }]);
  await old;
  assert.deepEqual(vm.notices, [{ id: 2 }]);
  assert.equal(vm.loading, false);
});
test('公众首页旧统计失败不能清空最新统计结果', async () => {
  const pending = [];
  const { vm } = publicHome(async () => [], () => new Promise((resolve, reject) => pending.push({ resolve, reject })));
  const old = vm.load();
  const latest = vm.load();
  pending[1].resolve({ publishedBatches: 30 });
  await latest;
  pending[0].reject(new Error('旧请求失败'));
  await old;
  assert.equal(vm.hasOverview, true);
  assert.equal(vm.overview.publishedBatches, 30);
  assert.equal(vm.error, '');
});
test('离开公众首页后，迟到的请求不能重新创建图表或改写页面', async () => {
  let resolve;
  let rendered = 0;
  const { vm, options } = publicHome(async () => [], () => new Promise(r => { resolve = r; }));
  vm.renderCharts = () => { rendered++; };
  const pending = vm.load();
  options.beforeDestroy.call(vm);
  resolve({ publishedBatches: 30 });
  await pending;
  assert.equal(rendered, 0);
  assert.equal(vm.hasOverview, false);
});
