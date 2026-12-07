package com.training.ssm.dto;

import java.io.Serializable;

/**
 * 文章列表查询条件。
 *
 * <p>把「谁在看」也带上：{@code authorId} 非空时只查该作者的文章，
 * 这是编辑角色的数据权限，避免在 Controller 里各自拼条件。</p>
 */
public class ArticleQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 栏目筛选，null 表示全部 */
    private Long categoryId;

    /** 状态筛选：1 草稿 / 2 已发布 / 3 已下架，null 表示全部 */
    private Integer status;

    /** 标题模糊关键字 */
    private String keyword;

    /** 数据权限：非空时只查该作者 */
    private Long authorId;

    /** 前台栏目页：多个栏目（父栏目带子栏目），与 categoryId 二选一 */
    private java.util.List<Long> categoryIds;

    /** 页码，从 1 开始 */
    private int page = 1;

    /** 每页条数 */
    private int size = 10;

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public Long getAuthorId() {
        return authorId;
    }

    public void setAuthorId(Long authorId) {
        this.authorId = authorId;
    }

    public java.util.List<Long> getCategoryIds() {
        return categoryIds;
    }

    public void setCategoryIds(java.util.List<Long> categoryIds) {
        this.categoryIds = categoryIds;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }
}
