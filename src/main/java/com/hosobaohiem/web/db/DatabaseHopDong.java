package com.hosobaohiem.web.db;

import static com.hosobaohiem.web.infrastructure.Cs.*;
import com.hosobaohiem.web.infrastructure.*;
import com.hosobaohiem.web.db.*;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

public final class DatabaseHopDong {

        // Tạo bảng HopDong, HopDongThanhToan và index liên quan. Gọi từ KhoiTao() trong Database.Core.cs.
        public static void khoiTaoHopDong(Connection conn) throws Exception {
            Database.thucThi(conn, """

                CREATE TABLE IF NOT EXISTS HopDong (
                    Id INTEGER PRIMARY KEY AUTOINCREMENT,
                    MaHopDong TEXT UNIQUE,
                    BaoGiaId INTEGER,
                    TenKhachHang TEXT NOT NULL,
                    SdtKhachHang TEXT,
                    KhachHangId INTEGER,
                    TenSanPham TEXT,
                    TenGoi TEXT,
                    SoTienBaoHiem TEXT,
                    PhiDinhKy TEXT,
                    ThoiHanBH TEXT,
                    ThoiHanDongPhi TEXT,
                    NgayKy TEXT,
                    NgayHieuLuc TEXT,
                    NgayHetHan TEXT,
                    NguoiPhuTrach TEXT,
                    GhiChu TEXT,
                    TrangThai TEXT,
                    NgayTao TEXT
                );""");

            // Migration: liên kết Hợp đồng ngược về Hồ sơ yêu cầu đã sinh ra nó, để khép kín
            // vòng đời "Hồ sơ & hợp đồng" như khung DACS thay vì để 2 module rời rạc nhau.
            Database.themCotNeuChua(conn, "HopDong", "MaHoSo", "TEXT");

            Database.thucThi(conn, """

                CREATE TABLE IF NOT EXISTS HopDongThanhToan (
                    Id INTEGER PRIMARY KEY AUTOINCREMENT,
                    HopDongId INTEGER NOT NULL,
                    KyThu TEXT,
                    NgayDongPhi TEXT,
                    SoTien TEXT,
                    TrangThai TEXT,
                    GhiChu TEXT
                );""");

            Database.thucThi(conn, "CREATE INDEX IF NOT EXISTS idx_hopdong_mahopdong ON HopDong(MaHopDong);");
            Database.thucThi(conn, "CREATE INDEX IF NOT EXISTS idx_hopdong_trangthai ON HopDong(TrangThai);");
            Database.thucThi(conn, "CREATE INDEX IF NOT EXISTS idx_hopdongtt_hdid ON HopDongThanhToan(HopDongId);");

            // Migration: tách bạch rõ Hóa đơn phí / Phương thức thanh toán / Đối soát / Hoàn tiền-điều chỉnh
            // (nhóm 10. Premium & Payment) cho CSDL đã tạo từ trước khi có các cột này.
            Database.themCotNeuChua(conn, "HopDongThanhToan", "SoHoaDon", "TEXT");
            Database.themCotNeuChua(conn, "HopDongThanhToan", "PhuongThucTT", "TEXT");
            Database.themCotNeuChua(conn, "HopDongThanhToan", "TrangThaiDoiSoat", "TEXT");
            Database.themCotNeuChua(conn, "HopDongThanhToan", "LoaiGhiNhan", "TEXT");
            Database.thucThi(conn, "UPDATE HopDongThanhToan SET LoaiGhiNhan='Thu phí' WHERE LoaiGhiNhan IS NULL OR LoaiGhiNhan='';");
            Database.thucThi(conn, "UPDATE HopDongThanhToan SET TrangThaiDoiSoat='Chưa đối soát' WHERE TrangThaiDoiSoat IS NULL OR TrangThaiDoiSoat='';");
        }


        // Các trạng thái Hợp đồng chuẩn hoá dùng chung cho UI (combobox, filter...)
        public static final String[] DanhSachTrangThaiHopDong = new String[] {"Chờ ký", "Hiệu lực", "Tạm ngừng đóng phí", "Hết hạn", "Đã hủy", "Đã tất toán"};


