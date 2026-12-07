package com.training.ssm.web.admin;

import com.training.ssm.annotation.OperationLog;
import com.training.ssm.annotation.RequirePermission;
import com.training.ssm.common.PermissionConst;
import com.training.ssm.common.SessionUtil;
import com.training.ssm.common.WebConst;
import com.training.ssm.dto.PageResult;
import com.training.ssm.entity.SysUser;
import com.training.ssm.exception.BusinessException;
import com.training.ssm.service.RbacService;
import com.training.ssm.service.SysUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpSession;

/**
 * 用户与角色管理（仅 {@code user:manage} 权限可见）。
 *
 * <p>这一页是 RBAC 的「写侧」：把某个账号的角色改掉，他的权限集合随之整体变化。
 * 页面上改的是 sys_user.role_id 一个字段，背后影响的是 sys_role_permission 整组授权。</p>
 */
@Controller
@RequestMapping("/admin/user")
@RequirePermission(PermissionConst.USER_MANAGE)
public class AdminUserController {

    private final SysUserService sysUserService;
    private final RbacService rbacService;

    @Autowired
    public AdminUserController(SysUserService sysUserService, RbacService rbacService) {
        this.sysUserService = sysUserService;
        this.rbacService = rbacService;
    }

    @GetMapping
    public String list(@RequestParam(value = "keyword", required = false) String keyword,
                       @RequestParam(value = "page", defaultValue = "1") int page,
                       Model model) {

        PageResult<SysUser> pageResult = sysUserService.page(keyword, page, 10);
        model.addAttribute("pageResult", pageResult);
        model.addAttribute("users", pageResult.getList());
        model.addAttribute("roles", rbacService.listRoles());
        model.addAttribute("permissions", rbacService.listPermissions());
        model.addAttribute("matrix", rbacService.permissionsByRole());
        model.addAttribute("keyword", keyword);
        model.addAttribute("pageTitle", "用户与角色");
        model.addAttribute("menu", "user");
        return "admin/user";
    }

    @PostMapping("/role")
    @OperationLog(module = "用户", action = "角色分配")
    public String changeRole(@RequestParam(value = "id", required = false) Long id,
                             @RequestParam(value = "roleId", required = false) Long roleId,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {
        SysUser operator = SessionUtil.currentUser(session);
        try {
            sysUserService.changeRole(id, roleId, operator);
            redirectAttributes.addFlashAttribute(WebConst.FLASH_MSG, "角色已更新，对方重新登录后生效");
        } catch (BusinessException e) {
            redirectAttributes.addFlashAttribute(WebConst.FLASH_ERROR, e.getMessage());
        }
        return "redirect:/admin/user";
    }

    @PostMapping("/toggle")
    @OperationLog(module = "用户", action = "启停账号")
    public String toggle(@RequestParam(value = "id", required = false) Long id,
                         HttpSession session,
                         RedirectAttributes redirectAttributes) {
        SysUser operator = SessionUtil.currentUser(session);
        try {
            sysUserService.toggleStatus(id, operator);
            redirectAttributes.addFlashAttribute(WebConst.FLASH_MSG, "账号状态已切换");
        } catch (BusinessException e) {
            redirectAttributes.addFlashAttribute(WebConst.FLASH_ERROR, e.getMessage());
        }
        return "redirect:/admin/user";
    }
}
