package com.courseshare.config;

import com.courseshare.auth.interceptor.AuthInterceptor;
import com.courseshare.auth.aspect.PermissionAspect;
import com.courseshare.auth.service.CurrentUserService;
import com.courseshare.log.aspect.OperationLogAspect;
import com.courseshare.log.service.LogParamsSerializer;
import com.courseshare.log.service.OperationLogService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.multipart.MultipartResolver;
import org.springframework.web.multipart.support.StandardServletMultipartResolver;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

import java.util.List;

/**
 * WebConfig：SpringMVC 子容器配置类（DispatcherServlet 对应的子容器）
 * 职责：Web MVC 相关配置、Controller/全局异常处理器扫描、拦截器、静态资源、消息转换器、AOP切面
 * 和 RootConfig 分工：
 * RootConfig（父容器）：service/mapper/数据源/事务/公共工具Bean
 * WebConfig（子容器）：仅Web层组件，子容器可以访问父容器Bean，父容器不能访问子容器Bean
 */
@Configuration
// 开启SpringMVC注解模式，接管SpringMVC配置，不要和Boot自动Web配置混用
@EnableWebMvc
// 开启AOP自动代理，proxyTargetClass=true：强制使用CGLIB代理（而不是JDK动态代理）
@EnableAspectJAutoProxy(proxyTargetClass = true)
@ComponentScan(
        basePackages = "com.courseshare",
        useDefaultFilters = false, // 关闭默认扫描规则，只使用自己指定的includeFilters
        includeFilters = {
                // 只纳入标记@Controller的控制器
                @ComponentScan.Filter(type = FilterType.ANNOTATION, classes = Controller.class),
                // 只纳入@ControllerAdvice全局异常/全局数据处理器
                @ComponentScan.Filter(type = FilterType.ANNOTATION, classes = ControllerAdvice.class)
        }
)
public class WebConfig implements WebMvcConfigurer {

    // 认证拦截器：校验token、登录状态
    private final AuthInterceptor authInterceptor;
    // Jackson序列化工具Bean，来自RootConfig父容器
    private final ObjectMapper objectMapper;

    /**
     * 构造注入：AuthInterceptor、ObjectMapper由父容器提供
     * @param authInterceptor 登录认证拦截器
     * @param objectMapper jackson序列化器
     */
    public WebConfig(AuthInterceptor authInterceptor, ObjectMapper objectMapper) {
        this.authInterceptor = authInterceptor;
        this.objectMapper = objectMapper;
    }

    /**
     * 文件上传解析器：基于Servlet3.0标准的上传解析器
     * 替代CommonsFileUpload，不需要额外依赖commons-fileupload
     * @return StandardServletMultipartResolver
     */
    @Bean
    public MultipartResolver multipartResolver() {
        return new StandardServletMultipartResolver();
    }

    /**
     * 权限校验切面：注解方式做接口权限控制
     * @param currentUserService 获取当前登录用户服务（来自父容器）
     * @return PermissionAspect切面实例
     */
    @Bean
    public PermissionAspect permissionAspect(CurrentUserService currentUserService) {
        return new PermissionAspect(currentUserService);
    }

    /**
     * 操作日志切面：拦截接口，自动记录操作日志
     * @param currentUserService 当前用户服务
     * @param operationLogService 日志入库服务
     * @param paramsSerializer 请求参数序列化工具
     * @return OperationLogAspect切面实例
     */
    @Bean
    public OperationLogAspect operationLogAspect(
            CurrentUserService currentUserService,
            OperationLogService operationLogService,
            LogParamsSerializer paramsSerializer) {
        return new OperationLogAspect(currentUserService, operationLogService, paramsSerializer);
    }

    /**
     * 注册拦截器
     * @param registry 拦截器注册器
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 认证拦截器：只拦截 /api/** 下所有接口
        registry.addInterceptor(authInterceptor).addPathPatterns("/api/**");
    }

    /**
     * 静态资源映射：前端单页资源放行
     * @param registry 静态资源注册器
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 访问 /index.html 映射到web根目录下index.html
        registry.addResourceHandler("/index.html").addResourceLocations("/");
        // 访问 /assets/** 映射到 /assets/ 静态资源目录
        registry.addResourceHandler("/assets/**").addResourceLocations("/assets/");
        // 网站图标
        registry.addResourceHandler("/favicon.svg").addResourceLocations("/");
    }

    /**
     * 扩展消息转换器：替换默认Jackson转换器，复用RootConfig统一配置好的ObjectMapper
     * 解决：时间格式化、null字段、序列化规则全局统一
     * @param converters SpringMVC内置消息转换器列表
     */
    @Override
    public void extendMessageConverters(List<HttpMessageConverter<?>> converters) {
        // 移除框架自带的MappingJackson2HttpMessageConverter
        converters.removeIf(converter -> converter instanceof MappingJackson2HttpMessageConverter);
        // 添加使用我们自定义objectMapper的Jackson转换器
        converters.add(new MappingJackson2HttpMessageConverter(objectMapper));
    }
}