        public static final String[] DanhSachTrangThaiKyThanhToan = new String[] {"Chưa đóng", "Đã đóng", "Quá hạn"};


        // 10. Premium & Payment: phương thức thanh toán, trạng thái đối soát, loại ghi nhận chuẩn hoá dùng chung cho UI.
        public static final String[] DanhSachPhuongThucTT = new String[] {"Tiền mặt", "Chuyển khoản", "Thẻ tín dụng", "Ví điện tử", "Trích nợ tự động"};


        public static final String[] DanhSachTrangThaiDoiSoat = new String[] {"Chưa đối soát", "Đã đối soát"};


        public static final String[] DanhSachLoaiGhiNhan = new String[] {"Thu phí", "Hoàn tiền", "Điều chỉnh"};


        // Tạo mới 1 hợp đồng, trả về mã hợp đồng vừa sinh. Trả null nếu lỗi (xem loi).
        public static String taoHopDongMoi(String tenKhachHang, String sdtKhachHang, long khachHangId, long baoGiaId, String tenSanPham, String tenGoi, String soTienBaoHiem, String phiDinhKy, String thoiHanBH, String thoiHanDongPhi, String ngayKy, String ngayHieuLuc, String ngayHetHan, String nguoiPhuTrach, String ghiChu, Out<String> loi, String maHoSo) throws Exception {
            tenKhachHang = (nz(tenKhachHang, "")).strip();
            if (isNullOrEmpty(tenKhachHang))
            {
                loi.value = "Tên khách hàng không được để trống.";
                return null;
            }

            try (Connection conn = Database.moKetNoi())
            {
                String maHopDong = "HD-" + ngayGio("yyMMddHHmmss");

                try (Cmd cmd = new Cmd(conn, """

                    INSERT INTO HopDong
                        (MaHopDong, MaHoSo, BaoGiaId, TenKhachHang, SdtKhachHang, KhachHangId, TenSanPham, TenGoi,
                         SoTienBaoHiem, PhiDinhKy, ThoiHanBH, ThoiHanDongPhi, NgayKy, NgayHieuLuc, NgayHetHan,
                         NguoiPhuTrach, GhiChu, TrangThai, NgayTao)
                    VALUES
                        (@ma, @mahoso, @bgid, @ten, @sdt, @khid, @tensp, @tengoi,
                         @stbh, @pdk, @thbh, @thdp, @ngayky, @ngayhl, @ngayhh,
                         @npt, @gc, 'Chờ ký', @nt);"""))
                {
                    cmd.set("@ma", maHopDong);
                    cmd.set("@mahoso", isNullOrEmpty(maHoSo) ? (Object)null : maHoSo);
                    cmd.set("@bgid", baoGiaId > 0 ? (Object)baoGiaId : null);
                    cmd.set("@ten", tenKhachHang);
                    cmd.set("@sdt", nz(sdtKhachHang, ""));
                    cmd.set("@khid", khachHangId > 0 ? (Object)khachHangId : null);
                    cmd.set("@tensp", nz(tenSanPham, ""));
                    cmd.set("@tengoi", nz(tenGoi, ""));
                    cmd.set("@stbh", nz(soTienBaoHiem, ""));
                    cmd.set("@pdk", nz(phiDinhKy, ""));
                    cmd.set("@thbh", nz(thoiHanBH, ""));
                    cmd.set("@thdp", nz(thoiHanDongPhi, ""));
                    cmd.set("@ngayky", nz(ngayKy, ""));
                    cmd.set("@ngayhl", nz(ngayHieuLuc, ""));
                    cmd.set("@ngayhh", nz(ngayHetHan, ""));
                    cmd.set("@npt", nz(nguoiPhuTrach, ""));
                    cmd.set("@gc", nz(ghiChu, ""));
                    cmd.set("@nt", ngayGio("yyyy-MM-dd HH:mm:ss"));
                    cmd.exec();
                }

                loi.value = "";
                DatabaseNhatKy.ghiNhatKy(nguoiPhuTrach, PhienDangNhap.getVaiTro(), "Hợp đồng", "Thêm mới", maHopDong,
                    ("Tạo hợp đồng \"" + (maHopDong) + "\" cho khách hàng \"" + (tenKhachHang) + "\"") + (isNullOrEmpty(maHoSo) ? "." : (" (từ hồ sơ " + (maHoSo) + ").")));
                return maHopDong;
            }
        }



