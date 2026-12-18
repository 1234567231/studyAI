# -*- coding: utf-8 -*-
"""
把项目文件一次性提交到 GitHub main 分支（PAT + Git Data API）。

特点:
  - 走 api.github.com（本机直连 github.com 常超时），稳定可靠。
  - 每次以本地 git tracked 文件构建完整 tree 提交，远程多余文件会被自动清理。
  - Token 从环境变量 GITHUB_TOKEN 或 ~/.workbuddy/github_pat.txt 读取，绝不入库、不打日志。

用法:
  python scripts/gh_push.py "提交信息"
"""
import os, sys, json, subprocess, urllib.request, time, base64

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OWNER = "1234567231"
REPO = "studyAI"
BRANCH = "main"
API = "https://api.github.com"


def load_token():
    if os.environ.get("GITHUB_TOKEN"):
        return os.environ["GITHUB_TOKEN"].strip()
    p = os.path.join(os.path.expanduser("~"), ".workbuddy", "github_pat.txt")
    if os.path.isfile(p):
        return open(p, encoding="utf-8").read().strip()
    raise RuntimeError("未找到 GITHUB_TOKEN，也未找到 ~/.workbuddy/github_pat.txt")


TOKEN = load_token()


def req(method, path, body=None, retries=4):
    """带指数退避重试：本机到 api.github.com 偶发超时/连接中止，重试即可成功。"""
    data = json.dumps(body, ensure_ascii=False).encode("utf-8") if body is not None else None
    headers = {"Authorization": "Bearer " + TOKEN,
               "Accept": "application/vnd.github+json",
               "X-GitHub-Api-Version": "2022-11-28",
               "User-Agent": "wb-gh-push"}
    if data is not None:
        headers["Content-Type"] = "application/json"
    r = urllib.request.Request(API + path, data=data, headers=headers, method=method)
    last = None
    for attempt in range(retries):
        try:
            with urllib.request.urlopen(r, timeout=45) as resp:
                raw = resp.read().decode("utf-8", "replace")
                return resp.status, (json.loads(raw) if raw.strip() else {})
        except Exception as e:
            last = e
            if attempt < retries - 1:
                time.sleep(1.5 * (attempt + 1))
    raise last


def collect_files():
    out = subprocess.check_output(
        ["git", "-c", "core.quotepath=false", "ls-files"],
        cwd=ROOT, text=True, encoding="utf-8")
    files = []
    for p in [x for x in out.splitlines() if x.strip()]:
        fp = os.path.join(ROOT, p)
        if not os.path.isfile(fp):
            continue
        # 统一按原始字节 base64 上传：bat 是 GBK 编码（中文 bat 必须 GBK，否则双击乱码），
        # 用 utf-8 读会失败或用错编码。base64 保证任何编码文件原样入库。
        content = base64.b64encode(open(fp, "rb").read()).decode("ascii")
        files.append((p.replace("\\", "/"), content))
    return files


def main():
    msg = sys.argv[1] if len(sys.argv) > 1 else "更新项目文件"
    files = collect_files()
    print("FILES", len(files), ":", ", ".join(p for p, _ in files))

    _, ref = req("GET", f"/repos/{OWNER}/{REPO}/git/ref/heads/{BRANCH}")
    head_sha = ref["object"]["sha"]

    entries = []
    for path, content in files:
        _, blob = req("POST", f"/repos/{OWNER}/{REPO}/git/blobs",
                      {"content": content, "encoding": "base64"})
        entries.append({"path": path, "mode": "100644", "type": "blob", "sha": blob["sha"]})

    # 不传 base_tree：以完整快照建树，自动删除远程多余文件
    _, tree = req("POST", f"/repos/{OWNER}/{REPO}/git/trees", {"tree": entries})
    _, commit = req("POST", f"/repos/{OWNER}/{REPO}/git/commits",
                    {"message": msg, "tree": tree["sha"], "parents": [head_sha]})
    _, updated = req("PATCH", f"/repos/{OWNER}/{REPO}/git/refs/heads/{BRANCH}",
                     {"sha": commit["sha"], "force": False})
    print("PUSHED commit", commit["sha"][:12], "->", updated["object"]["sha"][:12])


if __name__ == "__main__":
    main()
