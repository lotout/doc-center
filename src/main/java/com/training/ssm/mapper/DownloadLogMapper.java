package com.training.ssm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.training.ssm.entity.DownloadLog;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 附件下载日志数据访问接口。
 *
 * <p>写入由切面 {@code DownloadLogAspect} 完成；查询保留 XML（联查文件名，便于附件改名后仍可追溯）。</p>
 */
public interface DownloadLogMapper extends BaseMapper<DownloadLog> {

    /** 查询某下载人的最近下载记录 */
    List<DownloadLog> selectByDownloader(@Param("downloaderId") Long downloaderId,
                                        @Param("limit") int limit);
}
