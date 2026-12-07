-- =====================================================================
--  CMS 版建库脚本（一次性执行）
--  作用：新建 cms_db，把旧库 ssm_file_db 的用户与附件搬过来并加字段，
--        再建 3 张新表（栏目 / 文章 / 操作日志）。
--
--  前置条件：ssm_file_db 已存在（旧版 schema.sql + data.sql 跑过）。
--  执行顺序：cms-schema.sql → cms-data.sql
--  说明：ALTER 语句不可重复执行（MySQL 不支持 ADD COLUMN IF NOT EXISTS），
--        需要重来请先 DROP DATABASE cms_db。
-- =====================================================================

CREATE DATABASE IF NOT EXISTS cms_db
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_general_ci;

-- ---------------------------------------------------------------------
-- 1. 同实例跨库搬表：结构与数据一起过来
-- ---------------------------------------------------------------------
CREATE TABLE cms_db.sys_user LIKE ssm_file_db.sys_user;
CREATE TABLE cms_db.file_info LIKE ssm_file_db.file_info;

INSERT INTO cms_db.sys_user SELECT * FROM ssm_file_db.sys_user;
INSERT INTO cms_db.file_info SELECT * FROM ssm_file_db.file_info;

USE cms_db;

-- ---------------------------------------------------------------------
-- 2. 角色与权限（三表）：用户 → 角色 → 权限
--    老库的 sys_user.role（数字）在这里只是一段待迁移的中间状态，
--    回填完 role_id 就删掉，避免「两套角色字段各说各话」。
-- ---------------------------------------------------------------------
CREATE TABLE sys_role
(
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    code        VARCHAR(30) NOT NULL COMMENT 'reader / editor / admin',
    name        VARCHAR(30) NOT NULL,
    level       TINYINT     NOT NULL COMMENT '0 读者 / 1 编辑 / 2 管理员',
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
       (3, 'admin', '管理员', 2, '全部功能：审核、日志、用户与角色');

CREATE TABLE sys_permission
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
       (8, 'user:manage', '用户与角色管理', '系统', 80);

CREATE TABLE sys_role_permission
(
    role_id       BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    PRIMARY KEY (role_id, permission_id),
    KEY idx_perm (permission_id),
    CONSTRAINT fk_rp_role FOREIGN KEY (role_id) REFERENCES sys_role (id) ON DELETE CASCADE,
    CONSTRAINT fk_rp_perm FOREIGN KEY (permission_id) REFERENCES sys_permission (id) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='角色-权限';

INSERT INTO sys_role_permission (role_id, permission_id)
VALUES (2, 1), (2, 2), (2, 3), (2, 5), (2, 6),
       (3, 1), (3, 2), (3, 3), (3, 4), (3, 5), (3, 6), (3, 7), (3, 8);

-- 用户表：加 role_id 与逻辑删除。
-- 老库 sys_user 没有角色字段，新建账号默认按「读者」入库，
-- 具体谁是什么角色由 cms-data.sql 按账号指定（admin 管理员 / editor 编辑 …）。
ALTER TABLE sys_user
    ADD COLUMN role_id BIGINT  NOT NULL DEFAULT 1 COMMENT '外键 → sys_role.id，默认读者' AFTER real_name,
    ADD COLUMN deleted TINYINT NOT NULL DEFAULT 0 COMMENT 'MyBatis-Plus 逻辑删除 0/1';

ALTER TABLE sys_user
    ADD CONSTRAINT fk_user_role FOREIGN KEY (role_id) REFERENCES sys_role (id);

-- ---------------------------------------------------------------------
-- 3. 附件表：复用 file_info，加文章关联与逻辑删除
--    status 语义收敛为 1 正常 / 0 停用；删除只由 deleted 表达
-- ---------------------------------------------------------------------
ALTER TABLE file_info
    ADD COLUMN article_id BIGINT  DEFAULT NULL COMMENT '关联文章，可为空：先上传后引用' AFTER uploader_id,
    ADD COLUMN deleted    TINYINT NOT NULL DEFAULT 0 COMMENT 'MyBatis-Plus 逻辑删除 0/1';

-- 旧版 status = 0 表示「已删除」，把语义搬到 deleted，status 归位为正常
UPDATE file_info SET deleted = 1, status = 1 WHERE status = 0;
-- 旧版 status = 2 表示「已冻结」，CMS 不再冻结下载，统一归为正常
UPDATE file_info SET status = 1 WHERE status = 2;

ALTER TABLE file_info
    ADD KEY idx_article (article_id),
    ADD KEY idx_uploader (uploader_id);

-- ---------------------------------------------------------------------
-- 4. 栏目（两级树，parent_id = 0 为一级）
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cms_category
(
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    parent_id   BIGINT      NOT NULL DEFAULT 0 COMMENT '0 表示一级栏目',
    name        VARCHAR(50) NOT NULL COMMENT '栏目名称',
    code        VARCHAR(50) NOT NULL COMMENT '英文标识，前台 URL 用',
    sort        INT         NOT NULL DEFAULT 0 COMMENT '排序，越小越前',
    status      TINYINT     NOT NULL DEFAULT 1 COMMENT '1 启用 / 0 停用',
    deleted     TINYINT     NOT NULL DEFAULT 0 COMMENT 'MyBatis-Plus 逻辑删除',
    create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_code (code),
    KEY idx_parent (parent_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='栏目';

-- ---------------------------------------------------------------------
-- 5. 文章
--    status 1 草稿 / 2 已发布 / 3 已下架；deleted 独立表达删除
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cms_article
(
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    category_id  BIGINT       NOT NULL COMMENT '所属栏目',
    title        VARCHAR(200) NOT NULL,
    summary      VARCHAR(500)          DEFAULT NULL,
    content      MEDIUMTEXT COMMENT '富文本 HTML，入库前白名单过滤',
    cover_path   VARCHAR(300)          DEFAULT NULL COMMENT '封面图访问路径，如 /media/12',
    author_id    BIGINT UNSIGNED NOT NULL COMMENT '外键 → sys_user.id',
    status       TINYINT      NOT NULL DEFAULT 1 COMMENT '1 草稿 / 2 待审核 / 3 已发布 / 4 已下架',
    view_count   INT          NOT NULL DEFAULT 0,
    seo_keywords VARCHAR(200)          DEFAULT NULL,
    publish_time DATETIME              DEFAULT NULL COMMENT '改为已发布时写入',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted      TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    -- 前台按「栏目 + 状态 + 发布时间」过滤，这条联合索引直接命中
    KEY idx_cat_status (category_id, status, publish_time),
    KEY idx_author (author_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='文章';

-- ---------------------------------------------------------------------
-- 6. 后台操作日志（只追加）
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_log
(
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    operator_id BIGINT UNSIGNED      DEFAULT NULL COMMENT '外键 → sys_user.id',
    operator    VARCHAR(50) NOT NULL COMMENT '操作账号快照',
    module      VARCHAR(50) NOT NULL,
    action      VARCHAR(50) NOT NULL,
    target_id   BIGINT               DEFAULT NULL,
    detail      VARCHAR(500)         DEFAULT NULL,
    ip          VARCHAR(50)          DEFAULT NULL,
    create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_time (create_time)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='后台操作日志';

-- ---------------------------------------------------------------------
-- 7. 附件下载日志（v1.1 的实体存在但表没建，切面写入一直失败）
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS download_log
(
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    file_id         BIGINT UNSIGNED NOT NULL COMMENT '被下载文件',
    origin_name     VARCHAR(255)    NOT NULL COMMENT '文件名快照',
    downloader_id   BIGINT UNSIGNED NOT NULL,
    downloader_name VARCHAR(50)     NOT NULL,
    download_time   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ip              VARCHAR(50)              DEFAULT NULL,
    PRIMARY KEY (id),
    KEY idx_file (file_id),
    KEY idx_downloader (downloader_id),
    KEY idx_time (download_time)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='附件下载日志';

-- ---------------------------------------------------------------------
-- 8. 外键：让「六表关联」成为数据库约束，而不只是文档里的一句话
-- ---------------------------------------------------------------------
ALTER TABLE cms_article
    ADD CONSTRAINT fk_article_category FOREIGN KEY (category_id) REFERENCES cms_category (id),
    ADD CONSTRAINT fk_article_author FOREIGN KEY (author_id) REFERENCES sys_user (id);

ALTER TABLE file_info
    ADD CONSTRAINT fk_file_article FOREIGN KEY (article_id) REFERENCES cms_article (id)
        ON DELETE SET NULL;

ALTER TABLE sys_log
    ADD CONSTRAINT fk_log_operator FOREIGN KEY (operator_id) REFERENCES sys_user (id)
        ON DELETE SET NULL;

-- 自检：确认库、表、外键、角色权限矩阵都在
SELECT DATABASE() AS current_db;
SHOW TABLES;
SELECT r.code AS role_code, r.name, COUNT(rp.permission_id) AS perm_count
FROM sys_role r
         LEFT JOIN sys_role_permission rp ON rp.role_id = r.id
GROUP BY r.id, r.code, r.name, r.level
ORDER BY r.level;
