# AI 考研学习管理系统 · 后端

技术栈：Java 17 + Spring Boot 3.2.5 + MyBatis-Plus 3.5.7 + H2（文件库）/ MySQL 8.0。

> **最简单用法**：不用在本目录敲任何命令，直接双击项目根目录的 `启动系统.bat`，它会自动编译、启动服务并打开浏览器。本文件供想手动启动/配 AI 时参考。

## 启动方式

### 方式 A：默认 H2 文件库（开箱即用，无需 MySQL 密码，数据不丢）
```bash
mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=8080"
```
- 默认 profile=`h2`，连接串是 `jdbc:h2:file:./data/kaoyan;...AUTO_SERVER=TRUE`。
- 数据落在 `backend/data/kaoyan.mv.db`，**关网页、重启服务都不丢**（不是内存库）。
- 自动建表并幂等插入科目/章节。浏览器打开 `http://127.0.0.1:8080/` 用系统；`http://localhost:8080/api/stats/overview` 验证接口。
- **静态首页**：`src/main/resources/static/index.html` 由 `启动后端.bat` 每次启动前从 `frontend/index.html` 自动同步（单文件无外部依赖）。手动启动时若前端改过而没走 bat，先手动 copy 一次再启动。
- 注意：本机环境可能注入端口，务必显式加 `--server.port=8080`（64980 被 WorkBuddy 占用）。

### 方式 B：MySQL（可选，正式部署）
1. 建库 `kaoyan_study`，执行 `sql/schema.sql` 与 `sql/app_state.sql`；
2. 设置环境变量 `MYSQL_PWD`（可选 `MYSQL_USER`），以 `APP_PROFILE=mysql` 启动：
```bash
$env:APP_PROFILE="mysql"; $env:MYSQL_PWD="你的密码"; mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=8080"
```

## 启用 AI 助手（阶段 3，已配好）

**双击 `启动系统.bat` 即可**——`启动后端.bat` 会自动读取项目外的 `~/.workbuddy/kaoyan_ai_key.txt`，设为服务端环境变量 `AI_API_KEY` 后启动。Key 已配置并实测跑通。

手动启动时若要带 Key：

```powershell
$env:AI_API_KEY = (Get-Content "$env:USERPROFILE\.workbuddy\kaoyan_ai_key.txt" -Raw).Trim()
mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=8080"
```

- **Key 存项目外 `~/.workbuddy/kaoyan_ai_key.txt`，只从服务端环境变量读取，绝不进前端、数据库、日志或代码库**。前端页面看不到 Key，只调 `/api/ai/*`。Key 失效或换厂商时覆盖该文件（或改 `AI_BASE_URL`/`AI_MODEL`）后重启即可。
- 换任何 OpenAI 兼容厂商（智谱 GLM、通义千问、豆包、OpenAI 等）：改 `AI_BASE_URL` 与 `AI_MODEL` 即可，无需改代码。
- DeepSeek 思考模式默认关闭（更快更省 token）；非 DeepSeek 厂商自动忽略该字段。
- 费用：DeepSeek API 按量计费，个人用量每月通常不到 1 元；网页版/App 聊天免费。

## 接口一览

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/state` | 读取前端完整状态快照（首次返回 null） |
| POST | `/api/state` | 覆盖保存完整状态 |
| POST | `/api/review/generate` | 手动触发生成到期复习任务（与定时任务同一逻辑） |
| GET | `/api/stats/overview` | 学习统计（时长/打卡/完成率/四科进度/薄弱点，全程序计算） |
| GET | `/api/stats/report?range=day\|week\|month` | 阶段4：日(近7天)/周(近8周)/月(近6月)报告，含趋势/科目分布/掌握度分布/薄弱点/错因 |
| GET | `/api/meta/subjects` | 科目列表 |
| GET | `/api/meta/chapters?subjectId=` | 章节列表 |
| GET | `/api/meta/points?subjectId=&chapterId=` | 知识点列表 |
| POST/PUT | `/api/meta/points` | 知识点增改 |
| GET | `/api/ai/status` | AI 是否已配置（前端据此显示就绪/未启用） |
| POST | `/api/ai/chat` | AI 对话，body `{action, question, pointId}` |
| POST | `/api/ai/report-summary` | 阶段4：基于前端算好的真实统计写文字总结，body 直接是统计对象；AI 不改动任何数字 |
| GET | `/api/ai/history` | 最近的 AI 对话记录 |

## 设计说明

- **状态快照过渡层**：前端保留全部交互逻辑与 localStorage 结构，状态整体通过 `/api/state` 存到 `app_state` 表，实现"关网页数据不丢"；11 张规范化表已建好并有 Entity/Mapper。
- **复习调度**：每天 21:00 扫描到期知识点，幂等生成复习任务；应用启动时也跑一次便于验证。
- **AI 上下文装配**：`AiService` 把考研目标 + 当前知识点内容 + 自评/正确率/主动回忆 + 相关错题拼进 prompt；统计数字由 Java 算，不让 AI 编造；生成内容提示用户核查纠错。
- **AI 边界与降级**：Key 只在服务端；未配 Key 或调用失败时返回友好提示（code=0），学习记录/复习/错题/统计等普通功能完全不受影响。
- **阶段4 报告统计**：`StatsService.report` 按真实记录聚合日/周/月；前端 `calcReport` 口径与后端一致（已交叉验证 8 项数字完全相同），后端不可用时离线也能算。AI 报告总结只接收程序算好的数字，系统提示词显式禁止改动/推算/编造。
