package com.hosobaohiem.web.db;

import com.hosobaohiem.web.infrastructure.PhienDangNhap;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Dang nhap / dang ky tai khoan (tuong duong Database.TaiKhoan.cs). */
public final class DatabaseTaiKhoan {

    private DatabaseTaiKhoan() {
    }

    /** Danh sach vai tro hop le trong he thong, dung chung cho UI (combobox) va kiem tra du lieu. */
    public static final String[] DANH_SACH_VAI_TRO = {"Quản trị viên", "Quản lý", "Tư vấn viên"};

    private static final List<String> VAI_TRO_HOP_LE = Arrays.asList(DANH_SACH_VAI_TRO);

    /** Tao bang TaiKhoan + index lien quan. Goi tu Database.khoiTao(). */
    public static void khoiTaoTaiKhoan(Connection conn) throws SQLException {
        Database.thucThi(conn, """
                CREATE TABLE IF NOT EXISTS TaiKhoan (
                    Id INTEGER PRIMARY KEY AUTOINCREMENT,
                    TenDangNhap TEXT UNIQUE NOT NULL,
                    MatKhauHash TEXT NOT NULL,
                    HoTen TEXT,
                    NgayTao TEXT
                );""");

        Database.thucThi(conn, "CREATE UNIQUE INDEX IF NOT EXISTS idx_taikhoan_ten ON TaiKhoan(TenDangNhap);");

        // Migration: them cot Avatar / MauGiaoDien / VaiTro cho CSDL da tao tu truoc khi co tinh nang nay.
        Database.themCotNeuChua(conn, "TaiKhoan", "Avatar", "TEXT");
        Database.themCotNeuChua(conn, "TaiKhoan", "MauGiaoDien", "TEXT");
        Database.themCotNeuChua(conn, "TaiKhoan", "VaiTro", "TEXT");

        // Tai khoan cu (tao truoc khi co phan quyen) coi nhu Quan tri vien de khong ai bi khoa quyen dot ngot.
        Database.thucThi(conn, "UPDATE TaiKhoan SET VaiTro='Quản trị viên' WHERE VaiTro IS NULL OR VaiTro='';");
    }