        // Tạo mới 1 hợp đồng, trả về mã hợp đồng vừa sinh. Trả null nếu lỗi (xem loi).
        public static String taoHopDongMoi(String tenKhachHang, String sdtKhachHang, long khachHangId, long baoGiaId, String tenSanPham, String tenGoi, String soTienBaoHiem, String phiDinhKy, String thoiHanBH, String thoiHanDongPhi, String ngayKy, String ngayHieuLuc, String ngayHetHan, String nguoiPhuTrach, String ghiChu, Out<String> loi) throws Exception {
        return taoHopDongMoi(tenKhachHang, sdtKhachHang, khachHangId, baoGiaId, tenSanPham, tenGoi, soTienBaoHiem, phiDinhKy, thoiHanBH, thoiHanDongPhi, ngayKy, ngayHieuLuc, ngayHetHan, nguoiPhuTrach, ghiChu, loi, "");
    }


        // 
        // Bước "05 Hồ sơ yêu cầu -> 06 Hợp đồng" trong quy trình nghiệp vụ xuyên suốt:
        // phát hành hợp đồng TRỰC TIẾP từ 1 hồ sơ yêu cầu đã ở trạng thái "Đã duyệt",
        // tự lấy lại thông tin người được BH/sản phẩm/quyền lợi từ chính hồ sơ đó
        // (không bắt phải nhập lại tay), lưu MaHoSo vào hợp đồng để truy vết ngược,
        // đồng thời tự chuyển trạng thái hồ sơ sang "Đã phát hành hợp đồng".
        // Trả về mã hợp đồng vừa tạo, null nếu lỗi (xem loi).
        // 
        public static String taoHopDongTuHoSo(String maHoSo, String nguoiPhuTrach, Out<String> loi) throws Exception {
            maHoSo = (nz(maHoSo, "")).strip();
            if (isNullOrEmpty(maHoSo))
            {
                loi.value = "Thiếu mã hồ sơ.";
                return null;
            }

            var chiTiet = DatabaseHoSoYeuCau.layHoSoTheoMa(maHoSo);
            if (chiTiet == null)
            {
                loi.value = "Không tìm thấy hồ sơ " + maHoSo + ".";
                return null;
            }
            if (!"Đã duyệt".equals(Database.getStr(chiTiet, "trangthai")))
            {
                loi.value = "Chỉ có thể phát hành hợp đồng từ hồ sơ đang ở trạng thái \"Đã duyệt\" (hiện tại: "
                    + Database.getStr(chiTiet, "trangthai") + ").";
                return null;
            }

            var hoSoDayDu = DatabaseHoSoYeuCau.layHoSoDayDuTheoMa(maHoSo);
            if (hoSoDayDu == null)
            {
                loi.value = "Không đọc được nội dung hồ sơ " + maHoSo + ".";
                return null;
            }

            String maHopDong = taoHopDongMoi(
                Database.getStr(hoSoDayDu, "hoten"), Database.getStr(hoSoDayDu, "sdt"), Database.getLong(hoSoDayDu, "khachHangId"), 0,
                Database.getStr(hoSoDayDu, "sanpham"), Database.getStr(hoSoDayDu, "plan"), Database.getStr(hoSoDayDu, "sotien"),
                Database.getStr(hoSoDayDu, "phidinhky"), Database.getStr(hoSoDayDu, "thoihanbh"), Database.getStr(hoSoDayDu, "thoihandp"),
                "", "", "", nz(nguoiPhuTrach, ""), "Phát hành từ hồ sơ " + maHoSo,
                loi, maHoSo);

            if (maHopDong != null)
            {
            Out<String> loiTt = new Out<>();
                DatabaseHoSoYeuCau.capNhatTrangThaiHoSo(maHoSo, "Đã phát hành hợp đồng", nguoiPhuTrach,
                    "Đã phát hành hợp đồng " + maHopDong, loiTt);
            }

            return maHopDong;
        }


