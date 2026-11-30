package com.training.ssm.service.impl;

import com.training.ssm.entity.SysUser;
import com.training.ssm.exception.BusinessException;
import com.training.ssm.mapper.SysUserMapper;
import com.training.ssm.service.SysUserService;
import com.training.ssm.util.PasswordUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 登录业务实现。
 *
 * <p>校验顺序：账号是否存在 -> 口令摘要是否匹配。两个失败原因对外统一提示
 * 「账号或密码错误」，避免攻击者借提示差异枚举有效账号（这是常见的安全细节）。</p>
 */
@Service
public class SysUserServiceImpl implements SysUserService {

    private static final Logger log = LoggerFactory.getLogger(SysUserServiceImpl.class);

    private final SysUserMapper sysUserMapper;

    @Autowired
    public SysUserServiceImpl(SysUserMapper sysUserMapper) {
        this.sysUserMapper = sysUserMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public SysUser login(String username, String rawPassword) {
        if (username == null || username.trim().length() == 0
                || rawPassword == null || rawPassword.length() == 0) {
            throw new BusinessException("请输入账号和密码");
        }

        SysUser user = sysUserMapper.selectByUsername(username.trim());
        if (user == null) {
            log.warn("登录失败：账号不存在 username={}", username);
            throw new BusinessException("账号或密码错误");
        }

        if (!PasswordUtil.matches(rawPassword, user.getSalt(), user.getPassword())) {
            log.warn("登录失败：口令不匹配 username={}", username);
            throw new BusinessException("账号或密码错误");
        }

        // 进入 Session 的对象必须剔除敏感字段，防止序列化 / 调试输出泄露
        user.setPassword(null);
        user.setSalt(null);
        log.info("登录成功 username={} realName={}", user.getUsername(), user.getRealName());
        return user;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changePassword(Long userId, String oldPassword, String newPassword) {
        if (newPassword == null || newPassword.length() < 6) {
            throw new BusinessException("新密码至少 6 位");
        }
        if (newPassword.length() > 32) {
            throw new BusinessException("新密码不能超过 32 位");
        }
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        if (!PasswordUtil.matches(oldPassword, user.getSalt(), user.getPassword())) {
            throw new BusinessException("原密码不正确");
        }
        if (PasswordUtil.matches(newPassword, user.getSalt(), user.getPassword())) {
            throw new BusinessException("新密码不能与原密码相同");
        }
        String salt = PasswordUtil.randomSalt();
        sysUserMapper.updatePassword(userId, PasswordUtil.encrypt(newPassword, salt), salt);
        log.info("修改密码成功 userId={} username={}", userId, user.getUsername());
    }
}
