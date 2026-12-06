package com.hosobaohiem.web.db;

import static com.hosobaohiem.web.infrastructure.Cs.*;
import com.hosobaohiem.web.infrastructure.*;
import com.hosobaohiem.web.db.*;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

public final class DatabaseDichVuSauBanHang {

        // Tạo bảng YeuCauDichVu và LichSuXuLyDichVu. Gọi từ KhoiTao() trong Database.cs.
        public static void khoiTaoDichVuSauBanHang(Connection conn) throws Exception {
            Database.thucThi(conn, """

                CREATE TABLE IF NOT EXISTS YeuCauDichVu (
                    Id INTEGER PRIMARY KEY AUTOINCREMENT,
                    SoHopDong TEXT,
                    HoTen TEXT NOT NULL,
                    Sdt TEXT,
                    LoaiYeuCau TEXT,
                    TieuDe TEXT,
                    NoiDung TEXT,
                    TrangThai TEXT,
                    NguoiPhuTrach TEXT,
                    NgayTao TEXT,
                    NgayCapNhat TEXT
                );""");

            Database.thucThi(conn, """

                CREATE TABLE IF NOT EXISTS LichSuXuLyDichVu (
                    Id INTEGER PRIMARY KEY AUTOINCREMENT,
                    YeuCauId INTEGER NOT NULL,
                    NoiDung TEXT,
                    NguoiThucHien TEXT,
                    ThoiGian TEXT
                );""");

            Database.thucThi(conn, "CREATE INDEX IF NOT EXISTS idx_ycdv_hoten ON YeuCauDichVu(HoTen);");
            Database.thucThi(conn, "CREATE INDEX IF NOT EXISTS idx_ycdv_trangthai ON YeuCauDichVu(TrangThai);");
            Database.thucThi(conn, "CREATE INDEX IF NOT EXISTS idx_ycdv_sohopdong ON YeuCauDichVu(SoHopDong);");
            Database.thucThi(conn, "CREATE INDEX IF NOT EXISTS idx_lsxldv_ycid ON LichSuXuLyDichVu(YeuCauId);");

            // Migration: liên kết THẬT tới Khách hàng/Hợp đồng (không chỉ chữ SoHopDong tự do gõ tay),
            // để module "Vận hành" nối được vào khung dữ liệu cốt lõi thay vì đứng tách rời.
            Database.themCotNeuChua(conn, "YeuCauDichVu", "KhachHangId", "INTEGER");
            Database.themCotNeuChua(conn, "YeuCauDichVu", "HopDongId", "INTEGER");
            Database.thucThi(conn, "CREATE INDEX IF NOT EXISTS idx_ycdv_khachhangid ON YeuCauDichVu(KhachHangId);");
        }


        // Danh sách chuẩn hoá dùng chung cho UI (combobox, filter, pill màu...)
        public static final String[] DanhSachLoaiYeuCauDichVu = new String[] {"Hỏi đáp", "Yêu cầu dịch vụ hợp đồng", "Thông báo yêu cầu bồi thường"};


        public static final String[] DanhSachTrangThaiDichVu = new String[] {"Mới", "Đang xử lý", "Chờ phản hồi KH", "Đã xử lý", "Đóng"};


        // Tìm/lọc yêu cầu dịch vụ theo từ khoá (tên/SĐT/số hợp đồng), trạng thái, loại yêu cầu.
        public static List<Map<String, Object>> timYeuCauDichVu(String tuKhoa, String trangThai, String loaiYeuCau) throws Exception {
            var ketQua = new ArrayList<Map<String, Object>>();
            try (Connection conn = Database.moKetNoi())
            {
                String sql = """
SELECT * FROM YeuCauDichVu
                                WHERE (@kw = '' OR HoTen LIKE @like OR Sdt LIKE @like OR SoHopDong LIKE @like)
                                  AND (@tt = '' OR TrangThai = @tt)
                                  AND (@lyc = '' OR LoaiYeuCau = @lyc)
                                ORDER BY Id DESC;""";
                try (Cmd cmd = new Cmd(conn, sql))
                {
                    cmd.set("@kw", nz(tuKhoa, ""));
                    cmd.set("@like", "%" + (nz(tuKhoa, "")) + "%");
                    cmd.set("@tt", nz(trangThai, ""));
                    cmd.set("@lyc", nz(loaiYeuCau, ""));
                    try (Rows reader = cmd.query())
                    {
                        while (reader.read()) ketQua.add(docHangYeuCauDichVu(reader));
                    }
                }
            }
            return ketQua;
        }


