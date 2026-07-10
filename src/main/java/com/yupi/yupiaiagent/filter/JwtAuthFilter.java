package com.yupi.yupiaiagent.filter;

import com.yupi.yupiaiagent.util.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.UUID;

public class JwtAuthFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        String path = req.getRequestURI();

        // 完全公开：不需要任何认证
        if (path.startsWith("/api/user/register") || path.startsWith("/api/user/login")
                || path.startsWith("/api/health") || path.startsWith("/api/swagger")
                || path.startsWith("/api/v3/api-docs") || path.startsWith("/api/doc.html")) {
            chain.doFilter(request, response);
            return;
        }

        // 游客可访问：chat 端点允许无 token 访问（后端限制次数）
        boolean isGuestPath = path.startsWith("/api/ai/love_app/chat/") || path.startsWith("/api/ai/manus/chat");

        String authHeader = req.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            try {
                String token = authHeader.substring(7);
                Claims claims = JwtUtil.parseToken(token);
                req.setAttribute("userId", Long.parseLong(claims.getSubject()));
                req.setAttribute("username", claims.get("username", String.class));
                chain.doFilter(request, response);
                return;
            } catch (ExpiredJwtException e) {
                res.setStatus(401);
                res.setContentType("application/json;charset=UTF-8");
                res.getWriter().write("{\"error\":\"登录已过期，请重新登录\"}");
                return;
            } catch (Exception e) {
                res.setStatus(401);
                res.setContentType("application/json;charset=UTF-8");
                res.getWriter().write("{\"error\":\"Token 无效\"}");
                return;
            }
        }

        // 无 token：游客路径放行，非游客路径返回 401
        if (isGuestPath) {
            String guestId = req.getHeader("X-Guest-Id");
            if (guestId == null || guestId.isBlank()) {
                guestId = UUID.randomUUID().toString();
            }
            req.setAttribute("guestId", guestId);
            chain.doFilter(request, response);
            return;
        }

        res.setStatus(401);
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write("{\"error\":\"请先登录\"}");
    }
}