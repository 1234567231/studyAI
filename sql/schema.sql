-- ============================================================================
-- AI 考研学习管理系统 · 数据库建表脚本 (V1.0)
-- 科目口径：22408 = 数学二(高数+线代) / 英语二 / 政治(后期) / 408
-- 设计原则：
--   1. 学习记录(流水)与知识点当前状态分开保存，保留历史
--   2. 一个知识点可关联多道题目、产生多次复习任务
--   3. 区分「用户计划任务」与「AI 辅助任务」(study_task.source)
--   4. 重要内容支持人工核查与纠错 (verified / confirm 字段)
--   5. review_task / knowledge_point 预留间隔重复算法字段，便于平滑升级
-- ============================================================================
CREATE DATABASE IF NOT EXISTS `kaoyan_study` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `kaoyan_study`;

-- 1. 科目管理 -----------------------------------------------------------------
CREATE TABLE `subject` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `code`        VARCHAR(20)  NOT NULL COMMENT '科目编码：M2数学二/E2英语二/408/POL政治',
  `name`        VARCHAR(50)  NOT NULL COMMENT '科目名称',
  `sort_order`  INT          NOT NULL DEFAULT 0 COMMENT '展示顺序',
  `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '1启用 0停用（政治先停用）',
  `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_subject_code` (`code`)
) ENGINE=InnoDB COMMENT='科目管理';

-- 2. 章节管理（支持多级：408 -> 数据结构 -> 树与二叉树）------------------------
CREATE TABLE `chapter` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `subject_id`  BIGINT       NOT NULL COMMENT '所属科目',
  `parent_id`   BIGINT       DEFAULT NULL COMMENT '父章节，NULL为顶层',
  `name`        VARCHAR(100) NOT NULL COMMENT '章节名称',
  `level`       TINYINT      NOT NULL DEFAULT 1 COMMENT '层级：1学科 2章节 3子章节',
  `sort_order`  INT          NOT NULL DEFAULT 0,
  `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_chapter_subject` (`subject_id`),
  KEY `idx_chapter_parent` (`parent_id`),
  CONSTRAINT `fk_chapter_subject` FOREIGN KEY (`subject_id`) REFERENCES `subject` (`id`)
) ENGINE=InnoDB COMMENT='章节管理';

-- 3. 知识点管理（当前状态 + 预留复习算法字段）-----------------------------------
CREATE TABLE `knowledge_point` (
  `id`              BIGINT         NOT NULL AUTO_INCREMENT COMMENT '主键',
  `subject_id`      BIGINT         NOT NULL COMMENT '所属科目',
  `chapter_id`      BIGINT         NOT NULL COMMENT '所属章节',
  `name`            VARCHAR(150)   NOT NULL COMMENT '知识点名称',
  `content`         TEXT           DEFAULT NULL COMMENT '知识点内容',
  `related_ids`     VARCHAR(500)   DEFAULT NULL COMMENT '关联知识点id列表，逗号分隔',
  `source`          VARCHAR(255)   DEFAULT NULL COMMENT '资料来源：教材/大纲/真题/王道课程',
  `study_status`    VARCHAR(20)    NOT NULL DEFAULT '未学习' COMMENT '未学习/学习中/待巩固/基本掌握/熟练掌握',
  `mastery_score`   DECIMAL(5,2)   DEFAULT NULL COMMENT '综合掌握度(由程序按自评+正确率+回忆+复习计算)',
  `self_rating`     TINYINT        DEFAULT NULL COMMENT '用户自评 1-5',
  `first_studied_at` DATETIME      DEFAULT NULL COMMENT '首次学习时间',
  `last_studied_at`  DATETIME      DEFAULT NULL COMMENT '最近学习时间',
  `last_reviewed_at` DATETIME      DEFAULT NULL COMMENT '最近复习时间',
  `next_review_date` DATE          DEFAULT NULL COMMENT '下次复习日期(预留)',
  `interval_days`   INT            NOT NULL DEFAULT 0 COMMENT '当前复习间隔天数(预留SM-2/FSRS)',
  `ease_factor`     DECIMAL(4,2)   NOT NULL DEFAULT 2.50 COMMENT '难易因子(预留)',
  `review_count`    INT            NOT NULL DEFAULT 0 COMMENT '累计复习次数',
  `created_at`      DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`      DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_kp_subject` (`subject_id`),
  KEY `idx_kp_chapter` (`chapter_id`),
  KEY `idx_kp_status` (`study_status`),
  CONSTRAINT `fk_kp_subject` FOREIGN KEY (`subject_id`) REFERENCES `subject` (`id`),
  CONSTRAINT `fk_kp_chapter` FOREIGN KEY (`chapter_id`) REFERENCES `chapter` (`id`)
) ENGINE=InnoDB COMMENT='知识点管理（当前状态）';

-- 4. 学习计划（四级：长期/月/周/日，用户制定，AI 不得擅改）----------------------
CREATE TABLE `study_plan` (
  `id`             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `parent_id`      BIGINT       DEFAULT NULL COMMENT '上级计划id',
  `level`          VARCHAR(10)  NOT NULL COMMENT 'LONG长期/MONTH月/WEEK周/DAY日',
  `title`          VARCHAR(200) NOT NULL COMMENT '计划名称',
  `subject_id`     BIGINT       DEFAULT NULL COMMENT '所属科目(全科可空)',
  `chapter_id`     BIGINT       DEFAULT NULL COMMENT '所属章节',
  `start_date`     DATE         NOT NULL COMMENT '开始日期',
  `end_date`       DATE         NOT NULL COMMENT '结束日期',
  `planned_hours`  DECIMAL(6,2) DEFAULT NULL COMMENT '预计学习时长(小时)',
  `goal`           TEXT         DEFAULT NULL COMMENT '完成目标',
  `status`         VARCHAR(20)  NOT NULL DEFAULT '未开始' COMMENT '未开始/进行中/已完成/部分完成/未完成',
  `created_by`     VARCHAR(10)  NOT NULL DEFAULT 'USER' COMMENT 'USER用户制定(长期计划恒为USER)',
  `created_at`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_plan_level` (`level`),
  KEY `idx_plan_dates` (`start_date`,`end_date`),
  CONSTRAINT `fk_plan_subject` FOREIGN KEY (`subject_id`) REFERENCES `subject` (`id`)
) ENGINE=InnoDB COMMENT='学习计划';

