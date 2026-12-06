package com.hosobaohiem.web.db;

import static com.hosobaohiem.web.infrastructure.Cs.*;
import com.hosobaohiem.web.infrastructure.*;
import com.hosobaohiem.web.db.*;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

public final class DatabaseHoSoYeuCau {

        // Tạo bảng HoSoYeuCau, HoSoFile và index liên quan. Gọi từ KhoiTao() trong Database.Core.cs.
        public static void khoiTaoHoSo(Connection conn) throws Exception {
            Database.thucThi(conn, """

                CREATE TABLE IF NOT EXISTS HoSoYeuCau (
                    Id INTEGER PRIMARY KEY AUTOINCREMENT,
                    MaHoSo TEXT UNIQUE,
                    DraftId TEXT,
                    KhachHangId INTEGER,
                    Ndbh_HoTen TEXT, Ndbh_NgaySinh TEXT, Ndbh_GioiTinh TEXT, Ndbh_Cccd TEXT,
                    Ndbh_NgayCap TEXT, Ndbh_NoiCap TEXT, Ndbh_Email TEXT, Ndbh_Sdt TEXT,
                    Ndbh_DiaChi TEXT, Ndbh_NgheNghiep TEXT,
                    Sp_Nhom TEXT, Sp_SanPham TEXT, Sp_ThoiHanBH TEXT, Sp_ThoiHanDP TEXT,
                    Kh_Plan TEXT, Kh_SoTien TEXT, Kh_PhiDinhKy TEXT, Kh_PhuongThuc TEXT, Kh_NgayDong TEXT,
                    SucKhoe_Q1 TEXT, SucKhoe_Q2 TEXT, SucKhoe_Q3 TEXT, SucKhoe_Q4 TEXT,
                    NgayTao TEXT,
                    TrangThai TEXT
                );""");

            Database.thucThi(conn, """

                CREATE TABLE IF NOT EXISTS HoSoFile (
                    Id INTEGER PRIMARY KEY AUTOINCREMENT,
                    DraftId TEXT NOT NULL,
                    DocIndex INTEGER,
                    TenFile TEXT,
                    DuongDan TEXT
                );""");

            Database.thucThi(conn, """

                CREATE TABLE IF NOT EXISTS LichSuHoSo (
                    Id INTEGER PRIMARY KEY AUTOINCREMENT,
                    MaHoSo TEXT NOT NULL,
                    TrangThai TEXT,
                    NguoiThucHien TEXT,
                    GhiChu TEXT,
                    ThoiGian TEXT
                );""");

            Database.thucThi(conn, "CREATE INDEX IF NOT EXISTS idx_hoso_mahoso ON HoSoYeuCau(MaHoSo);");
            Database.thucThi(conn, "CREATE INDEX IF NOT EXISTS idx_lichsuhoso_mahoso ON LichSuHoSo(MaHoSo);");

            // Migration: theo dõi ai đang thẩm định / ai đang quản lý hồ sơ (cho CSDL tạo từ trước).
            Database.themCotNeuChua(conn, "HoSoYeuCau", "NguoiThamDinh", "TEXT");
            Database.themCotNeuChua(conn, "HoSoYeuCau", "NguoiQuanLy", "TEXT");

            // Migration: nhóm 8. Document Management — phân loại tài liệu (8.3), gắn cờ đã xác minh (8.2),
            // quản lý phiên bản (8.4) cho các file đính kèm hồ sơ (cho CSDL tạo từ trước khi có các cột này).
            Database.themCotNeuChua(conn, "HoSoFile", "LoaiTaiLieu", "TEXT");
            Database.themCotNeuChua(conn, "HoSoFile", "DaXacMinh", "INTEGER");
            Database.themCotNeuChua(conn, "HoSoFile", "PhienBan", "INTEGER");
            Database.themCotNeuChua(conn, "HoSoFile", "NgayTai", "TEXT");
            Database.themCotNeuChua(conn, "HoSoFile", "NguoiTai", "TEXT");
            Database.thucThi(conn, "UPDATE HoSoFile SET PhienBan=1 WHERE PhienBan IS NULL;");
            Database.thucThi(conn, "UPDATE HoSoFile SET DaXacMinh=0 WHERE DaXacMinh IS NULL;");
        }


        // Danh sách loại tài liệu chuẩn hoá dùng chung cho UI (combobox phân loại tài liệu - 8.3).
        public static final String[] DanhSachLoaiTaiLieu = new String[] {"CMND/CCCD", "Giấy khám sức khỏe", "Hợp đồng đã ký", "Ủy nhiệm chi/Chứng từ thanh toán", "Giấy tờ chứng minh thu nhập", "Khác"};


