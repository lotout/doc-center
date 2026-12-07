package com.training.ssm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;
import java.util.Date;

/**
 * 角色实体，对应 sys_role 表。
 *
 * <p>{@code level} 是权限高低的数值表达（0 读者 / 1 编辑 / 2 管理员），
 * 保留它是为了「至少编辑才能进后台」这类下限判断可以一句比较写完；
 * 真正的功能授权走 {@code sys_role_permission}，不再靠 if 硬编码。</p>
 */
@TableName("sys_role")
public class SysRole implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 角色编码，如 reader / editor / admin，程序里用它做稳定标识 */
    private String code;

    /** 角色名称，页面上展示 */
    private String name;

    /** 权限高低：0 读者 / 1 编辑 / 2 管理员 */
    private Integer level;

    private String remark;

    private Date createTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getLevel() {
        return level;
    }

    public void setLevel(Integer level) {
        this.level = level;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    @Override
    public String toString() {
        return "SysRole{id=" + id + ", code='" + code + "', name='" + name + "', level=" + level + "}";
    }
}
