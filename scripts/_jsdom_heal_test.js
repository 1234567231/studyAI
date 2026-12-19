/* 验证 boot() 自愈：mock 服务端返回 8 条旧假数据，页面应自动重建为 126 并回写 */
const fs = require('fs');
const path = require('path');
const { JSDOM, VirtualConsole } = require('jsdom');

const ROOT = path.resolve(__dirname, '..');
const html = fs.readFileSync(path.join(ROOT, 'frontend', 'index.html'), 'utf8');
const seedJs = fs.readFileSync(path.join(ROOT, 'frontend', 'seed-data.js'), 'utf8');
const enJs = fs.readFileSync(path.join(ROOT, 'frontend', 'english-data.js'), 'utf8');
const canonical = JSON.parse(fs.readFileSync(path.join(ROOT, 'scripts', 'canonical-state.json'), 'utf8'));

// 构造 8 条纯 408 脏数据（模拟被污染的库）
const dirty = JSON.parse(JSON.stringify(canonical));
dirty.points = canonical.points.filter(p => p.subject === '408').slice(0, 8);

const errors = [];
let posts = [];
const vc = new VirtualConsole();
vc.on('jsdomError', e => errors.push('jsdomError: ' + e.message));
vc.on('error', (...a) => errors.push('console.error: ' + a.join(' ')));

const scripts = [...html.matchAll(/<script(?![^>]*\bsrc=)[^>]*>([\s\S]*?)<\/script>/g)].map(m => m[1]);
const mainJs = scripts.join('\n');

const dom = new JSDOM(html, {
  runScripts: 'outside-only',
  url: 'http://127.0.0.1:8080/',
  pretendToBeVisual: true,
  virtualConsole: vc,
});
const w = dom.window;
w.localStorage.clear();
w.fetch = function (url, opt) {
  let body = { code: 0, msg: 'ok', data: null };
  if (String(url).endsWith('/api/state')) {
    if (opt && opt.method === 'POST') {
      try { posts.push(JSON.parse(opt.body)); } catch (e) {}
      body = { code: 0, data: { saved: true } };
    } else {
      body = { code: 0, msg: 'ok', data: dirty }; // 服务端返回脏数据
    }
  } else if (String(url).includes('/stats/report')) body = { code: 0, data: null };
  else if (String(url).includes('/ai/status')) body = { code: 0, data: { configured: true, model: 'mock' } };
  return Promise.resolve({ ok: true, status: 200, json: () => Promise.resolve(body) });
};

function runJs(code, label) {
  try { w.eval(code); } catch (e) { errors.push(label + ' eval error: ' + e.message); }
}

(async () => {
  runJs(seedJs, 'seed-data.js');
  runJs(enJs, 'english-data.js');
  runJs(mainJs, 'main');
  await new Promise(r => setTimeout(r, 500));

  const doc = w.document;
  // boot() 会把自愈后的 S 写入 localStorage，从这里读取避免 eval 作用域问题
  let S = null;
  try { S = JSON.parse(w.localStorage.getItem('kaoyan_v1')); } catch (e) {}
  const pointCount = S && Array.isArray(S.points) ? S.points.length : -1;
  const subjCount = S && Array.isArray(S.points) ? new Set(S.points.map(p => p.subject)).size : -1;
  const postedPoints = posts.length ? (posts[0].points || []).length : -1;

  const kbLink = doc.querySelector('#nav a[data-p="kb"]');
  if (kbLink) kbLink.click();
  await new Promise(r => setTimeout(r, 100));
  const kbTreeNodes = doc.querySelectorAll('#p-kb [data-act="openPoint"]').length;

  console.log('DIRTY_INPUT_POINTS:', dirty.points.length);
  console.log('HEALED_S_POINTS:', pointCount);
  console.log('HEALED_SUBJECTS:', subjCount);
  console.log('POST_BACK_POINTS:', postedPoints);
  console.log('KB_TREE_NODES:', kbTreeNodes);
  console.log('ERRORS:', errors.length);
  errors.slice(0, 10).forEach(e => console.log('  ERR:', e));

  const pass = pointCount === 126 && subjCount === 4 && postedPoints === 126 && kbTreeNodes === 126 && errors.length === 0;
  console.log(pass ? 'HEAL_ALL_PASS' : 'HEAL_CHECK_FAILED');
  process.exit(pass ? 0 : 1);
})();
