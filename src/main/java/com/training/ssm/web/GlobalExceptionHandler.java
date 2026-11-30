package com.training.ssm.web;

import com.training.ssm.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.ModelAndView;

import javax.servlet.http.HttpServletRequest;

/**
 * 全局异常处理器。
 *
 * <p>三条原则（异常信息对用户友好，堆栈只进日志）：</p>
 * <ol>
 *   <li>业务异常：把可读的中文原因渲染到提示页，带 HTTP 状态码；</li>
 *   <li>上传超限：专门的友好提示页，告诉用户上限是多少、怎么处理；</li>
 *   <li>其他异常：堆栈只写日志，页面只给一句"系统繁忙"，绝不把 SQL / 路径抛给用户。</li>
 * </ol>
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** 业务异常：越权、文件不存在、类型不符等，信息可以直接展示 */
    @ExceptionHandler(BusinessException.class)
    public ModelAndView handleBusinessException(BusinessException e, HttpServletRequest request) {
        log.warn("业务异常 uri={} code={} message={}", request.getRequestURI(), e.getCode(), e.getMessage());

        ModelAndView mv = new ModelAndView("error/message");
        mv.addObject("code", e.getCode());
        mv.addObject("message", e.getMessage());
        mv.addObject("backUrl", request.getContextPath() + "/file/list");
        HttpStatus status = HttpStatus.resolve(e.getCode());
        if (status != null) {
            mv.setStatus(status);
        }
        return mv;
    }

    /** 上传体积超限：友好提示页（课后拓展要求） */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ModelAndView handleMaxUploadSize(MaxUploadSizeExceededException e,
                                            HttpServletRequest request) {
        log.warn("上传体积超限 uri={} message={}", request.getRequestURI(), e.getMessage());

        ModelAndView mv = new ModelAndView("error/upload-too-large");
        mv.addObject("backUrl", request.getContextPath() + "/file/upload");
        mv.setStatus(HttpStatus.PAYLOAD_TOO_LARGE);
        return mv;
    }

    /** 兜底：系统异常只记日志，页面给通用提示 */
    @ExceptionHandler(Exception.class)
    public ModelAndView handleException(Exception e, HttpServletRequest request) {
        log.error("系统异常 uri={}", request.getRequestURI(), e);

        ModelAndView mv = new ModelAndView("error/500");
        mv.addObject("backUrl", request.getContextPath() + "/file/list");
        mv.setStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        return mv;
    }
}
