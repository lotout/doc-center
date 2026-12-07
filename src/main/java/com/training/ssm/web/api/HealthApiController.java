package com.training.ssm.web.api;

import com.training.ssm.dto.Result;
import com.training.ssm.service.CategoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 健康检查：给联调工具（ApiFox/Postman）与部署脚本用的最小探针。
 *
 * <p>不只是返回 UP —— 顺手查一次库，能区分「Tomcat 活着但连不上 MySQL」
 * 和「整站正常」，后者才是部署后真正想知道的。</p>
 */
@RestController
@RequestMapping("/api/health")
public class HealthApiController {

    private final CategoryService categoryService;

    @Autowired
    public HealthApiController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    /** 不需要登录：部署脚本拿不到会话，探针必须匿名可访问 */
    @GetMapping
    public Result<Map<String, Object>> health() {
        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("status", "UP");
        data.put("app", "cms");
        data.put("time", new Date());
        try {
            data.put("categoryCount", categoryService.countAll());
            data.put("database", "UP");
        } catch (RuntimeException e) {
            data.put("database", "DOWN: " + e.getClass().getSimpleName());
        }
        return Result.ok(data);
    }
}
