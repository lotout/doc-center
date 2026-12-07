package com.training.ssm.annotation;

import com.training.ssm.common.RoleEnum;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 权限下限声明：标注在 Controller 方法或类上，由登录拦截器统一判定。
 *
 * <p>拦截器只做「查注解 → 比角色值」这一件事，权限规则不会散落到各个 Controller 里，
 * 新增接口时忘记写校验也不会出现「漏一处就漏一片」。</p>
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequireRole {

    /** 进入该方法所需的最低角色 */
    RoleEnum value() default RoleEnum.EDITOR;
}
