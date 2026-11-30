package com.training.ssm.mapper;

import com.training.ssm.entity.FileInfo;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 文件元信息数据访问接口。
 *
 * <p>注意方法命名与 XML 中 id 必须完全一致；多参数必须加 {@code @Param}，
 * 否则 MyBatis 只能按下标 param1/param2 取值，是最常见的踩坑点。</p>
 */
public interface FileInfoMapper {

    /** 新增元信息，主键回填到实体 id 上 */
    int insert(FileInfo fileInfo);

    /** 按主键查询（下载、冻结、删除都以此为准，绝不按文件名查） */
    FileInfo selectById(@Param("id") Long id);

    /** 查询某用户的全部未删除记录，按上传时间倒序 */
    List<FileInfo> selectByUploader(@Param("uploaderId") Long uploaderId);

    /**
     * 分页查询（支持关键字与状态筛选）。
     *
     * @param uploaderId 数据权限：只查本人
     * @param keyword    文件名模糊关键字，可为空
     * @param status     状态筛选：1 正常 / 2 冻结，null 表示全部
     * @param offset     起始行（从 0 开始）
     * @param limit      每页条数
     */
    List<FileInfo> selectPage(@Param("uploaderId") Long uploaderId,
                              @Param("keyword") String keyword,
                              @Param("status") Integer status,
                              @Param("offset") int offset,
                              @Param("limit") int limit);

    /** 与 selectPage 相同过滤条件下的总数，用于算总页数 */
    long countPaged(@Param("uploaderId") Long uploaderId,
                    @Param("keyword") String keyword,
                    @Param("status") Integer status);

    /** 顶部统计：totalCount / totalSize / monthCount */
    Map<String, Object> selectStats(@Param("uploaderId") Long uploaderId);

    /** 同一用户是否已上传过相同 MD5 的未删除文件（课后拓展：去重） */
    FileInfo selectByUploaderAndMd5(@Param("uploaderId") Long uploaderId,
                                    @Param("md5") String md5);

    /** 更新状态：逻辑删除 / 冻结 / 解冻 */
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    /** 批量更新状态（批量删除 / 批量冻结），只作用于本人记录 */
    int updateStatusBatch(@Param("ids") List<Long> ids,
                          @Param("uploaderId") Long uploaderId,
                          @Param("status") Integer status);

    /** 重命名：只改展示用的原始文件名 */
    int updateOriginName(@Param("id") Long id,
                         @Param("uploaderId") Long uploaderId,
                         @Param("originName") String originName);

    /** 下载次数 +1，并刷新最近下载时间 */
    int increaseDownloadCount(@Param("id") Long id);
}
