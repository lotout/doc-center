package com.training.ssm.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 接口级权限声明：进入这个方法需要哪些权限码。
 *
 * <p>由 {@link com.training.ssm.aspect.PermissionAspect} 在方法执行前用 Spring AOP 校验，
 * 权限码来自 {@code sys_permission}，某人拥有哪些码由「角色-权限」表决定。
 * 也就是说：<b>改授权改数据，不改代码</b>。</p>
 *
 * <p>不满足时抛 {@code BusinessException(403)}，由全局异常处理器渲染 403 页，
 * 与「没登录」的 302 跳登录页区分开——403 是「你登录了，但这件事你不能做」。</p>
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequirePermission {

    /** 需要的权限码，例如 {@code article:audit} */
    String[] value();

    /**
     * 多个权限码之间是「且」还是「或」。
     * 默认 false（且）：全部具备才放行，用于「既能看又能改」这类复合动作。
     */
    boolean any() default false;
}
