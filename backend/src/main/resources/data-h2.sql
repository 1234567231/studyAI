-- 初始化数据（幂等）：文件库每次启动都会执行，用 WHERE NOT EXISTS 避免重复插入报错

INSERT INTO subject (code, name, sort_order, status)
SELECT '408','408 计算机统考',1,1 WHERE NOT EXISTS (SELECT 1 FROM subject WHERE code='408');
INSERT INTO subject (code, name, sort_order, status)
SELECT 'M2','数学二',2,1 WHERE NOT EXISTS (SELECT 1 FROM subject WHERE code='M2');
INSERT INTO subject (code, name, sort_order, status)
SELECT 'E2','英语二',3,1 WHERE NOT EXISTS (SELECT 1 FROM subject WHERE code='E2');
INSERT INTO subject (code, name, sort_order, status)
SELECT 'POL','政治',4,0 WHERE NOT EXISTS (SELECT 1 FROM subject WHERE code='POL');

INSERT INTO chapter (subject_id, parent_id, name, level, sort_order)
SELECT 1, NULL, '数据结构', 1, 1 WHERE NOT EXISTS (SELECT 1 FROM chapter WHERE subject_id=1 AND name='数据结构' AND level=1);
INSERT INTO chapter (subject_id, parent_id, name, level, sort_order)
SELECT 1, 1, '线性表', 2, 1 WHERE NOT EXISTS (SELECT 1 FROM chapter WHERE subject_id=1 AND name='线性表');
INSERT INTO chapter (subject_id, parent_id, name, level, sort_order)
SELECT 1, 1, '栈和队列', 2, 2 WHERE NOT EXISTS (SELECT 1 FROM chapter WHERE subject_id=1 AND name='栈和队列');
INSERT INTO chapter (subject_id, parent_id, name, level, sort_order)
SELECT 1, 1, '树与二叉树', 2, 3 WHERE NOT EXISTS (SELECT 1 FROM chapter WHERE subject_id=1 AND name='树与二叉树');
