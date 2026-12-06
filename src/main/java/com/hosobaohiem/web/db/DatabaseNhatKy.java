package com.hosobaohiem.web.db;

import com.hosobaohiem.web.infrastructure.PhienDangNhap;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Module 13.4 SYSTEM ADMINISTRATION - Audit Log (tuong duong Database.NhatKy.cs):
 * ghi lai cac thao tac quan trong tren toan he thong de quan tri vien tra soat khi can.
 */
public final class DatabaseNhatKy {

    private DatabaseNhatKy() {
    }

    public static void khoiTaoNhatKy(Connection conn) throws SQLException {
        Database.thucThi(conn, """
                CREATE TABLE IF NOT EXISTS NhatKyHeThong (
                    Id INTEGER PRIMARY KEY AUTOINCREMENT,
                    ThoiGian TEXT,
                    NguoiThucHien TEXT,
                    VaiTro TEXT,
                    ModuleNv TEXT,
                    HanhDong TEXT,
                    DoiTuong TEXT,
                    ChiTiet TEXT
                );""");

        Database.thucThi(conn, "CREATE INDEX IF NOT EXISTS idx_nhatky_thoigian ON NhatKyHeThong(ThoiGian);");
        Database.thucThi(conn, "CREATE INDEX IF NOT EXISTS idx_nhatky_module ON NhatKyHeThong(ModuleNv);");
    }

    /**
     * Ghi 1 dong nhat ky he thong. Khong nem exception ra ngoai de khong lam hong nghiep vu chinh
     * neu ghi log loi.
     */
    public static void ghiNhatKy(String nguoiThucHien, String vaiTro, String moduleNv, String hanhDong, String doiTuong, String chiTiet) {
        try (Connection conn = Database.moKetNoi();
             PreparedStatement ps = conn.prepareStatement("""
                     INSERT INTO NhatKyHeThong (ThoiGian, NguoiThucHien, VaiTro, ModuleNv, HanhDong, DoiTuong, ChiTiet)
                     VALUES (?, ?, ?, ?, ?, ?, ?);""")) {
            ps.setString(1, Database.ngayGioHienTai());
            ps.setString(2, (nguoiThucHien == null || nguoiThucHien.isEmpty()) ? "Hệ thống" : nguoiThucHien);
            ps.setString(3, vaiTro == null ? "" : vaiTro);
            ps.setString(4, moduleNv == null ? "" : moduleNv);
            ps.setString(5, hanhDong == null ? "" : hanhDong);
            ps.setString(6, doiTuong == null ? "" : doiTuong);
            ps.setString(7, chiTiet == null ? "" : chiTiet);
            ps.executeUpdate();
        } catch (Exception e) {
            // Co tinh nuot loi: ghi nhat ky la tac vu phu, khong duoc phep lam gay luong chinh.
        }
    }

    /** Tien ich: ghi nhat ky dung thong tin nguoi dung dang dang nhap (PhienDangNhap). */
    public static void ghiNhatKyPhienHienTai(String moduleNv, String hanhDong, String doiTuong, String chiTiet) {
        ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), moduleNv, hanhDong, doiTuong, chiTiet);
    }

    /**
     * Tra cuu nhat ky he thong: loc theo tu khoa (nguoi thuc hien/doi tuong/chi tiet), module nghiep vu
     * va khoang ngay (rong = khong loc). Moi nhat len dau.
     */
    public static List<Map<String, Object>> timNhatKy(String tuKhoa, String moduleNv, String tuNgay, String denNgay) throws SQLException {
        List<Map<String, Object>> ketQua = new ArrayList<>();
        String kw = tuKhoa == null ? "" : tuKhoa;
        String like = "%" + kw + "%";
        String mo = moduleNv == null ? "" : moduleNv;
        String tu = tuNgay == null ? "" : tuNgay;
        String den = denNgay == null ? "" : denNgay;

        String sql = """
                SELECT Id, ThoiGian, NguoiThucHien, VaiTro, ModuleNv, HanhDong, DoiTuong, ChiTiet
                FROM NhatKyHeThong
                WHERE (? = '' OR NguoiThucHien LIKE ? OR DoiTuong LIKE ? OR ChiTiet LIKE ?)
                  AND (? = '' OR ModuleNv = ?)
                  AND (? = '' OR substr(ThoiGian,1,10) >= ?)
                  AND (? = '' OR substr(ThoiGian,1,10) <= ?)
                ORDER BY Id DESC
                LIMIT 500;""";

        try (Connection conn = Database.moKetNoi(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kw);
            ps.setString(2, like);
            ps.setString(3, like);
            ps.setString(4, like);
            ps.setString(5, mo);
            ps.setString(6, mo);
            ps.setString(7, tu);
            ps.setString(8, tu);
            ps.setString(9, den);
            ps.setString(10, den);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> d = new LinkedHashMap<>();
                    d.put("id", rs.getLong("Id"));
                    d.put("thoigian", nz(rs.getString("ThoiGian")));
                    d.put("nguoithuchien", nz(rs.getString("NguoiThucHien")));
                    d.put("vaitro", nz(rs.getString("VaiTro")));
                    d.put("module", nz(rs.getString("ModuleNv")));
                    d.put("hanhdong", nz(rs.getString("HanhDong")));
                    d.put("doituong", nz(rs.getString("DoiTuong")));
                    d.put("chitiet", nz(rs.getString("ChiTiet")));
                    ketQua.add(d);
                }
            }
        }
        return ketQua;
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    /** Danh sach ten module dung cho combobox loc o trang Nhat ky. */
    public static final String[] DANH_SACH_MODULE_NHAT_KY = {
            "Tài khoản", "Lead", "Khách hàng", "Lịch hẹn", "FNA", "Sản phẩm",
            "Báo giá", "Hồ sơ yêu cầu", "Hợp đồng", "Cài đặt"
    };
}
