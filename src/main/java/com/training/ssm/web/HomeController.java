package com.training.ssm.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 首页入口：统一跳到「我的提交」列表。
 * 未登录时由拦截器接管，重定向到登录页。
 */
@Controller
public class HomeController {

    @GetMapping("/")
    public String index() {
        return "redirect:/file/list";
    }
}
