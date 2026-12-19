"""生成 22408 四科完整知识点框架 + 用户口述的真实进度，输出到：
  - backend state（POST /api/state，需先启动服务，传 --post）
  - frontend/seed-data.js（前端离线兜底，与服务端同源）
  - scripts/canonical-state.json（可导入的备份文件）

真实进度来源（用户 2026-12-19 口述）：
  * 数学二：跟武忠祥，学到第四章，刚开始积分 -> 函数与极限、一元微分学已学；不定积分刚开始
  * 408 数据结构：跟王道，学到第六章 6.4 图的应用 -> 绪论~树已学；图（含 6.4 应用）学习中
  * 英语二：一天背几十个单词 -> 高频词汇/长难句每日进行中
  * 政治：未开始
"""
import os, sys, json, datetime, urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from seed_22408 import CURRICULUM, COLORS, DESC, PREFIX  # noqa: E402

BASE = 'http://127.0.0.1:8080/api'
OPENER = urllib.request.build_opener(urllib.request.ProxyHandler({}))
TODAY = datetime.date.today()


def d(offset):
    return (TODAY + datetime.timedelta(days=offset)).isoformat()


# ---- 用户真实进度：按章节 / 知识点精确标记 ----
# 值: (state, self, first_offset, last_offset)
#   state: 'done'=已学完 / 'doing'=进行中 / ''=未学
MATH_DONE = {
    '函数的基本概念': ('done', 3, -28, -18),
    '极限的概念与性质': ('done', 3, -27, -17),
    '求极限的方法': ('done', 4, -26, -15),
    '无穷小与无穷大': ('done', 3, -24, -14),
    '连续性与间断点': ('done', 3, -22, -13),
    '导数与微分': ('done', 3, -18, -10),
    '求导法则': ('done', 4, -17, -9),
    '中值定理与泰勒公式': ('done', 3, -15, -8),
    '单调性与极值最值': ('done', 3, -13, -6),
    '凹凸性、拐点与渐近线': ('done', 3, -12, -5),
    '不定积分': ('doing', 2, -2, 0),          # 刚开始积分
}
DATA_DONE = {
    '数据结构基本概念与复杂度': ('done', 3, -26, -20),
    '顺序表的插入与删除': ('done', 3, -25, -19),
    '单链表的建立与操作': ('done', 3, -24, -18),
    '双链表与循环链表': ('done', 3, -22, -17),
    '栈的出栈序列与共享栈': ('done', 3, -20, -15),
    '循环队列与链队列': ('done', 3, -19, -14),
    '栈的典型应用': ('done', 3, -18, -13),
    '串的模式匹配': ('done', 3, -16, -12),
    '二叉树的定义与性质': ('done', 3, -15, -11),
    '二叉树的遍历': ('done', 4, -14, -9),
    '线索二叉树': ('done', 3, -12, -8),
    '哈夫曼树与哈夫曼编码': ('done', 3, -11, -7),
    '并查集': ('done', 3, -10, -7),
    '图的基本概念与存储': ('done', 3, -7, -4),
    '图的遍历': ('done', 3, -6, -3),
    '最小生成树': ('doing', 2, -3, -1),       # 6.4 图的应用
    '最短路径': ('doing', 2, -2, 0),          # 6.4 图的应用
    '拓扑排序与关键路径': ('doing', 2, -1, 0), # 6.4 图的应用
}
ENG_DONE = {
    '高频核心词汇': ('doing', 3, -30, 0),
    '长难句分析': ('doing', 2, -2, 0),
}
PROGRESS = {'数学二': MATH_DONE, '408': DATA_DONE, '英语二': ENG_DONE}


def make_point(subj, chapter, name, content, seq):
    meta = PROGRESS.get(subj, {}).get(name)
    p = {
        'id': f'{PREFIX[subj]}{seq:03d}', 'subject': subj, 'chapter': chapter,
        'name': name, 'content': content,
        'self': 0, 'acc': 0, 'recall': 0,
        'first': '', 'last': '', 'lastRev': '',
        'interval': 0, 'ease': 2.5, 'next': '',
        'related': [], 'wrongs': [], 'status': '未学习',
    }
    if meta:
        state, self_v, f, l = meta
        p.update({'self': self_v, 'first': d(f), 'last': d(l),
                  'lastRev': d(l) if state == 'done' else '',
                  'interval': 3 if state == 'done' else 1,
                  'ease': 2.5})
    return p


