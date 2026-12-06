package com.hosobaohiem.web.db;

import static com.hosobaohiem.web.infrastructure.Cs.*;
import com.hosobaohiem.web.infrastructure.*;
import com.hosobaohiem.web.db.*;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

public final class DatabaseKhachHang360 {

        // Lấy thông tin cơ bản 1 khách hàng theo Id. Trả null nếu không tìm thấy.
        public static Map<String, Object> layKhachHangTheoId(long id) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "SELECT Id, Ten, Sdt, NgaySinh, Email, DiaChi FROM KhachHang WHERE Id=@id;"))
                {
                    cmd.set("@id", id);
                    try (Rows reader = cmd.query())
                    {
                        if (!reader.read()) return null;
                        return JsonHelper.obj("id", reader.lng("Id"), "ten", reader.str("Ten"), "sdt", reader.str("Sdt"), "ngaysinh", reader.str("NgaySinh"), "email", reader.str("Email"), "diachi", reader.str("DiaChi"));
                    }
                }
            }
        }


        // 
        // Tổng hợp toàn bộ "hành trình" của 1 khách hàng: Lead nguồn, lịch hẹn chăm sóc,
        // FNA, báo giá, hồ sơ yêu cầu, hợp đồng và yêu cầu dịch vụ sau bán hàng liên quan —
        // tất cả truy theo cùng 1 KhachHangId. Trả về null nếu không tìm thấy khách hàng.
        // 
        public static Map<String, Object> layHanhTrinh360(long khachHangId) throws Exception {
            var khachHang = layKhachHangTheoId(khachHangId);
            if (khachHang == null) return null;

            try (Connection conn = Database.moKetNoi())
            {
                var leads = truyVanTheoKhachHang(conn,
                    """
SELECT Id, HoTen, Sdt, NguonLead, TrangThai, NguoiPhuTrach, NgayTao
                      FROM Lead WHERE KhachHangId=@id ORDER BY Id DESC;""", khachHangId,
                    r -> JsonHelper.obj("id", r.lng("Id"), "hoten", r.str("HoTen"), "sdt", r.str("Sdt"), "nguonlead", r.str("NguonLead"), "trangthai", r.str("TrangThai"), "nguoiphutrach", r.str("NguoiPhuTrach"), "ngaytao", r.str("NgayTao")));

                var lichHen = truyVanTheoKhachHang(conn,
                    """
SELECT Id, TieuDe, NgayHen, GioHen, DiaDiem, TrangThai, NguoiPhuTrach
                      FROM LichHen WHERE KhachHangId=@id ORDER BY NgayHen DESC, GioHen DESC;""", khachHangId,
                    r -> JsonHelper.obj("id", r.lng("Id"), "tieude", r.str("TieuDe"), "ngayhen", r.str("NgayHen"), "giohen", r.str("GioHen"), "diadiem", r.str("DiaDiem"), "trangthai", r.str("TrangThai"), "nguoiphutrach", r.str("NguoiPhuTrach")));

                var fna = truyVanTheoKhachHang(conn,
                    """
SELECT Id, MaFNA, ThuNhapHangThang, ChiTieuHangThang, NgayTao
                      FROM NhuCauTaiChinh WHERE KhachHangId=@id ORDER BY Id DESC;""", khachHangId,
                    r -> JsonHelper.obj("id", r.lng("Id"), "mafna", r.str("MaFNA"), "thunhap", r.str("ThuNhapHangThang"), "chitieu", r.str("ChiTieuHangThang"), "ngaytao", r.str("NgayTao")));

                var baoGia = truyVanTheoKhachHang(conn,
                    """
SELECT Id, MaBaoGia, TenSanPham, TenGoi, TrangThai, NgayTao
                      FROM BaoGia WHERE KhachHangId=@id ORDER BY Id DESC;""", khachHangId,
                    r -> JsonHelper.obj("id", r.lng("Id"), "mabaogia", r.str("MaBaoGia"), "tensanpham", r.str("TenSanPham"), "tengoi", r.str("TenGoi"), "trangthai", r.str("TrangThai"), "ngaytao", r.str("NgayTao")));

                var hoSo = truyVanTheoKhachHang(conn,
                    """
SELECT MaHoSo, Ndbh_HoTen, Sp_SanPham, Kh_Plan, TrangThai, NgayTao
                      FROM HoSoYeuCau WHERE KhachHangId=@id ORDER BY NgayTao DESC;""", khachHangId,
                    r -> JsonHelper.obj("mahoso", r.str("MaHoSo"), "hoten", r.str("Ndbh_HoTen"), "sanpham", r.str("Sp_SanPham"), "plan", r.str("Kh_Plan"), "trangthai", r.str("TrangThai"), "ngaytao", r.str("NgayTao")));

                var hopDong = truyVanTheoKhachHang(conn,
                    """
SELECT Id, MaHopDong, MaHoSo, TenSanPham, TenGoi, TrangThai, NgayHieuLuc, NgayTao
                      FROM HopDong WHERE KhachHangId=@id ORDER BY Id DESC;""", khachHangId,
                    r -> JsonHelper.obj("id", r.lng("Id"), "mahopdong", r.str("MaHopDong"), "mahoso", r.isNull("MaHoSo") ? "" : r.str("MaHoSo"), "tensanpham", r.str("TenSanPham"), "tengoi", r.str("TenGoi"), "trangthai", r.str("TrangThai"), "ngayhieuluc", r.str("NgayHieuLuc"), "ngaytao", r.str("NgayTao")));

                var dichVu = truyVanTheoKhachHang(conn,
                    """
SELECT Id, SoHopDong, LoaiYeuCau, TieuDe, TrangThai, NgayTao
                      FROM YeuCauDichVu WHERE KhachHangId=@id ORDER BY Id DESC;""", khachHangId,
                    r -> JsonHelper.obj("id", r.lng("Id"), "sohopdong", r.str("SoHopDong"), "loaiyeucau", r.str("LoaiYeuCau"), "tieude", r.str("TieuDe"), "trangthai", r.str("TrangThai"), "ngaytao", r.str("NgayTao")));

                return JsonHelper.obj("khachhang", khachHang, "lead", leads, "lichhen", lichHen, "fna", fna, "baogia", baoGia, "hoso", hoSo, "hopdong", hopDong, "dichvu", dichVu);
            }
        }


        static List<Map<String, Object>> truyVanTheoKhachHang(Connection conn, String sql, long khachHangId, RowMapper docHang) throws Exception {
            var ketQua = new ArrayList<Map<String, Object>>();
            try (Cmd cmd = new Cmd(conn, sql))
            {
                cmd.set("@id", khachHangId);
                try (Rows reader = cmd.query())
                {
                    while (reader.read()) ketQua.add(docHang.map(reader));
                }
            }
            return ketQua;
        }
}
