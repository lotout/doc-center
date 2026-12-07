package com.training.ssm.web.admin;

import com.training.ssm.annotation.RequirePermission;
import com.training.ssm.common.PermissionConst;
import com.training.ssm.dto.PageResult;
import com.training.ssm.entity.SysLog;
import com.training.ssm.service.LogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 后台操作日志页。
 *
 * <p>权限由类上的 {@link RequirePermission} 声明：需要 {@code log:view}。
 * 这个权限码在「角色-权限」表里只绑给了管理员，所以结果仍是「仅管理员可看」，
 * 但限制不再写死在路径清单或角色枚举里——给编辑授权只改一行数据。</p>
 */
@Controller
@RequestMapping("/admin/log")
@RequirePermission(PermissionConst.LOG_VIEW)
public class LogController {

    private final LogService logService;

    @Autowired
    public LogController(LogService logService) {
        this.logService = logService;
    }

    @GetMapping
    public String list(@RequestParam(value = "page", defaultValue = "1") int page,
                       @RequestParam(value = "module", required = false) String module,
                       @RequestParam(value = "keyword", required = false) String keyword,
                       Model model) {

        PageResult<SysLog> pageResult = logService.page(module, keyword, page, 20);
        model.addAttribute("pageResult", pageResult);
        model.addAttribute("logs", pageResult.getList());
        model.addAttribute("module", module);
        model.addAttribute("keyword", keyword);
        model.addAttribute("menu", "log");
        return "admin/log";
    }
}
