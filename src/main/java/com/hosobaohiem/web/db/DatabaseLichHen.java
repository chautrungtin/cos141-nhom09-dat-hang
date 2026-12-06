package com.hosobaohiem.web.db;

import static com.hosobaohiem.web.infrastructure.Cs.*;
import com.hosobaohiem.web.infrastructure.*;
import com.hosobaohiem.web.db.*;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

public final class DatabaseLichHen {

        // Tạo bảng LichHen và index liên quan. Gọi từ KhoiTao() trong Database.Core.cs.
        public static void khoiTaoLichHen(Connection conn) throws Exception {
            Database.thucThi(conn, """

                CREATE TABLE IF NOT EXISTS LichHen (
                    Id INTEGER PRIMARY KEY AUTOINCREMENT,
                    TenKhachHang TEXT NOT NULL,
                    SdtKhachHang TEXT,
                    KhachHangId INTEGER,
                    LeadId INTEGER,
                    TieuDe TEXT,
                    NgayHen TEXT,
                    GioHen TEXT,
                    DiaDiem TEXT,
                    NoiDung TEXT,
                    NguoiPhuTrach TEXT,
                    TrangThai TEXT,
                    GhiChu TEXT,
                    NgayTao TEXT
                );""");

            Database.thucThi(conn, "CREATE INDEX IF NOT EXISTS idx_lichhen_ngay ON LichHen(NgayHen);");
            Database.thucThi(conn, "CREATE INDEX IF NOT EXISTS idx_lichhen_trangthai ON LichHen(TrangThai);");

            // 3.5 SET REMINDER: số phút muốn được nhắc trước giờ hẹn (0/rỗng = không nhắc).
            Database.themCotNeuChua(conn, "LichHen", "PhutNhacTruoc", "INTEGER");

            // 3.4 RECORD MEETING RESULT: kết quả cuộc hẹn (tách biệt khỏi Ghi chú chung khi đặt lịch).
            Database.themCotNeuChua(conn, "LichHen", "KetQuaCuocHen", "TEXT");
        }


        // Các kết quả cuộc hẹn chuẩn hoá dùng cho combobox ở giao diện (3.4 Record Meeting Result).
        public static final String[] DanhSachKetQuaCuocHen = new String[] {"Chưa có kết quả", "Khách quan tâm - hẹn gặp lại", "Khách chưa quyết định", "Khách từ chối", "Chốt hợp đồng", "Không liên hệ được"};


        // Các mốc nhắc hẹn chuẩn hoá dùng cho combobox ở giao diện (phút).
        public static final int[] DanhSachPhutNhacTruoc = new int[] {0, 15, 30, 60, 120, 1440};


        // Các trạng thái Lịch hẹn chuẩn hoá dùng chung cho UI (combobox, filter...)
        public static final String[] DanhSachTrangThaiLichHen = new String[] {"Chờ xác nhận", "Đã xác nhận", "Hoàn thành", "Đã hủy"};


