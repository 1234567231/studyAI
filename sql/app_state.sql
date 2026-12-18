-- 前端状态快照表：阶段2过渡层。前端保持原有交互逻辑，状态整体入库，关网页不丢。
-- 用法：与 sql/schema.sql 在同一个库执行。
CREATE TABLE IF NOT EXISTS `app_state` (
  `id`         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `state_key`  VARCHAR(50)  NOT NULL COMMENT '状态键，默认 main',
  `payload`    LONGTEXT     NOT NULL COMMENT '前端状态JSON（settings/subjects/points/tasks/reviews/wrongs/records/quiz）',
  `updated_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最近保存时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_state_key` (`state_key`)
) ENGINE=InnoDB COMMENT='前端状态快照（过渡层）';