    /** Lay thong tin tai khoan theo ten dang nhap cho website sau khi phien da xac thuc. */
    public static Map<String, Object> layTaiKhoanTheoTenDangNhap(String tenDangNhap) throws SQLException {
        tenDangNhap = tenDangNhap == null ? "" : tenDangNhap.trim();
        if (tenDangNhap.isEmpty()) {
            return null;
        }
        try (Connection conn = Database.moKetNoi();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT Id, TenDangNhap, HoTen, Avatar, MauGiaoDien, VaiTro FROM TaiKhoan WHERE TenDangNhap=?;")) {
            ps.setString(1, tenDangNhap);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                String hoTen = rs.getString("HoTen");
                String avatar = rs.getString("Avatar");
                String mauSac = rs.getString("MauGiaoDien");
                String vaiTro = rs.getString("VaiTro");
                Map<String, Object> d = new LinkedHashMap<>();
                d.put("id", rs.getLong("Id"));
                d.put("tendangnhap", rs.getString("TenDangNhap"));
                d.put("hoten", hoTen == null ? "" : hoTen);
                d.put("avatar", avatar == null ? "" : avatar);
                d.put("mausac", mauSac == null ? "blue" : mauSac);
                d.put("vaitro", vaiTro == null ? "Tư vấn viên" : vaiTro);
                return d;
            }
        }
    }

    /** Kiem tra ten dang nhap + mat khau. Tra ve thong tin tai khoan neu dung, null neu sai. */
    public static Map<String, Object> dangNhap(String tenDangNhap, String matKhau) throws SQLException {
        tenDangNhap = tenDangNhap == null ? "" : tenDangNhap.trim();
        if (tenDangNhap.isEmpty() || matKhau == null || matKhau.isEmpty()) {
            return null;
        }
        try (Connection conn = Database.moKetNoi();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT Id, TenDangNhap, MatKhauHash, HoTen, Avatar, MauGiaoDien, VaiTro FROM TaiKhoan WHERE TenDangNhap = ?;")) {
            ps.setString(1, tenDangNhap);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                String hashLuu = rs.getString("MatKhauHash");
                if (!Database.bamMatKhau(matKhau).equals(hashLuu)) {
                    return null;
                }
                String hoTen = rs.getString("HoTen");
                String avatar = rs.getString("Avatar");
                String mauSac = rs.getString("MauGiaoDien");
                String vaiTro = rs.getString("VaiTro");
                Map<String, Object> d = new LinkedHashMap<>();
                d.put("id", rs.getLong("Id"));
                d.put("tendangnhap", rs.getString("TenDangNhap"));
                d.put("hoten", hoTen == null ? "" : hoTen);
                d.put("avatar", avatar == null ? "" : avatar);
                d.put("mausac", (mauSac == null || mauSac.isEmpty()) ? "blue" : mauSac);
                d.put("vaitro", (vaiTro == null || vaiTro.isEmpty()) ? "Tư vấn viên" : vaiTro);
                return d;
            }
        }
    }

    /**
     * Dang ky tai khoan moi (man hinh dang ky cong khai - dangky.html).
     * Luon gan vai tro mac dinh thap nhat ("Tư vấn viên").
     */
    public static boolean dangKyTaiKhoan(String tenDangNhap, String matKhau, String hoTen, Out<String> thongBaoLoi) throws SQLException {
        return themTaiKhoanVoiVaiTro(tenDangNhap, matKhau, hoTen, "Tư vấn viên", thongBaoLoi);
    }

    /** Them tai khoan moi voi vai tro chi dinh (dung boi quan tri vien trong trang Cai dat). */
    public static boolean themTaiKhoanVoiVaiTro(String tenDangNhap, String matKhau, String hoTen, String vaiTro, Out<String> thongBaoLoi) throws SQLException {
        tenDangNhap = tenDangNhap == null ? "" : tenDangNhap.trim();
        hoTen = hoTen == null ? "" : hoTen.trim();

        if (tenDangNhap.length() < 3) {
            thongBaoLoi.value = "Tên đăng nhập phải có ít nhất 3 ký tự.";
            return false;
        }
        if (matKhau == null || matKhau.isEmpty() || matKhau.length() < 6) {
            thongBaoLoi.value = "Mật khẩu phải có ít nhất 6 ký tự.";
            return false;
        }
        if (!VAI_TRO_HOP_LE.contains(vaiTro)) {
            vaiTro = "Tư vấn viên";
        }

        try (Connection conn = Database.moKetNoi()) {
            try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM TaiKhoan WHERE TenDangNhap = ?;")) {
                ps.setString(1, tenDangNhap);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    if (rs.getLong(1) > 0) {
                        thongBaoLoi.value = "Tên đăng nhập đã tồn tại. Vui lòng chọn tên khác.";
                        return false;
                    }
                }
            }
            taoTaiKhoanNoiBo(conn, tenDangNhap, matKhau, hoTen, vaiTro);
        }

        thongBaoLoi.value = "";
        DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Tài khoản", "Thêm mới",
                "TaiKhoan:" + tenDangNhap,
                "Tạo tài khoản \"" + tenDangNhap + "\" (" + hoTen + "), vai trò \"" + vaiTro + "\".");
        return true;
    }

    /** Doi vai tro cua 1 tai khoan (Quan tri vien / Quan ly / Tu van vien). */
    public static boolean capNhatVaiTroTaiKhoan(long id, String vaiTro, Out<String> loi) throws SQLException {
        if (!VAI_TRO_HOP_LE.contains(vaiTro)) {
            loi.value = "Vai trò không hợp lệ.";
            return false;
        }

        try (Connection conn = Database.moKetNoi()) {
            // Chan ha quyen/doi vai tro cua quan tri vien cuoi cung de tranh khoa quyen quan ly he thong.
            if (!"Quản trị viên".equals(vaiTro)) {
                long soAdminConLai = ((Number) Database.thucThiScalar(conn,
                        "SELECT COUNT(*) FROM TaiKhoan WHERE VaiTro='Quản trị viên' AND Id != " + id + ";")).longValue();
                long laAdminHienTai = ((Number) Database.thucThiScalar(conn,
                        "SELECT COUNT(*) FROM TaiKhoan WHERE Id=" + id + " AND VaiTro='Quản trị viên';")).longValue();
                if (laAdminHienTai > 0 && soAdminConLai == 0) {
                    loi.value = "Không thể đổi: hệ thống cần giữ lại ít nhất 1 Quản trị viên.";
                    return false;
                }
            }

            try (PreparedStatement ps = conn.prepareStatement("UPDATE TaiKhoan SET VaiTro=? WHERE Id=?;")) {
                ps.setString(1, vaiTro);
                ps.setLong(2, id);
                int soDong = ps.executeUpdate();
                if (soDong == 0) {
                    loi.value = "Không tìm thấy tài khoản cần đổi vai trò.";
                    return false;
                }
            }
        }

        loi.value = "";
        DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Tài khoản", "Đổi vai trò",
                "TaiKhoan#" + id, "Đổi vai trò tài khoản sang \"" + vaiTro + "\".");
        return true;
    }

    static void taoTaiKhoanNoiBo(Connection conn, String tenDangNhap, String matKhau, String hoTen, String vaiTro) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO TaiKhoan (TenDangNhap, MatKhauHash, HoTen, NgayTao, VaiTro) VALUES (?,?,?,?,?);")) {
            ps.setString(1, tenDangNhap);
            ps.setString(2, Database.bamMatKhau(matKhau));
            ps.setString(3, hoTen);
            ps.setString(4, Database.ngayGioHienTai());
            ps.setString(5, vaiTro == null ? "Quản trị viên" : vaiTro);
            ps.executeUpdate();
        }
    }
}