        // Thêm lịch hẹn mới. Trả về Id vừa tạo, 0 nếu lỗi (xem loi).
        public static long themLichHenMoi(String tenKhachHang, String sdtKhachHang, long khachHangId, long leadId, String tieuDe, String ngayHen, String gioHen, String diaDiem, String noiDung, String nguoiPhuTrach, String ghiChu, int phutNhacTruoc, Out<String> loi) throws Exception {
            tenKhachHang = (nz(tenKhachHang, "")).strip();
            if (isNullOrEmpty(tenKhachHang))
            {
                loi.value = "Tên khách hàng/liên hệ không được để trống.";
                return 0;
            }
            if (isNullOrEmpty(ngayHen))
            {
                loi.value = "Vui lòng chọn ngày hẹn.";
                return 0;
            }

            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, """

                    INSERT INTO LichHen
                        (TenKhachHang, SdtKhachHang, KhachHangId, LeadId, TieuDe, NgayHen, GioHen, DiaDiem, NoiDung, NguoiPhuTrach, TrangThai, GhiChu, NgayTao, PhutNhacTruoc)
                    VALUES
                        (@ten, @sdt, @khid, @lid, @tieude, @ngay, @gio, @diadiem, @noidung, @npt, 'Chờ xác nhận', @gc, @nt, @pnt);"""))
                {
                    cmd.set("@ten", tenKhachHang);
                    cmd.set("@sdt", nz(sdtKhachHang, ""));
                    cmd.set("@khid", khachHangId > 0 ? (Object)khachHangId : null);
                    cmd.set("@lid", leadId > 0 ? (Object)leadId : null);
                    cmd.set("@tieude", nz(tieuDe, ""));
                    cmd.set("@ngay", nz(ngayHen, ""));
                    cmd.set("@gio", nz(gioHen, ""));
                    cmd.set("@diadiem", nz(diaDiem, ""));
                    cmd.set("@noidung", nz(noiDung, ""));
                    cmd.set("@npt", nz(nguoiPhuTrach, ""));
                    cmd.set("@gc", nz(ghiChu, ""));
                    cmd.set("@nt", ngayGio("yyyy-MM-dd HH:mm:ss"));
                    cmd.set("@pnt", phutNhacTruoc);
                    cmd.exec();
                }

                try (Cmd cmdId = new Cmd(conn, "SELECT last_insert_rowid();"))
                {
                    loi.value = "";
                    long lhId = toLong(cmdId.scalar());
                    DatabaseNhatKy.ghiNhatKy(nguoiPhuTrach, PhienDangNhap.getVaiTro(), "Lịch hẹn", "Thêm mới", "LichHen#" + lhId, ("Tạo lịch hẹn \"" + (tieuDe) + "\" với \"" + (tenKhachHang) + "\" ngày " + (ngayHen) + "."));
                    return lhId;
                }
            }
        }


        // Cập nhật lịch hẹn theo Id.
        public static boolean capNhatLichHen(long id, String tenKhachHang, String sdtKhachHang, String tieuDe, String ngayHen, String gioHen, String diaDiem, String noiDung, String nguoiPhuTrach, String ghiChu, int phutNhacTruoc, Out<String> loi) throws Exception {
            tenKhachHang = (nz(tenKhachHang, "")).strip();
            if (isNullOrEmpty(tenKhachHang))
            {
                loi.value = "Tên khách hàng/liên hệ không được để trống.";
                return false;
            }
            if (isNullOrEmpty(ngayHen))
            {
                loi.value = "Vui lòng chọn ngày hẹn.";
                return false;
            }

            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, """

                    UPDATE LichHen SET
                        TenKhachHang=@ten, SdtKhachHang=@sdt, TieuDe=@tieude, NgayHen=@ngay, GioHen=@gio,
                        DiaDiem=@diadiem, NoiDung=@noidung, NguoiPhuTrach=@npt, GhiChu=@gc, PhutNhacTruoc=@pnt
                    WHERE Id=@id;"""))
                {
                    cmd.set("@ten", tenKhachHang);
                    cmd.set("@sdt", nz(sdtKhachHang, ""));
                    cmd.set("@tieude", nz(tieuDe, ""));
                    cmd.set("@ngay", nz(ngayHen, ""));
                    cmd.set("@gio", nz(gioHen, ""));
                    cmd.set("@diadiem", nz(diaDiem, ""));
                    cmd.set("@noidung", nz(noiDung, ""));
                    cmd.set("@npt", nz(nguoiPhuTrach, ""));
                    cmd.set("@gc", nz(ghiChu, ""));
                    cmd.set("@pnt", phutNhacTruoc);
                    cmd.set("@id", id);

                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy lịch hẹn cần cập nhật.";
                        return false;
                    }
                }
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(nguoiPhuTrach, PhienDangNhap.getVaiTro(), "Lịch hẹn", "Cập nhật", "LichHen#" + id, ("Sửa lịch hẹn \"" + (tieuDe) + "\" với \"" + (tenKhachHang) + "\"."));
            return true;
        }


        // Cập nhật trạng thái lịch hẹn (Chờ xác nhận, Đã xác nhận, Hoàn thành, Đã hủy).
        // ketQuaCuocHen (3.4 Record Meeting Result) ghi nhận kết quả riêng biệt, thường điền khi chuyển sang "Hoàn thành".
        public static boolean capNhatTrangThaiLichHen(long id, String trangThaiMoi, String ketQuaCuocHen, Out<String> loi) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "UPDATE LichHen SET TrangThai=@tt, KetQuaCuocHen=@kq WHERE Id=@id;"))
                {
                    cmd.set("@tt", nz(trangThaiMoi, ""));
                    cmd.set("@kq", nz(ketQuaCuocHen, ""));
                    cmd.set("@id", id);

                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy lịch hẹn cần cập nhật trạng thái.";
                        return false;
                    }
                }
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Lịch hẹn", "Đổi trạng thái", "LichHen#" + id, ("Chuyển trạng thái lịch hẹn sang \"" + (trangThaiMoi) + "\"") + (isNullOrWhiteSpace(ketQuaCuocHen) ? "." : (", kết quả: " + (ketQuaCuocHen) + ".")));
            return true;
        }


        // 
        // Tìm lịch hẹn theo tên/SĐT, lọc thêm theo trạng thái và khoảng ngày (rỗng = không lọc).
        // Sắp xếp theo ngày/giờ hẹn tăng dần (lịch hẹn gần nhất lên trước).
        // 
        public static List<Map<String, Object>> timLichHen(String tuKhoa, String trangThai, String tuNgay, String denNgay) throws Exception {
            var ketQua = new ArrayList<Map<String, Object>>();
            try (Connection conn = Database.moKetNoi())
            {
                String sql = """
SELECT Id, TenKhachHang, SdtKhachHang, KhachHangId, LeadId, TieuDe, NgayHen, GioHen,
                                       DiaDiem, NoiDung, NguoiPhuTrach, TrangThai, GhiChu, NgayTao, PhutNhacTruoc, KetQuaCuocHen
                                FROM LichHen
                                WHERE (@kw = '' OR TenKhachHang LIKE @like OR SdtKhachHang LIKE @like)
                                  AND (@tt = '' OR TrangThai = @tt)
                                  AND (@tu = '' OR NgayHen >= @tu)
                                  AND (@den = '' OR NgayHen <= @den)
                                ORDER BY NgayHen ASC, GioHen ASC;""";
                try (Cmd cmd = new Cmd(conn, sql))
                {
                    cmd.set("@kw", nz(tuKhoa, ""));
                    cmd.set("@like", "%" + (nz(tuKhoa, "")) + "%");
                    cmd.set("@tt", nz(trangThai, ""));
                    cmd.set("@tu", nz(tuNgay, ""));
                    cmd.set("@den", nz(denNgay, ""));
                    try (Rows reader = cmd.query())
                    {
                        while (reader.read())
                        {
                            ketQua.add(JsonHelper.obj("id", reader.lng("Id"), "tenkhachhang", reader.str("TenKhachHang"), "sdtkhachhang", reader.str("SdtKhachHang"), "khachhangid", reader.isNull("KhachHangId") ? 0 : reader.lng("KhachHangId"), "leadid", reader.isNull("LeadId") ? 0 : reader.lng("LeadId"), "tieude", reader.str("TieuDe"), "ngayhen", reader.str("NgayHen"), "giohen", reader.str("GioHen"), "diadiem", reader.str("DiaDiem"), "noidung", reader.str("NoiDung"), "nguoiphutrach", reader.str("NguoiPhuTrach"), "trangthai", reader.str("TrangThai"), "ghichu", reader.str("GhiChu"), "ngaytao", reader.str("NgayTao"), "phutnhactruoc", reader.isNull("PhutNhacTruoc") ? 0 : reader.integer("PhutNhacTruoc"), "ketquacuochen", reader.isNull("KetQuaCuocHen") ? "" : reader.str("KetQuaCuocHen")));
                        }
                    }
                }
            }
            return ketQua;
        }


        // 
        // 3.5 SET REMINDER: lấy các lịch hẹn "cần nhắc ngay" - còn hiệu lực (chưa Hoàn thành/Đã hủy),
        // có đặt PhutNhacTruoc > 0, và thời điểm hiện tại đã nằm trong khoảng [giờ hẹn - phút nhắc, giờ hẹn].
        // Dùng để hiển thị banner nhắc nhở trên giao diện (trangchu.html / lichhen.html).
        // 
        public static List<Map<String, Object>> layLichHenCanNhac() throws Exception {
            var ketQua = new ArrayList<Map<String, Object>>();
            LocalDateTime baygio = LocalDateTime.now();

            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, """

                    SELECT Id, TenKhachHang, SdtKhachHang, TieuDe, NgayHen, GioHen, DiaDiem, TrangThai, PhutNhacTruoc
                    FROM LichHen
                    WHERE TrangThai NOT IN ('Hoàn thành', 'Đã hủy')
                      AND PhutNhacTruoc IS NOT NULL AND PhutNhacTruoc > 0
                      AND NgayHen IS NOT NULL AND NgayHen != '';"""); Rows reader = cmd.query())
                {
                    while (reader.read())
                    {
                        String ngay = reader.str("NgayHen");
                        String gio = reader.isNull("GioHen") ? "" : reader.str("GioHen");
                        int phut = reader.integer("PhutNhacTruoc");

                        LocalDateTime gioHenDt = tryParseDateTime(ngay + " " + (isNullOrEmpty(gio) ? "00:00" : gio));
                        if (gioHenDt == null) continue;

                        LocalDateTime batDauNhac = gioHenDt.minusMinutes(phut);
                        if (!baygio.isBefore(batDauNhac) && !baygio.isAfter(gioHenDt))
                        {
                            ketQua.add(JsonHelper.obj("id", reader.lng("Id"), "tenkhachhang", reader.str("TenKhachHang"), "sdtkhachhang", reader.str("SdtKhachHang"), "tieude", reader.str("TieuDe"), "ngayhen", ngay, "giohen", gio, "diadiem", reader.str("DiaDiem"), "phutconlai", (int) Math.rint(java.time.Duration.between(baygio, gioHenDt).toMillis() / 60000.0)));
                        }
                    }
                }
            }
            return ketQua;
        }


        // Xóa lịch hẹn theo Id.
        public static boolean xoaLichHen(long id, Out<String> loi) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "DELETE FROM LichHen WHERE Id=@id;"))
                {
                    cmd.set("@id", id);
                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy lịch hẹn cần xóa.";
                        return false;
                    }
                }
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Lịch hẹn", "Xóa", "LichHen#" + id, "Xoá lịch hẹn.");
            return true;
        }
}
