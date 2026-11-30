-- =====================================================================
--  基于 SSM 的资料上传下载系统 —— 建表脚本
--  适用：MySQL 5.7 及以上，字符集 utf8mb4
--  执行顺序：先 schema.sql，再 data.sql
--  说明：密码字段与盐分列存储，全库不存在明文口令（一票否决项）
-- =====================================================================

CREATE DATABASE IF NOT EXISTS ssm_file_db
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_general_ci;

USE ssm_file_db;

-- ---------------------------------------------------------------------
-- 1. 用户表
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS download_log;
DROP TABLE IF EXISTS file_info;
DROP TABLE IF EXISTS sys_user;

CREATE TABLE sys_user
(
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    username    VARCHAR(50)     NOT NULL COMMENT '登录账号',
    password    CHAR(64)        NOT NULL COMMENT 'SHA-256(salt+明文) 的十六进制摘要，禁止明文',
    salt        CHAR(32)        NOT NULL COMMENT '随机盐（16 字节的十六进制表示）',
    real_name   VARCHAR(50)              DEFAULT NULL COMMENT '真实姓名',
    create_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    status      TINYINT         NOT NULL DEFAULT 1 COMMENT '1 正常 / 0 停用',
    PRIMARY KEY (id),
    UNIQUE KEY uk_sys_user_username (username)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='用户表';

-- ---------------------------------------------------------------------
-- 2. 文件元信息表
--    磁盘存文件、数据库存元数据：origin_name 只入库，store_name 才是磁盘文件名
-- ---------------------------------------------------------------------
CREATE TABLE file_info
(
    id                 BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键，下载唯一标识',
    origin_name        VARCHAR(255)    NOT NULL COMMENT '用户提交的原始文件名（含中文）',
    store_name         VARCHAR(120)    NOT NULL COMMENT '落盘文件名：UUID + 扩展名',
    file_path          VARCHAR(255)    NOT NULL COMMENT '相对上传根目录的路径，如 zhangsan/2026/11/document/xx.pdf',
    ext                VARCHAR(16)     NOT NULL COMMENT '扩展名，小写不含点',
    file_size          BIGINT          NOT NULL COMMENT '文件大小（字节）',
    content_type       VARCHAR(120)             DEFAULT NULL COMMENT '浏览器上报的 MIME 类型',
    uploader_id        BIGINT UNSIGNED NOT NULL COMMENT '上传人 ID',
    create_time        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
    status             TINYINT         NOT NULL DEFAULT 1 COMMENT '1 正常 / 2 已冻结（禁止下载）/ 0 已逻辑删除',
    download_count     INT             NOT NULL DEFAULT 0 COMMENT '下载次数',
    md5                CHAR(32)                 DEFAULT NULL COMMENT '文件 MD5，用于同用户重复上传去重',
    last_download_time DATETIME                 DEFAULT NULL COMMENT '最近一次下载时间',
    PRIMARY KEY (id),
    -- uploader_id 索引：列表页与归属校验都按上传人过滤，避免全表扫描
    KEY idx_file_info_uploader (uploader_id),
    -- 去重查询按 (uploader_id, md5) 命中，联合索引比单独 md5 更贴合真实查询
    KEY idx_file_info_uploader_md5 (uploader_id, md5)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='文件元信息表';

-- ---------------------------------------------------------------------
-- 3. 下载日志表（选做项 F5）
-- ---------------------------------------------------------------------
CREATE TABLE download_log
(
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    file_id         BIGINT UNSIGNED NOT NULL COMMENT '被下载文件 ID',
    origin_name     VARCHAR(255)             DEFAULT NULL COMMENT '冗余文件名，便于文件删除后仍可追溯',
    downloader_id   BIGINT UNSIGNED NOT NULL COMMENT '下载人 ID',
    downloader_name VARCHAR(50)              DEFAULT NULL COMMENT '下载人账号',
    download_time   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '下载时间',
    ip              VARCHAR(64)              DEFAULT NULL COMMENT '来源 IP',
    PRIMARY KEY (id),
    KEY idx_download_log_file (file_id),
    KEY idx_download_log_user (downloader_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='下载日志表';
