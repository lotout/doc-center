package com.training.ssm.web.admin;

import com.training.ssm.common.WebConst;
import com.training.ssm.entity.SysUser;
import com.training.ssm.exception.BusinessException;
import com.training.ssm.service.RbacService;
import com.training.ssm.service.SysUserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

/**
 * 后台登录（唯一对外放行的 /admin 路径）。
 *
 * <p>GET /admin/login 显示登录页，POST /admin/login 处理提交。
 * 登录成功后把用户对象放进 Session（键 {@link WebConst#SESSION_USER}），
 * 之后拦截器据此判角色，页面据此显示菜单。</p>
 *
 * <p>读者账号（role = 0）即使口令正确也不放行：后台不是「登录了就能进」，
 * 而是「角色够才能进」。前台不需要登录，所以读者只能看前台。</p>
 */
@Controller
@RequestMapping("/admin")
public class AdminAuthController {

    private static final Logger log = LoggerFactory.getLogger(AdminAuthController.class);

    private final SysUserService sysUserService;
    private final RbacService rbacService;

    @Autowired
    public AdminAuthController(SysUserService sysUserService, RbacService rbacService) {
        this.sysUserService = sysUserService;
        this.rbacService = rbacService;
    }

    @GetMapping("/login")
    public String loginPage(@RequestParam(value = "redirect", required = false) String redirect,
                            @RequestParam(value = "logout", required = false) String logout,
                            HttpSession session,
                            Model model) {

        SysUser loginUser = (SysUser) session.getAttribute(WebConst.SESSION_USER);
        if (loginUser != null && loginUser.isCanEnterAdmin()) {
            return "redirect:/admin/index";
        }
        if (logout != null) {
            model.addAttribute(WebConst.FLASH_MSG, "已安全退出登录");
        }
        model.addAttribute("redirect", redirect);
        return "admin/login";
    }

    @PostMapping("/login")
    public String doLogin(@RequestParam(value = "username", required = false) String username,
                          @RequestParam(value = "password", required = false) String password,
                          @RequestParam(value = "redirect", required = false) String redirect,
                          HttpSession session,
                          HttpServletRequest request,
                          Model model,
                          RedirectAttributes redirectAttributes) {
        try {
            SysUser user = sysUserService.login(username, password);

            // 防会话固定攻击：登录成功后丢弃旧 Session，用新的 Session 承载登录态
            session.invalidate();
            HttpSession newSession = request.getSession(true);
            newSession.setAttribute(WebConst.SESSION_USER, user);
            newSession.setAttribute(WebConst.SESSION_USERNAME, user.getUsername());
            // 权限码一次算好放会话：之后每个受保护接口的 AOP 校验只读内存
            newSession.setAttribute(WebConst.SESSION_PERMISSIONS,
                    rbacService.permissionsOf(user.getId()));

            log.info("后台登录成功 username={} role={}", user.getUsername(), user.getRoleText());

            // 读者可以认证成功，但没有后台权限：再跳 /admin/index 只会撞 403，
            // 而且是「登录就先吃一记 403」的糟糕体验。直接送回前台，并说明原因。
            if (!user.isCanEnterAdmin()) {
                redirectAttributes.addFlashAttribute(WebConst.FLASH_MSG,
                        "账号「" + user.getUsername() + "」已登录，当前角色是「"
                                + user.getRoleText() + "」，只能浏览前台；需要后台权限请联系管理员");
                return "redirect:/";
            }
            return "redirect:" + safeRedirect(redirect);

        } catch (BusinessException e) {
            model.addAttribute(WebConst.FLASH_ERROR, e.getMessage());
            model.addAttribute("username", username);
            model.addAttribute("redirect", redirect);
            return "admin/login";
        }
    }

    /** 退出登录：销毁 Session 并回到登录页 */
    @GetMapping("/logout")
    public String logout(HttpSession session) {
        SysUser user = (SysUser) session.getAttribute(WebConst.SESSION_USER);
        if (user != null) {
            log.info("退出后台 username={}", user.getUsername());
        }
        session.invalidate();
        return "redirect:/admin/login?logout=1";
    }

    /**
     * 只接受应用内相对路径，防止被构造成 {@code //evil.com} 的开放重定向。
     */
    private String safeRedirect(String redirect) {
        if (redirect == null) {
            return "/admin/index";
        }
        String target = redirect.trim();
        if (target.length() == 0 || !target.startsWith("/")
                || target.startsWith("//") || target.contains(":")) {
            return "/admin/index";
        }
        return target;
    }
}
