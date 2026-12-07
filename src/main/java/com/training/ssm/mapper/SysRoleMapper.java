package com.training.ssm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.training.ssm.entity.SysRole;

/**
 * 角色表：三档角色是初始化数据，运行期只读。
 *
 * <p>只要按主键取（{@code selectById}）就够，不需要自定义 SQL——
 * 用户的 role_id 已经在 SysUser 上，顺着查即可。</p>
 */
public interface SysRoleMapper extends BaseMapper<SysRole> {
}
