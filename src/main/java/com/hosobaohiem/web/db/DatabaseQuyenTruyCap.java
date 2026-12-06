package com.hosobaohiem.web.db;

import com.hosobaohiem.web.infrastructure.ErrorMessages;
import com.hosobaohiem.web.infrastructure.JsonHelper;
import com.hosobaohiem.web.infrastructure.PhienDangNhap;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Module 13.3 SYSTEM ADMINISTRATION - Permission Management (tuong duong Database.QuyenTruyCap.cs).
 * Luu trong DB viec "trang nao bi an voi vai tro nao" de Quan tri vien tu cau hinh qua giao dien
 * (Cai dat > Phan quyen). Quan tri vien luon co toan quyen, khong xuat hien trong ma tran.
 */
public final class DatabaseQuyenTruyCap {

    private DatabaseQuyenTruyCap() {
    }

    /** Cap (ten trang, nhan hien thi) - thay cho tuple (string Trang, string Nhan) cua C#. */
    public record TrangQuyen(String trang, String nhan) {
    }

    // Danh sach trang co the phan quyen + ten hien thi. Phai khop voi href trong sidebar-nav.js
    // (tru trangchu.html va caidat.html - luon cho phep moi vai tro de tranh tu khoa het loi vao).
    public static final TrangQuyen[] DANH_SACH_TRANG_CO_THE_AN_QUYEN = {
            new TrangQuyen("leads.html", "Leads"),
            new TrangQuyen("khachhang.html", "Khách hàng"),
            new TrangQuyen("lichhen.html", "Lịch hẹn"),
            new TrangQuyen("fna.html", "Nhu cầu tài chính"),
            new TrangQuyen("sanpham.html", "Sản phẩm"),
            new TrangQuyen("baogia.html", "Báo giá"),
            new TrangQuyen("index.html", "Hồ sơ yêu cầu"),
            new TrangQuyen("hosoxuly.html", "Xử lý hồ sơ"),
            new TrangQuyen("hopdong.html", "Hợp đồng"),
            new TrangQuyen("dichvusaubanhang.html", "Dịch vụ sau bán hàng"),
            new TrangQuyen("baocao.html", "Báo cáo"),
            new TrangQuyen("nhatky.html", "Nhật ký hệ thống"),
    };

    // Vai tro co the bi gioi han quyen (Quan tri vien luon full quyen, khong dua vao day).
    public static final String[] DANH_SACH_VAI_TRO_CO_THE_AN_QUYEN = {"Tư vấn viên", "Quản lý"};

    public static void khoiTaoQuyenTruyCap(Connection conn) throws Exception {
        Database.thucThi(conn, """
                CREATE TABLE IF NOT EXISTS QuyenTrangByRole (
                    VaiTro TEXT NOT NULL,
                    TrangHtml TEXT NOT NULL,
                    ChoPhep INTEGER NOT NULL DEFAULT 1,
                    PRIMARY KEY (VaiTro, TrangHtml)
                );""");

        // Seed lan dau: giu dung hanh vi cu dang chay (menuBiAnTheoVaiTro trong sidebar-nav.js)
        // de nang cap khong lam thay doi phan quyen hien co cua nguoi dung.
        try (Cmd cmd = new Cmd(conn, "SELECT COUNT(*) FROM QuyenTrangByRole;")) {
            long soDong = cmd.scalarLong();
            if (soDong == 0) {
                Set<String> anMacDinh = new HashSet<>(Arrays.asList("hopdong.html", "baocao.html", "hosoxuly.html", "nhatky.html"));
                for (TrangQuyen t : DANH_SACH_TRANG_CO_THE_AN_QUYEN) {
                    boolean choPhepTuVanVien = !anMacDinh.contains(t.trang());
                    ganQuyenNoiBo(conn, "Tư vấn viên", t.trang(), choPhepTuVanVien);
                    ganQuyenNoiBo(conn, "Quản lý", t.trang(), !t.trang().equals("nhatky.html"));
                }
            }
        }
    }

    static void ganQuyenNoiBo(Connection conn, String vaiTro, String trang, boolean choPhep) throws Exception {
        try (Cmd cmd = new Cmd(conn, """
                INSERT OR REPLACE INTO QuyenTrangByRole (VaiTro, TrangHtml, ChoPhep) VALUES (@vt, @tr, @cp);""")) {
            cmd.set("@vt", vaiTro);
            cmd.set("@tr", trang);
            cmd.set("@cp", choPhep ? 1 : 0);
            cmd.exec();
        }
    }

    /** Cap nhat (them/ghi de) quyen cua 1 vai tro voi 1 trang cu the. */
    public static boolean capNhatQuyenTrang(String vaiTro, String trangHtml, boolean choPhep, Out<String> loi) {
        try {
            try (Connection conn = Database.moKetNoi()) {
                ganQuyenNoiBo(conn, vaiTro, trangHtml, choPhep);
            }
            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Phân quyền", "Cập nhật",
                    vaiTro + ":" + trangHtml,
                    (choPhep ? "Cấp" : "Thu hồi") + " quyền truy cập trang \"" + trangHtml + "\" cho vai trò \"" + vaiTro + "\".");
            return true;
        } catch (Exception ex) {
            loi.value = ErrorMessages.friendly(ex, "CapNhatQuyenTrang");
            return false;
        }
    }

    /** Lay toan bo ma tran quyen (vai tro x trang) de ve giao dien Cai dat > Phan quyen. */
    public static List<Map<String, Object>> layMaTranQuyen() throws Exception {
        Map<String, Boolean> bang = new HashMap<>();
        try (Connection conn = Database.moKetNoi();
             Cmd cmd = new Cmd(conn, "SELECT VaiTro, TrangHtml, ChoPhep FROM QuyenTrangByRole;");
             Rows reader = cmd.query()) {
            while (reader.read()) {
                bang.put(reader.str("VaiTro") + "\u0001" + reader.str("TrangHtml"), reader.integer("ChoPhep") != 0);
            }
        }

        List<Map<String, Object>> ketQua = new ArrayList<>();
        for (TrangQuyen t : DANH_SACH_TRANG_CO_THE_AN_QUYEN) {
            Map<String, Object> dong = JsonHelper.obj("trang", t.trang(), "nhan", t.nhan());
            for (String vaiTro : DANH_SACH_VAI_TRO_CO_THE_AN_QUYEN) {
                Boolean cp = bang.get(vaiTro + "\u0001" + t.trang());
                dong.put(vaiTro, cp != null ? cp : true);
            }
            ketQua.add(dong);
        }
        return ketQua;
    }

    /** Danh sach trang bi an (ChoPhep=0) voi 1 vai tro - dung de loc menu phia client. */
    public static List<String> layTrangBiAnTheoVaiTro(String vaiTro) throws Exception {
        List<String> ketQua = new ArrayList<>();
        if ("Quản trị viên".equals(vaiTro)) {
            return ketQua; // Admin luon full quyen.
        }

        try (Connection conn = Database.moKetNoi();
             Cmd cmd = new Cmd(conn, "SELECT TrangHtml FROM QuyenTrangByRole WHERE VaiTro=@vt AND ChoPhep=0;")) {
            cmd.set("@vt", vaiTro);
            try (Rows reader = cmd.query()) {
                while (reader.read()) {
                    ketQua.add(reader.str("TrangHtml"));
                }
            }
        }
        return ketQua;
    }
}
