package com.training.ssm.web.admin;

import com.training.ssm.annotation.OperationLog;
import com.training.ssm.annotation.RequirePermission;
import com.training.ssm.common.PermissionConst;
import com.training.ssm.common.SessionUtil;
import com.training.ssm.common.WebConst;
import com.training.ssm.dto.ArticleQuery;
import com.training.ssm.dto.PageResult;
import com.training.ssm.entity.Article;
import com.training.ssm.entity.SysUser;
import com.training.ssm.exception.BusinessException;
import com.training.ssm.service.ArticleService;
import com.training.ssm.service.CategoryService;
import com.training.ssm.service.FileInfoService;
import com.training.ssm.validator.ArticleValidator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.Errors;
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
    private final ArticleValidator articleValidator;

    @Autowired
    public ArticleController(ArticleService articleService, CategoryService categoryService,
                             FileInfoService fileInfoService, ArticleValidator articleValidator) {
        this.articleService = articleService;
        this.categoryService = categoryService;
        this.fileInfoService = fileInfoService;
        this.articleValidator = articleValidator;
    }

    @GetMapping("/list")
    @RequirePermission(PermissionConst.ARTICLE_READ)
    public String list(@RequestParam(value = "page", defaultValue = "1") int page,
                       @RequestParam(value = "size", defaultValue = "10") int size,
                       @RequestParam(value = "categoryId", required = false) Long categoryId,
                       @RequestParam(value = "status", required = false) Integer status,
                       @RequestParam(value = "keyword", required = false) String keyword,
                       @RequestParam(value = "sortField", required = false) String sortField,
                       @RequestParam(value = "sortOrder", required = false) String sortOrder,
                       HttpSession session, Model model) {

        SysUser user = SessionUtil.currentUser(session);

        ArticleQuery query = new ArticleQuery();
        query.setPage(page);
        query.setSize(size);
        query.setCategoryId(categoryId);
        query.setStatus(status);
        query.setKeyword(keyword);
        query.setSortField(sortField);
        query.setSortOrder(sortOrder);

        PageResult<Article> pageResult = articleService.adminPage(query, user);
        model.addAttribute("pageResult", pageResult);
        model.addAttribute("articles", pageResult.getList());
        model.addAttribute("categories", categoryService.listWithCount());
        model.addAttribute("categoryId", categoryId);
        model.addAttribute("status", status);
        model.addAttribute("keyword", keyword);
        model.addAttribute("sortField", sortField == null ? "updateTime" : sortField);
        model.addAttribute("sortOrder", sortOrder == null ? "desc" : sortOrder);
        model.addAttribute("menu", "article");
        return "admin/article-list";
    }

    @GetMapping("/edit")
    @RequirePermission(PermissionConst.ARTICLE_READ)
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
    @RequirePermission(PermissionConst.ARTICLE_WRITE)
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

        // 表单级校验先跑：必填/长度这类问题不必进 Service 就能给出提示
        Errors errors = new BeanPropertyBindingResult(form, "article");
        articleValidator.validate(form, errors);
        if (errors.hasErrors()) {
            redirectAttributes.addFlashAttribute(WebConst.FLASH_ERROR,
                    errors.getAllErrors().get(0).getDefaultMessage());
            return id == null ? "redirect:/admin/article/list"
                    : "redirect:/admin/article/edit?id=" + id;
        }

        try {
            Long savedId = articleService.save(form, user);
            redirectAttributes.addFlashAttribute(WebConst.FLASH_MSG,
                    id == null ? "文章已创建（当前状态：" + Article.statusText(status) + "）" : "文章已保存");
            return "redirect:/admin/article/edit?id=" + savedId;
        } catch (BusinessException e) {
            redirectAttributes.addFlashAttribute(WebConst.FLASH_ERROR, e.getMessage());
            // 校验失败回到编辑页，已填内容通过 URL 上的 id 回读；新建失败则回列表
            return id == null ? "redirect:/admin/article/list"
                    : "redirect:/admin/article/edit?id=" + id;
        }
    }

    // ==================================================================
    // 状态流转：列表页单条按钮与批量操作共用同一组接口
    //   单条：form 里一个 id      批量：form 里多个 ids
    // ==================================================================

    /** 提交审核：草稿 / 已下架 → 待审核（编辑的「发布」走到这里） */
    @PostMapping("/submit")
    @OperationLog(module = "文章", action = "提交审核")
    @RequirePermission(PermissionConst.ARTICLE_WRITE)
    public String submit(@RequestParam(value = "id", required = false) Long id,
                         @RequestParam(value = "ids", required = false) Long[] ids,
                         HttpSession session, RedirectAttributes redirectAttributes) {
        SysUser user = SessionUtil.currentUser(session);
        try {
            int done = articleService.submit(collectIds(id, ids), user);
            redirectAttributes.addFlashAttribute(WebConst.FLASH_MSG,
                    done + " 篇文章已提交审核，等待管理员放行");
        } catch (BusinessException e) {
            redirectAttributes.addFlashAttribute(WebConst.FLASH_ERROR, e.getMessage());
        }
        return "redirect:/admin/article/list";
    }

    /** 审核通过：待审核 → 已发布，前台立即可见 */
    @PostMapping("/publish")
    @OperationLog(module = "文章", action = "审核通过")
    @RequirePermission(PermissionConst.ARTICLE_AUDIT)
    public String publish(@RequestParam(value = "id", required = false) Long id,
                          @RequestParam(value = "ids", required = false) Long[] ids,
                          HttpSession session, RedirectAttributes redirectAttributes) {
        SysUser user = SessionUtil.currentUser(session);
        try {
            int done = articleService.publish(collectIds(id, ids), user);
            redirectAttributes.addFlashAttribute(WebConst.FLASH_MSG,
                    done + " 篇文章已发布，前台立即可见");
        } catch (BusinessException e) {
            redirectAttributes.addFlashAttribute(WebConst.FLASH_ERROR, e.getMessage());
        }
        return "redirect:/admin/article/list";
    }

    /** 审核退回：待审核 → 草稿 */
    @PostMapping("/reject")
    @OperationLog(module = "文章", action = "审核退回")
    @RequirePermission(PermissionConst.ARTICLE_AUDIT)
    public String reject(@RequestParam(value = "id", required = false) Long id,
                         @RequestParam(value = "ids", required = false) Long[] ids,
                         HttpSession session, RedirectAttributes redirectAttributes) {
        SysUser user = SessionUtil.currentUser(session);
        try {
            int done = articleService.reject(collectIds(id, ids), user);
            redirectAttributes.addFlashAttribute(WebConst.FLASH_MSG, done + " 篇文章已退回草稿");
        } catch (BusinessException e) {
            redirectAttributes.addFlashAttribute(WebConst.FLASH_ERROR, e.getMessage());
        }
        return "redirect:/admin/article/list";
    }

    /** 下架：已发布 → 已下架，前台立即不可见 */
    @PostMapping("/offline")
    @OperationLog(module = "文章", action = "下架")
    @RequirePermission(PermissionConst.ARTICLE_PUBLISH)
    public String offline(@RequestParam(value = "id", required = false) Long id,
                          @RequestParam(value = "ids", required = false) Long[] ids,
                          HttpSession session, RedirectAttributes redirectAttributes) {
        SysUser user = SessionUtil.currentUser(session);
        try {
            int done = articleService.offline(collectIds(id, ids), user);
            redirectAttributes.addFlashAttribute(WebConst.FLASH_MSG,
                    done + " 篇文章已下架，前台不再显示");
        } catch (BusinessException e) {
            redirectAttributes.addFlashAttribute(WebConst.FLASH_ERROR, e.getMessage());
        }
        return "redirect:/admin/article/list";
    }

    /** 删除（逻辑删除），支持批量 */
    @PostMapping("/delete")
    @OperationLog(module = "文章", action = "删除")
    @RequirePermission(PermissionConst.ARTICLE_WRITE)
    public String delete(@RequestParam(value = "id", required = false) Long id,
                         @RequestParam(value = "ids", required = false) Long[] ids,
                         HttpSession session, RedirectAttributes redirectAttributes) {
        SysUser user = SessionUtil.currentUser(session);
        try {
            int done = articleService.deleteBatch(collectIds(id, ids), user);
            redirectAttributes.addFlashAttribute(WebConst.FLASH_MSG, done + " 篇文章已删除");
        } catch (BusinessException e) {
            redirectAttributes.addFlashAttribute(WebConst.FLASH_ERROR, e.getMessage());
        }
        return "redirect:/admin/article/list";
    }

    /** 单条与批量共用一个入口：页面传 id 或 ids[]，统一成列表 */
    private List<Long> collectIds(Long id, Long[] ids) {
        List<Long> targets = new java.util.ArrayList<Long>();
        if (id != null) {
            targets.add(id);
        }
        if (ids != null) {
            for (Long item : ids) {
                if (item != null && !targets.contains(item)) {
                    targets.add(item);
                }
            }
        }
        return targets;
    }

}
