INSERT INTO subject (code, name, sort_order, status) VALUES
  ('408','408 计算机统考',1,1),
  ('M2','数学二',2,1),
  ('E2','英语二',3,1),
  ('POL','政治',4,0);

-- 408 数据结构章节（前 3 章试点）
INSERT INTO chapter (subject_id, parent_id, name, level, sort_order) VALUES
  (1, NULL, '数据结构', 1, 1),
  (1, 1, '线性表', 2, 1),
  (1, 1, '栈和队列', 2, 2),
  (1, 1, '树与二叉树', 2, 3);
