# -*- coding: utf-8 -*-
"""
通过 WorkBuddy 内置 GitHub MCP 代理，把项目文件逐文件推送到 GitHub。
用法:
  python gh_push.py "提交信息"
  python gh_push.py "提交信息" --files docs/a.html sql/schema.sql
说明:
  - 凭证从环境变量 CODEBUDDY_MCP_CONFIG 读取，不落盘、不入库。
  - 默认推送 git 已追踪(tracked)的全部文本文件；--files 可指定相对项目根路径。
  - 走 create_or_update_file（Contents API），对已存在文件先 get_file_contents 取 sha。
  - 前置条件：GitHub 连接器对该仓库具备 Contents 写权限，否则返回 403
    "Resource not accessible by integration"，需在连接器授权中勾选该仓库写权限。
"""
import os, sys, json, subprocess, urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OWNER = "1234567231"
REPO = "studyAI"
BRANCH = "main"


def get_session():
    cfg = json.loads(os.environ["CODEBUDDY_MCP_CONFIG"])
    gh = cfg["mcpServers"]["github"]
    headers = dict(gh["headers"])
    headers["Content-Type"] = "application/json"
    headers["Accept"] = "application/json, text/event-stream"
    url = gh["url"]

    def post(payload, sid=None):
        h = dict(headers)
        if sid:
            h["Mcp-Session-Id"] = sid
        req = urllib.request.Request(url, data=json.dumps(payload).encode("utf-8"), headers=h, method="POST")
        with urllib.request.urlopen(req, timeout=120) as r:
            return r.headers.get("Mcp-Session-Id"), r.read().decode("utf-8", "replace")

    sid, _ = post({"jsonrpc": "2.0", "id": 1, "method": "initialize",
                   "params": {"protocolVersion": "2024-11-05", "capabilities": {},
                              "clientInfo": {"name": "wb-gh-push", "version": "1.0"}}})
    post({"jsonrpc": "2.0", "method": "notifications/initialized"}, sid)
    return sid, post


def call(post, sid, rid, name, args):
    _, body = post({"jsonrpc": "2.0", "id": rid, "method": "tools/call",
                    "params": {"name": name, "arguments": args}}, sid)
    data = json.loads(body.split("data: ", 1)[1].strip())
    if "error" in data:
        raise RuntimeError(json.dumps(data["error"], ensure_ascii=False))
    res = data["result"]
    txt = res.get("content", [{}])[0].get("text", "")
    if res.get("isError"):
        raise RuntimeError(txt)
    return txt


def collect_files(explicit=None):
    if explicit:
        paths = explicit
    else:
        out = subprocess.check_output(
            ["git", "-c", "core.quotepath=false", "ls-files"],
            cwd=ROOT, text=True, encoding="utf-8")
        paths = [p for p in out.splitlines() if p.strip()]
    files = []
    for p in paths:
        fp = os.path.join(ROOT, p)
        if not os.path.isfile(fp):
            continue
        try:
            content = open(fp, encoding="utf-8").read()
        except UnicodeDecodeError:
            print("SKIP binary:", p)
            continue
        files.append({"path": p.replace("\\", "/"), "content": content})
    return files


def get_sha(post, sid, rid, path):
    """返回远程文件 blob sha；不存在返回 None。"""
    _, body = post({"jsonrpc": "2.0", "id": rid, "method": "tools/call",
                    "params": {"name": "get_file_contents",
                               "arguments": {"owner": OWNER, "repo": REPO, "path": path, "ref": BRANCH}}}, sid)
    data = json.loads(body.split("data: ", 1)[1].strip())
    res = data.get("result", {})
    if res.get("isError"):
        return None
    try:
        return json.loads(res["content"][0]["text"])["sha"]
    except Exception:
        return None


def main():
    msg = sys.argv[1] if len(sys.argv) > 1 else "更新项目文件"
    explicit = None
    if "--files" in sys.argv:
        i = sys.argv.index("--files")
        explicit = [a for a in sys.argv[i + 1:] if not a.startswith("--")]
    files = collect_files(explicit)
    print("PUSHING", len(files), "files:", ", ".join(f["path"] for f in files))
    sid, post = get_session()
    rid = 10
    ok = 0
    for f in files:
        rid += 1
        args = {"owner": OWNER, "repo": REPO, "branch": BRANCH,
                "path": f["path"], "content": f["content"], "message": msg}
        sha = get_sha(post, sid, rid, f["path"])
        rid += 1
        if sha:
            args["sha"] = sha
        try:
            res = call(post, sid, rid, "create_or_update_file", args)
            ok += 1
            print("OK  ", f["path"])
        except Exception as e:
            print("FAIL", f["path"], str(e)[:300])
            raise
    print("DONE", ok, "/", len(files))


if __name__ == "__main__":
    main()
