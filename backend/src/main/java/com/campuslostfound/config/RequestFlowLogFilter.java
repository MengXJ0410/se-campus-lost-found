package com.campuslostfound.config;

import com.campuslostfound.security.AuthUser;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 后端接口数据流日志：记录 /api/** 请求的进入、响应状态、耗时与当前登录用户，
 * 配合 MyBatis DEBUG 日志可在独立监控终端中实时观察前后端数据交互。
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class RequestFlowLogFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger("com.campuslostfound.flow");

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return uri == null || !uri.startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        long start = System.currentTimeMillis();
        String method = request.getMethod();
        String uri = request.getRequestURI();
        String query = request.getQueryString();
        String path = query == null ? uri : uri + "?" + query;
        log.info("[数据流] --> {} {} | user={}", method, path, currentUser());
        int status = 500;
        try {
            filterChain.doFilter(request, response);
            status = response.getStatus();
        } finally {
            long cost = System.currentTimeMillis() - start;
            log.info("[数据流] <-- {} {} | status={} cost={}ms user={}", method, uri, status, cost, currentUser());
        }
    }

    private String currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return "anonymous";
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof AuthUser user) {
            return user.username() + "(#" + user.id() + "," + user.role() + ")";
        }
        return "anonymous";
    }
}
