-- =====================================================================
--  测试账号数据
--  三个账号的口令都是 123456，但保存在库里的摘要各不相同（因为盐不同），
--  这正是「加盐」的意义：相同口令不会产生相同摘要，彩虹表无法一次还原全库。
--
--  摘要算法：password = SHA-256(salt + 明文) 的 64 位小写十六进制
--  校验代码：com.training.ssm.util.PasswordUtil#matches
-- =====================================================================

USE ssm_file_db;

DELETE FROM sys_user;

INSERT INTO sys_user (username, password, salt, real_name, status)
VALUES ('zhangsan',
        'edb7eff8593ec36ba17567e87c5fd40b8c4eeaf9a586a45d03c991cd4f4e77d0',
        '3f9a1c7d2b8e405a61d3f7c9b0e2458a',
        '张三', 1),
       ('lisi',
        'defa1aadd8ed968335277a03ebf61d445493d398d52b0a4f485c78e9fbf4902a',
        '8c2e5a91d47b306f5e8a1c3d9b7f0246',
        '李四', 1),
       ('wangwu',
        '2b64090de5cea3f15127f2f19ade85cf9effd8abb970830f5b022c5568c1e2ee',
        'd5b73f0a9c41e628b3f5d81c7a90e426',
        '王五', 1);

-- 自检：确认库中不存在明文 123456（结果应为 0 行）
SELECT id, username, real_name, LEFT(password, 16) AS pwd_prefix, salt
FROM sys_user;

SELECT COUNT(*) AS plaintext_hits
FROM sys_user
WHERE password = '123456';
