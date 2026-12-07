package com.training.ssm.service;

import com.training.ssm.entity.Category;

import java.util.List;

/**
 * 栏目业务接口。
 */
public interface CategoryService {

    /** 后台列表：全部栏目 + 文章数，按 sort 升序平铺 */
    List<Category> listWithCount();

    /** 后台树形结构（两级，父节点带 children） */
    List<Category> tree();

    /** 前台导航：只含启用的栏目及其启用的子栏目 */
    List<Category> treeEnabled();

    Category getById(Long id);

    Category getByCode(String code);

    /** 新增或编辑（id 为空即新增）。code 全局唯一，父栏目必须是一级栏目 */
    void save(Category form);

    /** 启用 / 停用切换 */
    void toggleStatus(Long id);

    /**
     * 逻辑删除：栏目下有子栏目或文章时拒绝。
     *
     * @throws com.training.ssm.exception.BusinessException 提示「该栏目下还有 N 篇文章」
     */
    void delete(Long id);

    /** 自身 + 直接子栏目 ID，前台栏目页按它取文章 */
    List<Long> selfAndChildrenIds(Long id);

    /** 该栏目下未删除的文章数 */
    long countArticles(Long id);

    /** 栏目总数（仪表盘用） */
    long countAll();
}
