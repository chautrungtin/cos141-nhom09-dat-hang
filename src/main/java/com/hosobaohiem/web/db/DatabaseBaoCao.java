package com.hosobaohiem.web.db;

import static com.hosobaohiem.web.infrastructure.Cs.*;
import com.hosobaohiem.web.infrastructure.*;
import com.hosobaohiem.web.db.*;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

public final class DatabaseBaoCao {

        // 
        // Lấy số liệu tổng quan (dashboard) cho trang Báo cáo:
        // tổng số khách hàng, lead, lịch hẹn, báo giá, hợp đồng hiệu lực, doanh thu phí định kỳ ước tính.
        // 
        public static Map<String, Object> layThongKeTongQuan() throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                long tongKhachHang = toLong(Database.thucThiScalar(conn, "SELECT COUNT(*) FROM KhachHang;"));
                long tongLead = toLong(Database.thucThiScalar(conn, "SELECT COUNT(*) FROM Lead;"));
                long leadChuyenDoi = toLong(Database.thucThiScalar(conn, "SELECT COUNT(*) FROM Lead WHERE TrangThai='Đã chuyển đổi';"));
                long tongLichHen = toLong(Database.thucThiScalar(conn, "SELECT COUNT(*) FROM LichHen;"));
                long lichHenSapToi = toLong(Database.thucThiScalar(conn,
                    "SELECT COUNT(*) FROM LichHen WHERE NgayHen >= date('now') AND TrangThai IN ('Chờ xác nhận','Đã xác nhận');"));
                long tongBaoGia = toLong(Database.thucThiScalar(conn, "SELECT COUNT(*) FROM BaoGia;"));
                long baoGiaDongY = toLong(Database.thucThiScalar(conn, "SELECT COUNT(*) FROM BaoGia WHERE TrangThai='Khách đồng ý';"));
                long tongHopDong = toLong(Database.thucThiScalar(conn, "SELECT COUNT(*) FROM HopDong;"));
                long hopDongHieuLuc = toLong(Database.thucThiScalar(conn, "SELECT COUNT(*) FROM HopDong WHERE TrangThai='Hiệu lực';"));

