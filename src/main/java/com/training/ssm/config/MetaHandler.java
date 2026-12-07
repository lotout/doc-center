package com.training.ssm.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;

import java.util.Date;

/**
 * MyBatis-Plus 审计字段自动填充。
 *
 * <p>只在字段为空时填充（strictXxxFill 的语义），因此 Service 里显式 set 过的时间不会被覆盖。
 * 实体统一使用 {@link java.util.Date}，与 JSP 的 {@code fmt:formatDate} 对齐，不引入 LocalDateTime。</p>
 *
 * <p>本类刻意不加 {@code @Component}：它由根容器以 XML Bean 方式持有（见 spring-datasource.xml），
 * 若被 MVC 子容器扫到，根容器里就没有这个 Bean，SqlSessionFactory 装配会失败。</p>
 */
public class MetaHandler implements MetaObjectHandler {

    @Override
    public void insertFill(MetaObject metaObject) {
        this.strictInsertFill(metaObject, "createTime", Date.class, new Date());
        this.strictInsertFill(metaObject, "updateTime", Date.class, new Date());
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        // update 时强制刷新：审计字段的意义就是「最后一次改动时间」
        this.setFieldValByName("updateTime", new Date(), metaObject);
    }
}
