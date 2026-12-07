package com.training.ssm.config;

import com.training.ssm.interceptor.LoginInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Spring MVC 配置类：拦截器与静态资源共享同一处声明。
 *
 * <p><b>只拦后台。</b>前台（/、/list/*、/detail/*、/search）不注册拦截器——
 * 公开访问靠「不拦」实现，而不是「拦了再一条条放行」，放行清单越短越不容易漏。</p>
 *
 * <p>注意：spring-mvc.xml 里<b>不写</b> {@code <mvc:annotation-driven/>}。
 * 它和 {@code @EnableWebMvc} 会各注册一套 HandlerMapping，导致本类的
 * {@code addInterceptors} 回调失效——拦截器「Bean 在但不生效」，
 * 未登录也能直接打开后台页面。这个坑旧项目已经踩过，本次保持单一路径。</p>
 */
@EnableWebMvc
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final LoginInterceptor loginInterceptor;

    @Autowired
    public WebMvcConfig(LoginInterceptor loginInterceptor) {
        this.loginInterceptor = loginInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(loginInterceptor)
                .addPathPatterns("/admin/**")
                .excludePathPatterns(
                        "/admin/login",          // 登录页（GET）与登录提交（POST）
                        "/static/**",
                        "/css/**",
                        "/js/**",
                        "/images/**",
                        "/favicon.ico"
                );
    }

    /** 静态资源由容器直接返回，不经过 Controller */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/static/**")
                .addResourceLocations("/static/")
                .setCachePeriod(3600);
    }

    /** 保证 @ResponseBody 输出中文不乱码（默认 StringHttpMessageConverter 用 ISO-8859-1） */
    @Override
    public void extendMessageConverters(List<HttpMessageConverter<?>> converters) {
        for (HttpMessageConverter<?> converter : converters) {
            if (converter instanceof StringHttpMessageConverter) {
                ((StringHttpMessageConverter) converter).setDefaultCharset(StandardCharsets.UTF_8);
            }
        }
    }
}
