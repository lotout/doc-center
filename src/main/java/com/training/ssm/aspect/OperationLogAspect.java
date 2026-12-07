package com.training.ssm.aspect;

import com.training.ssm.annotation.OperationLog;
import com.training.ssm.common.WebConst;
import com.training.ssm.entity.SysUser;
import com.training.ssm.service.LogService;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.lang.reflect.Method;

/**
 * 后台操作日志切面。
 *
 * <p>为什么用 AOP：审计是横切关注点，每个增删改入口都要记一次。
 * 若写进业务方法，会把「写文章」和「记账」耦合在一起；
 * 用 {@code @AfterReturning} 只在方法正常返回后记账，失败的操作不会留下脏日志。</p>
 *
 * <p>切面自身绝不影响业务：任何异常都只写日志，不向上抛。</p>
 */
@Aspect
@Component
public class OperationLogAspect {

    private static final Logger log = LoggerFactory.getLogger(OperationLogAspect.class);

    private final LogService logService;

    @Autowired
    public OperationLogAspect(LogService logService) {
        this.logService = logService;
    }

    @AfterReturning("@annotation(com.training.ssm.annotation.OperationLog)")
    public void record(JoinPoint joinPoint) {
        try {
            OperationLog annotation = resolveAnnotation(joinPoint);
            if (annotation == null) {
                return;
            }

            HttpSession session = null;
            HttpServletRequest request = null;
            Long targetId = null;

            // 从方法实参按类型取值，避免为了审计去改业务方法的签名
            for (Object arg : joinPoint.getArgs()) {
                if (arg instanceof HttpServletRequest) {
                    request = (HttpServletRequest) arg;
                } else if (arg instanceof HttpSession) {
                    session = (HttpSession) arg;
                } else if (arg instanceof Long && targetId == null) {
                    targetId = (Long) arg;
                }
            }

            // 方法签名里没有 request/session 时，从当前绑定在线程上的请求取（MVC 请求一定有）
            if (request == null || session == null) {
                org.springframework.web.context.request.RequestAttributes attributes =
                        org.springframework.web.context.request.RequestContextHolder.getRequestAttributes();
                if (attributes instanceof org.springframework.web.context.request.ServletRequestAttributes) {
                    HttpServletRequest bound =
                            ((org.springframework.web.context.request.ServletRequestAttributes) attributes).getRequest();
                    if (request == null) {
                        request = bound;
                    }
                    if (session == null) {
                        session = bound.getSession(false);
                    }
                }
            }

            SysUser operator = session == null ? null
                    : (SysUser) session.getAttribute(WebConst.SESSION_USER);

            logService.record(operator, annotation.module(), annotation.action(),
                    targetId, buildDetail(request, joinPoint, annotation), resolveIp(request));
        } catch (RuntimeException e) {
            // 审计失败不能影响用户已经完成的操作
            log.error("操作日志写入失败", e);
        }
    }

    private OperationLog resolveAnnotation(JoinPoint joinPoint) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        OperationLog annotation = method.getAnnotation(OperationLog.class);
        if (annotation != null) {
            return annotation;
        }
        return joinPoint.getTarget().getClass().getAnnotation(OperationLog.class);
    }

    /**
     * 记录可读明细：优先取表单里的标题 / 名称，其次退回 URI。
     * 这样日志页看到的是「文章《XXX》」而不是一串参数。
     */
    private String buildDetail(HttpServletRequest request, JoinPoint joinPoint, OperationLog annotation) {
        if (request == null) {
            return annotation.module() + " / " + annotation.action();
        }
        String title = request.getParameter("title");
        if (title == null || title.trim().length() == 0) {
            title = request.getParameter("name");
        }
        if (title != null && title.trim().length() > 0) {
            return "《" + title.trim() + "》";
        }
        return request.getRequestURI();
    }

    /** 取真实来源 IP：优先代理头，其次 remoteAddr */
    private String resolveIp(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && forwarded.trim().length() > 0 && !"unknown".equalsIgnoreCase(forwarded)) {
            int comma = forwarded.indexOf(',');
            return comma > 0 ? forwarded.substring(0, comma).trim() : forwarded.trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && realIp.trim().length() > 0) {
            return realIp.trim();
        }
        return request.getRemoteAddr();
    }
}
