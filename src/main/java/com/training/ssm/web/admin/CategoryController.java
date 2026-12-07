package com.training.ssm.web.admin;

import com.training.ssm.annotation.OperationLog;
import com.training.ssm.annotation.RequirePermission;
import com.training.ssm.common.PermissionConst;
import com.training.ssm.common.WebConst;
import com.training.ssm.entity.Category;
import com.training.ssm.exception.BusinessException;
import com.training.ssm.service.CategoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpSession;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 栏目管理：两级树的新增、编辑、停用、删除。
 *
 * <p>删除前必须检查文章数——栏目被删而文章还指着它，前台就会拿到一堆孤儿数据，
 * 所以这条校验放在 Service 里，页面只负责展示提示。</p>
 */
@Controller
@RequestMapping("/admin/category")
@RequirePermission(PermissionConst.CATEGORY_MANAGE)
public class CategoryController {

    private final CategoryService categoryService;

    @Autowired
    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public String list(@RequestParam(value = "id", required = false) Long id, Model model) {
        List<Category> categories = categoryService.listWithCount();

        // 父栏目名：表格里显示「一级 / 挂在谁下面」，避免只看到 parentId
        Map<Long, String> parentNames = new HashMap<Long, String>();
        for (Category c : categories) {
            parentNames.put(c.getId(), c.getName());
        }

        model.addAttribute("categories", categories);
        model.addAttribute("parentNames", parentNames);
        model.addAttribute("roots", categoryService.tree());
        model.addAttribute("editing", id == null ? null : categoryService.getById(id));
        model.addAttribute("menu", "category");
        return "admin/category";
    }

    @PostMapping("/save")
    @OperationLog(module = "栏目", action = "保存")
    public String save(@RequestParam(value = "id", required = false) Long id,
                       @RequestParam(value = "parentId", required = false) Long parentId,
                       @RequestParam(value = "name", required = false) String name,
                       @RequestParam(value = "code", required = false) String code,
                       @RequestParam(value = "sort", required = false) Integer sort,
                       @RequestParam(value = "status", required = false) Integer status,
                       HttpSession session,
                       RedirectAttributes redirectAttributes) {

        Category form = new Category();
        form.setId(id);
        form.setParentId(parentId);
        form.setName(name);
        form.setCode(code);
        form.setSort(sort);
        form.setStatus(status);

        try {
            categoryService.save(form);
            redirectAttributes.addFlashAttribute(WebConst.FLASH_MSG,
                    id == null ? "栏目已新增" : "栏目已更新");
        } catch (BusinessException e) {
            redirectAttributes.addFlashAttribute(WebConst.FLASH_ERROR, e.getMessage());
        }
        return "redirect:/admin/category";
    }

    @PostMapping("/toggle")
    @OperationLog(module = "栏目", action = "停用/启用")
    public String toggle(@RequestParam("id") Long id, RedirectAttributes redirectAttributes) {
        try {
            categoryService.toggleStatus(id);
            redirectAttributes.addFlashAttribute(WebConst.FLASH_MSG, "栏目状态已切换");
        } catch (BusinessException e) {
            redirectAttributes.addFlashAttribute(WebConst.FLASH_ERROR, e.getMessage());
        }
        return "redirect:/admin/category";
    }

    @PostMapping("/delete")
    @OperationLog(module = "栏目", action = "删除")
    public String delete(@RequestParam("id") Long id, RedirectAttributes redirectAttributes) {
        try {
            categoryService.delete(id);
            redirectAttributes.addFlashAttribute(WebConst.FLASH_MSG, "栏目已删除");
        } catch (BusinessException e) {
            redirectAttributes.addFlashAttribute(WebConst.FLASH_ERROR, e.getMessage());
        }
        return "redirect:/admin/category";
    }
}
