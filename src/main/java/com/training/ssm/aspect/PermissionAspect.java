package com.training.ssm.aspect;

import com.training.ssm.annotation.RequirePermission;
import com.training.ssm.common.SessionUtil;
import com.training.ssm.common.WebConst;
import com.training.ssm.entity.SysUser;
import com.training.ssm.exception.BusinessException;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpSession;
import java.lang.reflect.Method;
import java.util.Set;

/**
 * 接口级权限校验切面（RBAC 的 enforcement 端）。
 *
 * <p>为什么用 AOP 而不是在拦截器里 if：权限是横切关注点，写在业务方法上会污染流程，
 * 写在拦截器里又只能按 URL 前缀粗粒度判断（`/admin/log` 这类硬编码路径清单）。
 * 用注解 + 切面，权限点声明在方法上，和它保护的动作放在一起，看代码就知道谁能调。</p>
 *
 * <p>校验顺序：<b>先确认登录态，再比对权限码</b>。权限码来自登录时放进 Session 的集合，
 * 请求期不查库。</p>
 *
 * <p>不满足时抛 403 的 {@link BusinessException}，由全局异常处理器渲染统一的 403 页；
 * 这样「没登录（302 去登录页）」和「登录了但没这个权限（403）」是两种可区分的响应。</p>
 */
@Aspect
@Component
public class PermissionAspect {

    private static final Logger log = LoggerFactory.getLogger(PermissionAspect.class);

    /**
     * 方法级与方法所在类级注解都要拦。
     *
     * <p>只写 {@code @annotation} 时，标在类上的 {@code @RequirePermission}
     * （日志页、用户管理这种整类受限的）不会触发切面——曾经因为这个，
     * 编辑账号能直接打开 /admin/log 与 /admin/user，页面上看是「有权限」。
     * {@code @within} 补上类级这一半。</p>
     */
    @Before("@annotation(com.training.ssm.annotation.RequirePermission)"
            + " || @within(com.training.ssm.annotation.RequirePermission)")
    public void checkPermission(JoinPoint joinPoint) {
        RequirePermission required = resolveAnnotation(joinPoint);
        if (required == null || required.value().length == 0) {
            return;
        }
        HttpSession session = currentSession();
        SysUser user = session == null ? null : (SysUser) session.getAttribute(WebConst.SESSION_USER);
        if (user == null) {
            // 拦截器已经拦过一道，这里兜底：防止将来有人把某路径排除出拦截范围
            throw new BusinessException(401, WebConst.MSG_NOT_LOGIN);
        }

        Set<String> owned = SessionUtil.permissions(session);
        boolean pass = required.any() ? anyMatch(owned, required.value()) : allMatch(owned, required.value());
        if (!pass) {
            log.warn("权限不足 user={} required={} method={}",
                    user.getUsername(), String.join(",", required.value()),
                    ((MethodSignature) joinPoint.getSignature()).getMethod().getName());
            throw new BusinessException(403, "权限不足：该操作需要「"
                    + describe(required.value()) + "」权限，当前账号为「" + user.getRoleText() + "」");
        }
    }

    private RequirePermission resolveAnnotation(JoinPoint joinPoint) {
        Method method = ((MethodSignature) joinPoint.getSignature()).getMethod();
        RequirePermission onMethod = method.getAnnotation(RequirePermission.class);
        if (onMethod != null) {
            return onMethod;
        }
        return joinPoint.getTarget().getClass().getAnnotation(RequirePermission.class);
    }

    private boolean allMatch(Set<String> owned, String[] required) {
        for (String code : required) {
            if (!owned.contains(code)) {
                return false;
            }
        }
        return true;
    }

    private boolean anyMatch(Set<String> owned, String[] required) {
        for (String code : required) {
            if (owned.contains(code)) {
                return true;
            }
        }
        return false;
    }

    /** 权限码转成人话，错误提示里不出现 article:audit 这种内部标识 */
    private String describe(String[] codes) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < codes.length; i++) {
            if (i > 0) {
                text.append(" / ");
            }
            text.append(com.training.ssm.common.PermissionConst.label(codes[i]));
        }
        return text.toString();
    }

    private HttpSession currentSession() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes) {
            return ((ServletRequestAttributes) attributes).getRequest().getSession(false);
        }
        return null;
    }
}
