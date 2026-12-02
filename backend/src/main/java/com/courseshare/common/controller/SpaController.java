package com.courseshare.common.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * SPA单页应用路由转发控制器
 * 作用：前端Vue/React等SPA的前端路由交给前端自己处理，后端统一把匹配的页面路由转发到 index.html
 * 原理：SPA的history模式下，直接访问 /discover、/admin/** 这类前端路由时，后端如果不处理，会报404；
 *       所以后端拦截这些GET请求，全部转发到打包后的入口index.html，由前端路由解析path渲染对应页面
 */
@Controller
public class SpaController {

    /**
     * 匹配SPA前端路由，转发到 index.html
     * 匹配路径：首页、登录、注册、个人中心、资源、资源子路由、发现、排行榜、我的学习、403、作者路由、后台管理路由
     * @return forward 转发指令，转发到静态资源 index.html
     */
    @GetMapping({
            "/",
            "/login",
            "/register",
            "/profile",
            "/resources",
            "/resources/**",
            "/discover",
            "/rankings",
            "/my-learning",
            "/403",
            "/author/**",
            "/admin/**"
    })
    public String forwardToIndex() {
        // forward：服务器内部转发，浏览器地址栏URL不变
        return "forward:/index.html";
    }
}
