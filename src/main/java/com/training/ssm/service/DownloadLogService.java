package com.training.ssm.service;

import com.training.ssm.entity.DownloadLog;

import java.util.List;

/**
 * 下载日志业务接口（选做项 F5）。
 */
public interface DownloadLogService {

    /** 记录一次下载（由切面调用） */
    void record(DownloadLog downloadLog);

    /** 当前用户最近的下载记录 */
    List<DownloadLog> listMine(Long downloaderId);
}