        static Map<String, Object> docHangYeuCauDichVu(Rows reader) throws Exception {
            return JsonHelper.obj("id", reader.lng("Id"), "sohopdong", reader.str("SoHopDong"), "khachhangid", reader.isNull("KhachHangId") ? 0 : reader.lng("KhachHangId"), "hopdongid", reader.isNull("HopDongId") ? 0 : reader.lng("HopDongId"), "hoten", reader.str("HoTen"), "sdt", reader.str("Sdt"), "loaiyeucau", reader.str("LoaiYeuCau"), "tieude", reader.str("TieuDe"), "noidung", reader.str("NoiDung"), "trangthai", reader.str("TrangThai"), "nguoiphutrach", reader.str("NguoiPhuTrach"), "ngaytao", reader.str("NgayTao"), "ngaycapnhat", reader.str("NgayCapNhat"));
        }


        // Tạo yêu cầu dịch vụ mới (11.1/11.2/11.3 tuỳ loaiYeuCau). Trả Id, 0 nếu lỗi (xem loi).
        public static long themYeuCauDichVu(String soHopDong, String hoTen, String sdt, String loaiYeuCau, String tieuDe, String noiDung, String nguoiPhuTrach, Out<String> loi, long khachHangId, long hopDongId) throws Exception {
            hoTen = (nz(hoTen, "")).strip();
            if (isNullOrEmpty(hoTen))
            {
                loi.value = "Vui lòng nhập họ tên khách hàng.";
                return 0;
            }
            if (isNullOrEmpty((nz(tieuDe, "")).strip()))
            {
                loi.value = "Vui lòng nhập tiêu đề yêu cầu.";
                return 0;
            }

            try (Connection conn = Database.moKetNoi())
            {
                String gio = ngayGio("yyyy-MM-dd HH:mm:ss");
                try (Cmd cmd = new Cmd(conn, """

                    INSERT INTO YeuCauDichVu
                        (SoHopDong, KhachHangId, HopDongId, HoTen, Sdt, LoaiYeuCau, TieuDe, NoiDung, TrangThai, NguoiPhuTrach, NgayTao, NgayCapNhat)
                    VALUES (@shd, @khid, @hdid, @ht, @sdt, @lyc, @td, @nd, @tt, @npt, @tg, @tg);
                    SELECT last_insert_rowid();"""))
                {
                    cmd.set("@shd", (nz(soHopDong, "")).strip());
                    cmd.set("@khid", khachHangId > 0 ? (Object)khachHangId : null);
                    cmd.set("@hdid", hopDongId > 0 ? (Object)hopDongId : null);
                    cmd.set("@ht", hoTen);
                    cmd.set("@sdt", (nz(sdt, "")).strip());
                    cmd.set("@lyc", isNullOrEmpty(loaiYeuCau) ? "Hỏi đáp" : loaiYeuCau);
                    cmd.set("@td", (nz(tieuDe, "")).strip());
                    cmd.set("@nd", (nz(noiDung, "")).strip());
                    cmd.set("@tt", "Mới");
                    cmd.set("@npt", (nz(nguoiPhuTrach, "")).strip());
                    cmd.set("@tg", gio);

                    long id = toLong(cmd.scalar());
                    ghiLichSuXuLyDichVu(conn, id, "Tạo yêu cầu dịch vụ mới.", nguoiPhuTrach);
                    loi.value = "";
                    DatabaseNhatKy.ghiNhatKy(nguoiPhuTrach, PhienDangNhap.getVaiTro(), "Dịch vụ sau bán hàng", "Thêm mới", "YeuCauDichVu#" + id,
                        ("Tạo yêu cầu dịch vụ \"" + (tieuDe) + "\" cho \"" + (hoTen) + "\" (loại: " + ((isNullOrEmpty(loaiYeuCau) ? "Hỏi đáp" : loaiYeuCau)) + ")."));
                    return id;
                }
            }
        }



        // Tạo yêu cầu dịch vụ mới (11.1/11.2/11.3 tuỳ loaiYeuCau). Trả Id, 0 nếu lỗi (xem loi).
        public static long themYeuCauDichVu(String soHopDong, String hoTen, String sdt, String loaiYeuCau, String tieuDe, String noiDung, String nguoiPhuTrach, Out<String> loi) throws Exception {
        return themYeuCauDichVu(soHopDong, hoTen, sdt, loaiYeuCau, tieuDe, noiDung, nguoiPhuTrach, loi, 0, 0);
    }



