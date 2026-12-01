package com.lab.cms.config;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 入口 HTML 禁止缓存。
 * <p>Vite 每次构建都会改变 assets 下文件名，而 index.html 仍引用旧哈希时，
 * 浏览器会请求到 404 的 JS，表现为“白屏”。这里只对 HTML 入口加 no-store，
 * 静态资源本身带哈希，仍可正常长期缓存。</p>
 */
public class NoCacheFilter implements Filter {

    @Override
    public void init(FilterConfig filterConfig) {
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (request instanceof HttpServletRequest && response instanceof HttpServletResponse) {
            HttpServletRequest req = (HttpServletRequest) request;
            HttpServletResponse resp = (HttpServletResponse) response;
            String uri = req.getRequestURI();
            boolean isEntry = "/".equals(uri) || uri.endsWith("/index.html")
                    || uri.endsWith("/favicon.ico");
            if (isEntry) {
                resp.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
                resp.setHeader("Pragma", "no-cache");
                resp.setDateHeader("Expires", 0);
            }
        }
        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
    }
}