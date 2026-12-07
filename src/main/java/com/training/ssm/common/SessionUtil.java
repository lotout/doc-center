package com.training.ssm.common;

import com.training.ssm.entity.SysUser;
import com.training.ssm.exception.BusinessException;

import javax.servlet.http.HttpSession;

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
}
