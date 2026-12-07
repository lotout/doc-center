package com.training.ssm.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;
import java.util.Date;

/**
 * 后台操作日志，对应 sys_log 表。
 *
 * <p>与 download_log 的分工：download_log 记「谁下载了哪个附件」，sys_log 记
 * 「谁在后台改了什么」。审计对象不同，拆两张表，避免一张表塞两种语义。</p>
 *
 * <p>没有 deleted 列：日志只追加，不删除也不改。</p>
 */
@TableName("sys_log")
public class SysLog implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long operatorId;

    /** 记账时的账号快照，账号被停用后仍可追溯 */
    private String operator;

    /** 模块：文章 / 栏目 / 附件 / 账号 */
    private String module;

    /** 动作：新增 / 修改 / 发布 / 下架 / 删除 */
    private String action;

    /** 被操作对象的主键，可为空 */
    private Long targetId;

    /** 补充说明，例如文章标题、栏目名 */
    private String detail;

    private String ip;

    @TableField(fill = FieldFill.INSERT)
    private Date createTime;

    public SysLog() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getOperatorId() {
        return operatorId;
    }

    public void setOperatorId(Long operatorId) {
        this.operatorId = operatorId;
    }

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
    }

    public String getModule() {
        return module;
    }

    public void setModule(String module) {
        this.module = module;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public Long getTargetId() {
        return targetId;
    }

    public void setTargetId(Long targetId) {
        this.targetId = targetId;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    public String getIp() {
        return ip;
    }

    public void setIp(String ip) {
        this.ip = ip;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }
}
