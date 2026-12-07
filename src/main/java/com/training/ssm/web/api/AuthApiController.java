package com.training.ssm.web.api;

import com.training.ssm.common.WebConst;
import com.training.ssm.dto.Result;
import com.training.ssm.entity.SysUser;
import com.training.ssm.service.RbacService;
import com.training.ssm.service.SysUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * 认证接口：给外部调用方一套「登录 → 拿会话 → 再调其它接口」的最小闭环。
 *
 * <p>仍然用 Session 而不是 JWT：本项目是单体 war，前端与接口同源，
 * 引入令牌体系只会多一套过期/续期逻辑。接口文档里写清楚用 Cookie 保持会话即可。</p>
 */
@RestController
@RequestMapping("/api/auth")
public class AuthApiController {

    private final SysUserService sysUserService;
    private final RbacService rbacService;

    @Autowired
    public AuthApiController(SysUserService sysUserService, RbacService rbacService) {
        this.sysUserService = sysUserService;
        this.rbacService = rbacService;
    }

    /** 登录：成功后把用户与权限码写入会话，返回账号与权限清单 */
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestParam("username") String username,
                                             @RequestParam("password") String password,
                                             HttpServletRequest request) {
        SysUser user = sysUserService.login(username, password);

        HttpSession old = request.getSession(false);
        if (old != null) {
            old.invalidate();
        }
        HttpSession session = request.getSession(true);
        session.setAttribute(WebConst.SESSION_USER, user);
        session.setAttribute(WebConst.SESSION_USERNAME, user.getUsername());
        Set<String> permissions = rbacService.permissionsOf(user.getId());
        session.setAttribute(WebConst.SESSION_PERMISSIONS, permissions);

        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("id", user.getId());
        data.put("username", user.getUsername());
        data.put("displayName", user.getDisplayName());
        data.put("roleCode", user.getRoleCode());
        data.put("roleName", user.getRoleText());
        data.put("permissions", permissions);
        return Result.ok("登录成功", data);
    }

    /** 退出：销毁会话 */
    @PostMapping("/logout")
    public Result<String> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return Result.ok("已退出", null);
    }
}
