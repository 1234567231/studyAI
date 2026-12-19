/* 用 jsdom 真实执行前端 JS，mock fetch 返回服务端真实 state，验证渲染。 */
const fs = require('fs');
const path = require('path');
const { JSDOM, VirtualConsole } = require('jsdom');

const ROOT = path.resolve(__dirname, '..');
const html = fs.readFileSync(path.join(ROOT, 'frontend', 'index.html'), 'utf8');
const seedJs = fs.readFileSync(path.join(ROOT, 'frontend', 'seed-data.js'), 'utf8');
const enJs = fs.readFileSync(path.join(ROOT, 'frontend', 'english-data.js'), 'utf8');
const state = JSON.parse(fs.readFileSync(path.join(ROOT, 'scripts', 'canonical-state.json'), 'utf8'));

const errors = [];
const vc = new VirtualConsole();
vc.on('jsdomError', e => errors.push('jsdomError: ' + e.message));
vc.on('error', (...a) => errors.push('console.error: ' + a.join(' ')));

// 提取 <script> 里的主逻辑（跳过 src 引用）
const scripts = [...html.matchAll(/<script(?![^>]*\bsrc=)[^>]*>([\s\S]*?)<\/script>/g)].map(m => m[1]);
const mainJs = scripts.join('\n');

const dom = new JSDOM(html, {
  runScripts: 'outside-only',
  url: 'http://127.0.0.1:8080/',
  pretendToBeVisual: true,
  virtualConsole: vc,
});
const w = dom.window;

// mock localStorage（jsdom 自带，清空即可）
w.localStorage.clear();
// mock fetch：/api/state 返回真实数据库 state；其余返回 code0
w.fetch = function (url, opt) {
  let body = { code: 0, msg: 'ok', data: null };
  if (String(url).endsWith('/api/state')) {
    if (opt && opt.method === 'POST') body = { code: 0, data: { saved: true } };
    else body = { code: 0, msg: 'ok', data: state };
  } else if (String(url).includes('/stats/report')) {
    body = { code: 0, data: null };
  } else if (String(url).includes('/ai/status')) {
    body = { code: 0, data: { configured: true, model: 'mock' } };
  }
  return Promise.resolve({ ok: true, status: 200, json: () => Promise.resolve(body) });
};

function runJs(code, label) {
  try { w.eval(code); }
  catch (e) { errors.push(label + ' eval error: ' + e.message); }
}

(async () => {
  runJs(seedJs, 'seed-data.js');
  runJs(enJs, 'english-data.js');
  runJs(mainJs, 'main');
  // boot() 是异步的，等它完成
  await new Promise(r => setTimeout(r, 400));

  const doc = w.document;
  const kbNodes = doc.querySelectorAll('[data-act="openPoint"]').length;
  const homeTree = doc.querySelectorAll('.tree-node').length;
  const dbTag = doc.querySelector('#dbtag') && doc.querySelector('#dbtag').textContent;
  console.log('POINT_NODES_HOME(kb dots):', homeTree);
  console.log('DB_TAG:', dbTag);
  console.log('S.points length:', w.S ? w.S.points.length : 'S undefined');

  // 切到知识库页
  const kbLink = doc.querySelector('#nav a[data-p="kb"]');
  if (kbLink) kbLink.click();
  await new Promise(r => setTimeout(r, 100));
  const kbTreeNodes = doc.querySelectorAll('#p-kb [data-act="openPoint"]').length;
  console.log('KB_TREE_NODES:', kbTreeNodes);

  // 切到每日英语页
  const enLink = doc.querySelector('#nav a[data-p="english"]');
  if (enLink) enLink.click();
  await new Promise(r => setTimeout(r, 100));
  const enHtml = doc.querySelector('#p-english').innerHTML;
  console.log('EN_PAGE_HAS_SENTENCE:', enHtml.includes('逐块拆解'));
  console.log('EN_PAGE_HAS_LEARN_BTN:', enHtml.includes('enLearnS') || enHtml.includes('enLearnW'));
  console.log('EN_PAGE_LEN:', enHtml.length);

  // 逐页渲染冒烟
  const pages = ['home', 'plan', 'kb', 'review', 'wrong', 'english', 'ai', 'report', 'settings'];
  let smokeOk = 0;
  for (const p of pages) {
    try {
      const link = doc.querySelector(`#nav a[data-p="${p}"]`);
      if (link) link.click();
      await new Promise(r => setTimeout(r, 60));
      const sec = doc.querySelector('#p-' + p);
      if (sec && sec.innerHTML.length > 30) smokeOk++;
      else errors.push('page ' + p + ' empty');
    } catch (e) { errors.push('page ' + p + ' error: ' + e.message); }
  }
  console.log('SMOKE_PAGES_OK:', smokeOk + '/' + pages.length);
  console.log('ERRORS:', errors.length);
  errors.slice(0, 15).forEach(e => console.log('  ERR:', e));

  const pass = homeTree === 126 && kbTreeNodes === 126 && enHtml.includes('逐块拆解') && smokeOk === 9 && errors.length === 0;
  console.log(pass ? 'JSDOM_ALL_PASS' : 'JSDOM_CHECK_FAILED');
  process.exit(pass ? 0 : 1);
})();
