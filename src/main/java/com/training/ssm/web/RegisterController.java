package com.training.ssm.web;

import com.training.ssm.common.WebConst;
import com.training.ssm.entity.SysUser;
import com.training.ssm.exception.BusinessException;
import com.training.ssm.service.SysUserService;
import com.training.ssm.validator.RegisterValidator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.Errors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 自助注册（公开路径，不在 /admin 拦截范围内）。
 *
 * <p>注册出来的账号固定是「读者」：可以登录、可以留言（若后续开发），
 * 但没有后台权限。想让某人写文章，必须由管理员在「用户与角色」里提角色——
 * 公开接口不接受 roleId 参数，否则注册就是提权漏洞。</p>
 */
@Controller
public class RegisterController {

    private final SysUserService sysUserService;
    private final RegisterValidator registerValidator;

    @Autowired
    public RegisterController(SysUserService sysUserService, RegisterValidator registerValidator) {
        this.sysUserService = sysUserService;
        this.registerValidator = registerValidator;
    }

    @GetMapping("/register")
    public String page() {
        return "register";
    }

    @PostMapping("/register")
    public String doRegister(@RequestParam(value = "username", required = false) String username,
                             @RequestParam(value = "realName", required = false) String realName,
                             @RequestParam(value = "password", required = false) String password,
                             @RequestParam(value = "confirmPassword", required = false) String confirmPassword,
                             Model model) {
        // 表单校验：格式问题在提交前就给结论，Service 里还会再判一次（任何入口都绕不过）
        RegisterValidator.RegisterForm form = new RegisterValidator.RegisterForm();
        form.setUsername(username);
        form.setRealName(realName);
        form.setPassword(password);
        form.setConfirmPassword(confirmPassword);
        Errors errors = new BeanPropertyBindingResult(form, "registerForm");
        registerValidator.validate(form, errors);
        if (errors.hasErrors()) {
            model.addAttribute(WebConst.FLASH_ERROR, errors.getAllErrors().get(0).getDefaultMessage());
            model.addAttribute("username", username);
            model.addAttribute("realName", realName);
            return "register";
        }

        try {
            SysUser user = sysUserService.register(username, realName, password, confirmPassword);
            model.addAttribute(WebConst.FLASH_MSG,
                    "注册成功，账号「" + user.getUsername() + "」当前角色为「" + user.getRoleText()
                            + "」，请登录；需要后台权限请联系管理员提角色");
            model.addAttribute("username", user.getUsername());
            return "admin/login";
        } catch (BusinessException e) {
            model.addAttribute(WebConst.FLASH_ERROR, e.getMessage());
            model.addAttribute("username", username);
            model.addAttribute("realName", realName);
            return "register";
        }
    }
}
