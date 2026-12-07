package com.training.ssm.common;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 权限码字典。
 *
 * <p>权限码是代码和数据库之间的契约：{@code @RequirePermission} 上写常量，
 * {@code sys_permission} 里存同一个字符串。集中在这里，拼错会编译不过，
 * 而不是运行到某个接口才发现「权限永远不通过」。</p>
 *
 * <p>新增权限点的步骤：这里加常量 → 权限表插一行 → 给相应角色绑上 → 方法上加注解。</p>
 */
public final class PermissionConst {

    /** 查看后台文章列表（编辑及以上） */
    public static final String ARTICLE_READ = "article:read";
    /** 新建/编辑文章 */
    public static final String ARTICLE_WRITE = "article:write";
    /** 发布、下架 */
    public static final String ARTICLE_PUBLISH = "article:publish";
    /** 审核（把待审核文章放行到前台） */
    public static final String ARTICLE_AUDIT = "article:audit";
    /** 栏目增删改与启停 */
    public static final String CATEGORY_MANAGE = "category:manage";
    /** 附件上传、关联、删除 */
    public static final String ATTACHMENT_MANAGE = "attachment:manage";
    /** 查看操作日志 */
    public static final String LOG_VIEW = "log:view";
    /** 用户与角色管理 */
    public static final String USER_MANAGE = "user:manage";

    /** 权限码 → 中文名，错误提示与页面展示共用 */
    private static final Map<String, String> LABELS;

    static {
        Map<String, String> map = new LinkedHashMap<String, String>();
        map.put(ARTICLE_READ, "查看文章");
        map.put(ARTICLE_WRITE, "编辑文章");
        map.put(ARTICLE_PUBLISH, "发布/下架文章");
        map.put(ARTICLE_AUDIT, "审核文章");
        map.put(CATEGORY_MANAGE, "栏目管理");
        map.put(ATTACHMENT_MANAGE, "附件管理");
        map.put(LOG_VIEW, "查看操作日志");
        map.put(USER_MANAGE, "用户与角色管理");
        LABELS = Collections.unmodifiableMap(map);
    }

    private PermissionConst() {
    }

    public static String label(String code) {
        String label = LABELS.get(code);
        return label == null ? code : label;
    }

    /** 全部权限码，供「角色权限矩阵」页面与文档使用 */
    public static Map<String, String> all() {
        return LABELS;
    }
}
