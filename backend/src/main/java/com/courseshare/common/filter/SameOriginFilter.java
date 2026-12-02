package com.courseshare.common.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.URI;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 同源校验过滤器（简易防CSRF、限制跨站POST/PUT/DELETE等写请求）
 * 只拦截非GET/HEAD/OPTIONS的写请求，校验请求Origin，拒绝陌生站点发起的跨站提交
 */
@Component("sameOriginFilter")
public class SameOriginFilter extends OncePerRequestFilter {

    // 配置文件里配置允许的跨域来源，security.allowed-origins=http://localhost:5173,https://xxx.com
    private final Set<String> allowedOrigins;

    public SameOriginFilter(@Value("${security.allowed-origins:}") String configuredOrigins) {
        this.allowedOrigins = Arrays.stream(configuredOrigins.split(","))
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * shouldNotFilter：哪些请求直接跳过这个过滤器，不做校验
     * GET、HEAD、OPTIONS 直接放行
     * GET/HEAD一般是只读请求，风险低；OPTIONS是浏览器预检请求
     */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return "GET".equalsIgnoreCase(request.getMethod())
                || "HEAD".equalsIgnoreCase(request.getMethod())
                || "OPTIONS".equalsIgnoreCase(request.getMethod());
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        // 读取 Origin 请求头：浏览器发起跨站请求时会带上这个头，代表请求来自哪个网站
        String origin = request.getHeader("Origin");
        // 没有Origin，或者Origin合法，直接放行
        if (origin == null || origin.isBlank() || isAllowed(origin, request)) {
            filterChain.doFilter(request, response);
            return;
        }
        // Origin不合法：返回403，拒绝跨站请求
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":\"FORBIDDEN\",\"message\":\"跨站请求被拒绝\",\"data\":null}");
    }

    /**
     * 判断Origin是否合法：两种情况算通过
     * 1. 在配置的允许列表 allowedOrigins 里面（前端SPA站点，允许跨域）
     * 2. 同源：协议、域名、端口 和后端服务本身一致（同站访问）
     */
    private boolean isAllowed(String originValue, HttpServletRequest request) {
        try {
            URI origin = URI.create(originValue);
            // 先判断是否在配置白名单
            if (allowedOrigins.contains(origin.getScheme() + "://" + origin.getAuthority())) {
                return true;
            }
            // 计算端口：http默认80，https默认443
            int defaultPort = "https".equalsIgnoreCase(request.getScheme()) ? 443 : 80;
            int actualPort = request.getServerPort();
            int originPort = origin.getPort() > 0 ? origin.getPort() : ("https".equals(origin.getScheme()) ? 443 : 80);
            int targetPort = actualPort > 0 ? actualPort : defaultPort;
            // 同源判断：协议相同、host相同、端口相同
            return origin.getScheme().equalsIgnoreCase(request.getScheme())
                    && origin.getHost().equalsIgnoreCase(request.getServerName())
                    && originPort == targetPort;
        } catch (IllegalArgumentException exception) {
            // Origin格式非法，直接拒绝
            return false;
        }
    }
}
