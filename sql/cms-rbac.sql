-- =====================================================================
-- cms_db 升级脚本：三档角色 → 角色/权限三张表（RBAC）
--
-- 适用：已经跑过 cms-schema.sql + cms-data.sql 的库（把 sys_user.role 升级为 role_id）。
-- 全新安装不需要单独跑这个文件——cms-schema.sql 已经把结果做进去了。
--
-- 本脚本只跑一次：含 DROP COLUMN 与 ADD CONSTRAINT，重复执行会报「已存在」。
-- 执行前请备份：mysqldump -uroot -p cms_db > cms_db_backup.sql
-- =====================================================================

USE cms_db;

-- ---------------------------------------------------------------------
-- 1. 角色表：三档角色是初始化数据，运行期只读
--    level 保留「数值比较」，这样「至少编辑才能进后台」仍是一句比较
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_role
(
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    code        VARCHAR(30) NOT NULL COMMENT 'reader / editor / admin',
    name        VARCHAR(30) NOT NULL COMMENT '角色名称',
    level       TINYINT     NOT NULL COMMENT '权限高低：0 读者 / 1 编辑 / 2 管理员',
    remark      VARCHAR(200)         DEFAULT NULL,
    create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_code (code),
    KEY idx_level (level)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='角色';

INSERT INTO sys_role (id, code, name, level, remark)
VALUES (1, 'reader', '读者', 0, '只能浏览前台，不能进后台'),
       (2, 'editor', '编辑', 1, '管理栏目、自己的文章与附件，可提交审核'),
       (3, 'admin', '管理员', 2, '全部功能：审核、日志、用户与角色')
ON DUPLICATE KEY UPDATE name = VALUES(name), level = VALUES(level), remark = VALUES(remark);

-- ---------------------------------------------------------------------
-- 2. 权限项：code 与 PermissionConst 里的字符串一一对应
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_permission
(
    id     BIGINT      NOT NULL AUTO_INCREMENT,
    code   VARCHAR(50) NOT NULL COMMENT '模块:动作',
    name   VARCHAR(50) NOT NULL,
    module VARCHAR(30) NOT NULL,
    sort   INT         NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_perm_code (code)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='权限项';

INSERT INTO sys_permission (id, code, name, module, sort)
VALUES (1, 'article:read', '查看文章', '文章', 10),
       (2, 'article:write', '编辑文章', '文章', 20),
       (3, 'article:publish', '发布/下架文章', '文章', 30),
       (4, 'article:audit', '审核文章', '文章', 40),
       (5, 'category:manage', '栏目管理', '栏目', 50),
       (6, 'attachment:manage', '附件管理', '附件', 60),
       (7, 'log:view', '查看操作日志', '系统', 70),
       (8, 'user:manage', '用户与角色管理', '系统', 80)
ON DUPLICATE KEY UPDATE name = VALUES(name), module = VALUES(module), sort = VALUES(sort);

-- ---------------------------------------------------------------------
-- 3. 角色-权限：多对多。给角色加权限只改这张表，不改代码
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_role_permission
(
    role_id       BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    PRIMARY KEY (role_id, permission_id),
    KEY idx_perm (permission_id),
    CONSTRAINT fk_rp_role FOREIGN KEY (role_id) REFERENCES sys_role (id) ON DELETE CASCADE,
    CONSTRAINT fk_rp_perm FOREIGN KEY (permission_id) REFERENCES sys_permission (id) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='角色-权限';

-- 编辑：文章读写发布 + 栏目 + 附件（不含审核、日志、用户管理）
INSERT IGNORE INTO sys_role_permission (role_id, permission_id)
VALUES (2, 1), (2, 2), (2, 3), (2, 5), (2, 6);

-- 管理员：全部
INSERT IGNORE INTO sys_role_permission (role_id, permission_id)
VALUES (3, 1), (3, 2), (3, 3), (3, 4), (3, 5), (3, 6), (3, 7), (3, 8);

-- 读者：后台权限为空（前台不需要登录）

-- ---------------------------------------------------------------------
-- 4. 用户表：role(数字) → role_id(外键)
--    分三步走：加列 → 按 level 回填 → 去掉旧列，避免迁移期间数据丢失
-- ---------------------------------------------------------------------
ALTER TABLE sys_user
    ADD COLUMN role_id BIGINT NULL COMMENT '外键 → sys_role.id' AFTER role;

UPDATE sys_user u
    JOIN sys_role r ON r.level = u.role
SET u.role_id = r.id
WHERE u.role_id IS NULL;

-- 保底：没有匹配上角色的账号按读者处理，不留 NULL
UPDATE sys_user SET role_id = 1 WHERE role_id IS NULL;

ALTER TABLE sys_user
    MODIFY COLUMN role_id BIGINT NOT NULL COMMENT '外键 → sys_role.id';

ALTER TABLE sys_user
    ADD CONSTRAINT fk_user_role FOREIGN KEY (role_id) REFERENCES sys_role (id);

ALTER TABLE sys_user DROP COLUMN role;

-- ---------------------------------------------------------------------
-- 5. 下载日志表（v1.1 的 download_log 从未随建表脚本落库，
--    实体有、表没有，切面写入一直失败——这里补上）
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS download_log
(
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    file_id         BIGINT UNSIGNED NOT NULL COMMENT '被下载文件',
    origin_name     VARCHAR(255) NOT NULL COMMENT '文件名快照，文件改名后仍可追溯',
    downloader_id   BIGINT UNSIGNED NOT NULL,
    downloader_name VARCHAR(50)  NOT NULL,
    download_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ip              VARCHAR(50)           DEFAULT NULL,
    PRIMARY KEY (id),
    KEY idx_file (file_id),
    KEY idx_downloader (downloader_id),
    KEY idx_time (download_time)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='附件下载日志';

-- ---------------------------------------------------------------------
-- 6. 外键：把「六表关联」从口头约定变成数据库约束
--    类型必须先对齐（两边都是 BIGINT / BIGINT UNSIGNED），否则建约束会报 3780
-- ---------------------------------------------------------------------
ALTER TABLE cms_article
    MODIFY COLUMN author_id BIGINT UNSIGNED NOT NULL COMMENT '外键 → sys_user.id';

ALTER TABLE sys_log
    MODIFY COLUMN operator_id BIGINT UNSIGNED DEFAULT NULL COMMENT '外键 → sys_user.id';

ALTER TABLE cms_article
    ADD CONSTRAINT fk_article_category FOREIGN KEY (category_id) REFERENCES cms_category (id),
    ADD CONSTRAINT fk_article_author FOREIGN KEY (author_id) REFERENCES sys_user (id);

-- 附件与文章：文章走逻辑删除，物理删除时把附件解绑即可，不连带删文件
ALTER TABLE file_info
    ADD CONSTRAINT fk_file_article FOREIGN KEY (article_id) REFERENCES cms_article (id)
        ON DELETE SET NULL;

-- 日志只留账号快照，用户真被物理删除时置空，不阻断删除
ALTER TABLE sys_log
    ADD CONSTRAINT fk_log_operator FOREIGN KEY (operator_id) REFERENCES sys_user (id)
        ON DELETE SET NULL;

-- ---------------------------------------------------------------------
-- 自检
-- ---------------------------------------------------------------------
SELECT r.code AS role_code, r.name, COUNT(rp.permission_id) AS perm_count
FROM sys_role r
         LEFT JOIN sys_role_permission rp ON rp.role_id = r.id
GROUP BY r.id, r.code, r.name, r.level
ORDER BY r.level;

SELECT u.username, r.name AS role_name
FROM sys_user u
         LEFT JOIN sys_role r ON r.id = u.role_id
ORDER BY u.id;
