package com.training.ssm.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 后台操作日志标记。
 *
 * <p>标注在增删改方法上，由 {@code OperationLogInterceptor} 在方法正常返回、且本次请求
 * 带成功提示后写入 sys_log。业务代码只多一行注解，审计逻辑集中在拦截器里。</p>
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface OperationLog {

    /** 模块名，例如「文章」「栏目」 */
    String module();

    /** 动作，例如「新增」「发布」「删除」 */
    String action();
}
