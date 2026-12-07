package com.training.ssm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;
import java.util.Date;

/**
 * 用户实体，对应 sys_user 表。
 *
 * <p>安全说明：password 保存的是 {@code SHA-256(salt + 明文)} 的十六进制摘要，
 * salt 单独存一列。数据库中不存在任何明文口令。</p>
 *
 * <p>权限说明：用户只挂一个角色（{@code role_id} → {@code sys_role}），
 * 角色再通过 {@code sys_role_permission} 关联权限项。
 * 因此本类不存「权限」，只存角色；权限集合在登录时算好放 Session。</p>
 */
@TableName("sys_user")
public class SysUser implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 登录账号 */
    private String username;

    /** 口令摘要（SHA-256 十六进制） */
    private String password;

    /** 随机盐（32 位十六进制字符串） */
    private String salt;

    /** 真实姓名 */
    private String realName;

    /** 所属角色 ID（外键 → sys_role.id） */
    @TableField("role_id")
    private Long roleId;

    /** 创建时间 */
    private Date createTime;

    /** 1 正常 / 0 停用 */
    private Integer status;

    /** 逻辑删除：MyBatis-Plus 自动追加 deleted = 0，业务代码无需关心 */
    @TableLogic
    private Integer deleted;

    // ---------------- 以下为登录时联表带出的展示/判定字段，不落库 ----------------

    /** 角色编码：reader / editor / admin */
    @TableField(exist = false)
    private String roleCode;

    /** 角色名称：读者 / 编辑 / 管理员 */
    @TableField(exist = false)
    private String roleName;

    /** 权限高低：0 读者 / 1 编辑 / 2 管理员 */
    @TableField(exist = false)
    private Integer roleLevel;

    public SysUser() {
    }

    /** 页面上展示的称呼：有真实姓名用真实姓名，否则退回账号 */
    public String getDisplayName() {
        if (realName != null && realName.trim().length() > 0) {
            return realName;
        }
        return username;
    }

    /** 角色文案，JSP 直接 ${sessionScope.loginUser.roleText} */
    public String getRoleText() {
        if (roleName != null && roleName.trim().length() > 0) {
            return roleName;
        }
        return com.training.ssm.common.RoleEnum.labelOf(roleLevel);
    }

    /** 权限等级，未加载角色时按最低处理，避免被误判成管理员 */
    public int getRoleLevel() {
        return com.training.ssm.common.RoleEnum.codeOf(roleLevel);
    }

    /** 是否管理员：管理员能看到日志与用户管理入口 */
    public boolean isAdmin() {
        return com.training.ssm.common.RoleEnum.isAdmin(roleLevel);
    }

    /** 能否进后台（编辑及以上）；读者只能看前台 */
    public boolean isCanEnterAdmin() {
        return com.training.ssm.common.RoleEnum.canEnterAdmin(roleLevel);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getSalt() {
        return salt;
    }

    public void setSalt(String salt) {
        this.salt = salt;
    }

    public String getRealName() {
        return realName;
    }

    public void setRealName(String realName) {
        this.realName = realName;
    }

    public Long getRoleId() {
        return roleId;
    }

    public void setRoleId(Long roleId) {
        this.roleId = roleId;
    }

    public String getRoleCode() {
        return roleCode;
    }

    public void setRoleCode(String roleCode) {
        this.roleCode = roleCode;
    }

    public String getRoleName() {
        return roleName;
    }

    public void setRoleName(String roleName) {
        this.roleName = roleName;
    }

    public void setRoleLevel(Integer roleLevel) {
        this.roleLevel = roleLevel;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }

    @Override
    public String toString() {
        // 刻意不输出 password / salt，避免日志泄露
        return "SysUser{id=" + id + ", username='" + username + "', realName='" + realName
                + "', roleId=" + roleId + "}";
    }
}