        // Cập nhật thông tin hợp đồng theo Id.
        public static boolean capNhatHopDong(long id, String tenKhachHang, String sdtKhachHang, String tenSanPham, String tenGoi, String soTienBaoHiem, String phiDinhKy, String thoiHanBH, String thoiHanDongPhi, String ngayKy, String ngayHieuLuc, String ngayHetHan, String nguoiPhuTrach, String ghiChu, Out<String> loi) throws Exception {
            tenKhachHang = (nz(tenKhachHang, "")).strip();
            if (isNullOrEmpty(tenKhachHang))
            {
                loi.value = "Tên khách hàng không được để trống.";
                return false;
            }

            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, """

                    UPDATE HopDong SET
                        TenKhachHang=@ten, SdtKhachHang=@sdt, TenSanPham=@tensp, TenGoi=@tengoi,
                        SoTienBaoHiem=@stbh, PhiDinhKy=@pdk, ThoiHanBH=@thbh, ThoiHanDongPhi=@thdp,
                        NgayKy=@ngayky, NgayHieuLuc=@ngayhl, NgayHetHan=@ngayhh, NguoiPhuTrach=@npt, GhiChu=@gc
                    WHERE Id=@id;"""))
                {
                    cmd.set("@ten", tenKhachHang);
                    cmd.set("@sdt", nz(sdtKhachHang, ""));
                    cmd.set("@tensp", nz(tenSanPham, ""));
                    cmd.set("@tengoi", nz(tenGoi, ""));
                    cmd.set("@stbh", nz(soTienBaoHiem, ""));
                    cmd.set("@pdk", nz(phiDinhKy, ""));
                    cmd.set("@thbh", nz(thoiHanBH, ""));
                    cmd.set("@thdp", nz(thoiHanDongPhi, ""));
                    cmd.set("@ngayky", nz(ngayKy, ""));
                    cmd.set("@ngayhl", nz(ngayHieuLuc, ""));
                    cmd.set("@ngayhh", nz(ngayHetHan, ""));
                    cmd.set("@npt", nz(nguoiPhuTrach, ""));
                    cmd.set("@gc", nz(ghiChu, ""));
                    cmd.set("@id", id);

                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy hợp đồng cần cập nhật.";
                        return false;
                    }
                }
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(nguoiPhuTrach, PhienDangNhap.getVaiTro(), "Hợp đồng", "Cập nhật", "HopDong#" + id, ("Sửa thông tin hợp đồng của \"" + (tenKhachHang) + "\"."));
            return true;
        }


        // Cập nhật trạng thái hợp đồng.
        public static boolean capNhatTrangThaiHopDong(long id, String trangThaiMoi, Out<String> loi) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "UPDATE HopDong SET TrangThai=@tt WHERE Id=@id;"))
                {
                    cmd.set("@tt", nz(trangThaiMoi, ""));
                    cmd.set("@id", id);

                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy hợp đồng cần cập nhật trạng thái.";
                        return false;
                    }
                }
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Hợp đồng", "Đổi trạng thái", "HopDong#" + id, ("Chuyển trạng thái hợp đồng sang \"" + (trangThaiMoi) + "\"."));
            return true;
        }


        // Tìm hợp đồng theo mã hoặc tên khách hàng, lọc thêm theo trạng thái (rỗng = tất cả).
        public static List<Map<String, Object>> timHopDong(String tuKhoa, String trangThai) throws Exception {
            var ketQua = new ArrayList<Map<String, Object>>();
            try (Connection conn = Database.moKetNoi())
            {
                String sql = """
SELECT Id, MaHopDong, MaHoSo, TenKhachHang, SdtKhachHang, TenSanPham, TenGoi,
                                       SoTienBaoHiem, PhiDinhKy, NgayKy, NgayHieuLuc, NgayHetHan, NguoiPhuTrach, TrangThai, NgayTao
                                FROM HopDong
                                WHERE (@kw = '' OR MaHopDong LIKE @like OR TenKhachHang LIKE @like)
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
                            ketQua.add(JsonHelper.obj("id", reader.lng("Id"), "mahopdong", reader.str("MaHopDong"), "mahoso", reader.isNull("MaHoSo") ? "" : reader.str("MaHoSo"), "tenkhachhang", reader.str("TenKhachHang"), "sdtkhachhang", reader.str("SdtKhachHang"), "tensanpham", reader.str("TenSanPham"), "tengoi", reader.str("TenGoi"), "sotienbaohiem", reader.str("SoTienBaoHiem"), "phidinhky", reader.str("PhiDinhKy"), "ngayky", reader.str("NgayKy"), "ngayhieuluc", reader.str("NgayHieuLuc"), "ngayhethan", reader.str("NgayHetHan"), "nguoiphutrach", reader.str("NguoiPhuTrach"), "trangthai", reader.str("TrangThai"), "ngaytao", reader.str("NgayTao")));
                        }
                    }
                }
            }
            return ketQua;
        }


        // Lấy chi tiết đầy đủ 1 hợp đồng kèm danh sách kỳ thanh toán. Trả null nếu không tìm thấy.
        public static Map<String, Object> layHopDongTheoId(long id) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                Map<String, Object> hopDong = null;

                try (Cmd cmd = new Cmd(conn, """

                    SELECT Id, MaHopDong, MaHoSo, BaoGiaId, TenKhachHang, SdtKhachHang, KhachHangId, TenSanPham, TenGoi,
                           SoTienBaoHiem, PhiDinhKy, ThoiHanBH, ThoiHanDongPhi, NgayKy, NgayHieuLuc, NgayHetHan,
                           NguoiPhuTrach, GhiChu, TrangThai, NgayTao
                    FROM HopDong WHERE Id=@id;"""))
                {
                    cmd.set("@id", id);
                    try (Rows reader = cmd.query())
                    {
                        if (reader.read())
                        {
                            hopDong = JsonHelper.obj("id", reader.lng("Id"), "mahopdong", reader.str("MaHopDong"), "mahoso", reader.isNull("MaHoSo") ? "" : reader.str("MaHoSo"), "baogiaid", reader.isNull("BaoGiaId") ? 0 : reader.lng("BaoGiaId"), "tenkhachhang", reader.str("TenKhachHang"), "sdtkhachhang", reader.str("SdtKhachHang"), "khachhangid", reader.isNull("KhachHangId") ? 0 : reader.lng("KhachHangId"), "tensanpham", reader.str("TenSanPham"), "tengoi", reader.str("TenGoi"), "sotienbaohiem", reader.str("SoTienBaoHiem"), "phidinhky", reader.str("PhiDinhKy"), "thoihanbh", reader.str("ThoiHanBH"), "thoihandongphi", reader.str("ThoiHanDongPhi"), "ngayky", reader.str("NgayKy"), "ngayhieuluc", reader.str("NgayHieuLuc"), "ngayhethan", reader.str("NgayHetHan"), "nguoiphutrach", reader.str("NguoiPhuTrach"), "ghichu", reader.str("GhiChu"), "trangthai", reader.str("TrangThai"), "ngaytao", reader.str("NgayTao"));
                        }
                    }
                }

                if (hopDong != null)
                {
                    hopDong.put("kythanhtoan", layKyThanhToanNoiBo(conn, id));
                }

                return hopDong;
            }
        }


        // Lấy nhanh Mã hợp đồng + Tên khách hàng theo Id — dùng để ghi nhật ký hệ thống rõ ràng hơn (thay vì chỉ "HopDong#12").
        public record NhanHopDong(String maHopDong, String tenKhachHang) {
        }

        public static NhanHopDong layNhanHopDong(long id) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "SELECT MaHopDong, TenKhachHang FROM HopDong WHERE Id=@id;"))
                {
                    cmd.set("@id", id);
                    try (Rows reader = cmd.query())
                    {
                        if (reader.read())
                            return new NhanHopDong(reader.str("MaHopDong"), reader.str("TenKhachHang"));
                    }
                }
            }
            return new NhanHopDong("HopDong#" + id, "");
        }


        // Xóa hợp đồng theo Id (xóa kèm toàn bộ kỳ thanh toán liên quan).
        public static boolean xoaHopDong(long id, Out<String> loi) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmdKt = new Cmd(conn, "SELECT COUNT(*) FROM HopDong WHERE Id=@id;"))
                {
                    cmdKt.set("@id", id);
                    long soLuong = toLong(cmdKt.scalar());
                    if (soLuong == 0)
                    {
                        loi.value = "Không tìm thấy hợp đồng cần xóa.";
                        return false;
                    }
                }

                try (Cmd cmdXoaTt = new Cmd(conn, "DELETE FROM HopDongThanhToan WHERE HopDongId=@id;"))
                {
                    cmdXoaTt.set("@id", id);
                    cmdXoaTt.exec();
                }

                try (Cmd cmd = new Cmd(conn, "DELETE FROM HopDong WHERE Id=@id;"))
                {
                    cmd.set("@id", id);
                    cmd.exec();
                }
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Hợp đồng", "Xóa", "HopDong#" + id, "Xoá hợp đồng (kèm toàn bộ kỳ thanh toán liên quan).");
            return true;
        }


        // ===================== KỲ THANH TOÁN (HopDongThanhToan) =====================

        static List<Map<String, Object>> layKyThanhToanNoiBo(Connection conn, long hopDongId) throws Exception {
            var ketQua = new ArrayList<Map<String, Object>>();
            try (Cmd cmd = new Cmd(conn, "SELECT Id, KyThu, NgayDongPhi, SoTien, TrangThai, GhiChu, SoHoaDon, PhuongThucTT, TrangThaiDoiSoat, LoaiGhiNhan " +
                "FROM HopDongThanhToan WHERE HopDongId=@id ORDER BY Id ASC;"))
            {
                cmd.set("@id", hopDongId);
                try (Rows reader = cmd.query())
                {
                    while (reader.read())
                    {
                        String loaiGhiNhan = reader.isNull("LoaiGhiNhan") ? "" : reader.str("LoaiGhiNhan");
                        String trangThaiDoiSoat = reader.isNull("TrangThaiDoiSoat") ? "" : reader.str("TrangThaiDoiSoat");
                        ketQua.add(JsonHelper.obj("id", reader.lng("Id"), "kythu", reader.str("KyThu"), "ngaydongphi", reader.str("NgayDongPhi"), "sotien", reader.str("SoTien"), "trangthai", reader.str("TrangThai"), "ghichu", reader.str("GhiChu"), "sohoadon", reader.isNull("SoHoaDon") ? "" : reader.str("SoHoaDon"), "phuongthuctt", reader.isNull("PhuongThucTT") ? "" : reader.str("PhuongThucTT"), "trangthaidoisoat", isNullOrEmpty(trangThaiDoiSoat) ? "Chưa đối soát" : trangThaiDoiSoat, "loaighinhan", isNullOrEmpty(loaiGhiNhan) ? "Thu phí" : loaiGhiNhan));
                    }
                }
            }
            return ketQua;
        }


        // Thêm 1 kỳ thanh toán / hóa đơn phí cho hợp đồng. Trả về Id vừa tạo, 0 nếu lỗi (xem loi).
        public static long themKyThanhToan(long hopDongId, String kyThu, String ngayDongPhi, String soTien, String trangThai, String ghiChu, String soHoaDon, String phuongThucTT, String trangThaiDoiSoat, String loaiGhiNhan, Out<String> loi) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmdKt = new Cmd(conn, "SELECT COUNT(*) FROM HopDong WHERE Id=@id;"))
                {
                    cmdKt.set("@id", hopDongId);
                    long soLuong = toLong(cmdKt.scalar());
                    if (soLuong == 0)
                    {
                        loi.value = "Không tìm thấy hợp đồng tương ứng.";
                        return 0;
                    }
                }

                try (Cmd cmd = new Cmd(conn, """

                    INSERT INTO HopDongThanhToan (HopDongId, KyThu, NgayDongPhi, SoTien, TrangThai, GhiChu, SoHoaDon, PhuongThucTT, TrangThaiDoiSoat, LoaiGhiNhan)
                    VALUES (@hdid, @ky, @ngay, @sotien, @tt, @gc, @shd, @pttt, @dsoat, @loai);"""))
                {
                    cmd.set("@hdid", hopDongId);
                    cmd.set("@ky", nz(kyThu, ""));
                    cmd.set("@ngay", nz(ngayDongPhi, ""));
                    cmd.set("@sotien", nz(soTien, ""));
                    cmd.set("@tt", isNullOrEmpty(trangThai) ? "Chưa đóng" : trangThai);
                    cmd.set("@gc", nz(ghiChu, ""));
                    cmd.set("@shd", isNullOrEmpty(soHoaDon) ? ("HD-" + ngayGio("yyMMddHHmmss")) : soHoaDon);
                    cmd.set("@pttt", nz(phuongThucTT, ""));
                    cmd.set("@dsoat", isNullOrEmpty(trangThaiDoiSoat) ? "Chưa đối soát" : trangThaiDoiSoat);
                    cmd.set("@loai", isNullOrEmpty(loaiGhiNhan) ? "Thu phí" : loaiGhiNhan);
                    cmd.exec();
                }

                try (Cmd cmdId = new Cmd(conn, "SELECT last_insert_rowid();"))
                {
                    loi.value = "";
                    long kyId = toLong(cmdId.scalar());
                    DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Hợp đồng", "Thêm kỳ thanh toán", "HopDong#" + hopDongId,
                        ("Thêm kỳ thanh toán \"" + (kyThu) + "\" (" + (soTien) + " đ) cho hợp đồng #" + (hopDongId) + "."));
                    return kyId;
                }
            }
        }


        // Cập nhật 1 kỳ thanh toán / hóa đơn phí theo Id.
        public static boolean capNhatKyThanhToan(long id, String kyThu, String ngayDongPhi, String soTien, String trangThai, String ghiChu, String soHoaDon, String phuongThucTT, String trangThaiDoiSoat, String loaiGhiNhan, Out<String> loi) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, """

                    UPDATE HopDongThanhToan SET KyThu=@ky, NgayDongPhi=@ngay, SoTien=@sotien, TrangThai=@tt, GhiChu=@gc,
                        SoHoaDon=@shd, PhuongThucTT=@pttt, TrangThaiDoiSoat=@dsoat, LoaiGhiNhan=@loai
                    WHERE Id=@id;"""))
                {
                    cmd.set("@ky", nz(kyThu, ""));
                    cmd.set("@ngay", nz(ngayDongPhi, ""));
                    cmd.set("@sotien", nz(soTien, ""));
                    cmd.set("@tt", nz(trangThai, ""));
                    cmd.set("@gc", nz(ghiChu, ""));
                    cmd.set("@shd", nz(soHoaDon, ""));
                    cmd.set("@pttt", nz(phuongThucTT, ""));
                    cmd.set("@dsoat", isNullOrEmpty(trangThaiDoiSoat) ? "Chưa đối soát" : trangThaiDoiSoat);
                    cmd.set("@loai", isNullOrEmpty(loaiGhiNhan) ? "Thu phí" : loaiGhiNhan);
                    cmd.set("@id", id);

                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy kỳ thanh toán cần cập nhật.";
                        return false;
                    }
                }
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Hợp đồng", "Cập nhật kỳ thanh toán", "KyThanhToan#" + id, ("Sửa kỳ thanh toán \"" + (kyThu) + "\", trạng thái \"" + (trangThai) + "\"."));
            return true;
        }


        // Xóa 1 kỳ thanh toán theo Id.
        public static boolean xoaKyThanhToan(long id, Out<String> loi) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "DELETE FROM HopDongThanhToan WHERE Id=@id;"))
                {
                    cmd.set("@id", id);
                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy kỳ thanh toán cần xóa.";
                        return false;
                    }
                }
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Hợp đồng", "Xóa kỳ thanh toán", "KyThanhToan#" + id, "Xoá 1 kỳ thanh toán.");
            return true;
        }
}
