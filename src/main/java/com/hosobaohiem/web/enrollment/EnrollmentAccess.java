package com.hosobaohiem.web.enrollment;

import com.hosobaohiem.web.infrastructure.*;
import jakarta.servlet.http.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.*;

@Component
public class EnrollmentAccess implements HandlerInterceptor {
  static final String CSRF = "ENROLLMENT_CSRF";

  static String actor() {
    return PhienDangNhap.getTenDangNhap();
  }

  static boolean isAdmin() {
    return "Quản trị viên".equals(PhienDangNhap.getVaiTro());
  }

  @Override
  public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
    if (!SessionContext.isAuthenticated(req) || PhienDangNhap.getId() <= 0)
      throw new EnrollmentException(
          HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Vui lòng đăng nhập lại.");
    if (!Set.of("Quản trị viên", "Quản lý", "Tư vấn viên").contains(PhienDangNhap.getVaiTro()))
      throw new EnrollmentException(
          HttpStatus.FORBIDDEN, "FORBIDDEN", "Vai trò không được phép lập yêu cầu bảo hiểm.");
    if (!Set.of("GET", "HEAD", "OPTIONS").contains(req.getMethod())) {
      Object expected = req.getSession().getAttribute(CSRF);
      String provided = req.getHeader("X-CSRF-Token");
      if (expected == null
          || provided == null
          || !MessageDigest.isEqual(
              expected.toString().getBytes(StandardCharsets.UTF_8),
              provided.getBytes(StandardCharsets.UTF_8)))
        throw new EnrollmentException(
            HttpStatus.FORBIDDEN,
            "CSRF_INVALID",
            "Mã phiên không hợp lệ. Tải lại trang trước khi gửi.");
    }
    return true;
  }

  @Configuration
  public static class Config implements WebMvcConfigurer {
    private final EnrollmentAccess access;

    public Config(EnrollmentAccess access) {
      this.access = access;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
      registry.addInterceptor(access).addPathPatterns("/api/enrollment/**");
    }
  }
}
