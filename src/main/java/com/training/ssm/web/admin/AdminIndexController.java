package com.training.ssm.web.admin;

import com.training.ssm.common.RoleEnum;
import com.training.ssm.common.SessionUtil;
import com.training.ssm.dto.ArticleQuery;
import com.training.ssm.entity.Article;
import com.training.ssm.entity.SysUser;
import com.training.ssm.service.ArticleService;
import com.training.ssm.service.CategoryService;
import com.training.ssm.service.FileInfoService;
import com.training.ssm.service.LogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import javax.servlet.http.HttpSession;
import java.util.List;

/**
 * 后台首页（仪表盘）：文章/栏目/附件数量 + 最近操作。
 */
@Controller
@RequestMapping("/admin")
public class AdminIndexController {

    private final ArticleService articleService;
    private final CategoryService categoryService;
    private final FileInfoService fileInfoService;
    private final LogService logService;

    @Autowired
    public AdminIndexController(ArticleService articleService, CategoryService categoryService,
                                FileInfoService fileInfoService, LogService logService) {
        this.articleService = articleService;
        this.categoryService = categoryService;
        this.fileInfoService = fileInfoService;
        this.logService = logService;
    }

    /** /admin 与 /admin/ 都进仪表盘，避免手工敲地址时 404 */
    @GetMapping({"", "/", "/index"})
    public String index(HttpSession session, Model model) {
        SysUser user = SessionUtil.currentUser(session);

        // 编辑只看自己的文章数，数字与列表口径保持一致
        ArticleQuery mine = new ArticleQuery();
        mine.setSize(1);
        long myArticles = articleService.adminPage(mine, user).getTotal();

        model.addAttribute("articleTotal", articleService.countAll());
        model.addAttribute("myArticleTotal", myArticles);
        model.addAttribute("publishedTotal", articleService.countByStatus(Article.STATUS_PUBLISHED));
        model.addAttribute("draftTotal", articleService.countByStatus(Article.STATUS_DRAFT));
        model.addAttribute("pendingTotal", articleService.countByStatus(Article.STATUS_PENDING));
        model.addAttribute("categoryTotal", categoryService.countAll());
        model.addAttribute("attachmentTotal", fileInfoService.stats().getTotalCount());
        model.addAttribute("attachmentSize", fileInfoService.stats().getReadableSize());

        if (user.isAdmin()) {
            model.addAttribute("recentLogs", logService.page(null, null, 1, 8).getList());
        } else {
            model.addAttribute("recentLogs", java.util.Collections.emptyList());
        }
        model.addAttribute("menu", "index");
        return "admin/index";
    }
}
