package com.hosobaohiem.web.db;

import static com.hosobaohiem.web.infrastructure.Cs.*;
import com.hosobaohiem.web.infrastructure.*;
import com.hosobaohiem.web.db.*;
import java.sql.Connection;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

public final class DatabaseFNA {

        // Tạo bảng NhuCauTaiChinh (FNA) và index liên quan. Gọi từ KhoiTao() trong Database.cs.
        public static void khoiTaoFNA(Connection conn) throws Exception {
            Database.thucThi(conn, """

                CREATE TABLE IF NOT EXISTS NhuCauTaiChinh (
                    Id INTEGER PRIMARY KEY AUTOINCREMENT,
                    MaFNA TEXT UNIQUE,
                    TenKhachHang TEXT NOT NULL,
                    SdtKhachHang TEXT,
                    KhachHangId INTEGER,
                    ThuNhapHangThang TEXT,
                    ChiTieuHangThang TEXT,
                    SoNguoiPhuThuoc TEXT,
                    SoNamBaoVeMongMuon TEXT,
                    NoHienCo TEXT,
                    TaiSanTichLuy TEXT,
                    BaoHiemHienCo TEXT,
                    MucTieuTaiChinh TEXT,
                    SoTienDeXuat TEXT,
                    GhiChu TEXT,
                    NguoiPhuTrach TEXT,
                    NgayTao TEXT,
                    NgayCapNhat TEXT
                );""");

            Database.thucThi(conn, "CREATE INDEX IF NOT EXISTS idx_fna_mafna ON NhuCauTaiChinh(MaFNA);");
            Database.thucThi(conn, "CREATE INDEX IF NOT EXISTS idx_fna_khachhangid ON NhuCauTaiChinh(KhachHangId);");
        }


        // Mục tiêu tài chính chuẩn hoá dùng chung cho UI (combobox, filter...)
        public static final String[] DanhSachMucTieuTaiChinh = new String[] {"Bảo vệ thu nhập gia đình", "Giáo dục con cái", "Hưu trí", "Tích lũy tài sản", "Khác"};


        // 
        // Tính số tiền bảo hiểm nên đề xuất theo phương pháp needs-based đơn giản:
        // (Thu nhập năm x số năm cần bảo vệ) + Nợ hiện có - Tài sản tích lũy - Bảo hiểm hiện có.
        // Không cho ra số âm (tối thiểu 0).
        // 
        public static BigDecimal tinhSoTienDeXuat(BigDecimal thuNhapHangThang, BigDecimal soNamBaoVe, BigDecimal noHienCo, BigDecimal taiSanTichLuy, BigDecimal baoHiemHienCo) throws Exception {
            BigDecimal ketQua = thuNhapHangThang.multiply(new BigDecimal(12)).multiply(soNamBaoVe).add(noHienCo).subtract(taiSanTichLuy).subtract(baoHiemHienCo);
            return ketQua.signum() < 0 ? BigDecimal.ZERO : ketQua;
        }


        static BigDecimal chuoiSangSoThuc(String s) throws Exception {
            if (isNullOrWhiteSpace(s)) return BigDecimal.ZERO;
            // Cho phép người dùng gõ có dấu phẩy phân cách hàng nghìn (vd 15.000.000)
            String sach = s.replace(".", "").replace(",", "").strip();
            try {
                return new BigDecimal(sach);
            } catch (NumberFormatException e) {
                return BigDecimal.ZERO;
            }
        }


