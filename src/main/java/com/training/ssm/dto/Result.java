package com.training.ssm.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.io.Serializable;

/**
 * 对外接口统一返回体。
 *
 * <p>三个字段就够用：{@code code} 是业务码（200 成功、401 未登录、403 无权限、404 不存在、
 * 500 服务异常），{@code message} 是给人看的一句话，{@code data} 才是业务数据。
 * 调用方永远只需判断 {@code code == 200}，不必区分 HTTP 状态与业务状态两套规则。</p>
 *
 * <p>为什么不用 HTTP 状态码单独表达：网关、代理、浏览器对 4xx/5xx 的处理各不相同，
 * 统一成 200 + 业务码，前端处理最简单，也便于第三方对接。</p>
 *
 * @param <T> 业务数据类型
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Result<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    private int code;
    private String message;
    private T data;

    public Result() {
    }

    public Result(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    public static <T> Result<T> ok(T data) {
        return new Result<T>(200, "ok", data);
    }

    public static <T> Result<T> ok(String message, T data) {
        return new Result<T>(200, message, data);
    }

    public static <T> Result<T> fail(int code, String message) {
        return new Result<T>(code, message, null);
    }

    /** 仅供 Java 侧判断，不序列化（JSON 里 code 已经表达了同样的信息） */
    @com.fasterxml.jackson.annotation.JsonIgnore
    public boolean isSuccess() {
        return code == 200;
    }

    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }
}
