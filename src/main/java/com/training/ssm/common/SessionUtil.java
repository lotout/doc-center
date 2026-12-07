package com.training.ssm.common;

import com.training.ssm.entity.SysUser;
import com.training.ssm.exception.BusinessException;

import javax.servlet.http.HttpSession;
import java.util.Collections;
import java.util.Set;

/**
 * Session 小工具：后台每个 Controller 都要取当前登录用户，集中一处避免各写一份。
 */
public final class SessionUtil {

    private SessionUtil() {
    }

    /**
     * 取当前登录用户。拦截器已保证后台请求已登录，这里只是兜底——
     * 真正兜住的是「以后有人把某个路径排除出拦截范围」时的空指针。
     */
    public static SysUser currentUser(HttpSession session) {
        SysUser user = session == null ? null : (SysUser) session.getAttribute(WebConst.SESSION_USER);
        if (user == null) {
            throw new BusinessException(401, WebConst.MSG_NOT_LOGIN);
        }
        return user;
    }

    /**
     * 当前会话的权限码集合。
     *
     * <p>登录时算一次放 Session，请求期不再查库——权限变更要重新登录才生效，
     * 这是刻意取舍：换来的是每个受保护接口零 SQL。未登录时返回空集，
     * 让权限校验统一走「没权限」分支，而不是抛空指针。</p>
     */
    @SuppressWarnings("unchecked")
    public static Set<String> permissions(HttpSession session) {
        if (session == null) {
            return Collections.emptySet();
        }
        Object value = session.getAttribute(WebConst.SESSION_PERMISSIONS);
        return value instanceof Set ? (Set<String>) value : Collections.<String>emptySet();
    }

    /** 是否具备某个权限码（页面按权限显示按钮用） */
    public static boolean hasPermission(HttpSession session, String code) {
        return permissions(session).contains(code);
    }
}