        // Tạo mới 1 bản ghi FNA, tự tính số tiền đề xuất. Trả về mã FNA vừa sinh, null nếu lỗi (xem loi).
        public static String taoFNAMoi(String tenKhachHang, String sdtKhachHang, long khachHangId, String thuNhapHangThang, String chiTieuHangThang, String soNguoiPhuThuoc, String soNamBaoVeMongMuon, String noHienCo, String taiSanTichLuy, String baoHiemHienCo, String mucTieuTaiChinh, String ghiChu, String nguoiPhuTrach, Out<String> loi) throws Exception {
            tenKhachHang = (nz(tenKhachHang, "")).strip();
            if (isNullOrEmpty(tenKhachHang))
            {
                loi.value = "Tên khách hàng không được để trống.";
                return null;
            }

            BigDecimal soNam = chuoiSangSoThuc(soNamBaoVeMongMuon);
            if (soNam.signum() <= 0) soNam = new BigDecimal(10); // mặc định bảo vệ 10 năm nếu không nhập

            BigDecimal deXuat = tinhSoTienDeXuat(
                chuoiSangSoThuc(thuNhapHangThang), soNam,
                chuoiSangSoThuc(noHienCo), chuoiSangSoThuc(taiSanTichLuy), chuoiSangSoThuc(baoHiemHienCo));

            try (Connection conn = Database.moKetNoi())
            {
                String maFNA = "FNA-" + ngayGio("yyMMddHHmmss");

                try (Cmd cmd = new Cmd(conn, """

                    INSERT INTO NhuCauTaiChinh
                        (MaFNA, TenKhachHang, SdtKhachHang, KhachHangId, ThuNhapHangThang, ChiTieuHangThang,
                         SoNguoiPhuThuoc, SoNamBaoVeMongMuon, NoHienCo, TaiSanTichLuy, BaoHiemHienCo,
                         MucTieuTaiChinh, SoTienDeXuat, GhiChu, NguoiPhuTrach, NgayTao, NgayCapNhat)
                    VALUES
                        (@ma, @ten, @sdt, @khid, @tn, @ct, @snpt, @snbv, @no, @ts, @bh, @mt, @dx, @gc, @npt, @nt, @ncn);"""))
                {
                    String ngayGioHienTai = ngayGio("yyyy-MM-dd HH:mm:ss");
                    cmd.set("@ma", maFNA);
                    cmd.set("@ten", tenKhachHang);
                    cmd.set("@sdt", nz(sdtKhachHang, ""));
                    cmd.set("@khid", khachHangId > 0 ? (Object)khachHangId : null);
                    cmd.set("@tn", nz(thuNhapHangThang, ""));
                    cmd.set("@ct", nz(chiTieuHangThang, ""));
                    cmd.set("@snpt", nz(soNguoiPhuThuoc, ""));
                    cmd.set("@snbv", soNam.toPlainString());
                    cmd.set("@no", nz(noHienCo, ""));
                    cmd.set("@ts", nz(taiSanTichLuy, ""));
                    cmd.set("@bh", nz(baoHiemHienCo, ""));
                    cmd.set("@mt", nz(mucTieuTaiChinh, ""));
                    cmd.set("@dx", deXuat.toPlainString());
                    cmd.set("@gc", nz(ghiChu, ""));
                    cmd.set("@npt", nz(nguoiPhuTrach, ""));
                    cmd.set("@nt", ngayGioHienTai);
                    cmd.set("@ncn", ngayGioHienTai);
                    cmd.exec();
                }

                loi.value = "";
                DatabaseNhatKy.ghiNhatKy(nguoiPhuTrach, PhienDangNhap.getVaiTro(), "FNA", "Thêm mới", maFNA, ("Tạo FNA cho khách hàng \"" + (tenKhachHang) + "\", đề xuất số tiền BH " + (deXuat.toPlainString()) + "."));
                return maFNA;
            }
        }


