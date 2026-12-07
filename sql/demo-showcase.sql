-- =====================================================================
-- 答辩数据库演示脚本（按顺序执行即可，每条查询都带标题）
--
-- 用法：
--   mysql -uroot -p < sql/demo-showcase.sql
-- 或者在 Navicat / Workbench / DataGrip 中整文件执行。
--
-- 演示动线：表清单 → 外键 → 角色权限矩阵 → 用户角色 → 文章状态
--          → 六表联查 → 前台可见性 → 索引与 EXPLAIN → 窗口函数
-- =====================================================================

USE cms_db;

SELECT '===== 1. 九张表：用户/角色/权限/栏目/文章/附件/两类日志 =====' AS 演示步骤;
SELECT TABLE_NAME AS 表名, TABLE_COMMENT AS 说明, TABLE_ROWS AS 估算行数
FROM information_schema.TABLES
WHERE TABLE_SCHEMA = 'cms_db'
ORDER BY TABLE_NAME;

SELECT '===== 2. 外键：关联由数据库约束保证，不是文档约定 =====' AS 演示步骤;
SELECT CONSTRAINT_NAME AS 外键名, TABLE_NAME AS 从表, COLUMN_NAME AS 从表字段,
       REFERENCED_TABLE_NAME AS 主表, REFERENCED_COLUMN_NAME AS 主表字段
FROM information_schema.KEY_COLUMN_USAGE
WHERE TABLE_SCHEMA = 'cms_db' AND REFERENCED_TABLE_NAME IS NOT NULL
ORDER BY TABLE_NAME, CONSTRAINT_NAME;

SELECT '===== 3. RBAC 授权矩阵：读者/编辑/管理员分别有哪些权限 =====' AS 演示步骤;
SELECT r.level AS 等级, r.code AS 角色编码, r.name AS 角色名,
       COALESCE(GROUP_CONCAT(p.code ORDER BY p.code SEPARATOR ', '), '（无）') AS 权限码
FROM sys_role r
LEFT JOIN sys_role_permission rp ON rp.role_id = r.id
LEFT JOIN sys_permission p ON p.id = rp.permission_id
GROUP BY r.id, r.level, r.code, r.name
ORDER BY r.level;

SELECT '===== 4. 用户 → 角色 → 权限数量 =====' AS 演示步骤;
SELECT u.id AS 用户ID, u.username AS 账号, u.real_name AS 姓名,
       r.name AS 角色, r.level AS 等级, COUNT(rp.permission_id) AS 权限数
FROM sys_user u
JOIN sys_role r ON r.id = u.role_id
LEFT JOIN sys_role_permission rp ON rp.role_id = r.id
WHERE u.deleted = 0
GROUP BY u.id, u.username, u.real_name, r.name, r.level
ORDER BY u.id;

SELECT '===== 5. 文章状态分布：四态流转 =====' AS 演示步骤;
SELECT CASE status WHEN 1 THEN '1 草稿' WHEN 2 THEN '2 已发布'
                   WHEN 3 THEN '3 已下架' WHEN 4 THEN '4 待审核' END AS 状态,
       COUNT(*) AS 篇数
FROM cms_article
WHERE deleted = 0
GROUP BY status
ORDER BY status;

SELECT '===== 6. 六表联查：文章 + 栏目 + 作者 + 角色 + 附件 + 下载 =====' AS 演示步骤;
SELECT a.id AS 文章ID, a.title AS 标题, c.name AS 栏目,
       u.username AS 作者, r.name AS 角色,
       CASE a.status WHEN 1 THEN '草稿' WHEN 2 THEN '已发布'
                     WHEN 3 THEN '已下架' ELSE '待审核' END AS 状态,
       COUNT(DISTINCT f.id) AS 附件数,
       COALESCE(SUM(f.download_count), 0) AS 下载总数
FROM cms_article a
JOIN cms_category c ON c.id = a.category_id
JOIN sys_user u ON u.id = a.author_id
JOIN sys_role r ON r.id = u.role_id
LEFT JOIN file_info f ON f.article_id = a.id AND f.deleted = 0
WHERE a.deleted = 0
GROUP BY a.id, a.title, c.name, u.username, r.name, a.status
ORDER BY a.id
LIMIT 10;

SELECT '===== 7. 前台可见性唯一出口：status=2 且 publish_time <= now() =====' AS 演示步骤;
SELECT id AS 文章ID, title AS 标题, publish_time AS 发布时间
FROM cms_article
WHERE deleted = 0 AND status = 2 AND publish_time <= NOW()
ORDER BY publish_time DESC
LIMIT 5;

SELECT '===== 8. 索引：联合索引直接命中前台列表查询 =====' AS 演示步骤;
SHOW INDEX FROM cms_article;

SELECT '===== 9. EXPLAIN：看查询是否走索引 =====' AS 演示步骤;
EXPLAIN
SELECT id, title, publish_time
FROM cms_article
WHERE category_id = 1 AND status = 2 AND publish_time <= NOW()
ORDER BY publish_time DESC;

SELECT '===== 10. 窗口函数：每个一级栏目最新 3 篇（替代 N+1 循环查询） =====' AS 演示步骤;
SELECT t.root_category_id AS 一级栏目ID, t.id AS 文章ID, t.title AS 标题, t.rn AS 排名
FROM (
    SELECT a.id, a.title, a.publish_time,
           CASE WHEN c.parent_id = 0 THEN c.id ELSE c.parent_id END AS root_category_id,
           ROW_NUMBER() OVER (
               PARTITION BY CASE WHEN c.parent_id = 0 THEN c.id ELSE c.parent_id END
               ORDER BY a.publish_time DESC, a.id DESC
           ) AS rn
    FROM cms_article a
    JOIN cms_category c ON c.id = a.category_id
    WHERE a.deleted = 0 AND a.status = 2 AND a.publish_time <= NOW()
) t
WHERE t.rn <= 3
ORDER BY t.root_category_id, t.rn;

SELECT '===== 演示结束 =====' AS 演示步骤;
