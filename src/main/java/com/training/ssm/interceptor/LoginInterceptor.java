package com.training.ssm.interceptor;

import com.training.ssm.annotation.RequireRole;
import com.training.ssm.common.RoleEnum;
import com.training.ssm.common.WebConst;
import com.training.ssm.entity.SysUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.PrintWriter;
import java.net.URLEncoder;
import java.util.Arrays;
import java.util.List;

/**
 * 后台拦截器：一次做完「登录态 + 角色下限」两件事。
 *
 * <p>放行清单由 {@link com.training.ssm.config.WebMvcConfig} 声明，本类只判权限。
 * 前台路径根本不在拦截范围内——公开访问靠「不拦」实现，而不是「拦了再放行」，
 * 少一处放行规则就少一处漏网的可能。</p>
 *
 * <p>三种拒绝方式：</p>
 * <ul>
 *   <li>未登录 + 普通请求：302 到 /admin/login，并把原始地址放进 redirect；</li>
 *   <li>未登录 + Ajax：401 + JSON，避免把登录页 HTML 塞进前端数据管道；</li>
 *   <li>已登录但角色不够：403，由容器渲染 error/403.jsp。</li>
 * </ul>
 */
@Component
public class LoginInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(LoginInterceptor.class);

    /** 需要管理员（role = 2）的路径前缀：日志与账号管理 */
    private static final List<String> ADMIN_ONLY = Arrays.asList("/admin/log", "/admin/user");

    /** 后台登录相关路径，本身不需要登录态 */
    public static final String LOGIN_PATH = "/admin/login";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {

        // 跨域预检请求不带登录态，直接放行
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }

        String path = pathWithinApp(request);

        // false：不存在会话时不要新建，避免给未登录用户白白创建 Session
        HttpSession session = request.getSession(false);
        SysUser loginUser = session == null ? null : (SysUser) session.getAttribute(WebConst.SESSION_USER);

        if (loginUser == null) {
            log.debug("未登录访问被拦截 path={}", path);
            if (isAjax(request)) {
                writeJson(response, HttpServletResponse.SC_UNAUTHORIZED,
                        "{\"code\":401,\"success\":false,\"message\":\"" + WebConst.MSG_NOT_LOGIN + "\"}");
                return false;
            }
            String target = path;
            if (request.getQueryString() != null) {
                target = target + "?" + request.getQueryString();
            }
            response.sendRedirect(request.getContextPath() + LOGIN_PATH + "?redirect="
                    + URLEncoder.encode(target, "UTF-8"));
            return false;
        }

        int role = RoleEnum.codeOf(loginUser.getRole());

        // 第一道：读者没有后台权限（前台不需要登录，所以这里只可能是在访问 /admin/**）
        if (!RoleEnum.canEnterAdmin(loginUser.getRole())) {
            log.warn("角色不足被拦截 user={} role={} path={}", loginUser.getUsername(), role, path);
            forbidden(request, response, "该账号没有后台权限（当前角色：" + loginUser.getRoleText() + "）");
            return false;
        }

        // 第二道：方法/类上声明的角色下限
        RoleEnum required = resolveRequiredRole(handler);
        if (required != null && role < required.getCode()) {
            log.warn("角色不足被拦截 user={} role={} required={} path={}",
                    loginUser.getUsername(), role, required, path);
            forbidden(request, response, "需要「" + required.getLabel() + "」及以上权限");
            return false;
        }

        // 第三道：日志与账号管理只给管理员
        if (role < RoleEnum.ADMIN.getCode() && startsWithAny(path, ADMIN_ONLY)) {
            log.warn("管理员专属路径被拦截 user={} path={}", loginUser.getUsername(), path);
            forbidden(request, response, "该功能仅管理员可用");
            return false;
        }
        return true;
    }

    /** 取去掉 contextPath 后的应用内路径，便于与放行清单比较 */
    private String pathWithinApp(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (contextPath != null && contextPath.length() > 0 && uri.startsWith(contextPath)) {
            return uri.substring(contextPath.length());
        }
        return uri;
    }

    private boolean startsWithAny(String path, List<String> prefixes) {
        for (String prefix : prefixes) {
            if (path.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 从处理器上读 {@link RequireRole}：方法优先，其次类；都没有则不额外限制
     * （能进到这一步说明已经是编辑及以上）。
     */
    private RoleEnum resolveRequiredRole(Object handler) {
        if (!(handler instanceof HandlerMethod)) {
            return null;
        }
        HandlerMethod method = (HandlerMethod) handler;
        RequireRole onMethod = method.getMethodAnnotation(RequireRole.class);
        if (onMethod != null) {
            return onMethod.value();
        }
        RequireRole onType = method.getBeanType().getAnnotation(RequireRole.class);
        return onType == null ? null : onType.value();
    }

    private void forbidden(HttpServletRequest request, HttpServletResponse response, String message)
            throws Exception {
        if (isAjax(request)) {
            writeJson(response, HttpServletResponse.SC_FORBIDDEN,
                    "{\"code\":403,\"success\":false,\"message\":\"" + message + "\"}");
            return;
        }
        // 交给容器渲染 error/403.jsp，保持与 404/500 一致的页面风格
        request.setAttribute("errorMessage", message);
        response.sendError(HttpServletResponse.SC_FORBIDDEN, message);
    }

    private void writeJson(HttpServletResponse response, int status, String json) throws Exception {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        PrintWriter writer = response.getWriter();
        writer.write(json);
        writer.flush();
    }

    private boolean isAjax(HttpServletRequest request) {
        return "XMLHttpRequest".equalsIgnoreCase(request.getHeader("X-Requested-With"));
    }
}
