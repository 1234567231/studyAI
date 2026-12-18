# AI 考研学习管理系统 · 后端（阶段 2）

技术栈：Java 17 + Spring Boot 3.2.5 + MyBatis-Plus 3.5.5 + MySQL 8.0。

## 启动方式

### 方式 A：H2 内存库（开箱即用，无需 MySQL 密码）
```bash
mvn spring-boot:run
```
默认 profile=`h2`，自动建表并插入科目/章节。访问 `http://localhost:8080/api/stats/overview` 验证。

### 方式 B：MySQL（正式使用）
1. 执行 `sql/schema.sql`（11 张表 + 科目初始化）；
2. 执行 `sql/app_state.sql`（前端状态快照表）；
3. 设置环境变量 `MYSQL_PWD`（及可选 `MYSQL_USER`），以 `APP_PROFILE=mysql` 启动：
```bash
# Windows PowerShell
$env:APP_PROFILE="mysql"; $env:MYSQL_PWD="你的密码"; mvn spring-boot:run
```
> MySQL 数据库名 `kaoyan_study`，需在 `sql/schema.sql` 中已创建。

## 接口一览

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/state` | 读取前端完整状态快照（首次返回 null） |
| POST | `/api/state` | 覆盖保存完整状态 |
| POST | `/api/review/generate` | 手动触发生成到期复习任务（与定时任务同一逻辑） |
| GET | `/api/stats/overview` | 学习统计（时长/打卡/完成率/四科进度/薄弱点，全程序计算） |
| GET | `/api/meta/subjects` | 科目列表 |
| GET | `/api/meta/chapters?subjectId=` | 章节列表 |
| GET | `/api/meta/points?subjectId=&chapterId=` | 知识点列表 |
| POST/PUT | `/api/meta/points` | 知识点增改 |

## 设计说明

- **阶段 2 过渡层**：前端保留阶段 1 的全部交互逻辑与 localStorage 结构，状态整体通过 `/api/state` 存到数据库 `app_state` 表，实现"关网页数据不丢"。11 张规范化表已建好并有 Entity/Mapper，复习调度会影子写入 `review_task`；阶段 3 将把前端逐步迁到细粒度 REST 接口。
- **复习调度**：每天 21:00 扫描 `next_review_date <= 今天` 且尚无待办复习的知识点，幂等生成；应用启动时也跑一次便于验证。
- **数据与 AI 边界**：统计数字由 Java 按真实记录计算；API Key 只在服务端配置（阶段 3 接入 AI 时使用），不暴露给前端。
