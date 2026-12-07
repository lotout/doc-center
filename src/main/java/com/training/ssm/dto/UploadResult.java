package com.training.ssm.dto;

/**
 * 单个文件的上传结果。
 *
 * <p>多文件上传时，每个文件独立判定成功或失败，
 * 这样「3 个文件里有 1 个超限」不会让整批都失败，页面也能逐条提示原因。</p>
 *
 * <p>成功时额外带回附件 ID 与访问路径：富文本插图与封面需要在 JS 里立刻拿到 URL，
 * 不能再让前端自己去查一次列表。</p>
 */
public class UploadResult {

    /** 原始文件名 */
    private final String originName;
    /** 是否成功 */
    private final boolean success;
    /** 结果说明（失败原因 or 成功提示） */
    private final String message;
    /** 附件主键，失败时为 null */
    private final Long fileId;
    /** 访问路径（相对 contextPath），失败时为 null */
    private final String url;

    private UploadResult(String originName, boolean success, String message, Long fileId, String url) {
        this.originName = originName;
        this.success = success;
        this.message = message;
        this.fileId = fileId;
        this.url = url;
    }

    public static UploadResult ok(String originName) {
        return new UploadResult(originName, true, "上传成功", null, null);
    }

    public static UploadResult ok(String originName, Long fileId, String url) {
        return new UploadResult(originName, true, "上传成功", fileId, url);
    }

    public static UploadResult fail(String originName, String message) {
        return new UploadResult(originName, false, message, null, null);
    }

    public String getOriginName() {
        return originName;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public Long getFileId() {
        return fileId;
    }

    public String getUrl() {
        return url;
    }
}