        // Cập nhật 1 bản ghi FNA theo Id, tự tính lại số tiền đề xuất.
        public static boolean capNhatFNA(long id, String tenKhachHang, String sdtKhachHang, String thuNhapHangThang, String chiTieuHangThang, String soNguoiPhuThuoc, String soNamBaoVeMongMuon, String noHienCo, String taiSanTichLuy, String baoHiemHienCo, String mucTieuTaiChinh, String ghiChu, String nguoiPhuTrach, Out<String> loi) throws Exception {
            tenKhachHang = (nz(tenKhachHang, "")).strip();
            if (isNullOrEmpty(tenKhachHang))
            {
                loi.value = "Tên khách hàng không được để trống.";
                return false;
            }

            BigDecimal soNam = chuoiSangSoThuc(soNamBaoVeMongMuon);
            if (soNam.signum() <= 0) soNam = new BigDecimal(10);

            BigDecimal deXuat = tinhSoTienDeXuat(
                chuoiSangSoThuc(thuNhapHangThang), soNam,
                chuoiSangSoThuc(noHienCo), chuoiSangSoThuc(taiSanTichLuy), chuoiSangSoThuc(baoHiemHienCo));

            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, """

                    UPDATE NhuCauTaiChinh SET
                        TenKhachHang=@ten, SdtKhachHang=@sdt, ThuNhapHangThang=@tn, ChiTieuHangThang=@ct,
                        SoNguoiPhuThuoc=@snpt, SoNamBaoVeMongMuon=@snbv, NoHienCo=@no, TaiSanTichLuy=@ts,
                        BaoHiemHienCo=@bh, MucTieuTaiChinh=@mt, SoTienDeXuat=@dx, GhiChu=@gc,
                        NguoiPhuTrach=@npt, NgayCapNhat=@ncn
                    WHERE Id=@id;"""))
                {
                    cmd.set("@ten", tenKhachHang);
                    cmd.set("@sdt", nz(sdtKhachHang, ""));
                    cmd.set("@tn", nz(thuNhapHangThang, ""));
                    cmd.set("@ct", nz(chiTieuHangThang, ""));
                    cmd.set("@snpt", nz(soNguoiPhuThuoc, ""));
                    cmd.set("@snbv", soNam.toPlainString());
                    cmd.set("@no", nz(noHienCo, ""));
                    cmd.set("@ts", nz(taiSanTichLuy, ""));
                    cmd.set("@bh", nz(baoHiemHienCo, ""));
                    cmd.set("@mt", nz(mucTieuTaiChinh, ""));
                    cmd.set("@dx", deXuat.toPlainString());
                    cmd.set("@gc", nz(ghiChu, ""));
                    cmd.set("@npt", nz(nguoiPhuTrach, ""));
                    cmd.set("@ncn", ngayGio("yyyy-MM-dd HH:mm:ss"));
                    cmd.set("@id", id);

                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy bản ghi FNA cần cập nhật.";
                        return false;
                    }
                }
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(nguoiPhuTrach, PhienDangNhap.getVaiTro(), "FNA", "Cập nhật", "FNA#" + id, ("Sửa FNA của \"" + (tenKhachHang) + "\"."));
            return true;
        }


        // Tìm FNA theo mã hoặc tên khách hàng.
        public static List<Map<String, Object>> timFNA(String tuKhoa) throws Exception {
            var ketQua = new ArrayList<Map<String, Object>>();
            try (Connection conn = Database.moKetNoi())
            {
                String sql = """
SELECT Id, MaFNA, TenKhachHang, SdtKhachHang, SoNamBaoVeMongMuon, MucTieuTaiChinh,
                                       SoTienDeXuat, NguoiPhuTrach, NgayTao
                                FROM NhuCauTaiChinh
                                WHERE (@kw = '' OR MaFNA LIKE @like OR TenKhachHang LIKE @like)
                                ORDER BY Id DESC;""";
                try (Cmd cmd = new Cmd(conn, sql))
                {
                    cmd.set("@kw", nz(tuKhoa, ""));
                    cmd.set("@like", "%" + (nz(tuKhoa, "")) + "%");
                    try (Rows reader = cmd.query())
                    {
                        while (reader.read())
                        {
                            ketQua.add(JsonHelper.obj("id", reader.lng("Id"), "mafna", reader.str("MaFNA"), "tenkhachhang", reader.str("TenKhachHang"), "sdtkhachhang", reader.str("SdtKhachHang"), "sonambaovemongmuon", reader.str("SoNamBaoVeMongMuon"), "muctieutaichinh", reader.str("MucTieuTaiChinh"), "sotiendexuat", reader.str("SoTienDeXuat"), "nguoiphutrach", reader.str("NguoiPhuTrach"), "ngaytao", reader.str("NgayTao")));
                        }
                    }
                }
            }
            return ketQua;
        }


        // Lấy chi tiết đầy đủ 1 bản ghi FNA theo Id. Trả null nếu không tìm thấy.
        public static Map<String, Object> layFNATheoId(long id) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, """

                    SELECT Id, MaFNA, TenKhachHang, SdtKhachHang, KhachHangId, ThuNhapHangThang, ChiTieuHangThang,
                           SoNguoiPhuThuoc, SoNamBaoVeMongMuon, NoHienCo, TaiSanTichLuy, BaoHiemHienCo,
                           MucTieuTaiChinh, SoTienDeXuat, GhiChu, NguoiPhuTrach, NgayTao, NgayCapNhat
                    FROM NhuCauTaiChinh WHERE Id=@id;"""))
                {
                    cmd.set("@id", id);
                    try (Rows reader = cmd.query())
                    {
                        if (!reader.read()) return null;

                        return JsonHelper.obj("id", reader.lng("Id"), "mafna", reader.str("MaFNA"), "tenkhachhang", reader.str("TenKhachHang"), "sdtkhachhang", reader.str("SdtKhachHang"), "khachhangid", reader.isNull("KhachHangId") ? 0 : reader.lng("KhachHangId"), "thunhaphangthang", reader.str("ThuNhapHangThang"), "chitieuhangthang", reader.str("ChiTieuHangThang"), "songuoiphuthuoc", reader.str("SoNguoiPhuThuoc"), "sonambaovemongmuon", reader.str("SoNamBaoVeMongMuon"), "nohienco", reader.str("NoHienCo"), "taisantichluy", reader.str("TaiSanTichLuy"), "baohiemhienco", reader.str("BaoHiemHienCo"), "muctieutaichinh", reader.str("MucTieuTaiChinh"), "sotiendexuat", reader.str("SoTienDeXuat"), "ghichu", reader.str("GhiChu"), "nguoiphutrach", reader.str("NguoiPhuTrach"), "ngaytao", reader.str("NgayTao"), "ngaycapnhat", reader.str("NgayCapNhat"));
                    }
                }
            }
        }


        // Xóa 1 bản ghi FNA theo Id.
        public static boolean xoaFNA(long id, Out<String> loi) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "DELETE FROM NhuCauTaiChinh WHERE Id=@id;"))
                {
                    cmd.set("@id", id);
                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy bản ghi FNA cần xóa.";
                        return false;
                    }
                }
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "FNA", "Xóa", "FNA#" + id, "Xoá bản ghi FNA.");
            return true;
        }
}
