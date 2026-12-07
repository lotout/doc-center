package com.training.ssm.service;

import com.training.ssm.dto.PageResult;
import com.training.ssm.entity.SysUser;

/**
 * 用户业务接口：认证、自助改密、注册、以及管理员的角色分配。
 */
public interface SysUserService {

    /**
     * 登录校验。
     *
     * @param username    账号
     * @param rawPassword 明文口令（只在内存中比对，绝不落库、绝不写日志）
     * @return 校验通过的用户对象（已清除 password / salt 字段，并带出角色属性）
     * @throws com.training.ssm.exception.BusinessException 账号或口令错误、账号停用
     */
    SysUser login(String username, String rawPassword);

    /**
     * 修改口令：校验原口令 -> 生成新盐 -> 写入新摘要。
     * 改密必须换盐，否则旧盐一旦泄漏，新旧摘要可被同一张表攻击。
     */
    void changePassword(Long userId, String oldPassword, String newPassword);

    /**
     * 自助注册：只允许注册成读者（role_id = 1）。
     *
     * <p>为什么注册不能选角色：注册接口是公开的，一旦允许传 roleId，
     * 攻击者直接把自己注册成管理员。提权只能由管理员在用户管理页操作。</p>
     */
    SysUser register(String username, String realName, String rawPassword, String confirmPassword);

    /** 用户分页（账号/姓名模糊），带角色名称 */
    PageResult<SysUser> page(String keyword, int page, int size);

    /** 角色分配：只改 sys_user.role_id，写操作日志 */
    void changeRole(Long userId, Long roleId, SysUser operator);

    /** 启用 / 停用账号 */
    void toggleStatus(Long userId, SysUser operator);
}
