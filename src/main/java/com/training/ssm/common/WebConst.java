package com.training.ssm.common;

/**
 * Web 层常量：Session 键、Flash 提示键、上传提示文案。
 * 集中定义，避免各处硬编码字符串导致拼写不一致。
 */
public final class WebConst {

    /** Session 中保存登录用户的键 */
    public static final String SESSION_USER = "loginUser";

    /** Session 中保存登录账号的键（页面展示用，避免每次回查数据库） */
    public static final String SESSION_USERNAME = "loginUsername";

    /** Session 中保存权限码集合的键（登录时算一次） */
    public static final String SESSION_PERMISSIONS = "loginPermissions";

    /** Flash 成功提示 */
    public static final String FLASH_MSG = "msg";

    /** Flash 失败提示 */
    public static final String FLASH_ERROR = "errorMsg";

    /** 单个文件大小上限（字节），与 upload.properties / web.xml 保持一致 */
    public static final long MAX_FILE_SIZE = 10L * 1024 * 1024;

    /** 提示文案 */
    public static final String MSG_NOT_LOGIN = "请先登录后再操作";
    public static final String MSG_NO_PERMISSION = "无权访问：该文件不属于当前登录账号";
    public static final String MSG_FILE_NOT_FOUND = "文件不存在或已被删除";
    public static final String MSG_FILE_FROZEN = "该文件已被上传人冻结下载，暂时无法下载";

    private WebConst() {
    }
}
