package com.hosobaohiem.web.infrastructure;

import com.hosobaohiem.web.db.Database;
import com.hosobaohiem.web.db.DatabaseTaiKhoan;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.Map;

/** Tuong duong WebSessionContext.cs: doc phien dang nhap (HttpSession) va nap vao PhienDangNhap. */
public final class SessionContext {

    private SessionContext() {
    }

    /** Ten thuoc tinh trong HttpSession luu ten dang nhap cua nguoi da xac thuc. */
    public static final String SESSION_USER = "HSYC_USER";

    /** Ten dang nhap da xac thuc cua request, hoac null neu chua dang nhap. */
    public static String tenDangNhapDaXacThuc(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        Object o = session.getAttribute(SESSION_USER);
        return o == null ? null : o.toString();
    }

    public static boolean isAuthenticated(HttpServletRequest request) {
        return tenDangNhapDaXacThuc(request) != null;
    }

    public static void load(HttpServletRequest request) {
        try {
            Database.khoiTao();
            String name = tenDangNhapDaXacThuc(request);
            if (name == null || name.isBlank()) {
                PhienDangNhap.xoaPhien();
                return;
            }
            Map<String, Object> tk = DatabaseTaiKhoan.layTaiKhoanTheoTenDangNhap(name);
            if (tk == null) {
                PhienDangNhap.xoaPhien();
                return;
            }
            PhienDangNhap.thietLap(
                    ((Number) tk.get("id")).longValue(),
                    str(tk, "tendangnhap", ""),
                    str(tk, "hoten", ""),
                    str(tk, "avatar", ""),
                    str(tk, "mausac", "blue"),
                    str(tk, "vaitro", "Tư vấn viên"));
        } catch (Exception e) {
            PhienDangNhap.xoaPhien();
        }
    }

    private static String str(Map<String, Object> d, String key, String macDinh) {
        Object v = d.get(key);
        return v == null ? macDinh : v.toString();
    }
}
