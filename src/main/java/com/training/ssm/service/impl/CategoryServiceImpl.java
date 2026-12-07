package com.training.ssm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.training.ssm.entity.Article;
import com.training.ssm.entity.Category;
import com.training.ssm.exception.BusinessException;
import com.training.ssm.mapper.ArticleMapper;
import com.training.ssm.mapper.CategoryMapper;
import com.training.ssm.service.CategoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 栏目业务实现。
 *
 * <p>只做两级树（parent_id = 0 为一级），因此不需要递归：
 * 一次查全表，按 parent_id 分组成 Map，再挂到父节点的 children 上，复杂度 O(n)。</p>
 */
@Service
public class CategoryServiceImpl implements CategoryService {

    private static final Logger log = LoggerFactory.getLogger(CategoryServiceImpl.class);

    /** 栏目 code 只允许小写字母、数字、下划线、短横线，直接进前台 URL */
    private static final Pattern CODE_PATTERN = Pattern.compile("^[a-z0-9][a-z0-9_-]{1,49}$");

    private final CategoryMapper categoryMapper;
    private final ArticleMapper articleMapper;

    @Autowired
    public CategoryServiceImpl(CategoryMapper categoryMapper, ArticleMapper articleMapper) {
        this.categoryMapper = categoryMapper;
        this.articleMapper = articleMapper;
    }

    @Override
    public List<Category> listWithCount() {
        return categoryMapper.selectWithArticleCount();
    }

    @Override
    public List<Category> tree() {
        return buildTree(listWithCount(), false);
    }

    @Override
    public List<Category> treeEnabled() {
        return buildTree(listWithCount(), true);
    }

    /**
     * @param enabledOnly true 时只保留启用栏目（前台导航用）
     */
    private List<Category> buildTree(List<Category> all, boolean enabledOnly) {
        Map<Long, List<Category>> children = new LinkedHashMap<Long, List<Category>>();
        List<Category> roots = new ArrayList<Category>();

        for (Category c : all) {
            if (enabledOnly && !c.isEnabled()) {
                continue;
            }
            if (c.isRoot()) {
                roots.add(c);
            } else {
                List<Category> group = children.get(c.getParentId());
                if (group == null) {
                    group = new ArrayList<Category>();
                    children.put(c.getParentId(), group);
                }
                group.add(c);
            }
        }
        for (Category root : roots) {
            List<Category> kids = children.get(root.getId());
            root.setChildren(kids == null ? Collections.<Category>emptyList() : kids);
        }
        return roots;
    }

    @Override
    public Category getById(Long id) {
        if (id == null) {
            return null;
        }
        return categoryMapper.selectById(id);
    }

    @Override
    public Category getByCode(String code) {
        if (code == null || code.trim().length() == 0) {
            return null;
        }
        return categoryMapper.selectOne(new LambdaQueryWrapper<Category>()
                .eq(Category::getCode, code.trim())
                .last("LIMIT 1"));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void save(Category form) {
        if (form == null) {
            throw new BusinessException("参数缺失");
        }
        String name = trim(form.getName());
        String code = trim(form.getCode()).toLowerCase();

        if (name.length() == 0) {
            throw new BusinessException("栏目名称不能为空");
        }
        if (name.length() > 50) {
            throw new BusinessException("栏目名称不能超过 50 个字");
        }
        if (!CODE_PATTERN.matcher(code).matches()) {
            throw new BusinessException("栏目标识只能用小写字母、数字、下划线或短横线，2–50 位");
        }

        // code 唯一：编辑时排除自己
        LambdaQueryWrapper<Category> dup = new LambdaQueryWrapper<Category>()
                .eq(Category::getCode, code);
        if (form.getId() != null) {
            dup.ne(Category::getId, form.getId());
        }
        if (categoryMapper.selectCount(dup) > 0) {
            throw new BusinessException("栏目标识「" + code + "」已被占用");
        }

        // 父栏目校验：只能挂在一级栏目下（两级树，不做无限层级）
        Long parentId = form.getParentId() == null ? Category.ROOT : form.getParentId();
        if (parentId != Category.ROOT) {
            Category parent = categoryMapper.selectById(parentId);
            if (parent == null) {
                throw new BusinessException("上级栏目不存在");
            }
            if (!parent.isRoot()) {
                throw new BusinessException("栏目最多两级，不能在二级栏目下继续建子栏目");
            }
            if (form.getId() != null && form.getId().equals(parentId)) {
                throw new BusinessException("上级栏目不能是自己");
            }
        }

        Category entity = new Category();
        entity.setId(form.getId());
        entity.setParentId(parentId);
        entity.setName(name);
        entity.setCode(code);
        entity.setSort(form.getSort() == null ? 0 : form.getSort());
        entity.setStatus(form.getStatus() == null ? Category.STATUS_ENABLED : form.getStatus());

        if (entity.getId() == null) {
            categoryMapper.insert(entity);
            log.info("新增栏目 id={} name={} code={}", entity.getId(), name, code);
        } else {
            // 不允许被编辑的字段（createTime / deleted）不由表单覆盖
            categoryMapper.updateById(entity);
            log.info("编辑栏目 id={} name={} code={}", entity.getId(), name, code);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void toggleStatus(Long id) {
        Category exist = requireExisting(id);
        int target = exist.isEnabled() ? Category.STATUS_DISABLED : Category.STATUS_ENABLED;
        Category update = new Category();
        update.setId(id);
        update.setStatus(target);
        categoryMapper.updateById(update);
        log.info("栏目{} id={}", target == Category.STATUS_ENABLED ? "启用" : "停用", id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Category exist = requireExisting(id);

        long childCount = categoryMapper.selectCount(new LambdaQueryWrapper<Category>()
                .eq(Category::getParentId, id));
        if (childCount > 0) {
            throw new BusinessException("该栏目下还有 " + childCount + " 个子栏目，请先删除子栏目");
        }

        long articleCount = countArticles(id);
        if (articleCount > 0) {
            throw new BusinessException("该栏目下还有 " + articleCount + " 篇文章，请先移除或转移后再删除");
        }

        categoryMapper.deleteById(id);
        log.info("删除栏目 id={} name={}", id, exist.getName());
    }

    @Override
    public List<Long> selfAndChildrenIds(Long id) {
        List<Long> ids = new ArrayList<Long>();
        if (id == null) {
            return ids;
        }
        ids.add(id);
        List<Category> children = categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                .select(Category::getId)
                .eq(Category::getParentId, id));
        for (Category child : children) {
            ids.add(child.getId());
        }
        return ids;
    }

    @Override
    public long countArticles(Long id) {
        if (id == null) {
            return 0L;
        }
        // 走文章表按 idx_cat_status 索引计数；@TableLogic 会自动追加 deleted = 0
        return articleMapper.selectCount(new LambdaQueryWrapper<Article>()
                .eq(Article::getCategoryId, id));
    }

    @Override
    public long countAll() {
        return categoryMapper.selectCount(null);
    }

    private Category requireExisting(Long id) {
        Category exist = id == null ? null : categoryMapper.selectById(id);
        if (exist == null) {
            throw new BusinessException(404, "栏目不存在或已被删除");
        }
        return exist;
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
