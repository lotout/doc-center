package com.training.ssm.exception;

/**
 * 业务异常：用于表达「可以给用户看」的失败原因，例如越权访问、文件已冻结、类型不支持。
 *
 * <p>与系统异常的区别：本异常的 message 会直接展示在页面上；
 * 系统异常（SQL 错误、IO 错误）由全局异常处理器统一兜底，只给用户一句友好提示，
 * 堆栈写日志，绝不打印到页面。</p>
 */
public class BusinessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** 建议的 HTTP 状态码 / 页面提示类型 */
    private final int code;

    public BusinessException(String message) {
        this(400, message);
    }

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