                return JsonHelper.obj("tongkhachhang", tongKhachHang, "tonglead", tongLead, "leadchuyendoi", leadChuyenDoi, "tonglichhen", tongLichHen, "lichhensaptoi", lichHenSapToi, "tongbaogia", tongBaoGia, "baogiadongy", baoGiaDongY, "tonghopdong", tongHopDong, "hopdonghieuluc", hopDongHieuLuc);
            }
        }


        // Số lượng Lead theo từng trạng thái (dùng vẽ biểu đồ phễu chuyển đổi).
        public static List<Map<String, Object>> thongKeLeadTheoTrangThai() throws Exception {
            return demTheoCot("Lead", "TrangThai", DatabaseLead.DanhSachTrangThaiLead);
        }


        // Số lượng Báo giá theo từng trạng thái.
        public static List<Map<String, Object>> thongKeBaoGiaTheoTrangThai() throws Exception {
            return demTheoCot("BaoGia", "TrangThai", DatabaseBaoGia.DanhSachTrangThaiBaoGia);
        }


        // Số lượng Hợp đồng theo từng trạng thái.
        public static List<Map<String, Object>> thongKeHopDongTheoTrangThai() throws Exception {
            return demTheoCot("HopDong", "TrangThai", DatabaseHopDong.DanhSachTrangThaiHopDong);
        }


        // Số lượng hợp đồng đã ký theo từng sản phẩm (top sản phẩm bán chạy).
        public static List<Map<String, Object>> thongKeHopDongTheoSanPham() throws Exception {
            var ketQua = new ArrayList<Map<String, Object>>();
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, """

                    SELECT TenSanPham, COUNT(*) AS SoLuong
                    FROM HopDong
                    WHERE TenSanPham IS NOT NULL AND TenSanPham != ''
                    GROUP BY TenSanPham
                    ORDER BY SoLuong DESC;"""))
                {
                    try (Rows reader = cmd.query())
                    {
                        while (reader.read())
                        {
                            ketQua.add(JsonHelper.obj("nhan", reader.str("TenSanPham"), "soluong", reader.lng("SoLuong")));
                        }
                    }
                }
            }
            return ketQua;
        }


        // Số lượng lead + hợp đồng đã chuyển đổi/ký theo từng người phụ trách (hiệu suất tư vấn viên).
        public static List<Map<String, Object>> thongKeHieuSuatNguoiPhuTrach() throws Exception {
            var ketQua = new LinkedHashMap<String, Map<String, Object>>();

            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, """

                    SELECT NguoiPhuTrach, COUNT(*) AS SoLuong
                    FROM Lead
                    WHERE NguoiPhuTrach IS NOT NULL AND NguoiPhuTrach != ''
                    GROUP BY NguoiPhuTrach;"""))
                {
                    try (Rows reader = cmd.query())
                    {
                        while (reader.read())
                        {
                            String nguoi = reader.str("NguoiPhuTrach");
                            if (!ketQua.containsKey(nguoi))
                                ketQua.put(nguoi, JsonHelper.obj("nguoiphutrach", nguoi, "solead", 0L, "sohopdong", 0L));
                            ketQua.get(nguoi).put("solead", reader.lng("SoLuong"));
                        }
                    }
                }

                try (Cmd cmd = new Cmd(conn, """

                    SELECT NguoiPhuTrach, COUNT(*) AS SoLuong
                    FROM HopDong
                    WHERE NguoiPhuTrach IS NOT NULL AND NguoiPhuTrach != ''
                    GROUP BY NguoiPhuTrach;"""))
                {
                    try (Rows reader = cmd.query())
                    {
                        while (reader.read())
                        {
                            String nguoi = reader.str("NguoiPhuTrach");
                            if (!ketQua.containsKey(nguoi))
                                ketQua.put(nguoi, JsonHelper.obj("nguoiphutrach", nguoi, "solead", 0L, "sohopdong", 0L));
                            ketQua.get(nguoi).put("sohopdong", reader.lng("SoLuong"));
                        }
                    }
                }
            }

            var danhSach = new ArrayList<Map<String, Object>>(ketQua.values());
            danhSach.sort((a, b) -> Long.compare(toLong(b.get("sohopdong")), toLong(a.get("sohopdong"))));
            return danhSach;
        }


        // Số lượng hợp đồng mới theo từng tháng (dựa trên NgayKy), dùng vẽ biểu đồ theo thời gian.
        public static List<Map<String, Object>> thongKeHopDongTheoThang(int soThangGanNhat) throws Exception {
            var ketQua = new ArrayList<Map<String, Object>>();
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, """

                    SELECT strftime('%Y-%m', NgayKy) AS Thang, COUNT(*) AS SoLuong
                    FROM HopDong
                    WHERE NgayKy IS NOT NULL AND NgayKy != ''
                    GROUP BY Thang
                    ORDER BY Thang DESC
                    LIMIT @soThang;"""))
                {
                    cmd.set("@soThang", soThangGanNhat);
                    try (Rows reader = cmd.query())
                    {
                        while (reader.read())
                        {
                            ketQua.add(JsonHelper.obj("nhan", reader.str("Thang"), "soluong", reader.lng("SoLuong")));
                        }
                    }
                }
            }
            Collections.reverse(ketQua);
            return ketQua;
        }


        // 
        // Đếm số dòng của 1 bảng, gom theo giá trị của 1 cột, đảm bảo đủ mọi giá trị chuẩn hoá
        // (kể cả khi số lượng = 0) để vẽ biểu đồ đầy đủ danh mục.
        // 
        static List<Map<String, Object>> demTheoCot(String tenBang, String tenCot, String[] danhSachGiaTri) throws Exception {
            var demDuoc = new LinkedHashMap<String, Long>();
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, ("SELECT " + (tenCot) + " AS Gia, COUNT(*) AS SoLuong FROM " + (tenBang) + " GROUP BY " + (tenCot) + ";")))
                {
                    try (Rows reader = cmd.query())
                    {
                        while (reader.read())
                        {
                            demDuoc.put(reader.str("Gia"), reader.lng("SoLuong"));
                        }
                    }
                }
            }

            var ketQua = new ArrayList<Map<String, Object>>();
            for (var giaTri : danhSachGiaTri)
            {
                ketQua.add(JsonHelper.obj("nhan", giaTri, "soluong", demDuoc.containsKey(giaTri) ? demDuoc.get(giaTri) : 0L));
            }
            return ketQua;
        }
}
