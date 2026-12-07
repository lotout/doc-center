package com.training.ssm.common;

/**
 * 角色枚举：后台权限只有三档，够用且不引入 RBAC 三张表。
 *
 * <p>数值即权限高低，比较时用 {@code >=} 判断下限：读者 0 &lt; 编辑 1 &lt; 管理员 2。</p>
 */
public enum RoleEnum {

    /** 读者：只能看前台，进不了后台 */
    READER(0, "读者"),
    /** 编辑：可管栏目与自己的文章 */
    EDITOR(1, "编辑"),
    /** 管理员：全部功能，含日志与用户 */
    ADMIN(2, "管理员");

    private final int code;
    private final String label;

    RoleEnum(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public int getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    /** 空值按最低权限处理，避免历史数据没有 role 时被误判成管理员 */
    public static int codeOf(Integer role) {
        return role == null ? READER.code : role;
    }

    public static String labelOf(Integer role) {
        int code = codeOf(role);
        for (RoleEnum item : values()) {
            if (item.code == code) {
                return item.label;
            }
        }
        return READER.label;
    }

    /** 是否能进后台（编辑及以上） */
    public static boolean canEnterAdmin(Integer role) {
        return codeOf(role) >= EDITOR.code;
    }

    /** 是否是管理员 */
    public static boolean isAdmin(Integer role) {
        return codeOf(role) >= ADMIN.code;
    }
}
