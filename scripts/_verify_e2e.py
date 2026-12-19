"""一次性端到端验证：启动 jar -> 灌权威数据 -> 校验 -> 页面冒烟。
不依赖长期后台任务，全部在一个进程内完成。"""
import os, sys, json, time, subprocess, urllib.request, socket

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAR = os.path.join(ROOT, 'backend', 'target', 'study-system-1.0.0.jar')
BASE = 'http://127.0.0.1:8080'
OPENER = urllib.request.build_opener(urllib.request.ProxyHandler({}))
KEYFILE = os.path.join(os.path.expanduser('~'), '.workbuddy', 'kaoyan_ai_key.txt')


def http(path, data=None, timeout=10):
    if data is not None:
        req = urllib.request.Request(BASE + path, data=json.dumps(data, ensure_ascii=False).encode('utf-8'),
                                     method='POST', headers={'Content-Type': 'application/json'})
    else:
        req = urllib.request.Request(BASE + path)
    return json.loads(OPENER.open(req, timeout=timeout).read().decode('utf-8'))


def wait_port(port, secs=40):
    t0 = time.time()
    while time.time() - t0 < secs:
        try:
            s = socket.create_connection(('127.0.0.1', port), timeout=1); s.close(); return True
        except OSError:
            time.sleep(0.4)
    return False


def main():
    env = os.environ.copy()
    if os.path.exists(KEYFILE):
        with open(KEYFILE, encoding='utf-8') as f:
            env['AI_API_KEY'] = f.read().strip()
    print('[1] starting jar...')
    proc = subprocess.Popen(['java', '-jar', JAR, '--server.port=8080'],
                            cwd=os.path.join(ROOT, 'backend'), env=env,
                            stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    try:
        assert wait_port(8080), 'port 8080 not open in time'
        # 等 Spring 上下文就绪
        for _ in range(30):
            try:
                http('/api/state', timeout=3); break
            except Exception:
                time.sleep(0.5)

        print('[2] loading canonical state...')
        with open(os.path.join(ROOT, 'scripts', 'canonical-state.json'), encoding='utf-8') as f:
            state = json.load(f)
        http('/state', data=state, timeout=30)
        time.sleep(0.5)

        print('[3] verifying server state...')
        got = http('/api/state', timeout=10)['data']
        pts = got.get('points', [])
        from collections import Counter
        by = Counter(p['subject'] for p in pts)
        print('   TOTAL_POINTS=', len(pts), 'BY_SUBJECT=', dict(by))
        assert len(pts) == 126, f'expected 126 points, got {len(pts)}'
        assert by.get('数学二') == 40 and by.get('英语二') == 14 and by.get('政治') == 13 and by.get('408') == 59, 'subject counts mismatch'

        learned = [p for p in pts if p.get('first')]
        print('   LEARNED_POINTS=', len(learned))
        integ = [p['name'] for p in learned if p['subject'] == '数学二' and '积分' in p['name']]
        graph = [p['name'] for p in learned if p['subject'] == '408' and ('图' in p['chapter'])]
        print('   MATH_INTEGRAL_LEARNED=', integ)
        print('   GRAPH_LEARNED=', graph)
        assert '不定积分' in integ, '数学积分进度未录入'
        assert any('最小生成树' in g or '最短路径' in g for g in graph), '6.4图应用进度未录入'
        assert len(got.get('records', [])) >= 40, '学习记录不足'
        print('   RECORDS=', len(got.get('records', [])), 'ENGLISH_PROGRESS=', got.get('english'))

        print('[4] static assets smoke...')
        for asset in ['/', '/index.html', '/seed-data.js', '/english-data.js']:
            req = urllib.request.Request(BASE + asset)
            body = OPENER.open(req, timeout=10).read().decode('utf-8', 'ignore')
            print(f'   {asset}: {len(body)} bytes')
            if asset in ('/', '/index.html'):
                assert '每日英语' in body, '首页缺少每日英语入口'
                assert 'enNextS' in body, '首页缺少英语交互'
            if asset == '/english-data.js':
                assert 'EN_SENTENCES' in body and 'EN_WRITINGS' in body, '英语题库缺失'

        print('[5] AI status...')
        try:
            st = http('/ai/status', timeout=6)
            print('   AI=', st.get('data'))
        except Exception as e:
            print('   AI status error:', e)

        print('ALL_CHECKS_PASSED')
    finally:
        # 保留服务运行：不 kill，脚本退出后子进程继续（detached）
        print('[done] server left running pid=', proc.pid)


if __name__ == '__main__':
    main()
