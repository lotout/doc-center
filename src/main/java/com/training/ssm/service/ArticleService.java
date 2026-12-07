package com.training.ssm.service;

import com.training.ssm.dto.ArticleQuery;
import com.training.ssm.dto.PageResult;
import com.training.ssm.entity.Article;
import com.training.ssm.entity.Category;
import com.training.ssm.entity.SysUser;

import java.util.List;
import java.util.Map;

/**
 * 文章业务接口。
 *
 * <p>后台与前台分成两组方法，前台那组只认一个可见性出口（{@link #portalQuery}），
 * 任何页面都不自拼条件，避免漏一处就泄一篇草稿。</p>
 */
public interface ArticleService {

    // ==================== 后台 ====================

    /** 后台分页列表：编辑角色只看得到自己的文章（由 authorId 条件实现） */
    PageResult<Article> adminPage(ArticleQuery query, SysUser user);

    /** 编辑页回显，含数据权限校验 */
    Article getForEdit(Long id, SysUser user);

    /** 新增或编辑，返回主键 */
    Long save(Article form, SysUser user);

    /**
     * 提交审核：草稿 / 已下架 → 待审核。编辑的「发布」就是这一步，
     * 真正放到前台要等管理员审核通过。
     *
     * @return 实际处理的条数（批量操作里含跳过项，调用方据此提示）
     */
    int submit(java.util.List<Long> ids, SysUser user);

    /** 审核通过：待审核 → 已发布，写入 publishTime（已发布过的保留首次发布时间） */
    int publish(java.util.List<Long> ids, SysUser user);

    /** 审核退回：待审核 → 草稿，让作者改完再交 */
    int reject(java.util.List<Long> ids, SysUser user);

    /** 下架：已发布 → 已下架，前台立即不可见 */
    int offline(java.util.List<Long> ids, SysUser user);

    /** 逻辑删除（@TableLogic），批量 */
    int deleteBatch(java.util.List<Long> ids, SysUser user);

    long countAll();

    long countByStatus(int status);

    // ==================== 前台 ====================

    /** 前台唯一查询出口：固定 status = 2 且 publishTime <= now */
    PageResult<Article> portalQuery(ArticleQuery query);

    /** 首页最新 N 篇 */
    List<Article> latest(int limit);

    /** 首页「各栏目最新 N 篇」，key 为栏目 ID */
    Map<Long, List<Article>> latestByCategory(List<Category> categories, int limit);

    /** 前台详情：不可见（草稿 / 下架 / 未到发布时间）一律 404，浏览量 +1 */
    Article portalDetail(Long id);
}
