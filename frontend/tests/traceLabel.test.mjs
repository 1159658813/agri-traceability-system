import test from 'node:test';
import assert from 'node:assert/strict';
import QRCode from 'qrcode';
import { buildTraceLink, isLocalOnlyLink, MAX_PRINT_COPIES, printTraceLabels } from '../src/utils/traceLabel.js';

const code = 'TR0FDEFC3C2A2F39544D9FE6F7';

test('批次码与访问地址生成稳定的查询链接', () => {
  const url = 'http://192.168.1.100:8081/search?code=' + code;
  assert.equal(buildTraceLink(code, 'http://192.168.1.100:8081'), url);
  assert.equal(buildTraceLink(code, 'http://192.168.1.100:8081/'), url);
  assert.equal(buildTraceLink('DEMO-TRACE_011', 'https://example.org'),
      'https://example.org/search?code=DEMO-TRACE_011');
});

test('非法溯源码和非站点根地址不能生成二维码', () => {
  for (const value of [null, '', 'abc', '含中文', 'bad/code', 'bad?code', 'X'.repeat(81)]) {
    assert.throws(() => buildTraceLink(value, 'http://localhost:8081'), /溯源码无效/);
  }
  for (const base of ['javascript:alert(1)', 'https://example.org/path',
    'https://user:password@example.org', 'https://example.org/?token=123', 'https://example.org/#x']) {
    assert.throws(() => buildTraceLink(code, base), /站点根地址/);
  }
  assert.throws(() => buildTraceLink(code, 'not a url'), /访问地址无效/);
});

test('识别本机地址，局域网 IP 不误报为本机专用地址', () => {
  for (const host of ['localhost', '127.0.0.1', '127.0.0.2', '[::1]', '0.0.0.0']) {
    assert.equal(isLocalOnlyLink(`http://${host}:8081/search?code=${code}`), true);
  }
  assert.equal(isLocalOnlyLink('http://192.168.1.100:8081/search'), false);
  assert.equal(isLocalOnlyLink('https://example.org/search'), false);
});

test('生成真实 PNG 二维码', async () => {
  const link = buildTraceLink(code, 'http://192.168.1.100:8081');
  const dataUrl = await QRCode.toDataURL(link, { width: 512, margin: 4, errorCorrectionLevel: 'M' });
  assert.match(dataUrl, /^data:image\/png;base64,/);
  const bytes = Buffer.from(dataUrl.split(',')[1], 'base64');
  assert.equal(bytes.subarray(0, 8).toString('hex'), '89504e470d0a1a0a');
  assert.equal(bytes.readUInt32BE(16), 512);
  assert.equal(bytes.readUInt32BE(20), 512);
});

test('无效数量、未生成二维码或弹窗被阻止时拒绝打印', async () => {
  const label = { querySelector: () => ({}) };
  const blockedWindow = { open: () => null };
  for (const copies of [0, MAX_PRINT_COPIES + 1, 1.5, '2']) {
    await assert.rejects(printTraceLabels(label, copies, blockedWindow), /打印数量/);
  }
  await assert.rejects(printTraceLabels(null, 1, blockedWindow), /尚未生成/);
  await assert.rejects(printTraceLabels(label, 1, blockedWindow), /拦截/);
});

test('只将指定份数的标签复制到打印窗口，图片加载后才打印', async () => {
  let decoded = 0;
  let printed = false;
  const children = [];
  const label = { querySelector: () => ({}) };
  const images = [];
  const doc = {
    documentElement: {}, head: { appendChild() {} }, body: { appendChild() {} }, images,
    createElement: tag => tag === 'main' ? { appendChild: item => children.push(item) } : {},
    importNode(node, deep) {
      assert.equal(node, label);
      assert.equal(deep, true);
      images.push({ decode: async () => { decoded++; } });
      return {};
    }
  };
  const printWindow = {
    document: doc, closed: false, focus() {}, close() {},
    print() { assert.equal(decoded, 3); printed = true; }
  };
  await printTraceLabels(label, 3, { open: () => printWindow });
  assert.equal(children.length, 3);
  assert.equal(printed, true);
  assert.equal(printWindow.opener, null);
});
