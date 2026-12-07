package com.training.ssm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.training.ssm.dto.PageResult;
import com.training.ssm.entity.SysRole;
import com.training.ssm.entity.SysUser;
import com.training.ssm.exception.BusinessException;
import com.training.ssm.mapper.SysRoleMapper;
import com.training.ssm.mapper.SysUserMapper;
import com.training.ssm.service.RbacService;
import com.training.ssm.service.SysUserService;
import com.training.ssm.util.PasswordUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

/**
 * 登录业务实现。
 *
 * <p>校验顺序：账号是否存在 -> 账号是否停用 -> 口令摘要是否匹配。
 * 前两步的失败原因对外统一提示「账号或密码错误」，避免攻击者借提示差异枚举有效账号。</p>
 *
 * <p>单表查询与更新全部走 MyBatis-Plus：{@code deleted = 0} 由 {@code @TableLogic} 自动追加，
 * 已删除的账号不可能登录成功。</p>
 */
@Service
public class SysUserServiceImpl implements SysUserService {

    private static final Logger log = LoggerFactory.getLogger(SysUserServiceImpl.class);

    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final RbacService rbacService;

    @Autowired
    public SysUserServiceImpl(SysUserMapper sysUserMapper, SysRoleMapper sysRoleMapper,
                              RbacService rbacService) {
        this.sysUserMapper = sysUserMapper;
        this.sysRoleMapper = sysRoleMapper;
        this.rbacService = rbacService;
    }

    @Override
    @Transactional(readOnly = true)
    public SysUser login(String username, String rawPassword) {
        if (username == null || username.trim().length() == 0
                || rawPassword == null || rawPassword.length() == 0) {
            throw new BusinessException("请输入账号和密码");
        }

        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username.trim())
                .last("LIMIT 1"));
        if (user == null) {
            log.warn("登录失败：账号不存在 username={}", username);
            throw new BusinessException("账号或密码错误");
        }

        if (!PasswordUtil.matches(rawPassword, user.getSalt(), user.getPassword())) {
            log.warn("登录失败：口令不匹配 username={}", username);
            throw new BusinessException("账号或密码错误");
        }

        if (user.getStatus() != null && user.getStatus() == 0) {
            log.warn("登录失败：账号已停用 username={}", username);
            throw new BusinessException("账号已停用，请联系管理员");
        }

        // 进入 Session 的对象必须剔除敏感字段，防止序列化 / 调试输出泄露
        user.setPassword(null);
        user.setSalt(null);
        // 角色属性一条查主键带出，页面显示「管理员」、后台准入判断都靠它
        rbacService.enrich(user);
        log.info("登录成功 username={} realName={} role={}",
                user.getUsername(), user.getRealName(), user.getRoleText());
        return user;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changePassword(Long userId, String oldPassword, String newPassword) {        if (newPassword == null || newPassword.length() < 6) {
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
        // 改密必须换盐：旧盐一旦泄漏，新摘要会与旧摘要落进同一张彩虹表
        String salt = PasswordUtil.randomSalt();
        sysUserMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, userId)
                .set(SysUser::getSalt, salt)
                .set(SysUser::getPassword, PasswordUtil.encrypt(newPassword, salt)));
        log.info("修改密码成功 userId={} username={}", userId, user.getUsername());
    }
    // ==================================================================
    // 注册 / 用户管理
    // ==================================================================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SysUser register(String username, String realName, String rawPassword, String confirmPassword) {
        String name = trim(username);
        if (name.length() == 0) {
            throw new BusinessException("请输入账号");
        }
        if (!name.matches("^[A-Za-z0-9_]{3,20}$")) {
            throw new BusinessException("账号需为 3-20 位字母、数字或下划线");
        }
        if (rawPassword == null || rawPassword.length() < 6 || rawPassword.length() > 32) {
            throw new BusinessException("密码长度需为 6-32 位");
        }
        if (!rawPassword.equals(confirmPassword)) {
            throw new BusinessException("两次输入的密码不一致");
        }
        Long exists = sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, name));
        if (exists != null && exists > 0) {
            throw new BusinessException("账号「" + name + "」已被占用");
        }

        SysUser user = new SysUser();
        user.setUsername(name);
        user.setRealName(trim(realName));
        // 注册一律落在「读者」角色上：角色是授权结果，不能由注册者自己声明
        user.setRoleId(1L);
        user.setStatus(1);
        user.setSalt(PasswordUtil.randomSalt());
        user.setPassword(PasswordUtil.encrypt(rawPassword, user.getSalt()));
        sysUserMapper.insert(user);
        log.info("注册成功 username={} userId={}", name, user.getId());

        user.setPassword(null);
        user.setSalt(null);
        rbacService.enrich(user);
        return user;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<SysUser> page(String keyword, int page, int size) {
        int current = page < 1 ? 1 : page;
        int pageSize = size < 1 ? 10 : Math.min(size, 50);

        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>();
        String kw = trim(keyword);
        if (kw.length() > 0) {
            wrapper.and(w -> w.like(SysUser::getUsername, kw).or().like(SysUser::getRealName, kw));
        }
        wrapper.orderByAsc(SysUser::getId);

        IPage<SysUser> result = sysUserMapper.selectPage(new Page<SysUser>(current, pageSize), wrapper);

        // 角色名一次取全，内存映射；不要逐行 selectById（N+1）
        Map<Long, SysRole> roles = new HashMap<Long, SysRole>();
        for (SysRole role : rbacService.listRoles()) {
            roles.put(role.getId(), role);
        }
        for (SysUser user : result.getRecords()) {
            SysRole role = roles.get(user.getRoleId());
            if (role != null) {
                user.setRoleCode(role.getCode());
                user.setRoleName(role.getName());
                user.setRoleLevel(role.getLevel());
            }
            // 列表页不需要摘要，出服务层前清掉
            user.setPassword(null);
            user.setSalt(null);
        }
        return PageResult.from(result);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeRole(Long userId, Long roleId, SysUser operator) {
        if (userId == null || roleId == null) {
            throw new BusinessException("请选择用户与角色");
        }
        if (operator != null && userId.equals(operator.getId())) {
            // 管理员把自己降级后就再也进不来用户管理页，这类误操作直接拦掉
            throw new BusinessException("不能修改自己的角色，请让其他管理员操作");
        }
        SysUser target = sysUserMapper.selectById(userId);
        if (target == null) {
            throw new BusinessException("用户不存在");
        }
        SysRole role = sysRoleMapper.selectById(roleId);
        if (role == null) {
            throw new BusinessException("角色不存在");
        }
        sysUserMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, userId)
                .set(SysUser::getRoleId, roleId));
        log.info("角色变更 userId={} username={} role={} operator={}",
                userId, target.getUsername(), role.getCode(),
                operator == null ? "system" : operator.getUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void toggleStatus(Long userId, SysUser operator) {
        if (userId == null) {
            throw new BusinessException("请选择用户");
        }
        if (operator != null && userId.equals(operator.getId())) {
            throw new BusinessException("不能停用自己的账号");
        }
        SysUser target = sysUserMapper.selectById(userId);
        if (target == null) {
            throw new BusinessException("用户不存在");
        }
        int next = target.getStatus() != null && target.getStatus() == 1 ? 0 : 1;
        sysUserMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, userId)
                .set(SysUser::getStatus, next));
        log.info("账号状态变更 userId={} status={} operator={}", userId, next,
                operator == null ? "system" : operator.getUsername());
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
