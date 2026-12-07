package com.training.ssm.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.io.Serializable;
import java.util.Date;

/**
 * 文章实体，对应 cms_article 表。
 *
 * <p>四态流转：草稿(1) → 待审核(4) → 已发布(2) → 已下架(3)。
 * 编辑只能把稿子推到「待审核」，放行到前台的动作归管理员（权限码 {@code article:audit}）。
 * 前台只认「2 且 publish_time 不晚于当前时间」，这个条件集中在
 * {@code ArticleService#portalQuery} 一个出口里（见 §8.5），任何页面都不自拼条件。</p>
 *
 * <p>删除由 {@code deleted} 表达，与 status 严格分离——
 * 把 {@code @TableLogic} 打在 status 上会让「下架」变成「删除」，数据再也查不回来。</p>
 */
@TableName("cms_article")
public class Article implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final int STATUS_DRAFT = 1;
    /** 已发布：前台唯一可见状态 */
    public static final int STATUS_PUBLISHED = 2;
    public static final int STATUS_OFFLINE = 3;
    /** 待审核：编辑提交上来、等管理员放行的中间态；前台看不到 */
    public static final int STATUS_PENDING = 4;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属栏目 */
    private Long categoryId;

    private String title;

    /** 摘要，列表页与搜索结果展示 */
    private String summary;

    /** 正文 HTML，写库前经 HtmlSanitizer 白名单过滤 */
    private String content;

    /** 封面图相对路径（复用附件上传，存 file_path） */
    private String coverPath;

    /** 作者 ID，数据权限判定的依据 */
    private Long authorId;

    /** 1 草稿 / 2 已发布 / 3 已下架 / 4 待审核 */
    private Integer status;

    private Integer viewCount;

    /** SEO 关键字，逗号分隔 */
    private String seoKeywords;

    /** 首次改为已发布时写入，用于前台「按发布时间倒序」 */
    private Date publishTime;

    @TableField(fill = FieldFill.INSERT)
    private Date createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;

    @TableLogic
    private Integer deleted;

    // ---------------- 以下为联表查询带出的展示字段，不落库 ----------------

    @TableField(exist = false)
    private String categoryName;

    @TableField(exist = false)
    private String categoryCode;

    @TableField(exist = false)
    private String authorName;

    /** 首页聚合用：这篇文章归属的一级栏目（子栏目文章算到父栏目头上），不落库 */
    @TableField(exist = false)
    private Long rootCategoryId;

    public Article() {
    }

    public String getStatusText() {
        return statusText(status);
    }

    /** 状态文案的唯一出处：Controller、JSP、日志都用它，避免三处各写一遍三态判断 */
    public static String statusText(Integer status) {
        int s = status == null ? STATUS_DRAFT : status;
        if (s == STATUS_PUBLISHED) {
            return "已发布";
        }
        if (s == STATUS_OFFLINE) {
            return "已下架";
        }
        if (s == STATUS_PENDING) {
            return "待审核";
        }
        return "草稿";
    }

    /** 后端列表用的样式类名，和 CSS 的 badge 一一对应（页面用，不进 JSON） */
    @JsonIgnore
    public String getStatusClass() {
        int s = status == null ? STATUS_DRAFT : status;
        if (s == STATUS_PUBLISHED) {
            return "badge-ok";
        }
        if (s == STATUS_OFFLINE) {
            return "badge-deleted";
        }
        if (s == STATUS_PENDING) {
            return "badge-warn";
        }
        return "badge-frozen";
    }

    @JsonIgnore
    public boolean isPublished() {
        return status != null && status == STATUS_PUBLISHED;
    }

    /** 列表页没有正文，摘要为空时用标题占位，避免页面出现空白行（页面用，不进 JSON） */
    @JsonIgnore
    public String getDisplaySummary() {
        return summary == null || summary.trim().length() == 0 ? title : summary;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getCoverPath() {
        return coverPath;
    }

    public void setCoverPath(String coverPath) {
        this.coverPath = coverPath;
    }

    public Long getAuthorId() {
        return authorId;
    }

    public void setAuthorId(Long authorId) {
        this.authorId = authorId;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Integer getViewCount() {
        return viewCount;
    }

    public void setViewCount(Integer viewCount) {
        this.viewCount = viewCount;
    }

    public String getSeoKeywords() {
        return seoKeywords;
    }

    public void setSeoKeywords(String seoKeywords) {
        this.seoKeywords = seoKeywords;
    }

    public Date getPublishTime() {
        return publishTime;
    }

    public void setPublishTime(Date publishTime) {
        this.publishTime = publishTime;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getCategoryCode() {
        return categoryCode;
    }

    public void setCategoryCode(String categoryCode) {
        this.categoryCode = categoryCode;
    }

    public String getAuthorName() {
        return authorName;
    }

    public void setAuthorName(String authorName) {
        this.authorName = authorName;
    }

    @JsonIgnore
    public Long getRootCategoryId() {
        return rootCategoryId;
    }

    public void setRootCategoryId(Long rootCategoryId) {
        this.rootCategoryId = rootCategoryId;
    }

    @Override
    public String toString() {
        return "Article{id=" + id + ", title='" + title + "', status=" + status
                + ", categoryId=" + categoryId + ", authorId=" + authorId + "}";
    }
}
