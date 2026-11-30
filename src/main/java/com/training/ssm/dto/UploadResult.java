package com.training.ssm.dto;

/**
 * 单个文件的上传结果。
 *
 * <p>多文件上传时，每个文件独立判定成功或失败，
 * 这样「3 个文件里有 1 个超限」不会让整批都失败，页面也能逐条提示原因。</p>
 */
public class UploadResult {

    /** 原始文件名 */
    private final String originName;
    /** 是否成功 */
    private final boolean success;
    /** 结果说明（失败原因 or 成功提示） */
    private final String message;

    private UploadResult(String originName, boolean success, String message) {
        this.originName = originName;
        this.success = success;
        this.message = message;
    }

    public static UploadResult ok(String originName) {
        return new UploadResult(originName, true, "上传成功");
    }

    public static UploadResult fail(String originName, String message) {
        return new UploadResult(originName, false, message);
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
}
