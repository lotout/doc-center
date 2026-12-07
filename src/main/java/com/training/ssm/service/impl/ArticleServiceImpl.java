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
        if (!RoleEnum.isAdmin(user.getRole())) {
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
                && status != Article.STATUS_OFFLINE) {
            throw new BusinessException("文章状态非法");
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
            entity.setPublishTime(status == Article.STATUS_PUBLISHED ? new Date() : null);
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
            entity.setPublishTime(new Date());
        }
        articleMapper.updateById(entity);
        log.info("编辑文章 id={} title={} status={} operator={}",
                entity.getId(), title, status, user.getUsername());
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publish(Long id, SysUser user) {
        Article exist = requireEditable(id, user);
        Article update = new Article();
        update.setId(id);
        update.setStatus(Article.STATUS_PUBLISHED);
        // 首次发布写时间；再次发布保留原发布时间，前台排序不会因为「下架又上架」而跳到最前
        if (exist.getPublishTime() == null) {
            update.setPublishTime(new Date());
        }
        articleMapper.updateById(update);
        log.info("发布文章 id={} operator={}", id, user.getUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void offline(Long id, SysUser user) {
        requireEditable(id, user);
        Article update = new Article();
        update.setId(id);
        update.setStatus(Article.STATUS_OFFLINE);
        articleMapper.updateById(update);
        log.info("下架文章 id={} operator={}", id, user.getUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id, SysUser user) {
        requireEditable(id, user);
        articleMapper.deleteById(id);
        log.info("删除文章 id={} operator={}", id, user.getUsername());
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
                        Article::getPublishTime);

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
        if (categories == null) {
            return result;
        }
        for (Category category : categories) {
            List<Long> ids = new ArrayList<Long>();
            ids.add(category.getId());
            if (category.getChildren() != null) {
                for (Category child : category.getChildren()) {
                    ids.add(child.getId());
                }
            }
            List<Article> rows = articleMapper.selectPage(new Page<Article>(1, limit),
                            portalWrapper()
                                    .select(Article::getId, Article::getTitle, Article::getSummary,
                                            Article::getPublishTime)
                                    .in(Article::getCategoryId, ids)
                                    .orderByDesc(Article::getPublishTime)
                                    .orderByDesc(Article::getId))
                    .getRecords();
            result.put(category.getId(), rows);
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
        if (RoleEnum.isAdmin(user.getRole())) {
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
