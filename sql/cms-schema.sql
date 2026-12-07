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
-- 2. 用户表：加角色与逻辑删除
--    role 0 读者 / 1 编辑 / 2 管理员，数值即权限高低
-- ---------------------------------------------------------------------
ALTER TABLE sys_user
    ADD COLUMN role    TINYINT NOT NULL DEFAULT 0 COMMENT '0 读者 / 1 编辑 / 2 管理员' AFTER real_name,
    ADD COLUMN deleted TINYINT NOT NULL DEFAULT 0 COMMENT 'MyBatis-Plus 逻辑删除 0/1';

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
    author_id    BIGINT       NOT NULL,
    status       TINYINT      NOT NULL DEFAULT 1 COMMENT '1 草稿 / 2 已发布 / 3 已下架',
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
    operator_id BIGINT               DEFAULT NULL,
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

-- 自检：确认库、表、字段都在
SELECT DATABASE() AS current_db;
SHOW TABLES;
