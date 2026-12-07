package com.training.ssm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.training.ssm.entity.SysLog;

/**
 * 后台操作日志数据访问接口。
 *
 * <p>只追加、只按条件分页查询，全部由 {@link BaseMapper} 覆盖，无需 XML。</p>
 */
public interface LogMapper extends BaseMapper<SysLog> {
}
