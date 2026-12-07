package com.training.ssm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;

/**
 * 权限项，对应 sys_permission 表。
 *
 * <p>一条记录 = 一个可授权的动作，{@code code} 形如 {@code article:audit}，
 * 是 {@link com.training.ssm.annotation.RequirePermission} 上写的那个字符串。
 * 角色与权限是多对多（sys_role_permission），加减权限改数据不改代码。</p>
 */
@TableName("sys_permission")
public class SysPermission implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 权限码：模块:动作 */
    private String code;

    /** 权限名称，页面/文档展示 */
    private String name;

    /** 所属模块，便于分组展示 */
    private String module;

    private Integer sort;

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

    public String getModule() {
        return module;
    }

    public void setModule(String module) {
        this.module = module;
    }

    public Integer getSort() {
        return sort;
    }

    public void setSort(Integer sort) {
        this.sort = sort;
    }

    @Override
    public String toString() {
        return "SysPermission{code='" + code + "', name='" + name + "'}";
    }
}
