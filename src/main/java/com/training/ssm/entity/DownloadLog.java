package com.training.ssm.entity;

import java.io.Serializable;
import java.util.Date;

/**
 * 下载日志实体，对应 download_log 表（选做项 F5）。
 *
 * <p>写入由切面 {@code DownloadLogAspect} 统一完成，业务代码零侵入，
 * 这是 AOP 的典型适用场景：横切关注点（审计）与业务逻辑分离。</p>
 */
public class DownloadLog implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    /** 被下载文件的 ID */
    private Long fileId;
    /** 冗余存一份原始文件名，便于文件改名或逻辑删除后仍可追溯 */
    private String originName;
    /** 下载人 ID */
    private Long downloaderId;
    /** 下载人账号 */
    private String downloaderName;
    /** 下载时间 */
    private Date downloadTime;
    /** 来源 IP */
    private String ip;

    public DownloadLog() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getFileId() {
        return fileId;
    }

    public void setFileId(Long fileId) {
        this.fileId = fileId;
    }

    public String getOriginName() {
        return originName;
    }

    public void setOriginName(String originName) {
        this.originName = originName;
    }

    public Long getDownloaderId() {
        return downloaderId;
    }

    public void setDownloaderId(Long downloaderId) {
        this.downloaderId = downloaderId;
    }

    public String getDownloaderName() {
        return downloaderName;
    }

    public void setDownloaderName(String downloaderName) {
        this.downloaderName = downloaderName;
    }

    public Date getDownloadTime() {
        return downloadTime;
    }

    public void setDownloadTime(Date downloadTime) {
        this.downloadTime = downloadTime;
    }

    public String getIp() {
        return ip;
    }

    public void setIp(String ip) {
        this.ip = ip;
    }
}
