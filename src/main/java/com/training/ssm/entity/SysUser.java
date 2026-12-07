package com.training.ssm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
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
 * <p>权限说明：{@code role} 三档（0 读者 / 1 编辑 / 2 管理员），数值即权限高低。
 * 不做 RBAC 三表，字段够用；升级路径见 README 附录。</p>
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

    /** 0 读者 / 1 编辑 / 2 管理员 */
    private Integer role;

    /** 创建时间 */
    private Date createTime;

    /** 1 正常 / 0 停用 */
    private Integer status;

    /** 逻辑删除：MyBatis-Plus 自动追加 deleted = 0，业务代码无需关心 */
    @TableLogic
    private Integer deleted;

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
        return com.training.ssm.common.RoleEnum.labelOf(role);
    }

    public boolean isAdmin() {
        return com.training.ssm.common.RoleEnum.isAdmin(role);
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

    public Integer getRole() {
        return role;
    }

    public void setRole(Integer role) {
        this.role = role;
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
                + "', role=" + role + "}";
    }
}
