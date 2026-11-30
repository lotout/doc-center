package com.training.ssm.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 通用分页结果。
 *
 * <p>JSP 只读这里算好的 totalPages / hasPrev / hasNext，避免在页面上做算术。</p>
 *
 * @param <T> 行类型
 */
public class PageResult<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 当前页数据 */
    private List<T> list = new ArrayList<T>();
    /** 当前页码，从 1 开始 */
    private int page = 1;
    /** 每页条数 */
    private int size = 10;
    /** 满足条件的总条数 */
    private long total = 0L;

    public PageResult() {
    }

    public PageResult(List<T> list, int page, int size, long total) {
        this.list = list == null ? new ArrayList<T>() : list;
        this.page = page < 1 ? 1 : page;
        this.size = size < 1 ? 10 : size;
        this.total = total;
    }

    /** 总页数（至少 1 页，空数据时也显示第 1/1 页） */
    public int getTotalPages() {
        int pages = (int) ((total + size - 1) / size);
        return pages < 1 ? 1 : pages;
    }

    public boolean isHasPrev() {
        return page > 1;
    }

    public boolean isHasNext() {
        return page < getTotalPages();
    }

    public List<T> getList() {
        return list;
    }

    public void setList(List<T> list) {
        this.list = list;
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

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }
}
