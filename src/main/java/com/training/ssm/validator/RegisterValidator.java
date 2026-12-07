package com.training.ssm.validator;

import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;

/**
 * 注册表单校验：账号格式、口令长度、两次口令一致性。
 *
 * <p>这些规则在 Service 里也有一份——不是重复，而是两层防线：
 * 表单层负责「立刻给出友好提示」，Service 层负责「任何入口都绕不过去」。
 * 校验规则改的时候两处一起改，注释里标了对方的类名。</p>
 */
@Component
public class RegisterValidator implements Validator {

    @Override
    public boolean supports(Class<?> clazz) {
        return RegisterForm.class.isAssignableFrom(clazz);
    }

    @Override
    public void validate(Object target, Errors errors) {
        RegisterForm form = (RegisterForm) target;

        String username = form.getUsername() == null ? "" : form.getUsername().trim();
        if (username.length() == 0) {
            errors.rejectValue("username", "username.required", "请输入账号");
        } else if (!username.matches("^[A-Za-z0-9_]{3,20}$")) {
            errors.rejectValue("username", "username.format", "账号需为 3-20 位字母、数字或下划线");
        }

        String password = form.getPassword();
        if (password == null || password.length() < 6) {
            errors.rejectValue("password", "password.short", "密码至少 6 位");
        } else if (password.length() > 32) {
            errors.rejectValue("password", "password.long", "密码不能超过 32 位");
        }

        if (password != null && !password.equals(form.getConfirmPassword())) {
            errors.rejectValue("confirmPassword", "password.mismatch", "两次输入的密码不一致");
        }

        String realName = form.getRealName();
        if (realName != null && realName.trim().length() > 50) {
            errors.rejectValue("realName", "realName.tooLong", "姓名不能超过 50 个字");
        }
    }

    /** 注册表单：只用来承接页面参数，不落库 */
    public static class RegisterForm {
        private String username;
        private String realName;
        private String password;
        private String confirmPassword;

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getRealName() {
            return realName;
        }

        public void setRealName(String realName) {
            this.realName = realName;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }

        public String getConfirmPassword() {
            return confirmPassword;
        }

        public void setConfirmPassword(String confirmPassword) {
            this.confirmPassword = confirmPassword;
        }
    }
}
