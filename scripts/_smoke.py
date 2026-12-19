"""Node DOM stub 冒烟测试：把前端 script 原样加载，只 stub 掉 DOM/API，验证 126 知识点下各页面渲染不崩。"""
import urllib.request, json, re, subprocess, os

# 优先用脚本现存的 126 知识点框架（build_state），不依赖后端是否在跑
import importlib.util
spec = importlib.util.spec_from_file_location('seed', 'E:/stuai/scripts/seed_22408.py')
mod = importlib.util.module_from_spec(spec)
spec.loader.exec_module(mod)
state = mod.build_state()
html = open('E:/stuai/frontend/index.html', encoding='utf-8').read()
script = re.search(r'<script>(.*)</script>', html, re.S).group(1)

# 去掉自动启动入口（末尾裸调用 render()/init()/boot() 等），避免自动渲染干扰
script = re.sub(r'\bdocument\.addEventListener\(\s*[\'\"]DOMContentLoaded[\'\"]\s*,.*?\)\s*;?', '', script, flags=re.S)
script = re.sub(r'(?m)^\s*(?:render|init|boot|start)\(\)\s*;?\s*$', '', script)

stub = r'''
const store={};
function mkEl(){return {innerHTML:'',textContent:'',className:'',disabled:false,value:'',checked:false,
  scrollTop:0,scrollHeight:0,style:{},dataset:{},files:[],options:[],
  addEventListener:()=>{},removeEventListener:()=>{},focus:()=>{},click:()=>{},
  classList:{add:()=>{},remove:()=>{},toggle:()=>{},contains:()=>false},
  setAttribute:()=>{},getAttribute:()=>null,appendChild:()=>{},querySelector:()=>mkEl(),
  querySelectorAll:()=>[],getContext:()=>({clearRect:()=>{},beginPath:()=>{},moveTo:()=>{},lineTo:()=>{},stroke:()=>{},fill:()=>{},arc:()=>{},fillText:()=>{},fillRect:()=>{}}),
  insertAdjacentHTML:()=>{},remove:()=>{},closest:()=>null};}
var qsel=s=>{if(!store[s])store[s]=mkEl();return store[s];};
var document={querySelector:qsel,querySelectorAll:()=>[],getElementById:qsel,
  addEventListener:()=>{},body:mkEl(),documentElement:mkEl(),createElement:()=>mkEl()};
var location={protocol:'http:',href:'http://127.0.0.1:8080/',host:'127.0.0.1:8080'};
var window={location:location,addEventListener:()=>{},
  matchMedia:()=>({matches:false,addListener:()=>{},addEventListener:()=>{}}),
  scrollTo:()=>{},open:()=>{},setTimeout:setTimeout};
var localStorage={getItem:()=>null,setItem:()=>{},removeItem:()=>{},clear:()=>{}};
var navigator={clipboard:{writeText:()=>Promise.resolve()},userAgent:'node'};
var __apiCalls=0;
async function api(){__apiCalls++;throw new Error('force-local');}
function confirm(){return true;}
function alert(){}
'''

# 找到全局 S 的声明并替换为我们注入的真实 state
# 前端通常是 `let S = ...` 或 `var S=...`
m = re.search(r'\b(?:let|var)\s+S\s*=', script)
if m:
    script = script[:m.start()] + 'var S = __INJECT_STATE__;' + script[m.end():] if False else script
# 采用更简单方式：在脚本末尾覆盖 S（let/var 都可重新赋值）
runner = stub + '\n' + script + r'''
S = __INJECT_STATE__;
(async()=>{
  const fns={renderHome,renderPlan,renderKB,renderReview,renderWrong,renderReport,renderAI,renderSettings};
  let ok=0, fail=[], lens={};
  for(const [nm,fn] of Object.entries(fns)){
    try{ await fn(); ok++; lens[nm]='ok'; }
    catch(e){ fail.push(nm+': '+((e&&e.message)||String(e))); lens[nm]='FAIL'; }
  }
  console.log('RENDER_RESULT',JSON.stringify(lens));
  console.log('RENDER_OK',ok,'RENDER_FAIL',JSON.stringify(fail));
  console.log('POINTS',S.points.length);
})().catch(e=>{console.log('FATAL',(e&&e.stack)||e);process.exit(1);});
'''
state_js = json.dumps(state, ensure_ascii=False)
runner = runner.replace('__INJECT_STATE__', state_js)

p = 'E:/stuai/frontend/_smoke_tmp.js'
open(p, 'w', encoding='utf-8').write(runner)
r = subprocess.run([r'C:/Users/wushixun71/.workbuddy/binaries/node/versions/22.22.2-3/node.exe', p],
                   capture_output=True, text=True)
print('STDOUT:', r.stdout[:2000])
print('STDERR:', r.stderr[:800])
if os.path.exists(p): os.remove(p)
