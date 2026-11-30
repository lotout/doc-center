package com.training.ssm.web;

import com.training.ssm.common.WebConst;
import com.training.ssm.entity.SysUser;
import com.training.ssm.exception.BusinessException;
import com.training.ssm.service.SysUserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import javax.servlet.http.HttpSession;

/**
 * 登录控制器（功能需求 F1）。
 *
 * <p>GET /login 显示登录页，POST /login 处理提交。
 * 登录成功把用户对象放入 Session（键 {@link WebConst#SESSION_USER}），
 * 之后的拦截器与列表查询都依赖这个登录态。</p>
 */
@Controller
public class LoginController {

    private static final Logger log = LoggerFactory.getLogger(LoginController.class);

    private final SysUserService sysUserService;

    @Autowired
    public LoginController(SysUserService sysUserService) {
        this.sysUserService = sysUserService;
    }

    /**
     * 登录页。
     *
     * @param redirect 被拦截器带过来的原始地址，登录成功后跳回
     * @param logout   是否刚执行过退出
     */
    @GetMapping("/login")
    public String loginPage(@RequestParam(value = "redirect", required = false) String redirect,
                            @RequestParam(value = "logout", required = false) String logout,
                            HttpSession session,
                            Model model) {

        if (session.getAttribute(WebConst.SESSION_USER) != null) {
            return "redirect:/file/list";
        }
        if (logout != null) {
            model.addAttribute(WebConst.FLASH_MSG, "已安全退出登录");
        }
        model.addAttribute("redirect", redirect);
        return "login";
    }

    /**
     * 登录提交。
     *
     * <p>失败时回到登录页并保留已输入的账号，提示信息由页面渲染，不暴露「账号不存在 / 密码错误」的差异。</p>
     */
    @PostMapping("/login")
    public String doLogin(@RequestParam(value = "username", required = false) String username,
                          @RequestParam(value = "password", required = false) String password,
                          @RequestParam(value = "redirect", required = false) String redirect,
                          HttpSession session,
                          javax.servlet.http.HttpServletRequest request,
                          Model model) {
        try {
            SysUser user = sysUserService.login(username, password);

            // 防会话固定攻击：登录成功后丢弃旧 Session，用新的 Session 承载登录态
            session.invalidate();
            HttpSession newSession = request.getSession(true);
            // 登录态：用户对象（列表/下载要用 id 做归属校验）+ 用户名（页面展示用）
            newSession.setAttribute(WebConst.SESSION_USER, user);
            newSession.setAttribute(WebConst.SESSION_USERNAME, user.getUsername());

            log.info("用户登录会话已建立 username={}", user.getUsername());
            return "redirect:" + safeRedirect(redirect);

        } catch (BusinessException e) {
            model.addAttribute(WebConst.FLASH_ERROR, e.getMessage());
            model.addAttribute("username", username);
            model.addAttribute("redirect", redirect);
            return "login";
        }
    }

    /** 退出登录：销毁 Session 并回到登录页 */
    @GetMapping("/logout")
    public String logout(HttpSession session) {
        SysUser user = (SysUser) session.getAttribute(WebConst.SESSION_USER);
        if (user != null) {
            log.info("用户退出 username={}", user.getUsername());
        }
        session.invalidate();
        return "redirect:/login?logout=1";
    }

    /**
     * 只接受应用内相对路径，防止被构造成 {@code //evil.com} 的开放重定向。
     */
    private String safeRedirect(String redirect) {
        if (redirect == null) {
            return "/file/list";
        }
        String target = redirect.trim();
        if (target.length() == 0 || !target.startsWith("/")
                || target.startsWith("//") || target.contains(":")) {
            return "/file/list";
        }
        return target;
    }
}
