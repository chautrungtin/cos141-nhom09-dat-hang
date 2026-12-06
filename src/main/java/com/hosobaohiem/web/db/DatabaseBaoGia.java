package com.hosobaohiem.web.db;

import static com.hosobaohiem.web.infrastructure.Cs.*;
import com.hosobaohiem.web.infrastructure.*;
import com.hosobaohiem.web.db.*;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

public final class DatabaseBaoGia {

        // Tạo bảng BaoGia và index liên quan. Gọi từ KhoiTao() trong Database.Core.cs.
        public static void khoiTaoBaoGia(Connection conn) throws Exception {
            Database.thucThi(conn, """

                CREATE TABLE IF NOT EXISTS BaoGia (
                    Id INTEGER PRIMARY KEY AUTOINCREMENT,
                    MaBaoGia TEXT UNIQUE,
                    TenKhachHang TEXT NOT NULL,
                    SdtKhachHang TEXT,
                    KhachHangId INTEGER,
                    LeadId INTEGER,
                    SanPhamId INTEGER,
                    TenSanPham TEXT,
                    GoiId INTEGER,
                    TenGoi TEXT,
                    SoTienBaoHiem TEXT,
                    PhiDinhKy TEXT,
                    ThoiHanBH TEXT,
                    ThoiHanDongPhi TEXT,
                    NguoiPhuTrach TEXT,
                    NgayHetHan TEXT,
                    GhiChu TEXT,
                    TrangThai TEXT,
                    NgayTao TEXT
                );""");

            Database.thucThi(conn, "CREATE INDEX IF NOT EXISTS idx_baogia_mabaogia ON BaoGia(MaBaoGia);");
            Database.thucThi(conn, "CREATE INDEX IF NOT EXISTS idx_baogia_trangthai ON BaoGia(TrangThai);");

            // 5.4 Attach Illustration: bảng lưu các file minh họa (illustration) đính kèm 1 báo giá.
            Database.thucThi(conn, """

                CREATE TABLE IF NOT EXISTS BaoGiaMinhHoa (
                    Id INTEGER PRIMARY KEY AUTOINCREMENT,
                    BaoGiaId INTEGER NOT NULL,
                    TenFile TEXT,
                    DuongDan TEXT,
                    NguoiTai TEXT,
                    NgayTao TEXT
                );""");

            Database.thucThi(conn, "CREATE INDEX IF NOT EXISTS idx_baogiaminhhoa_baogiaid ON BaoGiaMinhHoa(BaoGiaId);");
        }


