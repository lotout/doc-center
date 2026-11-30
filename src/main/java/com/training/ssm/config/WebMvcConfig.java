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
 * Spring MVC 配置类：MVC 的全部行为配置集中在这里。
 *
 * <p>拦截器统一通过 {@code WebMvcConfigurer#addInterceptors} 注册，
 * 不使用 XML 配置。因此 spring-mvc.xml 中既没有 {@code <mvc:interceptors>}，
 * 也没有 {@code <mvc:annotation-driven/>} —— 后者会自行注册一套处理器映射，
 * 从而绕过本类，使拦截器「Bean 存在却没挂上」，未登录也能直接打开受保护页面。</p>
 *
 * <p>{@code @EnableWebMvc} 等价于 XML 的 {@code <mvc:annotation-driven/>}：
 * 它导入 DelegatingWebMvcConfiguration，由后者回调所有 WebMvcConfigurer，
 * 于是 addInterceptors / addResourceHandlers 真正生效。</p>
 *
 * <p>放行清单（必须包含登录页、登录接口、CSS/JS/图片等静态资源）：</p>
 * <ul>
 *   <li>/login       登录页与登录提交（同一路径，GET 显示、POST 校验）</li>
 *   <li>/logout      退出登录</li>
 *   <li>/static/**   项目内静态资源（css / js / 图片）</li>
 *   <li>/css/** /js/** /images/**  兼容老式目录布局的静态资源</li>
 *   <li>/favicon.ico 浏览器自动请求</li>
 *   <li>/ /index.jsp 首页入口，本身不含敏感数据</li>
 * </ul>
 * 其余请求（上传页、列表页、下载、冻结、删除）全部需要登录。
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
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/",
                        "/index.jsp",
                        "/login",
                        "/logout",
                        "/static/**",
                        "/css/**",
                        "/js/**",
                        "/images/**",
                        "/favicon.ico",
                        "/error"
                );
    }

    /**
     * 静态资源映射：css / js 由容器直接返回，不经过 Controller。
     * 这一步取代了 XML 里的 {@code <mvc:resources>}。
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/static/**")
                .addResourceLocations("/static/")
                .setCachePeriod(3600);
    }

    /**
     * 保证 @ResponseBody 输出中文不乱码（默认 StringHttpMessageConverter 用 ISO-8859-1）。
     */
    @Override
    public void extendMessageConverters(List<HttpMessageConverter<?>> converters) {
        for (HttpMessageConverter<?> converter : converters) {
            if (converter instanceof StringHttpMessageConverter) {
                ((StringHttpMessageConverter) converter).setDefaultCharset(StandardCharsets.UTF_8);
            }
        }
    }
}
