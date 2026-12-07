package com.training.ssm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.training.ssm.entity.Category;

import java.util.List;

/**
 * 栏目的数据访问接口。
 *
 * <p>栏目列表需要带出「该栏目下有多少篇文章」，子查询 Wrapper 表达不了，放 XML。</p>
 */
public interface CategoryMapper extends BaseMapper<Category> {

    /** 全部未删除栏目 + 文章数，按 sort 升序 */
    List<Category> selectWithArticleCount();
}
