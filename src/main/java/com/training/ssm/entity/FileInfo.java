package com.training.ssm.entity;

import java.io.Serializable;
import java.util.Date;

/**
 * 文件元信息实体，对应 file_info 表。
 *
 * <p>核心设计：磁盘只存文件本体，数据库只存元数据。
 * origin_name 是用户看到的原始文件名，store_name 是磁盘上的真实文件名（UUID + 扩展名），
 * 两者分离后，磁盘上永远不会出现用户可控的路径片段。</p>
 */
public class FileInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 状态：已逻辑删除（不可见、不可下载） */
    public static final int STATUS_DELETED = 0;
    /** 状态：正常 */
    public static final int STATUS_NORMAL = 1;
    /** 状态：已冻结（上传人主动冻结下载，记录仍可见） */
    public static final int STATUS_FROZEN = 2;

    /** 主键，下载时唯一的对外标识（严禁用文件名或路径下载） */
    private Long id;
    /** 用户提交的原始文件名，只入库、不落盘 */
    private String originName;
    /** 落盘文件名：UUID + 原扩展名 */
    private String storeName;
    /** 相对上传根目录的路径，如 zhangsan/2026/11/document/a1b2.pdf */
    private String filePath;
    /** 扩展名，小写，不含点 */
    private String ext;
    /** 字节数 */
    private Long fileSize;
    /** 浏览器上报的 MIME，仅作记录 */
    private String contentType;
    /** 上传人 ID，归属校验依赖此字段 */
    private Long uploaderId;
    /** 上传时间 */
    private Date createTime;
    /** 状态：0 已删除 / 1 正常 / 2 已冻结 */
    private Integer status;
    /** 下载次数（扩展需求：统计下载次数） */
    private Integer downloadCount;
    /** 文件 MD5，用于同一用户重复上传去重（课后拓展） */
    private String md5;
    /** 最近一次下载时间 */
    private Date lastDownloadTime;

    public FileInfo() {
    }

    /** 列表页展示用的可读大小，例如 1.2 MB */
    public String getReadableSize() {
        long size = fileSize == null ? 0L : fileSize;
        if (size < 1024) {
            return size + " B";
        }
        if (size < 1024 * 1024) {
            return String.format("%.1f KB", size / 1024.0);
        }
        return String.format("%.2f MB", size / (1024.0 * 1024.0));
    }

    /** 列表页展示用的状态文案 */
    public String getStatusText() {
        int s = status == null ? STATUS_NORMAL : status;
        if (s == STATUS_DELETED) {
            return "已删除";
        }
        if (s == STATUS_FROZEN) {
            return "已冻结";
        }
        return "正常";
    }

    /** 是否允许下载：只有「正常」状态可以下载 */
    public boolean isDownloadable() {
        return status == null || status == STATUS_NORMAL;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getOriginName() {
        return originName;
    }

    public void setOriginName(String originName) {
        this.originName = originName;
    }

    public String getStoreName() {
        return storeName;
    }

    public void setStoreName(String storeName) {
        this.storeName = storeName;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public String getExt() {
        return ext;
    }

    public void setExt(String ext) {
        this.ext = ext;
    }

    public Long getFileSize() {
        return fileSize;
    }

    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public Long getUploaderId() {
        return uploaderId;
    }

    public void setUploaderId(Long uploaderId) {
        this.uploaderId = uploaderId;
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

    public Integer getDownloadCount() {
        return downloadCount;
    }

    public void setDownloadCount(Integer downloadCount) {
        this.downloadCount = downloadCount;
    }

    public String getMd5() {
        return md5;
    }

    public void setMd5(String md5) {
        this.md5 = md5;
    }

    public Date getLastDownloadTime() {
        return lastDownloadTime;
    }

    public void setLastDownloadTime(Date lastDownloadTime) {
        this.lastDownloadTime = lastDownloadTime;
    }

    @Override
    public String toString() {
        return "FileInfo{id=" + id + ", originName='" + originName + "', filePath='" + filePath
                + "', uploaderId=" + uploaderId + ", status=" + status + "}";
    }
}
