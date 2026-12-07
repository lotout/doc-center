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

    /**
     * 排序字段（白名单键，不是列名）。
     *
     * <p>为什么不让前端直接传列名：ORDER BY 只能拼字符串、没法用 #{} 占位，
     * 一旦把参数原样拼进 SQL 就是注入点。所以这里只认下面 {@link #SORT_COLUMNS}
     * 里登记过的键，认不出来一律回退默认列——拼进 SQL 的永远是代码里写死的常量。</p>
     */
    private String sortField;

    /** 排序方向：asc / desc，其余一律按 desc */
    private String sortOrder;

    /** 键 → 真实列名。新增排序维度只改这一张表，Controller/前端跟着加个链接即可 */
    private static final java.util.Map<String, String> SORT_COLUMNS =
            new java.util.HashMap<String, String>();

    static {
        SORT_COLUMNS.put("updateTime", "a.update_time");
        SORT_COLUMNS.put("createTime", "a.create_time");
        SORT_COLUMNS.put("publishTime", "a.publish_time");
        SORT_COLUMNS.put("viewCount", "a.view_count");
        SORT_COLUMNS.put("title", "a.title");
        SORT_COLUMNS.put("status", "a.status");
    }

    /**
     * 供 XML 的 {@code ORDER BY ${q.orderBySql}} 使用。
     * 返回值全部由本类常量拼成，调用方无法注入任意字符串。
     */
    public String getOrderBySql() {
        String column = SORT_COLUMNS.get(sortField == null ? "" : sortField);
        if (column == null) {
            column = "a.update_time";
        }
        boolean asc = "asc".equalsIgnoreCase(sortOrder);
        // 末尾恒定追加 id：排序值相同的行在翻页时不会飘
        return column + (asc ? " ASC" : " DESC") + ", a.id DESC";
    }

    /** 是否升序（页面渲染排序箭头用） */
    public boolean isAsc() {
        return "asc".equalsIgnoreCase(sortOrder);
    }

    public String getSortField() {
        return sortField;
    }

    public void setSortField(String sortField) {
        this.sortField = sortField;
    }

    public String getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(String sortOrder) {
        this.sortOrder = sortOrder;
    }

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
