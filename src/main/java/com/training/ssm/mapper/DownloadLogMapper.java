package com.training.ssm.mapper;

import com.training.ssm.entity.DownloadLog;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 下载日志数据访问接口（选做项 F5）。
 */
public interface DownloadLogMapper {

    /** 写入一条下载日志 */
    int insert(DownloadLog downloadLog);

    /** 查询某下载人的最近下载记录（用于「我的下载记录」页面） */
    List<DownloadLog> selectByDownloader(@Param("downloaderId") Long downloaderId);
}
