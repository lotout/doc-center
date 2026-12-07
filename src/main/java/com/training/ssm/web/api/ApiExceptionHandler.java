package com.training.ssm.web.api;

import com.training.ssm.dto.Result;
import com.training.ssm.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * /api/** 的异常出口：任何异常都转成统一的 {@link Result}，不返回 HTML 错误页。
 *
 * <p>为什么单独写一份：项目里已有的 {@code GlobalExceptionHandler} 是给页面用的，
 * 返回 ModelAndView；接口调用方拿到一坨 JSP 只会解析失败。两者按包名分流，
 * 本类只接管 {@code com.training.ssm.web.api}，页面行为完全不变。</p>
 *
 * <p>HTTP 状态一律 200，业务码放在 body 里：网关/代理不会因为 4xx 改写响应体，
 * 联调工具也不必同时看两个地方。</p>
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(basePackages = "com.training.ssm.web.api")
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusiness(BusinessException e) {
        int code = e.getCode() == 0 ? 500 : e.getCode();
        log.warn("接口业务异常 code={} message={}", code, e.getMessage());
        return Result.fail(code, e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public Result<Void> handleOther(Exception e) {
        // 只记摘要，不把堆栈与 SQL 细节回给调用方
        log.error("接口异常", e);
        return Result.fail(500, "服务异常，请稍后重试");
    }
}
