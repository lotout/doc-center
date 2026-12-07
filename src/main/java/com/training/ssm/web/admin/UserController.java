package com.training.ssm.web.admin;

import com.training.ssm.common.SessionUtil;
import com.training.ssm.common.WebConst;
import com.training.ssm.entity.SysUser;
import com.training.ssm.exception.BusinessException;
import com.training.ssm.service.SysUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpSession;

/**
 * 账号自助：修改口令。改密必须换盐，避免旧盐泄漏后新旧摘要被同一张表攻击。
 */
@Controller
@RequestMapping("/admin/password")
public class UserController {

    private final SysUserService sysUserService;

    @Autowired
    public UserController(SysUserService sysUserService) {
        this.sysUserService = sysUserService;
    }

    @GetMapping
    public String passwordPage(Model model) {
        model.addAttribute("menu", "password");
        return "admin/password";
    }

    @PostMapping
    public String changePassword(@RequestParam(value = "oldPassword", required = false) String oldPassword,
                                 @RequestParam(value = "newPassword", required = false) String newPassword,
                                 @RequestParam(value = "confirmPassword", required = false) String confirmPassword,
                                 HttpSession session,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {

        SysUser user = SessionUtil.currentUser(session);

        if (newPassword == null || !newPassword.equals(confirmPassword)) {
            model.addAttribute(WebConst.FLASH_ERROR, "两次输入的新密码不一致");
            model.addAttribute("menu", "password");
            return "admin/password";
        }

        try {
            sysUserService.changePassword(user.getId(), oldPassword, newPassword);
            redirectAttributes.addFlashAttribute(WebConst.FLASH_MSG, "密码已修改，请牢记新密码");
            return "redirect:/admin/index";
        } catch (BusinessException e) {
            model.addAttribute(WebConst.FLASH_ERROR, e.getMessage());
            model.addAttribute("menu", "password");
            return "admin/password";
        }
    }
}
