package com.training.ssm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;
import java.util.Date;

/**
 * 附件元信息实体，对应 file_info 表。
 *
 * <p>CMS 里这张表就是附件表（不新建 cms_attachment）：磁盘只存文件本体，数据库只存元数据。
 * origin_name 是用户看到的原始文件名，store_name 是磁盘上的真实文件名（UUID + 扩展名），
 * 两者分离后，磁盘上永远不会出现用户可控的路径片段。</p>
 *
 * <p>状态语义已调整：{@code status} 只表示 1 正常 / 0 停用，删除一律由 {@code deleted} 表达。
 * 旧版把「已删除」写成 status = 0，会让逻辑删除与业务状态混为一谈。</p>
 */
@TableName("file_info")
public class FileInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 状态：停用（记录仍在，前台与下载入口按停用处理） */
    public static final int STATUS_DISABLED = 0;
    /** 状态：正常 */
    public static final int STATUS_NORMAL = 1;

    @TableId(type = IdType.AUTO)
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

    /** 上传人 ID */
    private Long uploaderId;

    /** 关联文章 ID：可为空（先上传后引用），删除文章不级联删除附件 */
    private Long articleId;

    /** 上传时间 */
    private Date createTime;

    /** 1 正常 / 0 停用 */
    private Integer status;

    /** 下载次数 */
    private Integer downloadCount;

    /** 文件 MD5，用于同一用户重复上传去重 */
    private String md5;

    /** 最近一次下载时间 */
    private Date lastDownloadTime;

    /** MyBatis-Plus 逻辑删除标记 */
    @TableLogic
    private Integer deleted;

    /** 上传人账号（联表带出，仅展示用） */
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String uploaderName;

    /** 关联文章标题（联表带出，仅展示用） */
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String articleTitle;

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

    public String getStatusText() {
        return isDownloadable() ? "正常" : "停用";
    }

    /** 是否允许下载：只有「正常」状态可以下载 */
    public boolean isDownloadable() {
        return status == null || status == STATUS_NORMAL;
    }

    /** 是否是可公开展示的图片（封面、正文插图靠它判断） */
    public boolean isImage() {
        return "png".equalsIgnoreCase(ext) || "jpg".equalsIgnoreCase(ext)
                || "jpeg".equalsIgnoreCase(ext) || "gif".equalsIgnoreCase(ext);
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

    public Long getArticleId() {
        return articleId;
    }

    public void setArticleId(Long articleId) {
        this.articleId = articleId;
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

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }

    public String getUploaderName() {
        return uploaderName;
    }

    public void setUploaderName(String uploaderName) {
        this.uploaderName = uploaderName;
    }

    public String getArticleTitle() {
        return articleTitle;
    }

    public void setArticleTitle(String articleTitle) {
        this.articleTitle = articleTitle;
    }

    @Override
    public String toString() {
        return "FileInfo{id=" + id + ", originName='" + originName + "', filePath='" + filePath
                + "', uploaderId=" + uploaderId + ", articleId=" + articleId + ", status=" + status + "}";
    }
}
