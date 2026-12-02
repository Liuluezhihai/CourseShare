package com.courseshare.common.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * 请求ID过滤器
 * 给每一次HTTP请求分配唯一 requestId，用于链路追踪、日志检索
 * 配合 MDC 把 requestId 自动打印到所有日志行，同时返回给前端 X-Request-Id 响应头
 */
@Component("requestIdFilter")
public class RequestIdFilter extends OncePerRequestFilter {

    // 校验上游传入的 X-Request-Id 是否合法：字母、数字、下划线、短横线，长度8~64
    private static final Pattern VALID_ID = Pattern.compile("[A-Za-z0-9_-]{8,64}");

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        // 优先读取请求头里上游传过来的 X-Request-Id（微服务链路透传用）
        String provided = request.getHeader("X-Request-Id");
        // 如果上游给的ID格式合法，就复用；否则自己生成一个
        String requestId = provided != null && VALID_ID.matcher(provided).matches()
                ? provided
                : UUID.randomUUID().toString().replace("-", "");

        // 放到request域，Controller/Service里可以随时拿：request.getAttribute("requestId")
        request.setAttribute("requestId", requestId);
        // 写回响应头，前端拿到这个id，出问题时可以直接给后端，方便查日志
        response.setHeader("X-Request-Id", requestId);
        // MDC：日志框架的上下文，logback/log4j2 配置 %X{requestId} 就能自动打印
        MDC.put("requestId", requestId);

        try {
            // 放行，继续走后面的过滤器、Controller、业务逻辑
            filterChain.doFilter(request, response);
        } finally {
            // 【必须清理】MDC是线程绑定的，线程池会复用线程，不清除会串到下一个请求！
            MDC.remove("requestId");
        }
    }
}
