package com.training.ssm.interceptor;

import com.training.ssm.common.WebConst;
import com.training.ssm.entity.SysUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.PrintWriter;
import java.net.URLEncoder;

/**
 * 后台登录拦截器：<b>只做身份认证，不做功能授权</b>。
 *
 * <p>职责拆分是刻意的：</p>
 * <ul>
 *   <li>本类（拦截器）：这个请求带登录态吗？这个账号配进后台吗？—— 粗粒度、与 URL 有关；</li>
 *   <li>{@code aspect.PermissionAspect}（AOP）：这个方法背后需要的权限码他有吗？—— 细粒度、与动作有关。</li>
 * </ul>
 *
 * <p>早期版本在拦截器里维护「管理员专属路径清单」（/admin/log、/admin/user），
 * 每加一个受限页面就得改一次清单，漏改就等于裸奔；现在改为在方法上写
 * {@code @RequirePermission}，权限点跟着被保护的动作走。</p>
 *
 * <p>三种拒绝方式：</p>
 * <ul>
 *   <li>未登录 + 普通请求：302 到 /admin/login，并把原始地址放进 redirect；</li>
 *   <li>未登录 + Ajax：401 + JSON，避免把登录页 HTML 塞进前端数据管道；</li>
 *   <li>已登录但角色进不了后台：403，由容器渲染 error/403.jsp。</li>
 * </ul>
 */
@Component
public class LoginInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(LoginInterceptor.class);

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

        // 读者没有后台权限（前台不需要登录，能走到这里只可能是在访问 /admin/**）
        if (!loginUser.isCanEnterAdmin()) {
            log.warn("角色不足被拦截 user={} role={} path={}",
                    loginUser.getUsername(), loginUser.getRoleText(), path);
            forbidden(request, response, "该账号没有后台权限（当前角色：" + loginUser.getRoleText() + "）");
            return false;
        }
        return true;
    }

    /** 取去掉 contextPath 后的应用内路径，便于日志与跳转 */
    private String pathWithinApp(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (contextPath != null && contextPath.length() > 0 && uri.startsWith(contextPath)) {
            return uri.substring(contextPath.length());
        }
        return uri;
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
