package com.training.ssm.web.api;

import com.training.ssm.dto.ArticleQuery;
import com.training.ssm.dto.PageResult;
import com.training.ssm.dto.Result;
import com.training.ssm.entity.Article;
import com.training.ssm.entity.Category;
import com.training.ssm.service.ArticleService;
import com.training.ssm.service.CategoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 文章对外的只读 REST 接口。
 *
 * <p>只暴露前台已经可见的文章：查询走 {@code ArticleService#portalQuery}，
 * 与页面共用同一个可见性出口。所以「草稿/待审核/已下架」在这里同样是 404，
 * 不会因为多开一个接口就多一条泄露路径。</p>
 *
 * <p>返回结构统一为 {@link Result}：{@code {code, message, data}}。</p>
 */
@RestController
@RequestMapping("/api/articles")
public class ArticleApiController {

    private final ArticleService articleService;
    private final CategoryService categoryService;

    @Autowired
    public ArticleApiController(ArticleService articleService, CategoryService categoryService) {
        this.articleService = articleService;
        this.categoryService = categoryService;
    }

    /**
     * 文章列表（分页 + 栏目 + 关键字）。
     *
     * <p>示例：{@code GET /api/articles?categoryCode=news&keyword=上线&page=1&size=5}</p>
     */
    @GetMapping
    public Result<Map<String, Object>> list(
            @RequestParam(value = "categoryCode", required = false) String categoryCode,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size) {

        ArticleQuery query = new ArticleQuery();
        query.setPage(page);
        query.setSize(size);
        query.setKeyword(keyword);
        if (categoryCode != null && categoryCode.trim().length() > 0) {
            Category category = categoryService.getByCode(categoryCode.trim());
            if (category == null) {
                return Result.fail(404, "栏目不存在：" + categoryCode);
            }
            query.setCategoryId(category.getId());
        }

        PageResult<Article> result = articleService.portalQuery(query);
        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("total", result.getTotal());
        data.put("page", result.getPage());
        data.put("size", result.getSize());
        data.put("totalPages", result.getTotalPages());
        data.put("list", result.getList());
        return Result.ok(data);
    }

    /** 文章详情；不可见一律 404，不区分「不存在」与「没发布」 */
    @GetMapping("/{id}")
    public Result<Article> detail(@PathVariable("id") Long id) {
        return Result.ok(articleService.portalDetail(id));
    }
}
