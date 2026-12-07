package com.training.ssm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.training.ssm.entity.SysRole;
import com.training.ssm.entity.SysPermission;
import com.training.ssm.entity.SysUser;
import com.training.ssm.mapper.SysPermissionMapper;
import com.training.ssm.mapper.SysRoleMapper;
import com.training.ssm.service.RbacService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * RBAC 读侧实现。
 *
 * <p>权限只在登录时算一次：一次 JOIN 查出权限码，放 Session 复用。
 * 换来的是每个请求零权限 SQL；代价是改授权后需要重新登录才生效——
 * 对课程项目这个取舍合理，也写进了 README 的「已知限制」。</p>
 */
@Service
public class RbacServiceImpl implements RbacService {

    private final SysRoleMapper sysRoleMapper;
    private final SysPermissionMapper sysPermissionMapper;

    @Autowired
    public RbacServiceImpl(SysRoleMapper sysRoleMapper, SysPermissionMapper sysPermissionMapper) {
        this.sysRoleMapper = sysRoleMapper;
        this.sysPermissionMapper = sysPermissionMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SysRole> listRoles() {
        return sysRoleMapper.selectList(new LambdaQueryWrapper<SysRole>()
                .orderByAsc(SysRole::getLevel));
    }

    @Override
    @Transactional(readOnly = true)
    public void enrich(SysUser user) {
        if (user == null || user.getRoleId() == null) {
            return;
        }
        SysRole role = sysRoleMapper.selectById(user.getRoleId());
        if (role == null) {
            return;
        }
        user.setRoleCode(role.getCode());
        user.setRoleName(role.getName());
        user.setRoleLevel(role.getLevel());
    }

    @Override
    @Transactional(readOnly = true)
    public Set<String> permissionsOf(Long userId) {
        if (userId == null) {
            return Collections.emptySet();
        }
        List<String> codes = sysPermissionMapper.selectCodesByUserId(userId);
        return codes == null ? Collections.<String>emptySet() : new LinkedHashSet<String>(codes);
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.Map<Long, Set<String>> permissionsByRole() {
        java.util.Map<Long, Set<String>> matrix = new java.util.LinkedHashMap<Long, Set<String>>();
        for (java.util.Map<String, Object> row : sysPermissionMapper.selectRolePermissionPairs()) {
            Object roleId = row.get("roleId");
            if (roleId == null) {
                continue;
            }
            Long key = roleId instanceof Number ? ((Number) roleId).longValue() : Long.valueOf(roleId.toString());
            Set<String> codes = matrix.get(key);
            if (codes == null) {
                codes = new LinkedHashSet<String>();
                matrix.put(key, codes);
            }
            codes.add(String.valueOf(row.get("code")));
        }
        return matrix;
    }

    /** 权限项清单（角色权限矩阵页展示用） */
    @Transactional(readOnly = true)
    public List<SysPermission> listPermissions() {
        return sysPermissionMapper.selectList(new LambdaQueryWrapper<SysPermission>()
                .orderByAsc(SysPermission::getSort));
    }
}
