package com.training.ssm.service;

import com.training.ssm.entity.SysUser;

/**
 * 用户业务接口。
 */
public interface SysUserService {

    /**
     * 登录校验。
     *
     * @param username    账号
     * @param rawPassword 明文口令（只在内存中比对，绝不落库、绝不写日志）
     * @return 校验通过的用户对象（已清除 password / salt 字段）
     * @throws com.training.ssm.exception.BusinessException 账号或口令错误、账号停用
     */
    SysUser login(String username, String rawPassword);

    /**
     * 修改口令：校验原口令 -> 生成新盐 -> 写入新摘要。
     * 改密必须换盐，否则旧盐一旦泄漏，新旧摘要可被同一张表攻击。
     */
    void changePassword(Long userId, String oldPassword, String newPassword);
}
