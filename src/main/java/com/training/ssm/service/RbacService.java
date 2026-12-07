package com.training.ssm.service;

import com.training.ssm.entity.SysRole;
import com.training.ssm.entity.SysUser;

import java.util.List;
import java.util.Set;

/**
 * 角色与权限的读取服务（RBAC 的读侧）。
 *
 * <p>三张表都是低频变更的配置数据：角色和权限项在初始化脚本里就位，
 * 只有「用户换角色」会写 sys_user.role_id。所以这里只提供读，
 * 写入集中在用户管理（{@code SysUserService#changeRole}）。</p>
 */
public interface RbacService {

    /** 全部角色，按权限等级升序（下拉框用） */
    List<SysRole> listRoles();

    /**
     * 把用户所属角色带出来（roleCode / roleName / roleLevel）。
     * 登录成功后调用一次，Session 里的用户对象就带着角色属性，
     * 页面不必为了显示「管理员」再查一次库。
     */
    void enrich(SysUser user);

    /** 用户的权限码集合（用户 → 角色 → 权限），登录时算一次 */
    Set<String> permissionsOf(Long userId);

    /** 权限项清单，按 sort 升序（角色权限矩阵展示用） */
    List<com.training.ssm.entity.SysPermission> listPermissions();

    /** 角色 ID → 权限码集合，用于渲染矩阵 */
    java.util.Map<Long, Set<String>> permissionsByRole();
}