        // Tạo yêu cầu dịch vụ mới (11.1/11.2/11.3 tuỳ loaiYeuCau). Trả Id, 0 nếu lỗi (xem loi).
        public static long themYeuCauDichVu(String soHopDong, String hoTen, String sdt, String loaiYeuCau, String tieuDe, String noiDung, String nguoiPhuTrach, Out<String> loi, long khachHangId) throws Exception {
        return themYeuCauDichVu(soHopDong, hoTen, sdt, loaiYeuCau, tieuDe, noiDung, nguoiPhuTrach, loi, khachHangId, 0);
    }


        // Cập nhật thông tin yêu cầu dịch vụ (không đổi trạng thái - dùng CapNhatTrangThaiDichVu cho việc đó).
        public static boolean capNhatYeuCauDichVu(long id, String soHopDong, String hoTen, String sdt, String loaiYeuCau, String tieuDe, String noiDung, String nguoiPhuTrach, Out<String> loi, long khachHangId, long hopDongId) throws Exception {
            hoTen = (nz(hoTen, "")).strip();
            if (id <= 0 || isNullOrEmpty(hoTen))
            {
                loi.value = "Dữ liệu không hợp lệ.";
                return false;
            }

            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, """

                    UPDATE YeuCauDichVu SET
                        SoHopDong=@shd, KhachHangId=@khid, HopDongId=@hdid, HoTen=@ht, Sdt=@sdt, LoaiYeuCau=@lyc,
                        TieuDe=@td, NoiDung=@nd, NguoiPhuTrach=@npt, NgayCapNhat=@tg
                    WHERE Id=@id;"""))
                {
                    cmd.set("@shd", (nz(soHopDong, "")).strip());
                    cmd.set("@khid", khachHangId > 0 ? (Object)khachHangId : null);
                    cmd.set("@hdid", hopDongId > 0 ? (Object)hopDongId : null);
                    cmd.set("@ht", hoTen);
                    cmd.set("@sdt", (nz(sdt, "")).strip());
                    cmd.set("@lyc", nz(loaiYeuCau, ""));
                    cmd.set("@td", (nz(tieuDe, "")).strip());
                    cmd.set("@nd", (nz(noiDung, "")).strip());
                    cmd.set("@npt", (nz(nguoiPhuTrach, "")).strip());
                    cmd.set("@tg", ngayGio("yyyy-MM-dd HH:mm:ss"));
                    cmd.set("@id", id);
                    int soDong = cmd.exec();
                    loi.value = soDong > 0 ? "" : "Không tìm thấy yêu cầu dịch vụ để cập nhật.";
                    if (soDong > 0)
                        DatabaseNhatKy.ghiNhatKy(nguoiPhuTrach, PhienDangNhap.getVaiTro(), "Dịch vụ sau bán hàng", "Cập nhật", "YeuCauDichVu#" + id, ("Sửa yêu cầu dịch vụ \"" + (tieuDe) + "\" của \"" + (hoTen) + "\"."));
                    return soDong > 0;
                }
            }
        }



        // Cập nhật thông tin yêu cầu dịch vụ (không đổi trạng thái - dùng CapNhatTrangThaiDichVu cho việc đó).
        public static boolean capNhatYeuCauDichVu(long id, String soHopDong, String hoTen, String sdt, String loaiYeuCau, String tieuDe, String noiDung, String nguoiPhuTrach, Out<String> loi) throws Exception {
        return capNhatYeuCauDichVu(id, soHopDong, hoTen, sdt, loaiYeuCau, tieuDe, noiDung, nguoiPhuTrach, loi, 0, 0);
    }



        // Cập nhật thông tin yêu cầu dịch vụ (không đổi trạng thái - dùng CapNhatTrangThaiDichVu cho việc đó).
        public static boolean capNhatYeuCauDichVu(long id, String soHopDong, String hoTen, String sdt, String loaiYeuCau, String tieuDe, String noiDung, String nguoiPhuTrach, Out<String> loi, long khachHangId) throws Exception {
        return capNhatYeuCauDichVu(id, soHopDong, hoTen, sdt, loaiYeuCau, tieuDe, noiDung, nguoiPhuTrach, loi, khachHangId, 0);
    }


        // 11.4 Track Service Case: cập nhật trạng thái + ghi 1 dòng lịch sử xử lý.
        public static boolean capNhatTrangThaiDichVu(long id, String trangThaiMoi, String ghiChu, String nguoiThucHien, Out<String> loi) throws Exception {
            if (id <= 0 || isNullOrEmpty(trangThaiMoi))
            {
                loi.value = "Dữ liệu không hợp lệ.";
                return false;
            }

            String noiDungLichSu;
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "UPDATE YeuCauDichVu SET TrangThai=@tt, NgayCapNhat=@tg WHERE Id=@id;"))
                {
                    cmd.set("@tt", trangThaiMoi);
                    cmd.set("@tg", ngayGio("yyyy-MM-dd HH:mm:ss"));
                    cmd.set("@id", id);
                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy yêu cầu dịch vụ.";
                        return false;
                    }
                }

                noiDungLichSu = "Chuyển trạng thái sang: " + trangThaiMoi
                    + (isNullOrEmpty(ghiChu) ? "" : " — " + ghiChu.strip());
                ghiLichSuXuLyDichVu(conn, id, noiDungLichSu, nguoiThucHien);
            }
            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(nguoiThucHien, PhienDangNhap.getVaiTro(), "Dịch vụ sau bán hàng", "Đổi trạng thái", "YeuCauDichVu#" + id, noiDungLichSu);
            return true;
        }


        static void ghiLichSuXuLyDichVu(Connection conn, long yeuCauId, String noiDung, String nguoiThucHien) throws Exception {
            try (Cmd cmd = new Cmd(conn, """

                INSERT INTO LichSuXuLyDichVu (YeuCauId, NoiDung, NguoiThucHien, ThoiGian)
                VALUES (@yc, @nd, @nth, @tg);"""))
            {
                cmd.set("@yc", yeuCauId);
                cmd.set("@nd", nz(noiDung, ""));
                cmd.set("@nth", isNullOrEmpty(nguoiThucHien) ? "Hệ thống" : nguoiThucHien);
                cmd.set("@tg", ngayGio("yyyy-MM-dd HH:mm:ss"));
                cmd.exec();
            }
        }


        // 11.4 Track Service Case: lấy toàn bộ nhật ký xử lý của 1 ca dịch vụ, mới nhất trước.
        public static List<Map<String, Object>> layLichSuXuLyDichVu(long yeuCauId) throws Exception {
            var ketQua = new ArrayList<Map<String, Object>>();
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "SELECT * FROM LichSuXuLyDichVu WHERE YeuCauId=@yc ORDER BY Id DESC;"))
                {
                    cmd.set("@yc", yeuCauId);
                    try (Rows reader = cmd.query())
                    {
                        while (reader.read())
                        {
                            ketQua.add(JsonHelper.obj("id", reader.lng("Id"), "noidung", reader.str("NoiDung"), "nguoithuchien", reader.str("NguoiThucHien"), "thoigian", reader.str("ThoiGian")));
                        }
                    }
                }
            }
            return ketQua;
        }


        public static String layTenYeuCauDichVu(long id) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "SELECT HoTen FROM YeuCauDichVu WHERE Id=@id;"))
                {
                    cmd.set("@id", id);
                    var kq = cmd.scalar();
                    return kq == null ? "" : str(kq);
                }
            }
        }


        public static boolean xoaYeuCauDichVu(long id, Out<String> loi) throws Exception {
            String tenYC = layTenYeuCauDichVu(id);
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmdLs = new Cmd(conn, "DELETE FROM LichSuXuLyDichVu WHERE YeuCauId=@id;"))
                {
                    cmdLs.set("@id", id);
                    cmdLs.exec();
                }
                try (Cmd cmd = new Cmd(conn, "DELETE FROM YeuCauDichVu WHERE Id=@id;"))
                {
                    cmd.set("@id", id);
                    int soDong = cmd.exec();
                    loi.value = soDong > 0 ? "" : "Không tìm thấy yêu cầu dịch vụ để xoá.";
                    if (soDong > 0)
                        DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Dịch vụ sau bán hàng", "Xóa", "YeuCauDichVu#" + id, ("Xoá yêu cầu dịch vụ của \"" + (tenYC) + "\"."));
                    return soDong > 0;
                }
            }
        }
}
