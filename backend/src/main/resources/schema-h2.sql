-- H2 内存库建表（MODE=MySQL），字段与 sql/schema.sql 保持一致
-- 用于在不知道 MySQL 密码时真编译、真跑通；MySQL 请用 sql/schema.sql + sql/app_state.sql

CREATE TABLE IF NOT EXISTS subject (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(20) NOT NULL UNIQUE,
  name VARCHAR(50) NOT NULL,
  sort_order INT NOT NULL DEFAULT 0,
  status TINYINT NOT NULL DEFAULT 1,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS chapter (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  subject_id BIGINT NOT NULL,
  parent_id BIGINT,
  name VARCHAR(100) NOT NULL,
  level TINYINT NOT NULL DEFAULT 1,
  sort_order INT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS knowledge_point (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  subject_id BIGINT NOT NULL,
  chapter_id BIGINT NOT NULL,
  name VARCHAR(150) NOT NULL,
  content TEXT,
  related_ids VARCHAR(500),
  source VARCHAR(255),
  study_status VARCHAR(20) NOT NULL DEFAULT '未学习',
  mastery_score DECIMAL(5,2),
  self_rating TINYINT,
  first_studied_at DATETIME,
  last_studied_at DATETIME,
  last_reviewed_at DATETIME,
  next_review_date DATE,
  interval_days INT NOT NULL DEFAULT 0,
  ease_factor DECIMAL(4,2) NOT NULL DEFAULT 2.50,
  review_count INT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS study_plan (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  parent_id BIGINT,
  level VARCHAR(10) NOT NULL,
  title VARCHAR(200) NOT NULL,
  subject_id BIGINT,
  chapter_id BIGINT,
  start_date DATE NOT NULL,
  end_date DATE NOT NULL,
  planned_hours DECIMAL(6,2),
  goal TEXT,
  status VARCHAR(20) NOT NULL DEFAULT '未开始',
  created_by VARCHAR(10) NOT NULL DEFAULT 'USER',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS study_task (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  plan_id BIGINT,
  subject_id BIGINT,
  chapter_id BIGINT,
  knowledge_point_id BIGINT,
  title VARCHAR(200) NOT NULL,
  plan_date DATE NOT NULL,
  planned_minutes INT,
  actual_minutes INT NOT NULL DEFAULT 0,
  status VARCHAR(20) NOT NULL DEFAULT '未开始',
  source VARCHAR(10) NOT NULL DEFAULT 'USER',
  ai_reason VARCHAR(255),
  confirmed_by_user TINYINT NOT NULL DEFAULT 1,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS study_record (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  task_id BIGINT,
  knowledge_point_id BIGINT,
  subject_id BIGINT,
  study_date DATE NOT NULL,
  duration_minutes INT NOT NULL DEFAULT 0,
  content TEXT,
  self_rating TINYINT,
  completion_status VARCHAR(20),
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS review_task (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  knowledge_point_id BIGINT NOT NULL,
  review_date DATE NOT NULL,
  review_reason VARCHAR(100),
  interval_step INT,
  status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
  result VARCHAR(20),
  recall_score TINYINT,
  reviewed_at DATETIME,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS question (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  subject_id BIGINT NOT NULL,
  chapter_id BIGINT,
  knowledge_point_id BIGINT,
  type VARCHAR(20) NOT NULL,
  source VARCHAR(50) NOT NULL DEFAULT 'AI生成',
  source_detail VARCHAR(255),
  content TEXT NOT NULL,
  options TEXT,
  answer TEXT,
  analysis TEXT,
  difficulty TINYINT,
  verified TINYINT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS wrong_question (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  question_id BIGINT NOT NULL,
  knowledge_point_id BIGINT,
  wrong_count INT NOT NULL DEFAULT 1,
  error_reason VARCHAR(50),
  note TEXT,
  last_wrong_at DATETIME,
  is_resolved TINYINT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS quiz_record (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  question_id BIGINT NOT NULL,
  knowledge_point_id BIGINT,
  review_task_id BIGINT,
  user_answer TEXT,
  is_correct TINYINT,
  score DECIMAL(5,2),
  duration_seconds INT,
  answered_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS ai_conversation (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  subject_id BIGINT,
  knowledge_point_id BIGINT,
  context TEXT,
  role VARCHAR(10) NOT NULL,
  content TEXT NOT NULL,
  quick_action VARCHAR(50),
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);
-- 前端完整状态快照（阶段2过渡层：前端原样交互，状态整体入库，关闭网页不丢）
CREATE TABLE IF NOT EXISTS app_state (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  state_key VARCHAR(50) NOT NULL UNIQUE,
  payload CLOB NOT NULL,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);
