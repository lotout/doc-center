-- =====================================================================
--  CMS 版初始化数据
--  前置：已执行 cms-schema.sql
--  口令规则：SHA-256(salt + 明文) 的 64 位小写十六进制，盐 32 位十六进制。
--           三个账号口令都是 123456，但盐不同 → 摘要不同。
--  本脚本可重复执行（主键固定 + ON DUPLICATE KEY UPDATE）。
-- =====================================================================

USE cms_db;

-- ---------------------------------------------------------------------
-- 1. 角色分配
--    旧库搬过来的三个账号按原用途给角色：zhangsan 管理员，lisi 编辑，wangwu 读者
--    role_id 对应 sys_role：1 读者 / 2 编辑 / 3 管理员
-- ---------------------------------------------------------------------
UPDATE sys_user SET role_id = 3 WHERE username = 'zhangsan';
UPDATE sys_user SET role_id = 2 WHERE username = 'lisi';
UPDATE sys_user SET role_id = 1 WHERE username = 'wangwu';

-- ---------------------------------------------------------------------
-- 2. CMS 演示账号（口令均为 123456）
-- ---------------------------------------------------------------------
INSERT INTO sys_user (username, password, salt, real_name, role_id, status)
VALUES ('admin',
        '8a478e5ce5d34e88d9c5eb9058d8ba644922e31090c394341dc25dea54efa11c',
        '1738d546114d69855b2cb0bbee4b03bb',
        '系统管理员', 3, 1),
       ('editor',
        '165e08abcd8ea0502519e28d6affa400bd9ba8c3acd07410ee6e02c7e6dbf1a1',
        'b2bc3bbf672c44cc85fc6fc633712f8f',
        '内容编辑', 2, 1),
       ('reader',
        '41c9ccd54799290adbd2db1939b4dc64797c7a97105353d76ba62838d0c24587',
        'd7f99b5b9c5274c50c72f3fa641e06a1',
        '访客', 1, 1)
ON DUPLICATE KEY UPDATE password = VALUES(password),
                        salt     = VALUES(salt),
                        real_name = VALUES(real_name),
                        role_id  = VALUES(role_id),
                        deleted  = 0;

-- ---------------------------------------------------------------------
-- 3. 栏目：4 个一级 + 3 个二级（用于演示两级树与「栏目页聚合子栏目文章」）
-- ---------------------------------------------------------------------
INSERT INTO cms_category (id, parent_id, name, code, sort, status)
VALUES (1, 0, '公司动态', 'news', 10, 1),
       (2, 0, '产品中心', 'product', 20, 1),
       (3, 0, '技术支持', 'support', 30, 1),
       (4, 0, '关于我们', 'about', 40, 1),
       (5, 2, '桌面产品', 'desktop', 21, 1),
       (6, 2, '移动产品', 'mobile', 22, 1),
       (7, 3, '常见问题', 'faq', 31, 1)
ON DUPLICATE KEY UPDATE parent_id = VALUES(parent_id),
                        name      = VALUES(name),
                        sort      = VALUES(sort),
                        status    = VALUES(status),
                        deleted   = 0;

-- ---------------------------------------------------------------------
-- 4. 文章：8 篇，状态混合（5 已发布 / 2 草稿 / 1 已下架）
--    前台只会出现 5 篇；草稿与下架的详情 URL 一律 404
-- ---------------------------------------------------------------------
INSERT INTO cms_article (id, category_id, title, summary, content, cover_path, author_id,
                         status, view_count, seo_keywords, publish_time)
