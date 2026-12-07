package com.training.ssm.validator;

import com.training.ssm.entity.Article;
import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;

/**
 * 文章表单的字段校验（Spring {@link Validator} 接口，不依赖 JSR-303 实现）。
 *
 * <p>为什么不用 {@code @NotBlank} 那一套：项目没有引入 hibernate-validator，
 * 而 Spring 自带的 {@code Validator} 接口零额外依赖，规则写在 Java 里，
 * 报错文案、字段顺序、跨字段比较都能直接控制。</p>
 *
 * <p>分工：本类只做「表单长什么样」的校验（必填、长度、格式），
 * 业务规则（栏目是否存在、是否有权改他人文章）留在 Service——
 * 因为接口调用、批量操作、定时任务都可能绕过表单。</p>
 */
@Component
public class ArticleValidator implements Validator {

    @Override
    public boolean supports(Class<?> clazz) {
        return Article.class.isAssignableFrom(clazz);
    }

    @Override
    public void validate(Object target, Errors errors) {
        Article form = (Article) target;

        String title = form.getTitle() == null ? "" : form.getTitle().trim();
        if (title.length() == 0) {
            errors.rejectValue("title", "title.required", "标题不能为空");
        } else if (title.length() > 200) {
            errors.rejectValue("title", "title.tooLong", "标题不能超过 200 个字");
        }

        if (form.getCategoryId() == null) {
            errors.rejectValue("categoryId", "category.required", "请选择所属栏目");
        }

        String summary = form.getSummary();
        if (summary != null && summary.trim().length() > 500) {
            errors.rejectValue("summary", "summary.tooLong", "摘要不能超过 500 个字");
        }

        String keywords = form.getSeoKeywords();
        if (keywords != null && keywords.trim().length() > 200) {
            errors.rejectValue("seoKeywords", "seo.tooLong", "SEO 关键字不能超过 200 个字");
        }
    }
}
