package com.training.ssm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.training.ssm.dto.PageResult;
import com.training.ssm.entity.SysLog;
import com.training.ssm.entity.SysUser;
import com.training.ssm.mapper.LogMapper;
import com.training.ssm.service.LogService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 后台操作日志实现。
 *
 * <p>记录失败绝不影响业务：审计是旁路，不能因为日志表写失败就让用户的操作回滚。</p>
 */
@Service
public class LogServiceImpl implements LogService {

    private static final Logger log = LoggerFactory.getLogger(LogServiceImpl.class);

    private final LogMapper logMapper;

    @Autowired
    public LogServiceImpl(LogMapper logMapper) {
        this.logMapper = logMapper;
    }

    @Override
    public void record(SysLog entity) {
        if (entity == null) {
            return;
        }
        try {
            logMapper.insert(entity);
        } catch (RuntimeException e) {
            log.error("操作日志写入失败 module={} action={}", entity.getModule(), entity.getAction(), e);
        }
    }

    @Override
    public void record(SysUser operator, String module, String action,
                       Long targetId, String detail, String ip) {
        SysLog entity = new SysLog();
        entity.setOperatorId(operator == null ? null : operator.getId());
        entity.setOperator(operator == null ? "anonymous" : operator.getUsername());
        entity.setModule(module);
        entity.setAction(action);
        entity.setTargetId(targetId);
        entity.setDetail(truncate(detail, 500));
        entity.setIp(ip);
        record(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<SysLog> page(String module, String keyword, int page, int size) {
        int safePage = page < 1 ? 1 : page;
        int safeSize = size < 1 ? 20 : Math.min(size, 100);

        LambdaQueryWrapper<SysLog> wrapper = new LambdaQueryWrapper<SysLog>();
        if (module != null && module.trim().length() > 0) {
            wrapper.eq(SysLog::getModule, module.trim());
        }
        if (keyword != null && keyword.trim().length() > 0) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(SysLog::getOperator, kw).or().like(SysLog::getDetail, kw));
        }
        wrapper.orderByDesc(SysLog::getId);

        IPage<SysLog> result = logMapper.selectPage(new Page<SysLog>(safePage, safeSize), wrapper);
        return PageResult.from(result);
    }

    private String truncate(String text, int max) {
        if (text == null) {
            return null;
        }
        return text.length() <= max ? text : text.substring(0, max);
    }
}
