package com.training.ssm.service;

import com.training.ssm.dto.FileStats;
import com.training.ssm.dto.PageResult;
import com.training.ssm.dto.UploadResult;
import com.training.ssm.entity.FileInfo;
import com.training.ssm.entity.SysUser;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.util.List;

/**
 * 附件业务接口（复用原 file_info 表与落盘逻辑，语义从「我的资料」改为「文章附件」）。
 */
public interface FileInfoService {

    /** 后台附件列表：关键字（文件名）+ 关联文章筛选 */
    PageResult<FileInfo> pageAll(String keyword, Long articleId, int page, int size);

    /** 全部附件的统计（后台顶部卡片） */
    FileStats stats();

    /**
     * 批量上传：10MB 上限、扩展名白名单、UUID 落盘、同用户 MD5 去重。
     * 每个文件独立返回结果，部分失败不影响其他文件。
     */
    List<UploadResult> upload(MultipartFile[] files, SysUser user);

    /**
     * 后台下载前校验：存在 + 未删除 + 权限。
     * 管理员可下载全部，编辑只能下载本人上传的（越权返回 403）。
     */
    FileInfo getForDownload(Long fileId, SysUser user);

    /**
     * 前台取图（封面 / 正文插图）：不登录也能访问，但只放行图片类型且状态正常。
     *
     * @throws com.training.ssm.exception.BusinessException 非图片或不存在时 404
     */
    FileInfo getForPublicImage(Long fileId);

    /** 把元信息里的相对路径解析成磁盘文件，并二次确认没有跳出上传根目录 */
    File resolveFile(FileInfo fileInfo);

    /** 逻辑删除（@TableLogic），同时校验权限 */
    void logicDelete(Long fileId, SysUser user);

    /** 把附件关联到文章（articleId 为空表示解除关联） */
    void bindArticle(Long fileId, Long articleId, SysUser user);

    /** 某篇文章的附件列表 */
    List<FileInfo> listByArticle(Long articleId);
}
