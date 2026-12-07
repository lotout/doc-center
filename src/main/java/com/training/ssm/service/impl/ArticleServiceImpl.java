package com.training.ssm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.training.ssm.common.RoleEnum;
import com.training.ssm.dto.ArticleQuery;
import com.training.ssm.dto.PageResult;
import com.training.ssm.entity.Article;
import com.training.ssm.entity.Category;
import com.training.ssm.entity.SysUser;
import com.training.ssm.exception.BusinessException;
import com.training.ssm.mapper.ArticleMapper;
import com.training.ssm.mapper.CategoryMapper;
import com.training.ssm.service.ArticleService;
import com.training.ssm.util.HtmlSanitizer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 文章业务实现：三态流转 + 数据权限 + 前台可见性单一出口。
 *
 * <p>两条硬规则：</p>
 * <ol>
 *   <li>{@code status} 只表示业务状态，删除只由 {@code deleted} 表达；</li>
 *   <li>所有前台查询都经过 {@link #portalQuery}，其中的状态与发布时间条件不可绕过。</li>
 * </ol>
 */
@Service
public class ArticleServiceImpl implements ArticleService {

    private static final Logger log = LoggerFactory.getLogger(ArticleServiceImpl.class);

    /** 列表查询只取这些列，避免把 MEDIUMTEXT 正文一起拉出来 */
    private static final int MAX_PAGE_SIZE = 100;

    private final ArticleMapper articleMapper;
    private final CategoryMapper categoryMapper;

    @Autowired
    public ArticleServiceImpl(ArticleMapper articleMapper, CategoryMapper categoryMapper) {
        this.articleMapper = articleMapper;
        this.categoryMapper = categoryMapper;
    }

    // ==================================================================
    // 后台
    // ==================================================================

    @Override
    public PageResult<Article> adminPage(ArticleQuery query, SysUser user) {
        ArticleQuery q = query == null ? new ArticleQuery() : query;
        if (!user.isAdmin()) {
            // 数据权限：编辑只能看本人文章，条件在服务层强制加，页面传什么都绕不过
            q.setAuthorId(user.getId());
        }
        int page = q.getPage() < 1 ? 1 : q.getPage();
        int size = q.getSize() < 1 ? 10 : Math.min(q.getSize(), MAX_PAGE_SIZE);
        if (q.getKeyword() != null) {
            q.setKeyword(q.getKeyword().trim());
        }
        IPage<Article> result = articleMapper.selectAdminPage(new Page<Article>(page, size), q);
        return PageResult.from(result);
    }

    @Override
    public Article getForEdit(Long id, SysUser user) {
        if (id == null) {
            throw new BusinessException("缺少文章 ID");
        }
        Article article = articleMapper.selectDetail(id);
        if (article == null) {
            throw new BusinessException(404, "文章不存在或已被删除");
        }
        checkPermission(article, user);
        return article;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long save(Article form, SysUser user) {
        if (form == null) {
            throw new BusinessException("参数缺失");
        }
        String title = trim(form.getTitle());
        if (title.length() == 0) {
            throw new BusinessException("标题不能为空");
        }
        if (title.length() > 200) {
            throw new BusinessException("标题不能超过 200 个字");
        }
        if (form.getCategoryId() == null) {
            throw new BusinessException("请选择所属栏目");
        }
        Category category = categoryMapper.selectById(form.getCategoryId());
        if (category == null) {
            throw new BusinessException("所属栏目不存在");
        }

        String summary = trim(form.getSummary());
        if (summary.length() > 500) {
            throw new BusinessException("摘要不能超过 500 个字");
        }
        String seo = trim(form.getSeoKeywords());
        if (seo.length() > 200) {
            throw new BusinessException("SEO 关键字不能超过 200 个字");
        }

        // 正文在写库前统一清洗：出口可以放心用 escapeXml="false" 渲染
        String content = HtmlSanitizer.clean(form.getContent());

        int status = form.getStatus() == null ? Article.STATUS_DRAFT : form.getStatus();
        if (status != Article.STATUS_DRAFT && status != Article.STATUS_PUBLISHED
                && status != Article.STATUS_OFFLINE && status != Article.STATUS_PENDING) {
            throw new BusinessException("文章状态非法");
        }
        // 没有审核权的人不能靠改表单参数把稿子直接发到前台：
        // 保存时选「发布」在这里被降级为「待审核」。页面上的按钮只管体验，真正的关卡在服务层。
        if (status == Article.STATUS_PUBLISHED && !user.isAdmin()) {
            status = Article.STATUS_PENDING;
        }

        if (form.getId() == null) {
            Article entity = new Article();
            entity.setCategoryId(form.getCategoryId());
            entity.setTitle(title);
            entity.setSummary(summary);
            entity.setContent(content);
            entity.setCoverPath(trim(form.getCoverPath()));
            entity.setAuthorId(user.getId());
            entity.setStatus(status);
            entity.setViewCount(0);
            entity.setSeoKeywords(seo);
            // 直接以「已发布」保存时立即写发布时间，否则前台按发布时间排序会把它排到最后
            entity.setPublishTime(status == Article.STATUS_PUBLISHED ? publishNow() : null);
            articleMapper.insert(entity);
            log.info("新增文章 id={} title={} status={} author={}",
                    entity.getId(), title, status, user.getUsername());
            return entity.getId();
        }

        Article exist = articleMapper.selectDetail(form.getId());
        if (exist == null) {
            throw new BusinessException(404, "文章不存在或已被删除");
        }
        checkPermission(exist, user);

        Article entity = new Article();
        entity.setId(form.getId());
        entity.setCategoryId(form.getCategoryId());
        entity.setTitle(title);
        entity.setSummary(summary);
        entity.setContent(content);
        entity.setCoverPath(trim(form.getCoverPath()));
        entity.setSeoKeywords(seo);
        entity.setStatus(status);
        if (status == Article.STATUS_PUBLISHED && exist.getPublishTime() == null) {
            entity.setPublishTime(publishNow());
        }
        articleMapper.updateById(entity);
        log.info("编辑文章 id={} title={} status={} operator={}",
                entity.getId(), title, status, user.getUsername());
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int submit(List<Long> ids, SysUser user) {
        return changeStatus(ids, user, Article.STATUS_PENDING, "提交审核",
                Article.STATUS_DRAFT, Article.STATUS_OFFLINE);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int publish(List<Long> ids, SysUser user) {
        return changeStatus(ids, user, Article.STATUS_PUBLISHED, "审核通过",
                Article.STATUS_PENDING, Article.STATUS_DRAFT, Article.STATUS_OFFLINE);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int reject(List<Long> ids, SysUser user) {
        return changeStatus(ids, user, Article.STATUS_DRAFT, "审核退回",
                Article.STATUS_PENDING);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int offline(List<Long> ids, SysUser user) {
        return changeStatus(ids, user, Article.STATUS_OFFLINE, "下架",
                Article.STATUS_PUBLISHED);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteBatch(List<Long> ids, SysUser user) {
        List<Long> targets = normalizeIds(ids);
        int done = 0;
        for (Long id : targets) {
            requireEditable(id, user);
            articleMapper.deleteById(id);
            done++;
        }
        log.info("删除文章 {} 篇 ids={} operator={}", done, targets, user.getUsername());
        return done;
    }

    /**
     * 批量状态流转的公共实现。
     *
     * <p>两件事每次都做：<b>逐篇校验数据权限</b>（别人的文章即使 id 混在批量参数里也过不去），
     * <b>逐篇校验当前状态</b>（只处理合法来源状态，跳过状态不符的而不是整体失败）——
     * 批量操作的现实是「勾了 10 篇，其中 2 篇已经是下架状态」，整体回滚对用户更糟。</p>
     *
     * @param allowedFrom 允许的来源状态，逗号列举
     * @return 实际处理条数
     */
    private int changeStatus(List<Long> ids, SysUser user, int target, String action, int... allowedFrom) {
        List<Long> targets = normalizeIds(ids);
        int done = 0;
        for (Long id : targets) {
            Article exist = requireEditable(id, user);
            if (!isAllowedFrom(exist.getStatus(), allowedFrom)) {
                continue;
            }
            Article update = new Article();
            update.setId(id);
            update.setStatus(target);
            if (target == Article.STATUS_PUBLISHED && exist.getPublishTime() == null) {
                // 首次发布写时间；再次发布保留原时间，避免「下架又上架」跳到列表最前
                update.setPublishTime(publishNow());
            }
            articleMapper.updateById(update);
            done++;
        }
        if (done == 0) {
            throw new BusinessException("所选文章当前状态不支持「" + action + "」");
        }
        log.info("{} 完成 {} 篇 operator={}", action, done, user.getUsername());
        return done;
    }

    /**
     * 发布时间取「秒」，不用毫秒。
     *
     * <p>cms_article.publish_time 是 DATETIME（无小数位），JDBC 写入时会对毫秒四舍五入：
     * 12:00:00.600 变成 12:00:01，比数据库 NOW() 还晚一秒。前台可见性判断是
     * {@code publish_time <= now()}，于是「刚点完发布就点前台」有约一半概率拿到 404。
     * 这里先把毫秒抹掉，写进去的就是当前这一秒，不会跨到下一秒。</p>
     */
    private Date publishNow() {
        long millis = System.currentTimeMillis();
        return new Date(millis - millis % 1000);
    }

    private List<Long> normalizeIds(List<Long> ids) {
        List<Long> targets = new ArrayList<Long>();
        if (ids != null) {
            for (Long id : ids) {
                if (id != null && !targets.contains(id)) {
                    targets.add(id);
                }
            }
        }
        if (targets.isEmpty()) {
            throw new BusinessException("请先选择文章");
        }
        return targets;
    }

    private boolean isAllowedFrom(Integer current, int... allowedFrom) {
        int value = current == null ? Article.STATUS_DRAFT : current;
        for (int allowed : allowedFrom) {
            if (value == allowed) {
                return true;
            }
        }
        return false;
    }

    @Override
    public long countAll() {
        return articleMapper.selectCount(null);
    }

    @Override
    public long countByStatus(int status) {
        return articleMapper.selectCount(new LambdaQueryWrapper<Article>()
                .eq(Article::getStatus, status));
    }

    // ==================================================================
    // 前台
    // ==================================================================

    @Override
    public PageResult<Article> portalQuery(ArticleQuery query) {
        ArticleQuery q = query == null ? new ArticleQuery() : query;
        int page = q.getPage() < 1 ? 1 : q.getPage();
        int size = q.getSize() < 1 ? 8 : Math.min(q.getSize(), MAX_PAGE_SIZE);

        LambdaQueryWrapper<Article> wrapper = portalWrapper()
                .select(Article::getId, Article::getTitle, Article::getSummary,
                        Article::getCategoryId, Article::getCoverPath, Article::getViewCount,
                        Article::getPublishTime, Article::getStatus);

        if (q.getCategoryIds() != null && !q.getCategoryIds().isEmpty()) {
            wrapper.in(Article::getCategoryId, q.getCategoryIds());
        } else if (q.getCategoryId() != null) {
            wrapper.eq(Article::getCategoryId, q.getCategoryId());
        }
        String keyword = trim(q.getKeyword());
        if (keyword.length() > 0) {
            wrapper.like(Article::getTitle, keyword);
        }
        wrapper.orderByDesc(Article::getPublishTime).orderByDesc(Article::getId);

        IPage<Article> result = articleMapper.selectPage(new Page<Article>(page, size), wrapper);
        return PageResult.from(result);
    }

    @Override
    public List<Article> latest(int limit) {
        return articleMapper.selectPage(new Page<Article>(1, limit),
                        portalWrapper()
                                .select(Article::getId, Article::getTitle, Article::getSummary,
                                        Article::getCategoryId, Article::getCoverPath,
                                        Article::getViewCount, Article::getPublishTime)
                                .orderByDesc(Article::getPublishTime)
                                .orderByDesc(Article::getId))
                .getRecords();
    }

    @Override
    public Map<Long, List<Article>> latestByCategory(List<Category> categories, int limit) {
        Map<Long, List<Article>> result = new LinkedHashMap<Long, List<Article>>();
        if (categories == null || categories.isEmpty()) {
            return result;
        }
        // 先占位，保证分组顺序与导航顺序一致（首页各栏目区块的先后由运营排序决定）
        List<Long> rootIds = new ArrayList<Long>(categories.size());
        for (Category category : categories) {
            result.put(category.getId(), new ArrayList<Article>());
            rootIds.add(category.getId());
        }
        // 一条 SQL 取全部栏目各前 N 篇，替代原来「按栏目循环查」的 N+1
        for (Article article : articleMapper.selectLatestPerRootCategory(rootIds, limit)) {
            List<Article> bucket = result.get(article.getRootCategoryId());
            if (bucket != null) {
                bucket.add(article);
            }
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Article portalDetail(Long id) {
        if (id == null) {
            throw new BusinessException(404, "文章不存在");
        }
        Article article = articleMapper.selectDetail(id);
        Date now = new Date();
        // 草稿 / 下架 / 发布时间未到，一律按不存在处理：不给任何「这篇文章存在」的暗示
        if (article == null
                || !Objects.equals(article.getStatus(), Article.STATUS_PUBLISHED)
                || article.getPublishTime() == null
                || article.getPublishTime().after(now)) {
            throw new BusinessException(404, "文章不存在或已下架");
        }
        articleMapper.increaseViewCount(id);
        article.setViewCount(article.getViewCount() == null ? 1 : article.getViewCount() + 1);
        return article;
    }

    /**
     * 前台可见性唯一出口：只有「已发布 + 发布时间不晚于现在」的文章能被查出来。
     * 页面上任何查询都必须经过这里，否则漏一处就泄一篇草稿。
     */
    private LambdaQueryWrapper<Article> portalWrapper() {
        return new LambdaQueryWrapper<Article>()
                .eq(Article::getStatus, Article.STATUS_PUBLISHED)
                .le(Article::getPublishTime, new Date());
    }

    // ==================================================================
    // 私有方法
    // ==================================================================

    private Article requireEditable(Long id, SysUser user) {
        if (id == null) {
            throw new BusinessException("缺少文章 ID");
        }
        Article article = articleMapper.selectDetail(id);
        if (article == null) {
            throw new BusinessException(404, "文章不存在或已被删除");
        }
        checkPermission(article, user);
        return article;
    }

    /** 数据权限：管理员不限，编辑只能动自己的文章 */
    private void checkPermission(Article article, SysUser user) {
        if (user == null) {
            throw new BusinessException(401, "请先登录");
        }
        if (user.isAdmin()) {
            return;
        }
        if (!Objects.equals(user.getId(), article.getAuthorId())) {
            log.warn("越权操作文章被拦截 articleId={} owner={} visitor={}",
                    article.getId(), article.getAuthorId(), user.getId());
            throw new BusinessException(403, "无权操作他人的文章");
        }
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
