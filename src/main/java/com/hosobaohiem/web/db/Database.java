package com.hosobaohiem.web.db;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.Map;
import org.sqlite.SQLiteConfig;

/**
 * Truy cap CSDL SQLite cua he thong (tuong duong Database.cs).
 * Ban C# la 1 partial class chia theo module; ban Java chia thanh nhieu class cung package:
 *   Database           : ket noi, khoi tao CSDL, ham dung chung
 *   DatabaseTaiKhoan   : dang nhap / dang ky tai khoan
 *   DatabaseNhatKy     : nhat ky he thong
 *   DatabaseCaiDat     : cai dat (doi mat khau...)
 * Cac module tiep theo se them DatabaseXxx rieng theo cung khuon mau.
 */
public final class Database {

    private Database() {
    }

    private static String duongDanDb;
    private static final Object INIT_LOCK = new Object();
    private static boolean initialized;
    private static final DateTimeFormatter NGAY_GIO = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** Thu muc chay ung dung (tuong duong AppContext.BaseDirectory). */
    public static Path thuMucUngDung() {
        return Paths.get(System.getProperty("hosobaohiem.dataDir", System.getProperty("user.dir")));
    }

    public static synchronized String duongDanDb() {
        if (duongDanDb == null) {
            Path thuMucData = thuMucUngDung().resolve("Data");
            try {
                Files.createDirectories(thuMucData);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            duongDanDb = thuMucData.resolve("HoSoYeuCau.db").toString();
        }
        return duongDanDb;
    }

    /** Mo ket noi moi (giong new SqliteConnection(ChuoiKetNoi)). Bat khoa ngoai nhu Microsoft.Data.Sqlite. */
    static Connection moKetNoi() throws SQLException {
        SQLiteConfig cfg = new SQLiteConfig();
        cfg.enforceForeignKeys(true);
        cfg.setBusyTimeout(30000);
        return DriverManager.getConnection("jdbc:sqlite:" + duongDanDb(), cfg.toProperties());
    }

    /** Khoi tao toan bo CSDL: tao file .db (neu chua co), tao bang cua tung module, seed du lieu mau. */
    public static void khoiTao() throws Exception {
        synchronized (INIT_LOCK) {
            if (initialized) {
                return;
            }
            try (Connection conn = moKetNoi()) {
                // Thu tu giong ban C# (Database.KhoiTao).
                DatabaseKhachHang.khoiTaoKhachHang(conn);
                DatabaseHoSoYeuCau.khoiTaoHoSo(conn);
                DatabaseHoSoYeuCauDacs.khoiTaoHoSoDacs(conn);
                DatabaseTaiKhoan.khoiTaoTaiKhoan(conn);
                DatabaseLead.khoiTaoLead(conn);
                DatabaseSanPham.khoiTaoSanPham(conn);
                DatabaseLichHen.khoiTaoLichHen(conn);
                DatabaseFNA.khoiTaoFNA(conn);
                DatabaseBaoGia.khoiTaoBaoGia(conn);
                DatabaseHopDong.khoiTaoHopDong(conn);
                DatabaseNhatKy.khoiTaoNhatKy(conn);
                DatabaseQuyenTruyCap.khoiTaoQuyenTruyCap(conn);
                DatabasePhanHoi.khoiTaoPhanHoi(conn);
                DatabaseDichVuSauBanHang.khoiTaoDichVuSauBanHang(conn);
                DatabaseCaiDat.khoiTaoCauHinhHeThong(conn);

                long soTaiKhoan = ((Number) thucThiScalar(conn, "SELECT COUNT(*) FROM TaiKhoan;")).longValue();
                if (soTaiKhoan == 0) {
                    DatabaseTaiKhoan.taoTaiKhoanNoiBo(conn, "admin", "admin123", "Quản trị viên", "Quản trị viên");
                }
            }
            initialized = true;
        }
    }

    // ===================== HAM DUNG CHUNG (helper cho moi module) =====================

    static String getStr(Map<String, Object> d, String key) {
        Object v = d.get(key);
        return (d.containsKey(key) && v != null) ? v.toString() : "";
    }

    static long getLong(Map<String, Object> d, String key) {
        Object v = d.get(key);
        if (v != null) {
            try {
                return Long.parseLong(v.toString());
            } catch (NumberFormatException e) {
                return 0;
            }
        }
        return 0;
    }

    static void thucThi(Connection conn, String sql) throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.execute(sql);
        }
    }

    static Object thucThiScalar(Connection conn, String sql) throws SQLException {
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getObject(1) : null;
        }
    }

    /** Them 1 cot vao bang neu chua ton tai (migration nhe). */
    static void themCotNeuChua(Connection conn, String tenBang, String tenCot, String kieuDuLieu) throws SQLException {
        boolean daCoCot = false;
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery("PRAGMA table_info(" + tenBang + ");")) {
            while (rs.next()) {
                if (tenCot.equalsIgnoreCase(rs.getString("name"))) {
                    daCoCot = true;
                    break;
                }
            }
        }
        if (!daCoCot) {
            thucThi(conn, "ALTER TABLE " + tenBang + " ADD COLUMN " + tenCot + " " + kieuDuLieu + ";");
        }
    }

    /** Chuoi ngay gio hien tai dang yyyy-MM-dd HH:mm:ss (giong DateTime.Now.ToString(...)). */
    static String ngayGioHienTai() {
        return LocalDateTime.now().format(NGAY_GIO);
    }

    /** Bam mat khau bang SHA-256, ket qua hex chu thuong (giu nguyen de dung chung CSDL cu). */
    static String bamMatKhau(String matKhau) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(matKhau.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
