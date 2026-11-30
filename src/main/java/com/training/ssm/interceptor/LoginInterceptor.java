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
 * 登录拦截器：统一做登录态校验，避免在每个 Controller 里重复写 if (session == null)。
 *
 * <p>放行策略由 {@link com.training.ssm.config.WebMvcConfig} 统一声明（登录页、登录接口、静态资源），
 * 本类只负责「已登录 / 未登录」这一件事，保持职责单一。</p>
 *
 * <p>未登录时的两种响应：</p>
 * <ul>
 *   <li>普通页面请求：302 重定向到登录页，并把原始地址放进 redirect 参数，登录后跳回；</li>
 *   <li>Ajax 请求：返回 401 + JSON，避免把登录页 HTML 塞进前端的数据管道。</li>
 * </ul>
 */
@Component
public class LoginInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(LoginInterceptor.class);

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {

        // 跨域预检请求不带登录态，直接放行
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }

        // false：不存在会话时不要新建，避免给未登录用户白白创建 Session
        HttpSession session = request.getSession(false);
        SysUser loginUser = session == null ? null : (SysUser) session.getAttribute(WebConst.SESSION_USER);

        if (loginUser != null) {
            return true;
        }

        String uri = request.getRequestURI();
        log.debug("未登录访问被拦截 uri={}", uri);

        if (isAjax(request)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            PrintWriter writer = response.getWriter();
            writer.write("{\"code\":401,\"message\":\"" + WebConst.MSG_NOT_LOGIN + "\"}");
            writer.flush();
            return false;
        }

        // 只保留应用内相对路径，去掉 contextPath，登录后可以直接 redirect 回去
        String target = uri;
        String contextPath = request.getContextPath();
        if (contextPath != null && contextPath.length() > 0 && target.startsWith(contextPath)) {
            target = target.substring(contextPath.length());
        }
        if (request.getQueryString() != null) {
            target = target + "?" + request.getQueryString();
        }

        response.sendRedirect(request.getContextPath() + "/login?redirect="
                + URLEncoder.encode(target, "UTF-8"));
        return false;
    }

    private boolean isAjax(HttpServletRequest request) {
        return "XMLHttpRequest".equalsIgnoreCase(request.getHeader("X-Requested-With"));
    }
}
