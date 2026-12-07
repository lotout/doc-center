package com.training.ssm.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 栏目实体，对应 cms_category 表。
 *
 * <p>只有两级：{@code parent_id = 0} 是一级栏目，否则指向某个一级栏目。
 * 两级足够表达「产品中心 / 新闻 / 支持」这类企业站点结构，也不需要递归查询。</p>
 */
@TableName("cms_category")
public class Category implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 一级栏目的 parentId 取值 */
    public static final long ROOT = 0L;

    /** 启用：前台可见、可用于挂文章 */
    public static final int STATUS_ENABLED = 1;
    /** 停用：后台仍可见，前台导航不出现 */
    public static final int STATUS_DISABLED = 0;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 父栏目 ID，0 表示一级 */
    private Long parentId;

    /** 栏目名，展示用 */
    private String name;

    /** 英文标识，前台 URL 用，全库唯一 */
    private String code;

    /** 排序值，越小越靠前 */
    private Integer sort;

    /** 1 启用 / 0 停用 */
    private Integer status;

    /** MyBatis-Plus 逻辑删除标记：只由 deleteById 触发，业务代码不要直接改 */
    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private Date createTime;

    /** 子栏目（两级树，非数据库字段） */
    @TableField(exist = false)
    private List<Category> children = new ArrayList<Category>();

    /** 该栏目下的文章数（联表统计，非数据库字段） */
    @TableField(exist = false)
    private Integer articleCount;

    public Category() {
    }

    public boolean isRoot() {
        return parentId == null || parentId == ROOT;
    }

    public boolean isEnabled() {
        return status != null && status == STATUS_ENABLED;
    }

    public String getStatusText() {
        return isEnabled() ? "启用" : "停用";
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public Integer getSort() {
        return sort;
    }

    public void setSort(Integer sort) {
        this.sort = sort;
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

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public List<Category> getChildren() {
        return children;
    }

    public void setChildren(List<Category> children) {
        this.children = children == null ? new ArrayList<Category>() : children;
    }

    public Integer getArticleCount() {
        return articleCount;
    }

    public void setArticleCount(Integer articleCount) {
        this.articleCount = articleCount;
    }

    @Override
    public String toString() {
        return "Category{id=" + id + ", name='" + name + "', code='" + code + "', parentId=" + parentId + "}";
    }
}