        // Tạo mới 1 hồ sơ yêu cầu bảo hiểm, trả về mã hồ sơ vừa sinh.
        public static String taoHoSoYeuCau(Map<String, Object> d) throws Exception {
            String maHoSo = "HSYCBH-" + LocalDateTime.now().getYear() + "-" + ngayGio("MMddHHmmss");

            try (Connection conn = Database.moKetNoi())
            {
                String sql = """
INSERT INTO HoSoYeuCau
                    (MaHoSo, DraftId, KhachHangId,
                     Ndbh_HoTen, Ndbh_NgaySinh, Ndbh_GioiTinh, Ndbh_Cccd, Ndbh_NgayCap, Ndbh_NoiCap, Ndbh_Email, Ndbh_Sdt, Ndbh_DiaChi, Ndbh_NgheNghiep,
                     Sp_Nhom, Sp_SanPham, Sp_ThoiHanBH, Sp_ThoiHanDP,
                     Kh_Plan, Kh_SoTien, Kh_PhiDinhKy, Kh_PhuongThuc, Kh_NgayDong,
                     SucKhoe_Q1, SucKhoe_Q2, SucKhoe_Q3, SucKhoe_Q4,
                     NgayTao, TrangThai)
                    VALUES
                    (@mahoso, @draftid, @khid,
                     @hoten, @ngaysinh, @gioitinh, @cccd, @ngaycap, @noicap, @email, @sdt, @diachi, @nghenghiep,
                     @nhom, @sanpham, @thoihanbh, @thoihandp,
                     @plan, @sotien, @phidinhky, @phuongthuc, @ngaydong,
                     @q1, @q2, @q3, @q4,
                     @ngaytao, 'Chờ thẩm định');""";

                try (Cmd cmd = new Cmd(conn, sql))
                {
                    cmd.set("@mahoso", maHoSo);
                    cmd.set("@draftid", Database.getStr(d, "draftId"));
                    cmd.set("@khid", Database.getLong(d, "khachHangId"));

                    cmd.set("@hoten", Database.getStr(d, "hoten"));
                    cmd.set("@ngaysinh", Database.getStr(d, "ngaysinh"));
                    cmd.set("@gioitinh", Database.getStr(d, "gioitinh"));
                    cmd.set("@cccd", Database.getStr(d, "cccd"));
                    cmd.set("@ngaycap", Database.getStr(d, "ngaycap"));
                    cmd.set("@noicap", Database.getStr(d, "noicap"));
                    cmd.set("@email", Database.getStr(d, "email"));
                    cmd.set("@sdt", Database.getStr(d, "sdt"));
                    cmd.set("@diachi", Database.getStr(d, "diachi"));
                    cmd.set("@nghenghiep", Database.getStr(d, "nghenghiep"));

                    cmd.set("@nhom", Database.getStr(d, "nhom"));
                    cmd.set("@sanpham", Database.getStr(d, "sanpham"));
                    cmd.set("@thoihanbh", Database.getStr(d, "thoihanbh"));
                    cmd.set("@thoihandp", Database.getStr(d, "thoihandp"));

                    cmd.set("@plan", Database.getStr(d, "plan"));
                    cmd.set("@sotien", Database.getStr(d, "sotien"));
                    cmd.set("@phidinhky", Database.getStr(d, "phidinhky"));
                    cmd.set("@phuongthuc", Database.getStr(d, "phuongthuc"));
                    cmd.set("@ngaydong", Database.getStr(d, "ngaydong"));

                    cmd.set("@q1", Database.getStr(d, "q1"));
                    cmd.set("@q2", Database.getStr(d, "q2"));
                    cmd.set("@q3", Database.getStr(d, "q3"));
                    cmd.set("@q4", Database.getStr(d, "q4"));

                    cmd.set("@ngaytao", ngayGio("yyyy-MM-dd HH:mm:ss"));

                    cmd.exec();
                }

                // Gắn các file đã upload theo DraftId vào hồ sơ này (đánh dấu đã chốt)
                String draftId = Database.getStr(d, "draftId");
                if (!isNullOrEmpty(draftId))
                {
                    try (Cmd cmd2 = new Cmd(conn, "UPDATE HoSoFile SET DraftId = @mahoso WHERE DraftId = @draftid;"))
                    {
                        cmd2.set("@mahoso", maHoSo);
                        cmd2.set("@draftid", draftId);
                        cmd2.exec();
                    }
                }

                ghiLichSuHoSoNoiBo(conn, maHoSo, "Chờ thẩm định", Database.getStr(d, "nguoitao"), "Hồ sơ được tạo mới.");
            }

            return maHoSo;
        }


