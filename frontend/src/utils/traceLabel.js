const TRACE_CODE_PATTERN = /^[A-Za-z0-9_-]{4,80}$/;

export const MAX_PRINT_COPIES = 30;

export function buildTraceLink(traceCode, baseUrl) {
  if (typeof traceCode !== 'string' || !TRACE_CODE_PATTERN.test(traceCode)) {
    throw new Error('批次溯源码无效，无法生成二维码');
  }

  let base;
  try {
    base = new URL(baseUrl);
  } catch (error) {
    throw new Error('溯源访问地址无效，请检查网页访问地址');
  }
  if (!['http:', 'https:'].includes(base.protocol) || base.username || base.password ||
      base.pathname !== '/' || base.search || base.hash) {
    throw new Error('溯源访问地址应为 HTTP 或 HTTPS 站点根地址');
  }
  const link = new URL('/search', base.origin);
  link.searchParams.set('code', traceCode);
  return link.href;
}

export function isLocalOnlyLink(link) {
  const host = new URL(link).hostname;
  return host === 'localhost' || host.endsWith('.localhost') || host === '[::1]' ||
      host.startsWith('127.') || host === '0.0.0.0' || host === '[::]';
}

// 打印窗口仅复制标签节点，不包含农户工作台的其他内容。
const PRINT_STYLE = `
  @page { size: A4; margin: 12mm; }
  body { margin: 0; color: #1d382a; font: 12px "Microsoft YaHei", Arial, sans-serif; }
  .label-sheet { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 6mm; }
  .trace-label { box-sizing: border-box; border: 1px solid #65766b; border-radius: 2mm;
    padding: 4mm; break-inside: avoid; page-break-inside: avoid; overflow-wrap: anywhere; }
  .label-brand { display: flex; align-items: baseline; justify-content: space-between;
    flex-wrap: wrap; gap: 2mm; border-bottom: 1px solid #aab8ac; padding-bottom: 2mm; }
  .label-brand strong { font-size: 16px; color: #244b36; }
  .label-brand span { font-size: 11px; color: #4c5d50; }
  .label-product { font-size: 15px; margin: 3mm 0 2mm; line-height: 1.45; }
  .label-meta { display: grid; grid-template-columns: 15mm minmax(0, 1fr); gap: 1.5mm 2mm; margin: 0; }
  .label-meta dt { color: #4c5d50; } .label-meta dd { margin: 0; font-weight: 600; }
  .label-qr { text-align: center; margin: 2mm 0 1mm; }
  .label-qr img { width: 34mm; height: 34mm; display: block; margin: auto; }
  .label-qr figcaption { font-size: 12px; font-weight: 600; }
  .label-code { display: block; text-align: center; font: 10px monospace; margin: 1mm 0; }
  .label-foot { margin: 2mm 0 0; border-top: 1px solid #aab8ac; padding-top: 2mm;
    font-size: 10px; text-align: center; color: #4c5d50; line-height: 1.4; }
  @media screen { body { max-width: 186mm; margin: 12mm auto; } }
`;

function waitForImage(image) {
  if (typeof image.decode === 'function') return image.decode();
  if (image.complete) {
    return image.naturalWidth ? Promise.resolve() : Promise.reject(new Error('二维码图片加载失败'));
  }
  return new Promise((resolve, reject) => {
    image.addEventListener('load', resolve, { once: true });
    image.addEventListener('error', reject, { once: true });
  });
}

export async function printTraceLabels(label, copies, browserWindow = window) {
  if (!Number.isInteger(copies) || copies < 1 || copies > MAX_PRINT_COPIES) {
    throw new Error(`打印数量应为 1～${MAX_PRINT_COPIES} 的整数`);
  }
  if (!label || !label.querySelector('img')) {
    throw new Error('二维码尚未生成，请稍后再试');
  }
  // 由点击事件直接打开窗口，避免异步生成二维码后触发浏览器的弹窗拦截。
  const printWindow = browserWindow.open('', '_blank');
  if (!printWindow) throw new Error('打印窗口被浏览器拦截，请允许本站弹出窗口后重试');

  try {
    printWindow.opener = null;
    const doc = printWindow.document;
    doc.title = '田野档案 · 溯源标签打印';
    doc.documentElement.lang = 'zh-CN';
    const style = doc.createElement('style');
    style.textContent = PRINT_STYLE;
    doc.head.appendChild(style);
    const sheet = doc.createElement('main');
    sheet.className = 'label-sheet';
    for (let i = 0; i < copies; i++) {
      sheet.appendChild(doc.importNode(label, true));
    }
    doc.body.appendChild(sheet);
    await Promise.all(Array.from(doc.images, waitForImage));
    if (!printWindow.closed) {
      printWindow.focus();
      printWindow.print();
    }
  } catch (error) {
    if (!printWindow.closed) printWindow.close();
    throw error;
  }
}
