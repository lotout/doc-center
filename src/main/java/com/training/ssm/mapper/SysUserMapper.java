package com.training.ssm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.training.ssm.entity.SysUser;

/**
 * 用户数据访问接口。
 *
 * <p>单表操作（按账号查、改口令、改角色）全部由 {@link BaseMapper} 提供，
 * 配合 LambdaQueryWrapper 表达条件，不再写 XML 样板。</p>
 */
public interface SysUserMapper extends BaseMapper<SysUser> {
}