        // Tìm hồ sơ theo mã hồ sơ hoặc tên người được BH (dùng cho tra cứu sau này).
        public static List<Map<String, Object>> timHoSo(String tuKhoa) throws Exception {
            var ketQua = new ArrayList<Map<String, Object>>();
            try (Connection conn = Database.moKetNoi())
            {
                String sql = """
SELECT MaHoSo, Ndbh_HoTen, Sp_SanPham, Kh_SoTien, NgayTao, COALESCE(NULLIF(DacsStatus, ''), TrangThai) AS TrangThai
                                FROM HoSoYeuCau
                                WHERE (@kw = '' OR MaHoSo LIKE @like OR Ndbh_HoTen LIKE @like)
                                ORDER BY Id DESC;""";
                try (Cmd cmd = new Cmd(conn, sql))
                {
                    cmd.set("@kw", nz(tuKhoa, ""));
                    cmd.set("@like", "%" + (nz(tuKhoa, "")) + "%");
                    try (Rows reader = cmd.query())
                    {
                        while (reader.read())
                        {
                            ketQua.add(JsonHelper.obj("mahoso", reader.str("MaHoSo"), "hoten", reader.str("Ndbh_HoTen"), "sanpham", reader.str("Sp_SanPham"), "sotien", reader.str("Kh_SoTien"), "ngaytao", reader.str("NgayTao"), "trangthai", reader.str("TrangThai")));
                        }
                    }
                }
            }
            return ketQua;
        }


        public static void ghiNhanFile(String draftId, int docIndex, String tenFile, String duongDan, String loaiTaiLieu, String nguoiTai) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                // Quản lý phiên bản (8.4): nếu đã có file cùng tên trong cùng hồ sơ, ghi bản mới với PhienBan tăng dần
                // thay vì ghi đè - giữ lại lịch sử tải lên để tra cứu về sau.
                int phienBanMoi = 1;
                try (Cmd cmdDem = new Cmd(conn, "SELECT COALESCE(MAX(PhienBan), 0) FROM HoSoFile WHERE DraftId=@d AND TenFile=@t;"))
                {
                    cmdDem.set("@d", draftId);
                    cmdDem.set("@t", tenFile);
                    Object ketQua = cmdDem.scalar();
                    phienBanMoi = (ketQua == null || ketQua == null ? 0 : toInt(ketQua)) + 1;
                }

