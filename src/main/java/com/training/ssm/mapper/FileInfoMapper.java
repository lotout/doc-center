package com.training.ssm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.training.ssm.entity.FileInfo;
import org.apache.ibatis.annotations.Param;

import java.util.Map;

/**
 * 附件元信息数据访问接口。
 *
 * <p>分工原则（答辩口径）：单表 CRUD、条件查询、分页、逻辑删除交给 MyBatis-Plus；
 * 聚合统计（求和、按月计数）Wrapper 表达不了，仍写 XML。</p>
 */
public interface FileInfoMapper extends BaseMapper<FileInfo> {

    /** 后台附件列表：联表带出上传人账号与关联文章标题（避免逐行回查） */
    com.baomidou.mybatisplus.core.metadata.IPage<FileInfo> selectPageWithMeta(
            com.baomidou.mybatisplus.core.metadata.IPage<FileInfo> page,
            @Param("keyword") String keyword,
            @Param("articleId") Long articleId);

    /** 顶部统计：totalCount / totalSize / monthCount（聚合，XML） */
    Map<String, Object> selectStats(@Param("uploaderId") Long uploaderId);

    /** 下载次数 +1，并刷新最近下载时间（原子更新，避免先查再写被并发覆盖） */
    int increaseDownloadCount(@Param("id") Long id);
}
