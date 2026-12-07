package com.training.ssm.service.impl;

import com.training.ssm.entity.DownloadLog;
import com.training.ssm.mapper.DownloadLogMapper;
import com.training.ssm.service.DownloadLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 下载日志业务实现（选做项 F5）。
 */
@Service
public class DownloadLogServiceImpl implements DownloadLogService {

    private final DownloadLogMapper downloadLogMapper;

    @Autowired
    public DownloadLogServiceImpl(DownloadLogMapper downloadLogMapper) {
        this.downloadLogMapper = downloadLogMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void record(DownloadLog downloadLog) {
        if (downloadLog == null || downloadLog.getFileId() == null) {
            return;
        }
        downloadLogMapper.insert(downloadLog);
    }

    @Override
    public List<DownloadLog> listMine(Long downloaderId) {
        if (downloaderId == null) {
            return new ArrayList<DownloadLog>();
        }
        // 个人下载记录只看最近 50 条，够追溯即可，不做分页
        return downloadLogMapper.selectByDownloader(downloaderId, 50);
    }
}
