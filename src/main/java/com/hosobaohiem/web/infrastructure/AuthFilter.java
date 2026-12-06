package com.hosobaohiem.web.infrastructure;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Tuong duong cac middleware trong Program.cs + SessionMiddleware:
 *  - Bat buoc dang nhap truoc khi mo bat ky trang HTML nao (tru dangnhap/dangky/tracuu).
 *  - Dang nhap roi thi vao dangnhap.html se chuyen ve index.html.
 *  - Nap thong tin nguoi dung (PhienDangNhap) cho cac request /api/ va xoa khi xong request.
 */
@Component
public class AuthFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        if (path == null || path.isEmpty()) {
            path = "/";
        }
        String fileName = path.substring(path.lastIndexOf('/') + 1);
        String pathThuong = path.toLowerCase(Locale.ROOT);

        boolean isPublicPage = fileName.equalsIgnoreCase("dangnhap.html")
                || fileName.equalsIgnoreCase("dangky.html")
                || fileName.equalsIgnoreCase("tracuu.html");
        boolean isPageRequest = path.equals("/") || pathThuong.endsWith(".html");
        boolean authenticated = SessionContext.isAuthenticated(request);

        if (isPageRequest && !isPublicPage && !authenticated) {
            response.sendRedirect("/dangnhap.html");
            return;
        }

        if (isPublicPage && fileName.equalsIgnoreCase("dangnhap.html") && authenticated) {
            response.sendRedirect("/index.html");
            return;
        }

        // [Authorize] cua BridgeController va FileController (tru avatar): chua dang nhap thi tra 401 dang JSON (frontend hien thong bao).
        boolean avatarCongKhai = "GET".equalsIgnoreCase(request.getMethod()) && pathThuong.startsWith("/api/files/avatar/");
        if (!authenticated && (pathThuong.startsWith("/api/bridge") || (pathThuong.startsWith("/api/files") && !avatarCongKhai))) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getOutputStream().write(
                    "{\"message\":\"Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.\"}".getBytes(StandardCharsets.UTF_8));
            return;
        }

        try {
            if (pathThuong.startsWith("/api/")) {
                SessionContext.load(request);
            }
            chain.doFilter(request, response);
        } finally {
            PhienDangNhap.xoaPhien();
        }
    }
}
