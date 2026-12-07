package com.training.ssm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.training.ssm.dto.ArticleQuery;
import com.training.ssm.entity.Article;
import org.apache.ibatis.annotations.Param;

/**
 * 文章数据访问接口。
 *
 * <p>单表增删改与前台条件查询交给 MyBatis-Plus；需要联表带出「栏目名 / 作者名」的
 * 后台列表与详情仍写 XML —— Wrapper 表达不了 JOIN。</p>
 */
public interface ArticleMapper extends BaseMapper<Article> {

    /**
     * 后台列表：栏目名与作者名一次带出，避免 N+1。
     * 分页由 MyBatis-Plus 的 PaginationInnerInterceptor 自动改写 SQL（追加 LIMIT）。
     */
    IPage<Article> selectAdminPage(IPage<Article> page, @Param("q") ArticleQuery query);

    /** 详情（含正文、栏目名、作者名），供编辑页与前台详情共用 */
    Article selectDetail(@Param("id") Long id);

    /** 浏览量 +1：交给数据库自增，不用「先查再写」，并发下不会互相覆盖 */
    int increaseViewCount(@Param("id") Long id);

    /**
     * 首页「每个一级栏目最新 N 篇」：一条窗口函数 SQL 取完，不按栏目循环查。
     *
     * <p>循环写法是典型的 N+1（首页 4 个栏目 = 4 次往返，栏目变多就线性变慢）；
     * 这里用 {@code ROW_NUMBER() OVER (PARTITION BY 一级栏目)} 让数据库一次算完分组排名，
     * 前端再按 rootCategoryId 分组即可。</p>
     */
    java.util.List<Article> selectLatestPerRootCategory(@Param("rootIds") java.util.List<Long> rootIds,
                                                       @Param("limit") int limit);
}
