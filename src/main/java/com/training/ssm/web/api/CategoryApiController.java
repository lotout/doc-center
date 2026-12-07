package com.training.ssm.web.api;

import com.training.ssm.dto.Result;
import com.training.ssm.entity.Category;
import com.training.ssm.service.CategoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 栏目对外的只读接口。
 *
 * <p>只返回启用的栏目（{@code status = 1}）：停用栏目在前台导航里也不显示，
 * 接口与页面保持一致，避免第三方拿到「页面上不存在」的数据。</p>
 */
@RestController
@RequestMapping("/api/categories")
public class CategoryApiController {

    private final CategoryService categoryService;

    @Autowired
    public CategoryApiController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    /** 两级栏目树；子栏目挂在 children 上 */
    @GetMapping
    public Result<List<Category>> tree() {
        return Result.ok(categoryService.treeEnabled());
    }
}
