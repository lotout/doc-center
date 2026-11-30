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
 * 文件业务接口：上传、列表、下载前校验、冻结/解冻、逻辑删除。
 */
public interface FileInfoService {

    /** 查询当前登录用户的提交记录（不含已逻辑删除） */
    List<FileInfo> listMine(Long uploaderId);

    /**
     * 分页查询：支持文件名关键字与状态筛选，只返回本人的记录。
     *
     * @param page    页码，从 1 开始
     * @param size    每页条数
     * @param keyword 文件名关键字（可为空）
     * @param status  1 正常 / 2 冻结 / null 全部
     */
    PageResult<FileInfo> pageMine(Long uploaderId, int page, int size, String keyword, Integer status);

    /** 顶部统计：总份数、占用空间、本月新增 */
    FileStats stats(Long uploaderId);

    /**
     * 批量上传（需求扩展：支持一次多选，服务端逐个校验）。
     * 每个文件返回一条结果，部分失败不影响其他文件。
     *
     * @param files 浏览器提交的文件数组
     * @param user  当前登录用户（决定归属与存储目录）
     */
    List<UploadResult> upload(MultipartFile[] files, SysUser user);

    /**
     * 下载前校验：存在性 + 归属 + 冻结状态。
     * 归属校验不通过抛 403，文件不存在抛 404。
     *
     * @throws com.training.ssm.exception.BusinessException 校验失败
     */
    FileInfo getForDownload(Long fileId, SysUser user);

    /**
     * 把元信息里的相对路径解析成磁盘文件，并二次确认没有跳出上传根目录。
     */
    File resolveFile(FileInfo fileInfo);

    /** 冻结 / 解冻下载（只有上传人本人可操作） */
    void changeFreeze(Long fileId, Long uploaderId, boolean freeze);

    /** 逻辑删除：status 置 0，记录与磁盘文件保留（课后拓展要求） */
    void logicDelete(Long fileId, Long uploaderId);

    /** 批量逻辑删除，返回实际影响行数 */
    int batchDelete(List<Long> fileIds, Long uploaderId);

    /** 批量冻结，返回实际影响行数 */
    int batchFreeze(List<Long> fileIds, Long uploaderId);

    /** 重命名：只改展示名，同时校正扩展名与磁盘扩展名的一致性 */
    void rename(Long fileId, Long uploaderId, String newName);
}
