package com.training.ssm.web.portal;

import com.training.ssm.dto.ArticleQuery;
import com.training.ssm.dto.PageResult;
import com.training.ssm.entity.Article;
import com.training.ssm.entity.Category;
import com.training.ssm.entity.FileInfo;
import com.training.ssm.exception.BusinessException;
import com.training.ssm.service.ArticleService;
import com.training.ssm.service.CategoryService;
import com.training.ssm.service.FileInfoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import javax.servlet.http.HttpServletResponse;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;

/**
 * 前台：首页、栏目页、详情页、搜索。
 *
 * <p>前台<b>不注册拦截器</b>，公开访问靠「不拦」实现；数据可见性则统一由
 * {@code ArticleService#portalQuery} / {@code portalDetail} 把关——
 * 草稿与下架文章在任何前台 URL 上都是 404。</p>
 */
@Controller
public class PortalController {

    private static final Logger log = LoggerFactory.getLogger(PortalController.class);

    private final ArticleService articleService;
    private final CategoryService categoryService;
    private final FileInfoService fileInfoService;

    @Autowired
    public PortalController(ArticleService articleService, CategoryService categoryService,
                            FileInfoService fileInfoService) {
        this.articleService = articleService;
        this.categoryService = categoryService;
        this.fileInfoService = fileInfoService;
    }

    /** 每个前台页面都要导航，统一在这里放，避免每个方法重复写 */
    @ModelAttribute("nav")
    public List<Category> nav() {
        return categoryService.treeEnabled();
    }

    // ==================================================================
    // 首页
    // ==================================================================

    @GetMapping("/")
    public String index(Model model) {
        List<Category> nav = categoryService.treeEnabled();
        model.addAttribute("latest", articleService.latest(4));
        model.addAttribute("byCategory", articleService.latestByCategory(nav, 3));
        model.addAttribute("publishedTotal", articleService.countByStatus(Article.STATUS_PUBLISHED));
        model.addAttribute("categoryTotal", nav.size());
        model.addAttribute("activeCode", "");
        model.addAttribute("pageTitle", "资料中心 · 首页");
        return "portal/index";
    }

    // ==================================================================
    // 栏目页
    // ==================================================================

    @GetMapping("/list/{code}")
    public String list(@PathVariable("code") String code,
                       @RequestParam(value = "page", defaultValue = "1") int page,
                       Model model) {

        Category category = categoryService.getByCode(code);
        // 栏目不存在或已停用，一律 404：停用栏目的历史文章不在这里暴露
        if (category == null || !category.isEnabled()) {
            throw new BusinessException(404, "栏目不存在");
        }

        ArticleQuery query = new ArticleQuery();
        query.setPage(page);
        query.setSize(8);
        query.setCategoryIds(categoryService.selfAndChildrenIds(category.getId()));

        PageResult<Article> pageResult = articleService.portalQuery(query);
        model.addAttribute("category", category);
        model.addAttribute("pageResult", pageResult);
        model.addAttribute("articles", pageResult.getList());
        model.addAttribute("activeCode", category.getCode());
        model.addAttribute("pageTitle", category.getName() + " - 资料中心");
        return "portal/list";
    }

    // ==================================================================
    // 详情页
    // ==================================================================

    @GetMapping("/detail/{id}")
    public String detail(@PathVariable("id") Long id, Model model) {
        // 草稿 / 下架 / 未到发布时间 → BusinessException(404)，由全局异常处理器渲染 404 页
        Article article = articleService.portalDetail(id);
        model.addAttribute("article", article);

        ArticleQuery related = new ArticleQuery();
        related.setPage(1);
        related.setSize(6);
        related.setCategoryId(article.getCategoryId());
        List<Article> sameCategory = articleService.portalQuery(related).getList();
        model.addAttribute("related", sameCategory);
        model.addAttribute("activeCode", article.getCategoryCode());
        model.addAttribute("pageTitle", article.getTitle() + " - 资料中心");
        model.addAttribute("seoKeywords", article.getSeoKeywords());
        model.addAttribute("seoDescription", article.getSummary());
        return "portal/detail";
    }

    // ==================================================================
    // 搜索
    // ==================================================================

    @GetMapping("/search")
    public String search(@RequestParam(value = "keyword", required = false) String keyword,
                         @RequestParam(value = "page", defaultValue = "1") int page,
                         Model model) {

        ArticleQuery query = new ArticleQuery();
        query.setPage(page);
        query.setSize(8);
        query.setKeyword(keyword == null ? "" : keyword.trim());

        PageResult<Article> pageResult = articleService.portalQuery(query);
        model.addAttribute("keyword", keyword);
        model.addAttribute("pageResult", pageResult);
        model.addAttribute("articles", pageResult.getList());
        model.addAttribute("activeCode", "");
        model.addAttribute("pageTitle", (keyword == null || keyword.trim().length() == 0
                ? "搜索" : "搜索：" + keyword) + " - 资料中心");
        return "portal/search";
    }

    // ==================================================================
    // 图片（封面 / 正文插图）
    // ==================================================================

    /**
     * 前台取图入口。附件里的 PDF / zip 依然要登录后在后台下载，
     * 这里只放行图片类型，避免把附件下载能力顺手开到公网。
     */
    @GetMapping("/media/{id}")
    public void media(@PathVariable("id") Long id, HttpServletResponse response) throws IOException {
        FileInfo info = fileInfoService.getForPublicImage(id);
        File file = fileInfoService.resolveFile(info);
        if (!file.exists() || !file.isFile()) {
            throw new BusinessException(404, "图片不存在");
        }

        String ext = info.getExt() == null ? "" : info.getExt().toLowerCase();
        String contentType = "png".equals(ext) ? "image/png"
                : ("gif".equals(ext) ? "image/gif" : "image/jpeg");

        response.reset();
        response.setContentType(contentType);
        response.setHeader("Content-Length", String.valueOf(file.length()));
        response.setHeader("Cache-Control", "public, max-age=86400");

        InputStream in = new BufferedInputStream(new FileInputStream(file));
        try {
            OutputStream out = response.getOutputStream();
            byte[] buffer = new byte[8192];
            int len;
            while ((len = in.read(buffer)) != -1) {
                out.write(buffer, 0, len);
            }
            out.flush();
        } finally {
            in.close();
        }
    }
}
