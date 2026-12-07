package com.training.ssm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.training.ssm.entity.SysPermission;
import org.apache.ibatis.annotations.Param;

/**
 * 权限表。
 *
 * <p>「某用户有哪些权限码」是 sys_role_permission 的多对多联查，Wrapper 表达不了，
 * 落在 XML 里（{@code PermissionMapper.xml}）。</p>
 */
public interface SysPermissionMapper extends BaseMapper<SysPermission> {

    /** 取该用户所属角色的全部权限码；一次 JOIN 取完，登录时调用一次即可 */
    java.util.List<String> selectCodesByUserId(@Param("userId") Long userId);

    /**
     * 角色-权限配对（roleId + code），供「角色权限矩阵」页面渲染。
     * 一次查全表：这张表只有几十行，比按角色循环查省事也更快。
     */
    java.util.List<java.util.Map<String, Object>> selectRolePermissionPairs();
}