-- 5. 每日学习任务（区分来源 USER / AI，AI 任务需用户确认）----------------------
CREATE TABLE `study_task` (
  `id`                 BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `plan_id`            BIGINT       DEFAULT NULL COMMENT '来源计划id(可空)',
  `subject_id`         BIGINT       DEFAULT NULL COMMENT '所属科目',
  `chapter_id`         BIGINT       DEFAULT NULL COMMENT '所属章节',
  `knowledge_point_id` BIGINT       DEFAULT NULL COMMENT '关联知识点',
  `title`              VARCHAR(200) NOT NULL COMMENT '任务名称',
  `plan_date`          DATE         NOT NULL COMMENT '计划日期',
  `planned_minutes`    INT          DEFAULT NULL COMMENT '预计时长(分钟)',
  `actual_minutes`     INT          NOT NULL DEFAULT 0 COMMENT '实际时长(分钟)',
  `status`             VARCHAR(20)  NOT NULL DEFAULT '未开始' COMMENT '未开始/进行中/已完成/部分完成/未完成',
  `source`             VARCHAR(10)  NOT NULL DEFAULT 'USER' COMMENT 'USER用户计划/AI辅助',
  `ai_reason`          VARCHAR(255) DEFAULT NULL COMMENT 'AI生成原因说明',
  `confirmed_by_user`  TINYINT      NOT NULL DEFAULT 1 COMMENT 'AI任务是否经用户确认 0否 1是',
  `created_at`         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_task_date` (`plan_date`),
  KEY `idx_task_source` (`source`),
  KEY `idx_task_kp` (`knowledge_point_id`),
  CONSTRAINT `fk_task_plan` FOREIGN KEY (`plan_id`) REFERENCES `study_plan` (`id`),
  CONSTRAINT `fk_task_kp` FOREIGN KEY (`knowledge_point_id`) REFERENCES `knowledge_point` (`id`)
) ENGINE=InnoDB COMMENT='每日学习任务';

-- 6. 实际学习记录（流水，只增不覆盖）-------------------------------------------
CREATE TABLE `study_record` (
  `id`                 BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `task_id`            BIGINT       DEFAULT NULL COMMENT '关联任务',
  `knowledge_point_id` BIGINT       DEFAULT NULL COMMENT '关联知识点',
  `subject_id`         BIGINT       DEFAULT NULL COMMENT '所属科目',
  `study_date`         DATE         NOT NULL COMMENT '学习日期',
  `duration_minutes`   INT          NOT NULL DEFAULT 0 COMMENT '学习时长(分钟)',
  `content`            TEXT         DEFAULT NULL COMMENT '学习内容',
  `self_rating`        TINYINT      DEFAULT NULL COMMENT '自我评价 1-5',
  `completion_status`  VARCHAR(20)  DEFAULT NULL COMMENT '完成情况',
  `created_at`         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_record_date` (`study_date`),
  KEY `idx_record_kp` (`knowledge_point_id`),
  CONSTRAINT `fk_record_task` FOREIGN KEY (`task_id`) REFERENCES `study_task` (`id`),
  CONSTRAINT `fk_record_kp` FOREIGN KEY (`knowledge_point_id`) REFERENCES `knowledge_point` (`id`)
) ENGINE=InnoDB COMMENT='实际学习记录（历史流水）';

