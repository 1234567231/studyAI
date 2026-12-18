# -*- coding: utf-8 -*-
"""
用个人访问令牌(PAT)直接把本地 main 分支推送到 GitHub。
用法:
  1) 先设置环境变量 GITHUB_PAT（不要写进代码库、不要写进脚本）：
     Windows PowerShell: $env:GITHUB_PAT="ghp_xxxx"
     Git Bash:           export GITHUB_PAT="ghp_xxxx"
  2) python scripts/push_with_pat.py

说明:
  - token 只在这一条 git push 命令里临时使用，不写入 .git/config、不落盘、不入库。
  - 直接推完整 git 提交历史（比逐文件 Contents API 更干净）。
"""
import os, sys, subprocess

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OWNER = "1234567231"
REPO = "studyAI"
BRANCH = "main"


def main():
    pat = os.environ.get("GITHUB_PAT") or os.environ.get("GH_TOKEN")
    if not pat or not pat.strip():
        print("ERROR: 未检测到 GITHUB_PAT 环境变量，请先设置后重试。")
        sys.exit(2)
    pat = pat.strip()
    url = f"https://x-access-token:{pat}@github.com/{OWNER}/{REPO}.git"
    cmd = ["git", "push", url, f"{BRANCH}:{BRANCH}"]
    # 隐藏命令行里的 token，避免日志泄露
    safe = " ".join(x.replace(pat, "***") for x in cmd)
    print("RUN:", safe)
    r = subprocess.run(cmd, cwd=ROOT, capture_output=True, text=True,
                       encoding="utf-8", errors="replace")
    out = (r.stdout or "").replace(pat, "***")
    err = (r.stderr or "").replace(pat, "***")
    if out:
        print(out)
    if err:
        print(err, file=sys.stderr)
    print("EXIT:", r.returncode)
    sys.exit(r.returncode)


if __name__ == "__main__":
    main()