                try (Cmd cmd = new Cmd(conn, """
INSERT INTO HoSoFile (DraftId, DocIndex, TenFile, DuongDan, LoaiTaiLieu, DaXacMinh, PhienBan, NgayTai, NguoiTai)
                      VALUES (@d,@i,@t,@p,@lt,0,@pb,@nt,@ng);"""))
                {
                    cmd.set("@d", draftId);
                    cmd.set("@i", docIndex);
                    cmd.set("@t", tenFile);
                    cmd.set("@p", duongDan);
                    cmd.set("@lt", nz(loaiTaiLieu, ""));
                    cmd.set("@pb", phienBanMoi);
                    cmd.set("@nt", ngayGio("yyyy-MM-dd HH:mm:ss"));
                    cmd.set("@ng", nz(nguoiTai, ""));
                    cmd.exec();
                }
            }
        }



        public static void ghiNhanFile(String draftId, int docIndex, String tenFile, String duongDan) throws Exception {
        ghiNhanFile(draftId, docIndex, tenFile, duongDan, "", "");
    }



        public static void ghiNhanFile(String draftId, int docIndex, String tenFile, String duongDan, String loaiTaiLieu) throws Exception {
        ghiNhanFile(draftId, docIndex, tenFile, duongDan, loaiTaiLieu, "");
    }


        // ===================== 8. DOCUMENT MANAGEMENT (HoSoFile: phân loại / xác minh / phiên bản) =====================

        // Lấy toàn bộ tài liệu đính kèm của 1 hồ sơ (mọi phiên bản), mới nhất trước. Dùng cho tab "Tài liệu" trong hosoxuly.html.
        public static List<Map<String, Object>> layTaiLieuTheoHoSo(String maHoSo) throws Exception {
            var ketQua = new ArrayList<Map<String, Object>>();
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, """
SELECT Id, DocIndex, TenFile, DuongDan, LoaiTaiLieu, DaXacMinh, PhienBan, NgayTai, NguoiTai
                      FROM HoSoFile WHERE DraftId=@d ORDER BY TenFile ASC, PhienBan DESC;"""))
                {
                    cmd.set("@d", nz(maHoSo, ""));
                    try (Rows reader = cmd.query())
                    {
                        while (reader.read())
                        {
                            ketQua.add(JsonHelper.obj("id", reader.lng("Id"), "docindex", reader.isNull("DocIndex") ? 0 : reader.integer("DocIndex"), "tenfile", reader.str("TenFile"), "duongdan", reader.str("DuongDan"), "loaitailieu", reader.isNull("LoaiTaiLieu") ? "" : reader.str("LoaiTaiLieu"), "daxacminh", !reader.isNull("DaXacMinh") && reader.integer("DaXacMinh") == 1, "phienban", reader.isNull("PhienBan") ? 1 : reader.integer("PhienBan"), "ngaytai", reader.isNull("NgayTai") ? "" : reader.str("NgayTai"), "nguoitai", reader.isNull("NguoiTai") ? "" : reader.str("NguoiTai")));
                        }
                    }
                }
            }
            return ketQua;
        }


        // Gắn/đổi phân loại tài liệu (8.3) cho 1 file đính kèm.
        public static boolean capNhatLoaiTaiLieu(long id, String loaiTaiLieu, Out<String> loi) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "UPDATE HoSoFile SET LoaiTaiLieu=@lt WHERE Id=@id;"))
                {
                    cmd.set("@lt", nz(loaiTaiLieu, ""));
                    cmd.set("@id", id);
                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy tài liệu cần cập nhật.";
                        return false;
                    }
                }
            }
            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Hồ sơ yêu cầu", "Phân loại tài liệu", "HoSoFile#" + id, ("Đổi loại tài liệu sang \"" + (loaiTaiLieu) + "\"."));
            return true;
        }


        // Đánh dấu / bỏ đánh dấu đã xác minh (8.2) cho 1 file đính kèm.
        public static boolean capNhatXacMinhTaiLieu(long id, boolean daXacMinh, Out<String> loi) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "UPDATE HoSoFile SET DaXacMinh=@dx WHERE Id=@id;"))
                {
                    cmd.set("@dx", daXacMinh ? 1 : 0);
                    cmd.set("@id", id);
                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy tài liệu cần cập nhật.";
                        return false;
                    }
                }
            }
            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Hồ sơ yêu cầu", "Xác minh tài liệu", "HoSoFile#" + id, daXacMinh ? "Đánh dấu tài liệu đã xác minh." : "Bỏ đánh dấu đã xác minh.");
            return true;
        }


        // Xóa 1 bản ghi tài liệu (chỉ xóa trong CSDL; file vật lý vẫn giữ trong kho lưu trữ để tránh xóa nhầm).
        public static boolean xoaTaiLieuHoSo(long id, Out<String> loi) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "DELETE FROM HoSoFile WHERE Id=@id;"))
                {
                    cmd.set("@id", id);
                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy tài liệu cần xóa.";
                        return false;
                    }
                }
            }
            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Hồ sơ yêu cầu", "Xóa tài liệu", "HoSoFile#" + id, "Xoá 1 bản ghi tài liệu đính kèm.");
            return true;
        }


        // Lấy toàn bộ dữ liệu thô của 1 hồ sơ (đúng cấu trúc dùng để tạo mới), phục vụ việc mở lại wizard để sửa.
        public static Map<String, Object> layHoSoDayDuTheoMa(String maHoSo) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, """

                    SELECT MaHoSo, KhachHangId,
                           Ndbh_HoTen, Ndbh_NgaySinh, Ndbh_GioiTinh, Ndbh_Cccd, Ndbh_NgayCap, Ndbh_NoiCap,
                           Ndbh_Email, Ndbh_Sdt, Ndbh_DiaChi, Ndbh_NgheNghiep,
                           Sp_Nhom, Sp_SanPham, Sp_ThoiHanBH, Sp_ThoiHanDP,
                           Kh_Plan, Kh_SoTien, Kh_PhiDinhKy, Kh_PhuongThuc, Kh_NgayDong,
                           SucKhoe_Q1, SucKhoe_Q2, SucKhoe_Q3, SucKhoe_Q4
                    FROM HoSoYeuCau WHERE MaHoSo=@ma;"""))
                {
                    cmd.set("@ma", maHoSo);
                    try (Rows reader = cmd.query())
                    {
                        if (!reader.read()) return null;

                        return JsonHelper.obj("mahoso", reader.str("MaHoSo"), "khachHangId", reader.isNull("KhachHangId") ? 0 : reader.lng("KhachHangId"), "hoten", reader.str("Ndbh_HoTen"), "ngaysinh", reader.str("Ndbh_NgaySinh"), "gioitinh", reader.str("Ndbh_GioiTinh"), "cccd", reader.str("Ndbh_Cccd"), "ngaycap", reader.str("Ndbh_NgayCap"), "noicap", reader.str("Ndbh_NoiCap"), "email", reader.str("Ndbh_Email"), "sdt", reader.str("Ndbh_Sdt"), "diachi", reader.str("Ndbh_DiaChi"), "nghenghiep", reader.str("Ndbh_NgheNghiep"), "nhom", reader.str("Sp_Nhom"), "sanpham", reader.str("Sp_SanPham"), "thoihanbh", reader.str("Sp_ThoiHanBH"), "thoihandp", reader.str("Sp_ThoiHanDP"), "plan", reader.str("Kh_Plan"), "sotien", reader.str("Kh_SoTien"), "phidinhky", reader.str("Kh_PhiDinhKy"), "phuongthuc", reader.str("Kh_PhuongThuc"), "ngaydong", reader.str("Kh_NgayDong"), "q1", reader.str("SucKhoe_Q1"), "q2", reader.str("SucKhoe_Q2"), "q3", reader.str("SucKhoe_Q3"), "q4", reader.str("SucKhoe_Q4"));
                    }
                }
            }
        }


        // Cập nhật toàn bộ nội dung 1 hồ sơ đã tồn tại (dùng khi mở lại wizard để sửa). Không đổi MaHoSo/NgayTao/TrangThai.
        public static boolean capNhatHoSoDayDu(String maHoSo, Map<String, Object> d, Out<String> loi) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                String sql = """
UPDATE HoSoYeuCau SET
                    KhachHangId=@khid,
                    Ndbh_HoTen=@hoten, Ndbh_NgaySinh=@ngaysinh, Ndbh_GioiTinh=@gioitinh, Ndbh_Cccd=@cccd,
                    Ndbh_NgayCap=@ngaycap, Ndbh_NoiCap=@noicap, Ndbh_Email=@email, Ndbh_Sdt=@sdt,
                    Ndbh_DiaChi=@diachi, Ndbh_NgheNghiep=@nghenghiep,
                    Sp_Nhom=@nhom, Sp_SanPham=@sanpham, Sp_ThoiHanBH=@thoihanbh, Sp_ThoiHanDP=@thoihandp,
                    Kh_Plan=@plan, Kh_SoTien=@sotien, Kh_PhiDinhKy=@phidinhky, Kh_PhuongThuc=@phuongthuc, Kh_NgayDong=@ngaydong,
                    SucKhoe_Q1=@q1, SucKhoe_Q2=@q2, SucKhoe_Q3=@q3, SucKhoe_Q4=@q4
                    WHERE MaHoSo=@mahoso;""";

                try (Cmd cmd = new Cmd(conn, sql))
                {
                    cmd.set("@mahoso", maHoSo);
                    cmd.set("@khid", Database.getLong(d, "khachHangId"));

                    cmd.set("@hoten", Database.getStr(d, "hoten"));
                    cmd.set("@ngaysinh", Database.getStr(d, "ngaysinh"));
                    cmd.set("@gioitinh", Database.getStr(d, "gioitinh"));
                    cmd.set("@cccd", Database.getStr(d, "cccd"));
                    cmd.set("@ngaycap", Database.getStr(d, "ngaycap"));
                    cmd.set("@noicap", Database.getStr(d, "noicap"));
                    cmd.set("@email", Database.getStr(d, "email"));
                    cmd.set("@sdt", Database.getStr(d, "sdt"));
                    cmd.set("@diachi", Database.getStr(d, "diachi"));
                    cmd.set("@nghenghiep", Database.getStr(d, "nghenghiep"));

                    cmd.set("@nhom", Database.getStr(d, "nhom"));
                    cmd.set("@sanpham", Database.getStr(d, "sanpham"));
                    cmd.set("@thoihanbh", Database.getStr(d, "thoihanbh"));
                    cmd.set("@thoihandp", Database.getStr(d, "thoihandp"));

                    cmd.set("@plan", Database.getStr(d, "plan"));
                    cmd.set("@sotien", Database.getStr(d, "sotien"));
                    cmd.set("@phidinhky", Database.getStr(d, "phidinhky"));
                    cmd.set("@phuongthuc", Database.getStr(d, "phuongthuc"));
                    cmd.set("@ngaydong", Database.getStr(d, "ngaydong"));

                    cmd.set("@q1", Database.getStr(d, "q1"));
                    cmd.set("@q2", Database.getStr(d, "q2"));
                    cmd.set("@q3", Database.getStr(d, "q3"));
                    cmd.set("@q4", Database.getStr(d, "q4"));

                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy hồ sơ cần sửa.";
                        return false;
                    }
                }

                ghiLichSuHoSoNoiBo(conn, maHoSo, null, Database.getStr(d, "nguoitao"), "Hồ sơ được sửa lại thông qua form đầy đủ.");
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(Database.getStr(d, "nguoitao"), PhienDangNhap.getVaiTro(), "Hồ sơ yêu cầu", "Cập nhật (form đầy đủ)", maHoSo,
                "Sửa hồ sơ " + maHoSo + " qua form đầy đủ (NĐBH: " + Database.getStr(d, "hoten") + ").");
            return true;
        }


        // Xoá hẳn 1 hồ sơ yêu cầu (kèm file đính kèm và lịch sử liên quan).
        public static boolean xoaHoSoYeuCau(String maHoSo, Out<String> loi) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "DELETE FROM HoSoYeuCau WHERE MaHoSo=@ma;"))
                {
                    cmd.set("@ma", maHoSo);
                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy hồ sơ cần xoá.";
                        return false;
                    }
                }
                try (Cmd cmd = new Cmd(conn, "DELETE FROM HoSoFile WHERE DraftId=@ma;"))
                {
                    cmd.set("@ma", maHoSo);
                    cmd.exec();
                }
                try (Cmd cmd = new Cmd(conn, "DELETE FROM LichSuHoSo WHERE MaHoSo=@ma;"))
                {
                    cmd.set("@ma", maHoSo);
                    cmd.exec();
                }
            }

            loi.value = "";
            // 14.1 Nhật ký hệ thống: ghi lại việc xoá hồ sơ — thao tác xoá không thể hoàn tác
            // nên đặc biệt cần có trong Nhật ký để quản trị viên tra soát khi cần.
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Hồ sơ yêu cầu", "Xóa",
                maHoSo, ("Xoá vĩnh viễn hồ sơ \"" + (maHoSo) + "\" (kèm file đính kèm và lịch sử liên quan)."));
            return true;
        }


        // Các trạng thái hồ sơ chuẩn hoá dùng chung cho UI nội bộ (combobox, filter...)
        public static final String[] DanhSachTrangThaiHoSo = new String[] {"Chờ thẩm định", "Đang thẩm định", "Yêu cầu bổ sung", "Đã duyệt", "Từ chối", "Đã phát hành hợp đồng"};


        // Tham số `tx` (tuỳ chọn): PHẢI truyền vào khi hàm này được gọi từ bên trong 1
        // transaction đang mở trên `conn` (vd `CapNhatHoSoDacs`), nếu không SQLite sẽ ném
        // InvalidOperationException ("...command to have a transaction...") vì 1 kết nối
        // đang có transaction dở dang thì mọi lệnh khác trên cùng kết nối đó bắt buộc phải
        // gắn đúng transaction — đây chính là lỗi khiến "Tiếp tục"/"Lưu thay đổi" luôn thất
        // bại với thông báo chung chung "Dữ liệu không hợp lệ..." trước khi được sửa ở đây.
        static void ghiLichSuHoSoNoiBo(Connection conn, String maHoSo, String trangThai, String nguoiThucHien, String ghiChu) throws Exception {
            try (Cmd cmd = new Cmd(conn, "INSERT INTO LichSuHoSo (MaHoSo, TrangThai, NguoiThucHien, GhiChu, ThoiGian) VALUES (@ma,@tt,@ntu,@gc,@tg);"))
            {
                cmd.set("@ma", maHoSo);
                cmd.set("@tt", nz(trangThai, ""));
                cmd.set("@ntu", isNullOrEmpty(nguoiThucHien) ? "Hệ thống" : nguoiThucHien);
                cmd.set("@gc", nz(ghiChu, ""));
                cmd.set("@tg", ngayGio("yyyy-MM-dd HH:mm:ss"));
                cmd.exec();
            }
        }


        // 
        // Cập nhật trạng thái xử lý hồ sơ (Chờ thẩm định, Đang thẩm định, Đã duyệt, Từ chối...)
        // và ghi lại vào lịch sử tiến trình (LichSuHoSo) để khách hàng/nội bộ tra cứu lại được.
        // 
        public static boolean capNhatTrangThaiHoSo(String maHoSo, String trangThaiMoi, String nguoiThucHien, String ghiChu, Out<String> loi) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "UPDATE HoSoYeuCau SET TrangThai=@tt, DacsStatus=CASE @tt WHEN 'Chờ thẩm định' THEN 'Đang thẩm định' WHEN 'Đang thẩm định' THEN 'Đang thẩm định' WHEN 'Yêu cầu bổ sung' THEN 'Yêu cầu bổ sung' WHEN 'Đã duyệt' THEN 'Đã duyệt' WHEN 'Đã phát hành hợp đồng' THEN 'Đã phát hành' WHEN 'Từ chối' THEN 'Từ chối' WHEN 'Đã hủy' THEN 'Đã hủy' ELSE DacsStatus END WHERE MaHoSo=@ma;"))
                {
                    cmd.set("@tt", nz(trangThaiMoi, ""));
                    cmd.set("@ma", maHoSo);

                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy hồ sơ cần cập nhật.";
                        return false;
                    }
                }

                ghiLichSuHoSoNoiBo(conn, maHoSo, trangThaiMoi, nguoiThucHien, ghiChu);
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(nguoiThucHien, PhienDangNhap.getVaiTro(), "Hồ sơ yêu cầu", "Đổi trạng thái", maHoSo,
                "Chuyển trạng thái hồ sơ " + maHoSo + " sang \"" + trangThaiMoi + "\"" + (isNullOrWhiteSpace(ghiChu) ? "." : ". " + ghiChu));
            return true;
        }


        // Gán người thẩm định và/hoặc người quản lý cho 1 hồ sơ (di chuyển hồ sơ tới người phụ trách mới).
        public static boolean capNhatNguoiPhuTrachHoSo(String maHoSo, String nguoiThamDinh, String nguoiQuanLy, String nguoiThucHien, Out<String> loi) throws Exception {
            String noiDung;
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "UPDATE HoSoYeuCau SET NguoiThamDinh=@ntd, NguoiQuanLy=@nql WHERE MaHoSo=@ma;"))
                {
                    cmd.set("@ntd", nz(nguoiThamDinh, ""));
                    cmd.set("@nql", nz(nguoiQuanLy, ""));
                    cmd.set("@ma", maHoSo);

                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy hồ sơ cần cập nhật.";
                        return false;
                    }
                }

                noiDung = "Chuyển phụ trách" +
                    (isNullOrEmpty(nguoiThamDinh) ? "" : (" — thẩm định: " + (nguoiThamDinh))) +
                    (isNullOrEmpty(nguoiQuanLy) ? "" : (" — quản lý: " + (nguoiQuanLy)));
                ghiLichSuHoSoNoiBo(conn, maHoSo, null, nguoiThucHien, noiDung);
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(nguoiThucHien, PhienDangNhap.getVaiTro(), "Hồ sơ yêu cầu", "Đổi người phụ trách", maHoSo, noiDung);
            return true;
        }


        // Lấy toàn bộ lịch sử tiến trình của 1 hồ sơ, mới nhất lên trước.
        public static List<Map<String, Object>> layLichSuHoSo(String maHoSo) throws Exception {
            var ketQua = new ArrayList<Map<String, Object>>();
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "SELECT Id, TrangThai, NguoiThucHien, GhiChu, ThoiGian FROM LichSuHoSo WHERE MaHoSo=@ma ORDER BY Id DESC;"))
                {
                    cmd.set("@ma", maHoSo);
                    try (Rows reader = cmd.query())
                    {
                        while (reader.read())
                        {
                            ketQua.add(JsonHelper.obj("id", reader.lng("Id"), "trangthai", reader.str("TrangThai"), "nguoithuchien", reader.str("NguoiThucHien"), "ghichu", reader.str("GhiChu"), "thoigian", reader.str("ThoiGian")));
                        }
                    }
                }
            }
            return ketQua;
        }


        // 
        // Tra vai trò/chức vụ (Leader, Quản lý, Tư vấn viên...) của 1 người theo Họ tên đang lưu
        // trong HoSoYeuCau.NguoiThamDinh/NguoiQuanLy (dữ liệu dạng text, đối chiếu best-effort
        // sang bảng TaiKhoan.HoTen). Nếu có nhiều tài khoản trùng họ tên, lấy tài khoản đầu tiên.
        // GIỚI HẠN: nếu hosoxuly.html cho nhập tay tên người phụ trách (không chọn từ danh sách
        // tài khoản có sẵn) thì đối chiếu có thể sai lệch — nên chuyển sang lưu Id tài khoản
        // (NguoiThamDinhTkId) thay vì text để chính xác tuyệt đối.
        // 
        static String layVaiTroTheoHoTen(Connection conn, String hoTen) throws Exception {
            if (isNullOrWhiteSpace(hoTen)) return "";
            try (Cmd cmd = new Cmd(conn, "SELECT VaiTro FROM TaiKhoan WHERE HoTen=@ht LIMIT 1;"))
            {
                cmd.set("@ht", hoTen);
                Object kq = cmd.scalar();
                return kq == null || kq == null ? "" : str(kq);
            }
        }


        // Lấy thời điểm bản ghi lịch sử "Đã duyệt" gần nhất của 1 hồ sơ (rỗng nếu chưa duyệt).
        static String layNgayDuyetGanNhat(Connection conn, String maHoSo) throws Exception {
            try (Cmd cmd = new Cmd(conn, "SELECT ThoiGian FROM LichSuHoSo WHERE MaHoSo=@ma AND TrangThai='Đã duyệt' ORDER BY Id DESC LIMIT 1;"))
            {
                cmd.set("@ma", maHoSo);
                Object kq = cmd.scalar();
                return kq == null || kq == null ? "" : str(kq);
            }
        }


        // Lấy chi tiết đầy đủ 1 hồ sơ theo mã (dùng cho trang quản lý nội bộ). Trả null nếu không tìm thấy.
        public static Map<String, Object> layHoSoTheoMa(String maHoSo) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, """

                    SELECT MaHoSo, Ndbh_HoTen, Ndbh_Sdt, Sp_SanPham, Kh_Plan, Kh_SoTien, NgayTao, TrangThai,
                           NguoiThamDinh, NguoiQuanLy
                    FROM HoSoYeuCau WHERE MaHoSo=@ma;"""))
                {
                    cmd.set("@ma", maHoSo);
                    try (Rows reader = cmd.query())
                    {
                        if (!reader.read()) return null;

                        String nguoiThamDinh = reader.isNull("NguoiThamDinh") ? "" : reader.str("NguoiThamDinh");
                        String nguoiQuanLy = reader.isNull("NguoiQuanLy") ? "" : reader.str("NguoiQuanLy");

                        return JsonHelper.obj("mahoso", reader.str("MaHoSo"), "hoten", reader.str("Ndbh_HoTen"), "sdt", reader.str("Ndbh_Sdt"), "sanpham", reader.str("Sp_SanPham"), "plan", reader.str("Kh_Plan"), "sotien", reader.str("Kh_SoTien"), "ngaytao", reader.str("NgayTao"), "trangthai", reader.str("TrangThai"), "nguoithamdinh", nguoiThamDinh, "nguoiquanly", nguoiQuanLy, "chucvuthamdinh", layVaiTroTheoHoTen(conn, nguoiThamDinh), "chucvuquanly", layVaiTroTheoHoTen(conn, nguoiQuanLy), "ngayduyet", layNgayDuyetGanNhat(conn, maHoSo));
                    }
                }
            }
        }


        // 
        // Tra cứu hồ sơ CÔNG KHAI dành cho khách hàng (không cần đăng nhập nội bộ).
        // Bắt buộc khớp đúng Mã hồ sơ + Số điện thoại người được bảo hiểm để tránh
        // người lạ dò mã hồ sơ xem thông tin của người khác.
        // Trả về thông tin rút gọn (không có CCCD, địa chỉ...) kèm lịch sử tiến trình,
        // đồng thời cho biết chức vụ (không phải tên nội bộ đầy đủ) của người thẩm định/quản
        // lý và ngày duyệt (nếu đã duyệt), để khách hàng biết hồ sơ đang ở khâu nào.
        // Trả null nếu không khớp.
        // 
        public static Map<String, Object> traCuuHoSoCongKhai(String maHoSo, String sdt) throws Exception {
            maHoSo = (nz(maHoSo, "")).strip();
            sdt = (nz(sdt, "")).strip();
            if ("".equals(maHoSo) || "".equals(sdt)) return null;

            try (Connection conn = Database.moKetNoi())
            {
                Map<String, Object> hoSo = null;

                try (Cmd cmd = new Cmd(conn, """

                    SELECT MaHoSo, Ndbh_HoTen, Sp_SanPham, Kh_Plan, Kh_SoTien, NgayTao, TrangThai,
                           NguoiThamDinh, NguoiQuanLy
                    FROM HoSoYeuCau WHERE MaHoSo=@ma AND Ndbh_Sdt=@sdt;"""))
                {
                    cmd.set("@ma", maHoSo);
                    cmd.set("@sdt", sdt);
                    try (Rows reader = cmd.query())
                    {
                        if (reader.read())
                        {
                            String nguoiThamDinh = reader.isNull("NguoiThamDinh") ? "" : reader.str("NguoiThamDinh");
                            String nguoiQuanLy = reader.isNull("NguoiQuanLy") ? "" : reader.str("NguoiQuanLy");

                            hoSo = JsonHelper.obj("mahoso", reader.str("MaHoSo"), "hoten", reader.str("Ndbh_HoTen"), "sanpham", reader.str("Sp_SanPham"), "plan", reader.str("Kh_Plan"), "sotien", reader.str("Kh_SoTien"), "ngaytao", reader.str("NgayTao"), "trangthai", reader.str("TrangThai"), "chucvuthamdinh", layVaiTroTheoHoTen(conn, nguoiThamDinh), "chucvuquanly", layVaiTroTheoHoTen(conn, nguoiQuanLy), "ngayduyet", layNgayDuyetGanNhat(conn, maHoSo));
                        }
                    }
                }

                if (hoSo != null)
                {
                    var lichSu = new ArrayList<Map<String, Object>>();
                    try (Cmd cmd2 = new Cmd(conn, "SELECT TrangThai, GhiChu, ThoiGian FROM LichSuHoSo WHERE MaHoSo=@ma ORDER BY Id ASC;"))
                    {
                        cmd2.set("@ma", maHoSo);
                        try (Rows reader2 = cmd2.query())
                        {
                            while (reader2.read())
                            {
                                // Không lộ tên người thực hiện nội bộ ra ngoài, chỉ cho khách xem mốc trạng thái + thời gian
                                lichSu.add(JsonHelper.obj("trangthai", reader2.isNull("TrangThai") ? "" : reader2.str("TrangThai"), "ghichu", reader2.str("GhiChu"), "thoigian", reader2.str("ThoiGian")));
                            }
                        }
                    }
                    hoSo.put("lichsu", lichSu);
                }

                return hoSo;
            }
        }
}
