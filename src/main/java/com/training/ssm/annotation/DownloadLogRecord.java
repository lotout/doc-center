package com.training.ssm.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 下载审计标记（选做项 F5）。
 *
 * <p>标注在下载方法上，由 {@link com.training.ssm.aspect.DownloadLogAspect} 在方法正常返回后
 * 自动写入 download_log 表并累加下载次数。业务代码只加一行注解，审计逻辑集中在切面里。</p>
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface DownloadLogRecord {

    /** 操作描述，仅用于日志可读性 */
    String value() default "下载文件";
}
