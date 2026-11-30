package com.training.ssm.mapper;

import com.training.ssm.entity.SysUser;
import org.apache.ibatis.annotations.Param;

/**
 * 用户数据访问接口。
 *
 * <p>SQL 全部写在 {@code resources/mapper/SysUserMapper.xml} 中，
 * 本接口只声明方法，由 MapperScannerConfigurer 生成代理实现（SQL 统一放在 XML 中）。</p>
 */
public interface SysUserMapper {

    /**
     * 按账号查询用户（登录用）。返回完整记录，包含 password 与 salt，供 Service 层做摘要比对。
     *
     * @param username 登录账号
     * @return 用户对象；不存在返回 null
     */
    SysUser selectByUsername(@Param("username") String username);

    /**
     * 按主键查询用户（Session 续期 / 展示用）。
     */
    SysUser selectById(@Param("id") Long id);

    /**
     * 修改口令：同时更新摘要与新盐（改密必须换盐，避免旧盐泄漏后被复用）。
     */
    int updatePassword(@Param("id") Long id,
                       @Param("password") String password,
                       @Param("salt") String salt);
}
