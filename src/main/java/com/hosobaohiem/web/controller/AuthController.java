package com.hosobaohiem.web.controller;

import com.hosobaohiem.web.db.Database;
import com.hosobaohiem.web.db.DatabaseCaiDat;
import com.hosobaohiem.web.db.DatabaseTaiKhoan;
import com.hosobaohiem.web.db.Out;
import com.hosobaohiem.web.infrastructure.JsonHelper;
import com.hosobaohiem.web.infrastructure.PhienDangNhap;
import com.hosobaohiem.web.infrastructure.SessionContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.util.Map;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Dang nhap / dang ky / doi mat khau / dang xuat (tuong duong AuthController.cs). */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    /** Trung voi server.servlet.session.cookie.name trong application.properties. */
    private static final String TEN_COOKIE = "HoSoBaoHiem.Auth";
    private static final int THOI_HAN_GIAY = 8 * 60 * 60;

    @PostMapping("/login")
    public ResponseEntity<Object> login(@RequestBody(required = false) LoginRequest req,
                                        HttpServletRequest request, HttpServletResponse response) throws Exception {
        if (req == null) {
            return ResponseEntity.badRequest().body(JsonHelper.obj("message", "Thiếu dữ liệu đăng nhập."));
        }
        Database.khoiTao();
        Map<String, Object> tk = DatabaseTaiKhoan.dangNhap(req.username, req.password);
        if (tk == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(JsonHelper.obj("message", "Sai tên đăng nhập hoặc mật khẩu."));
        }

        // Tao phien moi (tranh session fixation) va luu ten dang nhap da xac thuc.
        HttpSession cu = request.getSession(false);
        if (cu != null) {
            cu.invalidate();
        }
        HttpSession session = request.getSession(true);
        session.setAttribute(SessionContext.SESSION_USER, tk.get("tendangnhap").toString());
        session.setMaxInactiveInterval(THOI_HAN_GIAY);

        // IsPersistent = Remember: cookie ton tai 8 gio thay vi het khi dong trinh duyet.
        if (req.remember) {
            response.addHeader("Set-Cookie", TEN_COOKIE + "=" + session.getId()
                    + "; Max-Age=" + THOI_HAN_GIAY + "; Path=/; HttpOnly; SameSite=Lax");
        }

        PhienDangNhap.thietLap(
                ((Number) tk.get("id")).longValue(),
                tk.get("tendangnhap").toString(),
                String.valueOf(tk.get("hoten")),
                String.valueOf(tk.get("avatar")),
                String.valueOf(tk.get("mausac")),
                String.valueOf(tk.get("vaitro")));
        return ResponseEntity.ok(JsonHelper.obj("success", true, "user", tk));
    }

    @PostMapping("/register")
    public ResponseEntity<Object> register(@RequestBody(required = false) RegisterRequest req) throws Exception {
        if (req == null) {
            return ResponseEntity.badRequest().body(JsonHelper.obj("message", "Thiếu dữ liệu."));
        }
        if (!Objects.equals(req.password, req.confirmPassword)) {
            return ResponseEntity.ok(JsonHelper.obj("success", false, "message", "Mật khẩu xác nhận không khớp."));
        }
        Database.khoiTao();
        Out<String> loi = new Out<>();
        boolean ok = DatabaseTaiKhoan.dangKyTaiKhoan(req.username, req.password, req.fullName, loi);
        return ResponseEntity.ok(JsonHelper.obj("success", ok, "message", loi.value == null ? "" : loi.value));
    }

    @PostMapping("/change-password")
    public ResponseEntity<Object> changePassword(@RequestBody(required = false) ChangePasswordRequest req) throws Exception {
        if (req == null) {
            return ResponseEntity.badRequest().body(JsonHelper.obj("message", "Thiếu dữ liệu."));
        }
        Database.khoiTao();
        Out<String> loi = new Out<>();
        boolean ok = DatabaseCaiDat.doiMatKhau(req.username, req.currentPassword, req.newPassword, loi);
        return ResponseEntity.ok(JsonHelper.obj("success", ok, "message", loi.value == null ? "" : loi.value));
    }

    @PostMapping("/logout")
    public ResponseEntity<Object> logout(HttpServletRequest request) {
        if (!SessionContext.isAuthenticated(request)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(JsonHelper.obj("message", "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại."));
        }
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        PhienDangNhap.xoaPhien();
        return ResponseEntity.ok(JsonHelper.obj("success", true));
    }

    @GetMapping("/me")
    public ResponseEntity<Object> me(HttpServletRequest request) {
        SessionContext.load(request);
        if (!SessionContext.isAuthenticated(request)) {
            return ResponseEntity.ok(JsonHelper.obj("authenticated", false));
        }
        return ResponseEntity.ok(JsonHelper.obj(
                "authenticated", true,
                "id", PhienDangNhap.getId(),
                "tendangnhap", PhienDangNhap.getTenDangNhap(),
                "hoten", PhienDangNhap.getHoTen(),
                "avatar", PhienDangNhap.getAvatar(),
                "mausac", PhienDangNhap.getMauGiaoDien(),
                "vaitro", PhienDangNhap.getVaiTro()));
    }

    public static class LoginRequest {
        public String username;
        public String password;
        public boolean remember;
    }

    public static class RegisterRequest {
        public String username;
        public String password;
        public String confirmPassword;
        public String fullName;
    }

    public static class ChangePasswordRequest {
        public String username;
        public String currentPassword;
        public String newPassword;
    }
}