        // Ghi nhận 1 file minh họa vừa lưu vào ổ đĩa cho 1 báo giá.
        public static void themMinhHoaBaoGia(long baoGiaId, String tenFile, String duongDan, String nguoiTai) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, """

                    INSERT INTO BaoGiaMinhHoa (BaoGiaId, TenFile, DuongDan, NguoiTai, NgayTao)
                    VALUES (@bg, @tf, @dd, @nt, @ngay);"""))
                {
                    cmd.set("@bg", baoGiaId);
                    cmd.set("@tf", tenFile);
                    cmd.set("@dd", duongDan);
                    cmd.set("@nt", nz(nguoiTai, ""));
                    cmd.set("@ngay", ngayGio("yyyy-MM-dd HH:mm:ss"));
                    cmd.exec();
                }
            }
            DatabaseNhatKy.ghiNhatKy(nguoiTai, PhienDangNhap.getVaiTro(), "Báo giá", "Thêm file minh họa", "BaoGia#" + baoGiaId, ("Tải lên file minh họa \"" + (tenFile) + "\"."));
        }


        // Lấy danh sách file minh họa đã đính kèm của 1 báo giá.
        public static List<Map<String, Object>> layMinhHoaTheoBaoGia(long baoGiaId) throws Exception {
            var ketQua = new ArrayList<Map<String, Object>>();
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "SELECT Id, TenFile, DuongDan, NguoiTai, NgayTao FROM BaoGiaMinhHoa WHERE BaoGiaId=@id ORDER BY Id DESC;"))
                {
                    cmd.set("@id", baoGiaId);
                    try (Rows reader = cmd.query())
                    {
                        while (reader.read())
                        {
                            ketQua.add(JsonHelper.obj("id", reader.lng("Id"), "tenfile", reader.str("TenFile"), "duongdan", reader.str("DuongDan"), "nguoitai", reader.str("NguoiTai"), "ngaytao", reader.str("NgayTao")));
                        }
                    }
                }
            }
            return ketQua;
        }


        // Xóa 1 file minh họa đã đính kèm theo Id (chỉ xóa bản ghi DB, không xóa file vật lý).
        public static boolean xoaMinhHoaBaoGia(long id, Out<String> loi) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "DELETE FROM BaoGiaMinhHoa WHERE Id=@id;"))
                {
                    cmd.set("@id", id);
                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy file minh họa cần xóa.";
                        return false;
                    }
                }
            }
            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Báo giá", "Xóa file minh họa", "BaoGiaMinhHoa#" + id, "Xoá 1 file minh họa báo giá.");
            return true;
        }


        // Các trạng thái Báo giá chuẩn hoá dùng chung cho UI (combobox, filter...)
        public static final String[] DanhSachTrangThaiBaoGia = new String[] {"Nháp", "Đã gửi khách", "Khách đồng ý", "Khách từ chối", "Hết hạn"};


        // 
        // Sơ đồ chuyển trạng thái hợp lệ cho Báo giá (áp dụng cho CapNhatTrangThaiBaoGia).
        // "Khách đồng ý", "Khách từ chối", "Hết hạn" là trạng thái kết thúc (terminal) -
        // một khi báo giá đã ở đó thì không cho đổi sang trạng thái khác nữa (vd không thể
        // đổi "Khách từ chối" thành "Khách đồng ý" để tránh phát sinh hợp đồng từ báo giá sai).
        // 
        static final Map<String, String[]> ChuyenTrangThaiHopLeBaoGia = mapOf("Nháp", new String[] {"Đã gửi khách", "Hết hạn"}, "Đã gửi khách", new String[] {"Khách đồng ý", "Khách từ chối", "Hết hạn"}, "Khách đồng ý", new String[0], "Khách từ chối", new String[0], "Hết hạn", new String[0]);


        // Kiểm tra việc chuyển Báo giá từ trangThaiHienTai sang trangThaiMoi có hợp lệ không.
        static boolean kiemTraChuyenTrangThaiBaoGia(String trangThaiHienTai, String trangThaiMoi, Out<String> loi) throws Exception {
            if (indexOf(DanhSachTrangThaiBaoGia, trangThaiMoi) < 0)
            {
                loi.value = ("Trạng thái '" + (trangThaiMoi) + "' không hợp lệ.");
                return false;
            }
            if (java.util.Objects.equals(trangThaiHienTai, trangThaiMoi))
            {
                loi.value = "";
                return true; // không đổi gì, cho phép (vô hại)
            }
            Out<String[]> duocPhep = new Out<>();
            if (!tryGetValue(ChuyenTrangThaiHopLeBaoGia, nz(trangThaiHienTai, ""), duocPhep) ||
                indexOf(duocPhep.value, trangThaiMoi) < 0)
            {
                loi.value = ("Không thể chuyển Báo giá từ trạng thái '" + (trangThaiHienTai) + "' sang '" + (trangThaiMoi) + "'.");
                return false;
            }
            loi.value = "";
            return true;
        }


        // Tạo mới 1 báo giá, trả về mã báo giá vừa sinh. loi rỗng nếu thành công.
        public static String taoBaoGiaMoi(String tenKhachHang, String sdtKhachHang, long khachHangId, long leadId, long sanPhamId, long goiId, String soTienBaoHiem, String phiDinhKy, String thoiHanBH, String thoiHanDongPhi, String nguoiPhuTrach, String ngayHetHan, String ghiChu, Out<String> loi) throws Exception {
            tenKhachHang = (nz(tenKhachHang, "")).strip();
            if (isNullOrEmpty(tenKhachHang))
            {
                loi.value = "Tên khách hàng không được để trống.";
                return null;
            }
            if (sanPhamId <= 0)
            {
                loi.value = "Vui lòng chọn sản phẩm.";
                return null;
            }

            try (Connection conn = Database.moKetNoi())
            {
                String tenSanPham = "", tenGoi = "";
                try (Cmd cmdSp = new Cmd(conn, "SELECT TenSanPham FROM SanPham WHERE Id=@id;"))
                {
                    cmdSp.set("@id", sanPhamId);
                    Object kq = cmdSp.scalar();
                    if (kq == null)
                    {
                        loi.value = "Không tìm thấy sản phẩm đã chọn.";
                        return null;
                    }
                    tenSanPham = str(kq);
                }

                if (goiId > 0)
                {
                    try (Cmd cmdGoi = new Cmd(conn, "SELECT TenGoi FROM SanPhamGoi WHERE Id=@id;"))
                    {
                        cmdGoi.set("@id", goiId);
                        Object kq = cmdGoi.scalar();
                        if (kq != null) tenGoi = str(kq);
                    }
                }

                String maBaoGia = "BG-" + ngayGio("yyMMddHHmmss");

                try (Cmd cmd = new Cmd(conn, """

                    INSERT INTO BaoGia
                        (MaBaoGia, TenKhachHang, SdtKhachHang, KhachHangId, LeadId, SanPhamId, TenSanPham, GoiId, TenGoi,
                         SoTienBaoHiem, PhiDinhKy, ThoiHanBH, ThoiHanDongPhi, NguoiPhuTrach, NgayHetHan, GhiChu, TrangThai, NgayTao)
                    VALUES
                        (@ma, @ten, @sdt, @khid, @lid, @spid, @tensp, @goiid, @tengoi,
                         @stbh, @pdk, @thbh, @thdp, @npt, @nhh, @gc, 'Nháp', @nt);"""))
                {
                    cmd.set("@ma", maBaoGia);
                    cmd.set("@ten", tenKhachHang);
                    cmd.set("@sdt", nz(sdtKhachHang, ""));
                    cmd.set("@khid", khachHangId > 0 ? (Object)khachHangId : null);
                    cmd.set("@lid", leadId > 0 ? (Object)leadId : null);
                    cmd.set("@spid", sanPhamId);
                    cmd.set("@tensp", tenSanPham);
                    cmd.set("@goiid", goiId > 0 ? (Object)goiId : null);
                    cmd.set("@tengoi", tenGoi);
                    cmd.set("@stbh", nz(soTienBaoHiem, ""));
                    cmd.set("@pdk", nz(phiDinhKy, ""));
                    cmd.set("@thbh", nz(thoiHanBH, ""));
                    cmd.set("@thdp", nz(thoiHanDongPhi, ""));
                    cmd.set("@npt", nz(nguoiPhuTrach, ""));
                    cmd.set("@nhh", nz(ngayHetHan, ""));
                    cmd.set("@gc", nz(ghiChu, ""));
                    cmd.set("@nt", ngayGio("yyyy-MM-dd HH:mm:ss"));
                    cmd.exec();
                }

                loi.value = "";
                DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Báo giá", "Thêm mới", maBaoGia, ("Tạo báo giá \"" + (maBaoGia) + "\" cho khách hàng \"" + (tenKhachHang) + "\" (sản phẩm " + (tenSanPham) + ")."));
                return maBaoGia;
            }
        }


        // Cập nhật báo giá theo Id (không đổi sản phẩm/gói đã chọn ban đầu, chỉ đổi số liệu và thông tin liên hệ).
        public static boolean capNhatBaoGia(long id, String tenKhachHang, String sdtKhachHang, String soTienBaoHiem, String phiDinhKy, String thoiHanBH, String thoiHanDongPhi, String nguoiPhuTrach, String ngayHetHan, String ghiChu, Out<String> loi) throws Exception {
            tenKhachHang = (nz(tenKhachHang, "")).strip();
            if (isNullOrEmpty(tenKhachHang))
            {
                loi.value = "Tên khách hàng không được để trống.";
                return false;
            }

            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, """

                    UPDATE BaoGia SET
                        TenKhachHang=@ten, SdtKhachHang=@sdt, SoTienBaoHiem=@stbh, PhiDinhKy=@pdk,
                        ThoiHanBH=@thbh, ThoiHanDongPhi=@thdp, NguoiPhuTrach=@npt, NgayHetHan=@nhh, GhiChu=@gc
                    WHERE Id=@id;"""))
                {
                    cmd.set("@ten", tenKhachHang);
                    cmd.set("@sdt", nz(sdtKhachHang, ""));
                    cmd.set("@stbh", nz(soTienBaoHiem, ""));
                    cmd.set("@pdk", nz(phiDinhKy, ""));
                    cmd.set("@thbh", nz(thoiHanBH, ""));
                    cmd.set("@thdp", nz(thoiHanDongPhi, ""));
                    cmd.set("@npt", nz(nguoiPhuTrach, ""));
                    cmd.set("@nhh", nz(ngayHetHan, ""));
                    cmd.set("@gc", nz(ghiChu, ""));
                    cmd.set("@id", id);

                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy báo giá cần cập nhật.";
                        return false;
                    }
                }
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Báo giá", "Cập nhật", "BaoGia#" + id, ("Sửa thông tin báo giá của \"" + (tenKhachHang) + "\"."));
            return true;
        }


        // Cập nhật trạng thái báo giá (Nháp, Đã gửi khách, Khách đồng ý, Khách từ chối, Hết hạn).
        public static boolean capNhatTrangThaiBaoGia(long id, String trangThaiMoi, Out<String> loi) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                String trangThaiHienTai;
                try (Cmd cmdHt = new Cmd(conn, "SELECT TrangThai FROM BaoGia WHERE Id=@id;"))
                {
                    cmdHt.set("@id", id);
                    Object kq = cmdHt.scalar();
                    if (kq == null)
                    {
                        loi.value = "Không tìm thấy báo giá cần cập nhật trạng thái.";
                        return false;
                    }
                    trangThaiHienTai = str(kq);
                }

                if (!kiemTraChuyenTrangThaiBaoGia(trangThaiHienTai, trangThaiMoi, loi))
                {
                    return false;
                }

                try (Cmd cmd = new Cmd(conn, "UPDATE BaoGia SET TrangThai=@tt WHERE Id=@id;"))
                {
                    cmd.set("@tt", nz(trangThaiMoi, ""));
                    cmd.set("@id", id);

                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy báo giá cần cập nhật trạng thái.";
                        return false;
                    }
                }
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Báo giá", "Đổi trạng thái", "BaoGia#" + id, ("Chuyển trạng thái báo giá sang \"" + (trangThaiMoi) + "\"."));
            return true;
        }


        // Tìm báo giá theo mã hoặc tên khách hàng, lọc thêm theo trạng thái (rỗng = tất cả).
        public static List<Map<String, Object>> timBaoGia(String tuKhoa, String trangThai) throws Exception {
            var ketQua = new ArrayList<Map<String, Object>>();
            try (Connection conn = Database.moKetNoi())
            {
                String sql = """
SELECT Id, MaBaoGia, TenKhachHang, SdtKhachHang, TenSanPham, TenGoi,
                                       SoTienBaoHiem, PhiDinhKy, NguoiPhuTrach, NgayHetHan, TrangThai, NgayTao
                                FROM BaoGia
                                WHERE (@kw = '' OR MaBaoGia LIKE @like OR TenKhachHang LIKE @like)
                                  AND (@tt = '' OR TrangThai = @tt)
                                ORDER BY Id DESC;""";
                try (Cmd cmd = new Cmd(conn, sql))
                {
                    cmd.set("@kw", nz(tuKhoa, ""));
                    cmd.set("@like", "%" + (nz(tuKhoa, "")) + "%");
                    cmd.set("@tt", nz(trangThai, ""));
                    try (Rows reader = cmd.query())
                    {
                        while (reader.read())
                        {
                            ketQua.add(JsonHelper.obj("id", reader.lng("Id"), "mabaogia", reader.str("MaBaoGia"), "tenkhachhang", reader.str("TenKhachHang"), "sdtkhachhang", reader.str("SdtKhachHang"), "tensanpham", reader.str("TenSanPham"), "tengoi", reader.str("TenGoi"), "sotienbaohiem", reader.str("SoTienBaoHiem"), "phidinhky", reader.str("PhiDinhKy"), "nguoiphutrach", reader.str("NguoiPhuTrach"), "ngayhethan", reader.str("NgayHetHan"), "trangthai", reader.str("TrangThai"), "ngaytao", reader.str("NgayTao")));
                        }
                    }
                }
            }
            return ketQua;
        }


        // Lấy chi tiết đầy đủ 1 báo giá theo Id. Trả null nếu không tìm thấy.
        public static Map<String, Object> layBaoGiaTheoId(long id) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, """

                    SELECT Id, MaBaoGia, TenKhachHang, SdtKhachHang, KhachHangId, LeadId, SanPhamId, TenSanPham, GoiId, TenGoi,
                           SoTienBaoHiem, PhiDinhKy, ThoiHanBH, ThoiHanDongPhi, NguoiPhuTrach, NgayHetHan, GhiChu, TrangThai, NgayTao
                    FROM BaoGia WHERE Id=@id;"""))
                {
                    cmd.set("@id", id);
                    try (Rows reader = cmd.query())
                    {
                        if (!reader.read()) return null;

                        return JsonHelper.obj("id", reader.lng("Id"), "mabaogia", reader.str("MaBaoGia"), "tenkhachhang", reader.str("TenKhachHang"), "sdtkhachhang", reader.str("SdtKhachHang"), "khachhangid", reader.isNull("KhachHangId") ? 0 : reader.lng("KhachHangId"), "leadid", reader.isNull("LeadId") ? 0 : reader.lng("LeadId"), "sanphamid", reader.isNull("SanPhamId") ? 0 : reader.lng("SanPhamId"), "tensanpham", reader.str("TenSanPham"), "goiid", reader.isNull("GoiId") ? 0 : reader.lng("GoiId"), "tengoi", reader.str("TenGoi"), "sotienbaohiem", reader.str("SoTienBaoHiem"), "phidinhky", reader.str("PhiDinhKy"), "thoihanbh", reader.str("ThoiHanBH"), "thoihandongphi", reader.str("ThoiHanDongPhi"), "nguoiphutrach", reader.str("NguoiPhuTrach"), "ngayhethan", reader.str("NgayHetHan"), "ghichu", reader.str("GhiChu"), "trangthai", reader.str("TrangThai"), "ngaytao", reader.str("NgayTao"));
                    }
                }
            }
        }


        // Xóa báo giá theo Id.
        public static boolean xoaBaoGia(long id, Out<String> loi) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "DELETE FROM BaoGia WHERE Id=@id;"))
                {
                    cmd.set("@id", id);
                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy báo giá cần xóa.";
                        return false;
                    }
                }
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Báo giá", "Xóa", "BaoGia#" + id, "Xoá báo giá.");
            return true;
        }
}