def make_records(points):
    """按真实进度生成近 30 天学习记录，支撑热力图/报告。标题对应所学科目内容。"""
    recs = []
    n = 0

    def add(date, title, minutes, subject):
        nonlocal n
        n += 1
        recs.append({'id': f'r{n:03d}', 'date': date, 'pointId': '',
                     'title': title, 'minutes': minutes, 'self': 3, 'subject': subject})

    # 英语：每天背单词（用户明确说每天几十个），部分天加长难句
    for i in range(30, -1, -1):
        mins = 25 + (i * 7 % 16)
        add(d(-i), '英语二：核心词汇 30-50 词', mins, '英语二')
        if i in (1, 3, 6, 10, 15, 21, 27):
            add(d(-i), '英语二：真题长难句拆解 1 句', 18, '英语二')

    # 高数：函数与极限 / 一元微分学 / 不定积分（武忠祥）
    math_titles = [
        (-28, '高数：函数、极限与连续（武忠祥）', 55),
        (-24, '高数：极限计算与等价无穷小', 60),
        (-20, '高数：导数与微分（武忠祥）', 58),
        (-16, '高数：求导法则与中值定理', 65),
        (-12, '高数：单调性、极值与凹凸性', 52),
        (-7, '高数：一元微分学复盘', 45),
        (-2, '高数：不定积分（武忠祥·第四章）', 50),
        (0, '高数：不定积分基本公式', 40),
    ]
    for off, title, mins in math_titles:
        add(d(off), title, mins, '数学二')

    # 数据结构：王道 绪论~图（含 6.4 图的应用）
    data_titles = [
        (-26, '408：数据结构绪论与复杂度（王道）', 50),
        (-22, '408：线性表（顺序表/链表）', 60),
        (-18, '408：栈和队列', 55),
        (-14, '408：串与 KMP', 48),
        (-11, '408：树与二叉树遍历', 62),
        (-8, '408：哈夫曼树与并查集', 45),
        (-5, '408：图的基本概念与遍历（王道）', 58),
        (-3, '408：6.4 图的应用——最小生成树', 55),
        (-1, '408：6.4 图的应用——最短路径', 50),
        (0, '408：6.4 图的应用——拓扑排序与关键路径', 48),
    ]
    for off, title, mins in data_titles:
        add(d(off), title, mins, '408')

    return recs


def build_state():
    points = []
    seq = {k: 0 for k in CURRICULUM}
    for subj, items in CURRICULUM.items():
        for chapter, name, content in items:
            seq[subj] += 1
            points.append(make_point(subj, chapter, name, content, seq[subj]))

    tasks = [
        {'id': 't1', 'title': '高数：不定积分（武忠祥·第四章）', 'subject': '数学二',
         'pointId': next(p['id'] for p in points if p['name'] == '不定积分'),
         'date': d(0), 'est': 50, 'status': '未开始', 'source': '按真实进度', 'confirmed': True, 'actual': 0},
        {'id': 't2', 'title': '408：6.4 图的应用——最短路径', 'subject': '408',
         'pointId': next(p['id'] for p in points if p['name'] == '最短路径'),
         'date': d(0), 'est': 45, 'status': '未开始', 'source': '按真实进度', 'confirmed': True, 'actual': 0},
        {'id': 't3', 'title': '英语二：核心词汇 30-50 词 + 长难句 1 句', 'subject': '英语二',
         'pointId': '', 'date': d(0), 'est': 35, 'status': '未开始', 'source': '每日英语', 'confirmed': True, 'actual': 0},
    ]
    reviews = [
        {'id': 'rv1', 'pointId': next(p['id'] for p in points if p['name'] == '图的遍历'),
         'due': d(0), 'reason': '学习后第 3 天复习', 'status': '待复习', 'result': '', 'at': '', 'interval': 3, 'ease': 2.5},
        {'id': 'rv2', 'pointId': next(p['id'] for p in points if p['name'] == '求极限的方法'),
         'due': d(-1), 'reason': '学习后第 7 天复习', 'status': '待复习', 'result': '', 'at': '', 'interval': 7, 'ease': 2.5},
    ]
    records = make_records(points)
    return {
        'settings': {'examDate': '2027-12-25', 'dailyGoal': 120},
        'subjects': [{'name': s, 'desc': DESC[s], 'color': COLORS[s]} for s in CURRICULUM],
        'points': points, 'tasks': tasks, 'reviews': reviews,
        'wrongs': [], 'records': records, 'quiz': [],
        'english': {'learnedS': [], 'learnedW': [], 'favS': [], 'favW': [], 'log': []},
        'prefillNote': '此进度按 2026-12-19 口述预置（高数武忠祥第四章积分 / 数据结构王道 6.4 图的应用 / 英语每日词汇），可在各页随时修改或清空。',
    }


def main():
    post = '--post' in sys.argv
    state = build_state()
    out_json = os.path.join(ROOT, 'scripts', 'canonical-state.json')
    with open(out_json, 'w', encoding='utf-8') as f:
        json.dump(state, f, ensure_ascii=False, indent=2)
    print('WROTE', out_json, 'points=', len(state['points']), 'records=', len(state['records']))

    # 前端兜底脚本（与服务端同源；仅当服务端不可达且无本地缓存时使用）
    js = 'window.CANONICAL_SEED=' + json.dumps(state, ensure_ascii=False, separators=(',', ':')) + ';\n'
    js_path = os.path.join(ROOT, 'frontend', 'seed-data.js')
    with open(js_path, 'w', encoding='utf-8') as f:
        f.write(js)
    static_dir = os.path.join(ROOT, 'backend', 'src', 'main', 'resources', 'static')
    os.makedirs(static_dir, exist_ok=True)
    with open(os.path.join(static_dir, 'seed-data.js'), 'w', encoding='utf-8') as f:
        f.write(js)
    print('WROTE', js_path, 'bytes=', len(js))

    if post:
        req = urllib.request.Request(
            BASE + '/state', data=json.dumps(state, ensure_ascii=False).encode('utf-8'),
            method='POST', headers={'Content-Type': 'application/json'})
        resp = OPENER.open(req, timeout=30)
        print('POSTED state', resp.status)
        check = json.loads(OPENER.open(BASE + '/state', timeout=15).read().decode('utf-8'))
        pts = check.get('data', {}).get('points', [])
        print('VERIFY_SERVER_POINTS', len(pts))
        from collections import Counter
        print('BY_SUBJECT', dict(Counter(p['subject'] for p in pts)))


if __name__ == '__main__':
    main()