-- 7. 复习任务（一个知识点可产生多次复习）---------------------------------------
CREATE TABLE `review_task` (
  `id`                 BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `knowledge_point_id` BIGINT       NOT NULL COMMENT '关联知识点',
  `review_date`        DATE         NOT NULL COMMENT '计划复习日期',
  `review_reason`      VARCHAR(100) DEFAULT NULL COMMENT '复习原因：首次/定期/逾期/薄弱/错题触发',
  `interval_step`      INT          DEFAULT NULL COMMENT '第几天复习：1/3/7/14/30',
  `status`             VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING待办/DONE已完成/OVERDUE已逾期',
  `result`             VARCHAR(20)  DEFAULT NULL COMMENT '掌握/基本掌握/忘记',
  `recall_score`       TINYINT      DEFAULT NULL COMMENT '主动回忆评分 1-5',
  `reviewed_at`        DATETIME     DEFAULT NULL COMMENT '实际完成时间',
  `created_at`         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_review_date` (`review_date`),
  KEY `idx_review_status` (`status`),
  KEY `idx_review_kp` (`knowledge_point_id`),
  CONSTRAINT `fk_review_kp` FOREIGN KEY (`knowledge_point_id`) REFERENCES `knowledge_point` (`id`)
) ENGINE=InnoDB COMMENT='复习任务';

-- 8. 题目管理 -----------------------------------------------------------------
CREATE TABLE `question` (
  `id`                 BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `subject_id`         BIGINT       NOT NULL COMMENT '所属科目',
  `chapter_id`         BIGINT       DEFAULT NULL COMMENT '所属章节',
  `knowledge_point_id` BIGINT       DEFAULT NULL COMMENT '关联知识点',
  `type`               VARCHAR(20)  NOT NULL COMMENT '单选/多选/填空/简答/计算',
  `source`             VARCHAR(50)  NOT NULL DEFAULT 'AI生成' COMMENT '真题/教材/AI生成',
  `source_detail`      VARCHAR(255) DEFAULT NULL COMMENT '出处详情：如 2022年真题第7题',
  `content`            TEXT         NOT NULL COMMENT '题目内容',
  `options`            JSON         DEFAULT NULL COMMENT '选项(JSON数组)',
  `answer`             TEXT         DEFAULT NULL COMMENT '标准答案',
  `analysis`           TEXT         DEFAULT NULL COMMENT '解析',
  `difficulty`         TINYINT      DEFAULT NULL COMMENT '难度 1-5',
  `verified`           TINYINT      NOT NULL DEFAULT 0 COMMENT '是否经人工核查纠错 0否 1是',
  `created_at`         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_q_subject` (`subject_id`),
  KEY `idx_q_kp` (`knowledge_point_id`),
  CONSTRAINT `fk_q_kp` FOREIGN KEY (`knowledge_point_id`) REFERENCES `knowledge_point` (`id`)
) ENGINE=InnoDB COMMENT='题目管理';

