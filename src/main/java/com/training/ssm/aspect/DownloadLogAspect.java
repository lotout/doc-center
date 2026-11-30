package com.training.ssm.aspect;

import com.training.ssm.common.WebConst;
import com.training.ssm.entity.DownloadLog;
import com.training.ssm.entity.FileInfo;
import com.training.ssm.entity.SysUser;
import com.training.ssm.mapper.DownloadLogMapper;
import com.training.ssm.mapper.FileInfoMapper;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.util.Date;

/**
 * 下载审计切面（选做项 F5：下载日志 + 下载次数统计）。
 *
 * <p>为什么用 AOP：审计是横切关注点，每个下载入口都要记一次。
 * 若写进业务方法，会把「下载」和「记账」两件事耦合在一起；
 * 用 {@code @AfterReturning} 只在方法正常返回（即文件真正写出去）后记账，
 * 下载中途失败（越权、文件丢失）不会产生脏日志、也不会多算一次下载。</p>
 *
 * <p>同时累加 file_info.download_count —— 需求「文件下载 – 统计下载的次数」。</p>
 */
@Aspect
@Component
public class DownloadLogAspect {

    private static final Logger log = LoggerFactory.getLogger(DownloadLogAspect.class);

    private final DownloadLogMapper downloadLogMapper;
    private final FileInfoMapper fileInfoMapper;

    @Autowired
    public DownloadLogAspect(DownloadLogMapper downloadLogMapper, FileInfoMapper fileInfoMapper) {
        this.downloadLogMapper = downloadLogMapper;
        this.fileInfoMapper = fileInfoMapper;
    }

    /**
     * 只拦截标注了 {@code @DownloadLogRecord} 的方法；after returning 保证异常时不记账。
     */
    @AfterReturning("@annotation(com.training.ssm.annotation.DownloadLogRecord)")
    public void recordDownload(JoinPoint joinPoint) {
        try {
            Long fileId = null;
            HttpSession session = null;
            HttpServletRequest request = null;

            // 从方法实参中按类型取值，避免为审计再去改业务方法的签名
            for (Object arg : joinPoint.getArgs()) {
                if (arg instanceof HttpServletRequest) {
                    request = (HttpServletRequest) arg;
                } else if (arg instanceof HttpSession) {
                    session = (HttpSession) arg;
                } else if (arg instanceof Long && fileId == null) {
                    fileId = (Long) arg;
                }
            }

            if (fileId == null) {
                log.warn("下载审计跳过：方法签名中没有 Long 类型的 fileId, method={}", joinPoint.getSignature());
                return;
            }

            SysUser user = session == null ? null
                    : (SysUser) session.getAttribute(WebConst.SESSION_USER);
            FileInfo fileInfo = fileInfoMapper.selectById(fileId);

            DownloadLog downloadLog = new DownloadLog();
            downloadLog.setFileId(fileId);
            downloadLog.setOriginName(fileInfo == null ? null : fileInfo.getOriginName());
            downloadLog.setDownloaderId(user == null ? null : user.getId());
            downloadLog.setDownloaderName(user == null ? null : user.getUsername());
            downloadLog.setDownloadTime(new Date());
            downloadLog.setIp(resolveIp(request));

            downloadLogMapper.insert(downloadLog);
            fileInfoMapper.increaseDownloadCount(fileId);

            log.info("下载审计已记录 fileId={} downloader={} ip={}",
                    fileId, downloadLog.getDownloaderName(), downloadLog.getIp());
        } catch (RuntimeException e) {
            // 审计失败不能影响用户已经拿到的文件：只记日志，不向上抛
            log.error("下载审计写入失败", e);
        }
    }

    /** 取真实来源 IP：优先代理头，其次 remoteAddr */
    private String resolveIp(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && forwarded.trim().length() > 0 && !"unknown".equalsIgnoreCase(forwarded)) {
            int comma = forwarded.indexOf(',');
            return comma > 0 ? forwarded.substring(0, comma).trim() : forwarded.trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && realIp.trim().length() > 0) {
            return realIp.trim();
        }
        return request.getRemoteAddr();
    }
}
