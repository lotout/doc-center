package com.training.ssm.web.admin;

import com.training.ssm.annotation.OperationLog;
import com.training.ssm.common.SessionUtil;
import com.training.ssm.common.WebConst;
import com.training.ssm.dto.ArticleQuery;
import com.training.ssm.dto.PageResult;
import com.training.ssm.entity.Article;
import com.training.ssm.entity.Category;
import com.training.ssm.entity.SysUser;
import com.training.ssm.exception.BusinessException;
import com.training.ssm.service.ArticleService;
import com.training.ssm.service.CategoryService;
import com.training.ssm.service.FileInfoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpSession;
import java.util.List;

/**
 * 文章管理（后台核心）：列表、编辑、发布、下架、删除。
 *
 * <p>数据权限不在页面里判，而是由 {@code ArticleService#adminPage} 强制加 authorId 条件——
 * 编辑改一下 URL 参数也看不到别人的文章。</p>
 */
@Controller
@RequestMapping("/admin/article")
public class ArticleController {

    private final ArticleService articleService;
    private final CategoryService categoryService;
    private final FileInfoService fileInfoService;

    @Autowired
    public ArticleController(ArticleService articleService, CategoryService categoryService,
                             FileInfoService fileInfoService) {
        this.articleService = articleService;
        this.categoryService = categoryService;
        this.fileInfoService = fileInfoService;
    }

    @GetMapping("/list")
    public String list(@RequestParam(value = "page", defaultValue = "1") int page,
                       @RequestParam(value = "size", defaultValue = "10") int size,
                       @RequestParam(value = "categoryId", required = false) Long categoryId,
                       @RequestParam(value = "status", required = false) Integer status,
                       @RequestParam(value = "keyword", required = false) String keyword,
                       HttpSession session, Model model) {

        SysUser user = SessionUtil.currentUser(session);

        ArticleQuery query = new ArticleQuery();
        query.setPage(page);
        query.setSize(size);
        query.setCategoryId(categoryId);
        query.setStatus(status);
        query.setKeyword(keyword);

        PageResult<Article> pageResult = articleService.adminPage(query, user);
        model.addAttribute("pageResult", pageResult);
        model.addAttribute("articles", pageResult.getList());
        model.addAttribute("categories", categoryService.listWithCount());
        model.addAttribute("categoryId", categoryId);
        model.addAttribute("status", status);
        model.addAttribute("keyword", keyword);
        model.addAttribute("menu", "article");
        return "admin/article-list";
    }

    @GetMapping("/edit")
    public String edit(@RequestParam(value = "id", required = false) Long id,
                       HttpSession session, Model model) {
        SysUser user = SessionUtil.currentUser(session);
        Article article = id == null ? null : articleService.getForEdit(id, user);

        model.addAttribute("article", article);
        model.addAttribute("roots", categoryService.tree());
        model.addAttribute("attachments", id == null
                ? java.util.Collections.emptyList() : fileInfoService.listByArticle(id));
        model.addAttribute("menu", "article");
        return "admin/article-edit";
    }

    @PostMapping("/save")
    @OperationLog(module = "文章", action = "保存")
    public String save(@RequestParam(value = "id", required = false) Long id,
                       @RequestParam(value = "categoryId", required = false) Long categoryId,
                       @RequestParam(value = "title", required = false) String title,
                       @RequestParam(value = "summary", required = false) String summary,
                       @RequestParam(value = "content", required = false) String content,
                       @RequestParam(value = "coverPath", required = false) String coverPath,
                       @RequestParam(value = "seoKeywords", required = false) String seoKeywords,
                       @RequestParam(value = "status", required = false) Integer status,
                       HttpSession session,
                       RedirectAttributes redirectAttributes) {

        SysUser user = SessionUtil.currentUser(session);
        Article form = new Article();
        form.setId(id);
        form.setCategoryId(categoryId);
        form.setTitle(title);
        form.setSummary(summary);
        form.setContent(content);
        form.setCoverPath(coverPath);
        form.setSeoKeywords(seoKeywords);
        form.setStatus(status);

        try {
            Long savedId = articleService.save(form, user);
            redirectAttributes.addFlashAttribute(WebConst.FLASH_MSG,
                    id == null ? "文章已创建（当前状态：" + statusText(status) + "）" : "文章已保存");
            return "redirect:/admin/article/edit?id=" + savedId;
        } catch (BusinessException e) {
            redirectAttributes.addFlashAttribute(WebConst.FLASH_ERROR, e.getMessage());
            // 校验失败回到编辑页，已填内容通过 URL 上的 id 回读；新建失败则回列表
            return id == null ? "redirect:/admin/article/list"
                    : "redirect:/admin/article/edit?id=" + id;
        }
    }

    @PostMapping("/publish")
    @OperationLog(module = "文章", action = "发布")
    public String publish(@RequestParam("id") Long id, HttpSession session,
                          RedirectAttributes redirectAttributes) {
        SysUser user = SessionUtil.currentUser(session);
        try {
            articleService.publish(id, user);
            redirectAttributes.addFlashAttribute(WebConst.FLASH_MSG, "文章已发布，前台立即可见");
        } catch (BusinessException e) {
            redirectAttributes.addFlashAttribute(WebConst.FLASH_ERROR, e.getMessage());
        }
        return "redirect:/admin/article/list";
    }

    @PostMapping("/offline")
    @OperationLog(module = "文章", action = "下架")
    public String offline(@RequestParam("id") Long id, HttpSession session,
                          RedirectAttributes redirectAttributes) {
        SysUser user = SessionUtil.currentUser(session);
        try {
            articleService.offline(id, user);
            redirectAttributes.addFlashAttribute(WebConst.FLASH_MSG, "文章已下架，前台不再显示");
        } catch (BusinessException e) {
            redirectAttributes.addFlashAttribute(WebConst.FLASH_ERROR, e.getMessage());
        }
        return "redirect:/admin/article/list";
    }

    @PostMapping("/delete")
    @OperationLog(module = "文章", action = "删除")
    public String delete(@RequestParam("id") Long id, HttpSession session,
                         RedirectAttributes redirectAttributes) {
        SysUser user = SessionUtil.currentUser(session);
        try {
            articleService.delete(id, user);
            redirectAttributes.addFlashAttribute(WebConst.FLASH_MSG, "文章已删除");
        } catch (BusinessException e) {
            redirectAttributes.addFlashAttribute(WebConst.FLASH_ERROR, e.getMessage());
        }
        return "redirect:/admin/article/list";
    }

    /** 栏目下拉需要的树（供片段复用，避免每个方法各查一次） */
    @SuppressWarnings("unused")
    private List<Category> categoryTree() {
        return categoryService.tree();
    }

    private String statusText(Integer status) {
        if (status == null) {
            return "草稿";
        }
        if (status == Article.STATUS_PUBLISHED) {
            return "已发布";
        }
        if (status == Article.STATUS_OFFLINE) {
            return "已下架";
        }
        return "草稿";
    }
}