-- 9. 错题管理 -----------------------------------------------------------------
CREATE TABLE `wrong_question` (
  `id`                 BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `question_id`        BIGINT       NOT NULL COMMENT '关联题目',
  `knowledge_point_id` BIGINT       DEFAULT NULL COMMENT '关联知识点',
  `wrong_count`        INT          NOT NULL DEFAULT 1 COMMENT '累计错误次数',
  `error_reason`       VARCHAR(50)  DEFAULT NULL COMMENT '概念不清楚/公式或定义记忆错误/解题思路错误/知识点混淆/审题错误/计算失误/粗心或其他',
  `note`               TEXT         DEFAULT NULL COMMENT '错因补充说明',
  `last_wrong_at`      DATETIME     DEFAULT NULL COMMENT '最近错误时间',
  `is_resolved`        TINYINT      NOT NULL DEFAULT 0 COMMENT '是否已攻克 0否 1是',
  `created_at`         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_wq_question` (`question_id`),
  KEY `idx_wq_kp` (`knowledge_point_id`),
  CONSTRAINT `fk_wq_question` FOREIGN KEY (`question_id`) REFERENCES `question` (`id`)
) ENGINE=InnoDB COMMENT='错题管理';

-- 10. 答题记录（每次作答流水）--------------------------------------------------
CREATE TABLE `quiz_record` (
  `id`                 BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  `question_id`        BIGINT        NOT NULL COMMENT '关联题目',
  `knowledge_point_id` BIGINT        DEFAULT NULL COMMENT '关联知识点',
  `review_task_id`     BIGINT        DEFAULT NULL COMMENT '关联复习任务(可空)',
  `user_answer`        TEXT          DEFAULT NULL COMMENT '用户作答',
  `is_correct`         TINYINT       DEFAULT NULL COMMENT '是否正确 1是 0否 NULL主观题待核',
  `score`              DECIMAL(5,2)  DEFAULT NULL COMMENT '评分',
  `duration_seconds`   INT           DEFAULT NULL COMMENT '作答耗时(秒)',
  `answered_at`        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '作答时间',
  PRIMARY KEY (`id`),
  KEY `idx_quiz_question` (`question_id`),
  KEY `idx_quiz_answered` (`answered_at`),
  CONSTRAINT `fk_quiz_question` FOREIGN KEY (`question_id`) REFERENCES `question` (`id`),
  CONSTRAINT `fk_quiz_review` FOREIGN KEY (`review_task_id`) REFERENCES `review_task` (`id`)
) ENGINE=InnoDB COMMENT='答题记录（历史流水）';

-- 11. AI 对话记录 --------------------------------------------------------------
CREATE TABLE `ai_conversation` (
  `id`                 BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `subject_id`         BIGINT       DEFAULT NULL COMMENT '所属科目',
  `knowledge_point_id` BIGINT       DEFAULT NULL COMMENT '关联知识点',
  `context`            JSON         DEFAULT NULL COMMENT '对话时的学习上下文快照',
  `role`               VARCHAR(10)  NOT NULL COMMENT 'USER用户/ASSISTANT助手',
  `content`            TEXT         NOT NULL COMMENT '消息内容',
  `quick_action`       VARCHAR(50)  DEFAULT NULL COMMENT '快捷功能类型',
  `created_at`         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_ai_kp` (`knowledge_point_id`),
  KEY `idx_ai_created` (`created_at`)
) ENGINE=InnoDB COMMENT='AI对话记录';

-- 初始化科目数据（政治 status=0，第一版暂不启用）--------------------------------
INSERT INTO `subject` (`code`,`name`,`sort_order`,`status`) VALUES
  ('408','408 计算机统考',1,1),
  ('M2','数学二',2,1),
  ('E2','英语二',3,1),
  ('POL','政治',4,0);
