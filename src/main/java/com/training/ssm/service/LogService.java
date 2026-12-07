package com.training.ssm.service;

import com.training.ssm.dto.PageResult;
import com.training.ssm.entity.SysLog;
import com.training.ssm.entity.SysUser;

/**
 * 后台操作日志业务接口。
 */
public interface LogService {

    /** 记录一次后台操作（由切面调用；失败不影响业务） */
    void record(SysLog log);

    /** 便捷写法：由切面转调，避免切面里到处 new */
    void record(SysUser operator, String module, String action, Long targetId, String detail, String ip);

    /** 分页查询：模块 + 关键字（操作人 / 明细） */
    PageResult<SysLog> page(String module, String keyword, int page, int size);
}
