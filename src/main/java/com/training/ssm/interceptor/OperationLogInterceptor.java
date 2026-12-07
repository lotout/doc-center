package com.training.ssm.interceptor;

import com.training.ssm.annotation.OperationLog;
import com.training.ssm.common.WebConst;
import com.training.ssm.entity.SysUser;
import com.training.ssm.service.LogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.support.RequestContextUtils;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.util.Map;

/**
 * 后台操作日志：登记「谁在什么时候动了什么」。
 *
 * <p>为什么放在拦截器而不是切面：本项目的 Controller 把
 * {@code BusinessException} 就地转成 flash 提示再 302 回页面，方法本身照常返回。
 * 切面的 {@code @AfterReturning} 跑在 Controller 方法结束时，
 * 那时 flash 提示还没被合并进 output flash map（Spring 是在
 * {@code RequestMappingHandlerAdapter#getModelAndView} 里才 putAll 的），
 * 于是一次「越权保存被拒」会被记成一条成功日志——审计失真比没有审计更糟。</p>
 *
 * <p>{@code postHandle} 在 handler 执行完、视图渲染前触发，此时 flash 已经在
 * output flash map 里，能准确判断这次请求到底成没成。判定规则：
 * <b>没有成功提示（{@link WebConst#FLASH_MSG}）就不记</b>——
 * 纯失败只写 errorMsg，部分成功（批量上传）会同时写 errorMsg 和 msg，仍算成功。</p>
 *
 * <p>审计失败绝不影响业务：任何异常都只打日志，不向上抛。</p>
 */
@Component
public class OperationLogInterceptor implements HandlerInterceptor {

    private static final org.slf4j.Logger log =
            org.slf4j.LoggerFactory.getLogger(OperationLogInterceptor.class);

    private final LogService logService;

    @Autowired
    public OperationLogInterceptor(LogService logService) {
        this.logService = logService;
    }

    @Override
    public void postHandle(HttpServletRequest request, HttpServletResponse response,
                           Object handler, ModelAndView modelAndView) {
        try {
            if (modelAndView == null || !(handler instanceof HandlerMethod)) {
                return;
            }
            OperationLog annotation = ((HandlerMethod) handler)
                    .getMethodAnnotation(OperationLog.class);
            if (annotation == null) {
                return;
            }
            // 被业务拒绝的操作只有错误提示，不该留下「成功」的账
            if (!hasSuccessFlash(request)) {
                return;
            }

            HttpSession session = request.getSession(false);
            SysUser operator = session == null ? null
                    : (SysUser) session.getAttribute(WebConst.SESSION_USER);

            logService.record(operator, annotation.module(), annotation.action(),
                    parseTargetId(request), buildDetail(request, annotation), resolveIp(request));
        } catch (RuntimeException e) {
            // 审计是旁路，不能因为它失败而让用户的操作回滚或报错
            log.error("操作日志写入失败", e);
        }
    }

    /**
     * 是否有成功提示：成功才有 {@code msg}。
     *
     * <p>要读的是 <b>output</b> flash map（本次请求刚放进去的），
     * 不是 input（上次请求留下的），否则会拿上一条成功提示误判本次。</p>
     */
    private boolean hasSuccessFlash(HttpServletRequest request) {
        Map<String, ?> flash = RequestContextUtils.getOutputFlashMap(request);
        return flash != null && flash.get(WebConst.FLASH_MSG) != null;
    }

    /** 目标对象 id：后台所有写操作都带 id 参数（新增时为 null） */
    private Long parseTargetId(HttpServletRequest request) {
        String raw = request.getParameter("id");
        if (raw == null || raw.trim().length() == 0) {
            return null;
        }
        try {
            return Long.valueOf(raw.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 记录可读明细：优先取表单里的标题 / 名称，其次退回 URI。
     * 日志页看到的是「《XXX》」而不是一串参数。
     */
    private String buildDetail(HttpServletRequest request, OperationLog annotation) {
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
