package com.training.ssm.web.admin;

import com.training.ssm.annotation.RequireRole;
import com.training.ssm.common.RoleEnum;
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
 * 后台操作日志页（仅管理员）。
 *
 * <p>权限有两道：拦截器的 ADMIN_ONLY 路径清单，以及本类上的 {@link RequireRole}。
 * 两道都写不是冗余——清单是「按路径挡」，注解是「按接口挡」，
 * 以后有人改了路径前缀，注解这一道仍然生效。</p>
 */
@Controller
@RequestMapping("/admin/log")
@RequireRole(RoleEnum.ADMIN)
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
