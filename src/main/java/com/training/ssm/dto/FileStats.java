package com.training.ssm.dto;

import java.io.Serializable;

/**
 * 顶部统计卡片的数据。
 */
public class FileStats implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 资料总份数（不含已删除） */
    private long totalCount;
    /** 占用空间合计（字节） */
    private long totalSize;
    /** 本月新增份数 */
    private long monthCount;

    public FileStats() {
    }

    public FileStats(long totalCount, long totalSize, long monthCount) {
        this.totalCount = totalCount;
        this.totalSize = totalSize;
        this.monthCount = monthCount;
    }

    /** 页面展示用：把字节数变成 KB / MB / GB */
    public String getReadableSize() {
        long size = totalSize;
        if (size < 1024) {
            return size + " B";
        }
        if (size < 1024 * 1024) {
            return String.format("%.1f KB", size / 1024.0);
        }
        if (size < 1024L * 1024 * 1024) {
            return String.format("%.2f MB", size / (1024.0 * 1024.0));
        }
        return String.format("%.2f GB", size / (1024.0 * 1024.0 * 1024.0));
    }

    public long getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(long totalCount) {
        this.totalCount = totalCount;
    }

    public long getTotalSize() {
        return totalSize;
    }

    public void setTotalSize(long totalSize) {
        this.totalSize = totalSize;
    }

    public long getMonthCount() {
        return monthCount;
    }

    public void setMonthCount(long monthCount) {
        this.monthCount = monthCount;
    }
}