VALUES (1, 1, '资料中心获年度知识管理创新奖',
        '在今年的企业知识管理评选中，资料中心凭借「栏目 + 文章 + 附件」的一体化沉淀方案获奖。',
        '<h2>为什么获奖</h2><p>过去资料散落在个人电脑与聊天记录里，查找成本极高。今年我们把资料统一收进栏目，用文章承载结论，把附件挂在文章下面，形成「结论 + 证据」的完整链路。</p><h2>三个关键改动</h2><ul><li>栏目只保留两级，避免层层下钻找不到东西；</li><li>文章必须带摘要，列表页一眼能判断是否值得点开；</li><li>附件跟着文章走，附件不再有独立的生命周期。</li></ul><p>评委会给出的评语是：<strong>结构简单，但每条规则都指向「下次还能找到」。</strong></p>',
        '/media/12', (SELECT id FROM sys_user WHERE username = 'admin'),
        2, 128, '知识管理,CMS,资料沉淀', DATE_SUB(NOW(), INTERVAL 2 DAY)),

       (2, 1, '新版资料中心上线公告',
        '访问地址统一为 /cms，旧的资料上传页面仍然可用，历史文件全部迁移完毕。',
        '<h2>变更内容</h2><p>本次上线把「文件上传下载」升级为内容管理：栏目负责归类，文章负责表达，附件负责存档。</p><h2>你需要做什么</h2><ol><li>用新账号登录后台（admin / editor / reader，口令 123456）；</li><li>编辑账号只能看到自己创建的文章，管理员不限；</li><li>原有附件已全部迁移，路径与文件名未变。</li></ol><p>如果发现附件打不开，请联系管理员核对磁盘目录权限。</p>',
        NULL, (SELECT id FROM sys_user WHERE username = 'admin'),
        2, 96, '上线公告,CMS', DATE_SUB(NOW(), INTERVAL 4 DAY)),

       (3, 5, '桌面客户端 6.2 发布说明',
        '新增批量导入、断点续传与离线缓存三项能力，同时修复了 6.1 的若干稳定性问题。',
        '<h2>新增能力</h2><ul><li><strong>批量导入</strong>：一次选择整个文件夹，自动按扩展名分类；</li><li><strong>断点续传</strong>：网络中断后从断点继续，不必重传；</li><li><strong>离线缓存</strong>：最近打开过的文档本地留一份只读副本。</li></ul><h2>已知问题</h2><p>Windows 7 上首次启动可能延迟 2–3 秒，不影响功能，下个版本修复。</p>',
        '/media/12', (SELECT id FROM sys_user WHERE username = 'admin'),
        2, 214, '客户端,发布说明,6.2', DATE_SUB(NOW(), INTERVAL 6 DAY)),

       (4, 6, '移动端同步功能说明',
        '手机与桌面共用同一份内容，改动在 3 秒内同步，冲突时以服务端版本为准。',
        '<h2>同步范围</h2><p>文章正文、标题、摘要、栏目归属与附件列表都在同步范围内。封面图首次加载后本地缓存一天。</p><h2>冲突处理</h2><p>两端同时修改同一篇文章时，服务端以「最后提交」为准，另一端会收到提示并需要手动刷新。这样做的原因很简单：<strong>自动合并正文的失败率远高于手动重做。</strong></p>',
        NULL, (SELECT id FROM sys_user WHERE username = 'editor'),
        2, 57, '移动端,同步', DATE_SUB(NOW(), INTERVAL 8 DAY)),

       (5, 3, '技术支持服务时间调整',
        '自下月起，工作日服务时间延长至 20:00，节假日保留紧急通道。',
        '<h2>新的服务时间</h2><ul><li>工作日：09:00 – 20:00</li><li>周末与节假日：仅紧急通道（附件无法访问、账号无法登录）</li></ul><p>普通咨询请优先走工单，便于留痕与跟踪；紧急问题请直接拨打值班电话。</p>',
        NULL, (SELECT id FROM sys_user WHERE username = 'editor'),
        2, 33, '技术支持,服务时间', DATE_SUB(NOW(), INTERVAL 10 DAY)),

       (6, 4, '关于我们（公司简介草稿）',
        '这段文字还在内部评审中，暂时不对外发布。',
        '<h2>公司简介</h2><p>本公司成立于 20XX 年，聚焦企业内容与知识管理方向。（此处待补充：发展历程、资质、团队规模）</p>',
        NULL, (SELECT id FROM sys_user WHERE username = 'admin'),
        1, 0, '关于我们', NULL),

       (7, 7, '常见问题：附件上传失败怎么办',
        '该文因内容过期已下架，仅保留在后台作为归档。',
        '<h2>排查顺序</h2><ol><li>确认文件不超过 10MB；</li><li>确认扩展名在 pdf / doc / docx / zip / png / jpg 之内；</li><li>确认同一文件没有上传过（同用户按 MD5 去重）。</li></ol><p>以上都正常仍失败，请把浏览器控制台截图发给管理员。</p>',
        NULL, (SELECT id FROM sys_user WHERE username = 'editor'),
        3, 41, '常见问题,附件', DATE_SUB(NOW(), INTERVAL 20 DAY)),

       (8, 2, '2027 年产品路线图（草稿）',
        '内部讨论稿，尚未定稿，请勿外传。',
        '<h2>方向一：内容复用</h2><p>让一篇文章可以被多个栏目引用，避免同一份材料抄三遍。</p><h2>方向二：附件预览</h2><p>Office 文档在线预览，减少「下载—打开—发现不对—再下载」的往返。</p>',
        NULL, (SELECT id FROM sys_user WHERE username = 'admin'),
        1, 0, '路线图,2027', NULL)
ON DUPLICATE KEY UPDATE category_id  = VALUES(category_id),
                        title        = VALUES(title),
                        summary      = VALUES(summary),
                        content      = VALUES(content),
                        cover_path   = VALUES(cover_path),
                        author_id    = VALUES(author_id),
                        status       = VALUES(status),
                        view_count   = VALUES(view_count),
                        seo_keywords = VALUES(seo_keywords),
                        publish_time = VALUES(publish_time),
                        deleted      = 0;

-- ---------------------------------------------------------------------
-- 5. 把历史附件挂到文章 1 与文章 3 上（演示「附件跟着文章走」）
-- ---------------------------------------------------------------------
UPDATE file_info SET article_id = 1 WHERE id = 12;
UPDATE file_info SET article_id = 3 WHERE id = 13;

-- ---------------------------------------------------------------------
-- 6. 自检
-- ---------------------------------------------------------------------
SELECT u.username, u.real_name, r.name AS role_name, u.status
FROM sys_user u
         LEFT JOIN sys_role r ON r.id = u.role_id
ORDER BY u.id;
SELECT c.id, c.name, c.code, c.parent_id, c.status,
       (SELECT COUNT(*) FROM cms_article a WHERE a.category_id = c.id AND a.deleted = 0) AS article_count
FROM cms_category c
ORDER BY c.sort;
SELECT status, COUNT(*) AS cnt FROM cms_article WHERE deleted = 0 GROUP BY status;
-- 前台可见条数（应为 5，且发布时间都不晚于现在）
SELECT COUNT(*) AS portal_visible
FROM cms_article
WHERE deleted = 0 AND status = 2 AND publish_time <= NOW();
