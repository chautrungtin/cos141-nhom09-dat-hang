package com.hosobaohiem.web.db;

import static com.hosobaohiem.web.infrastructure.Cs.*;
import com.hosobaohiem.web.infrastructure.*;
import com.hosobaohiem.web.db.*;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

public final class DatabaseLead {

        // Tạo bảng Lead và LichSuCSKH (lịch sử chăm sóc). Gọi từ KhoiTao() trong Database.Core.cs.
        public static void khoiTaoLead(Connection conn) throws Exception {
            Database.thucThi(conn, """

                CREATE TABLE IF NOT EXISTS Lead (
                    Id INTEGER PRIMARY KEY AUTOINCREMENT,
                    HoTen TEXT NOT NULL,
                    Sdt TEXT,
                    Email TEXT,
                    NguonLead TEXT,
                    TrangThai TEXT,
                    NguoiPhuTrach TEXT,
                    GhiChu TEXT,
                    KhachHangId INTEGER,
                    NgayTao TEXT,
                    NgayCapNhat TEXT
                );""");

            Database.thucThi(conn, """

                CREATE TABLE IF NOT EXISTS LichSuCSKH (
                    Id INTEGER PRIMARY KEY AUTOINCREMENT,
                    LeadId INTEGER NOT NULL,
                    NoiDung TEXT,
                    NguoiThucHien TEXT,
                    ThoiGian TEXT
                );""");

            Database.thucThi(conn, "CREATE INDEX IF NOT EXISTS idx_lead_ten ON Lead(HoTen);");
            Database.thucThi(conn, "CREATE INDEX IF NOT EXISTS idx_lead_trangthai ON Lead(TrangThai);");
            Database.thucThi(conn, "CREATE INDEX IF NOT EXISTS idx_lichsu_leadid ON LichSuCSKH(LeadId);");
        }


        // Các trạng thái Lead chuẩn hoá dùng chung cho UI (combobox, filter...)
        public static final String[] DanhSachTrangThaiLead = new String[] {"Mới", "Đang liên hệ", "Đã hẹn tư vấn", "Tiềm năng cao", "Đã chuyển đổi", "Không tiềm năng"};


        // 
        // Sơ đồ chuyển trạng thái hợp lệ cho Lead (áp dụng cho CapNhatTrangThaiLead).
        // "Đã chuyển đổi" KHÔNG xuất hiện làm đích ở đây: trạng thái này chỉ được đặt bởi
        // ChuyenDoiLeadThanhKhachHang (vì phải gắn kèm KhachHangId), và một khi đã ở trạng thái
        // này thì Lead xem như đã "đóng" - không cho chuyển đi trạng thái khác nữa.
        // 
        static final Map<String, String[]> ChuyenTrangThaiHopLeLead = mapOf("Mới", new String[] {"Đang liên hệ", "Không tiềm năng"}, "Đang liên hệ", new String[] {"Đã hẹn tư vấn", "Tiềm năng cao", "Không tiềm năng"}, "Đã hẹn tư vấn", new String[] {"Tiềm năng cao", "Không tiềm năng"}, "Tiềm năng cao", new String[] {"Đã hẹn tư vấn", "Không tiềm năng"}, "Không tiềm năng", new String[] {"Đang liên hệ"}, "Đã chuyển đổi", new String[0]);


        // Kiểm tra việc chuyển Lead từ trangThaiHienTai sang trangThaiMoi có hợp lệ không.
        static boolean kiemTraChuyenTrangThaiLead(String trangThaiHienTai, String trangThaiMoi, Out<String> loi) throws Exception {
            if (indexOf(DanhSachTrangThaiLead, trangThaiMoi) < 0)
            {
                loi.value = ("Trạng thái '" + (trangThaiMoi) + "' không hợp lệ.");
                return false;
            }
            if ("Đã chuyển đổi".equals(trangThaiMoi))
            {
                loi.value = "Không thể đặt trạng thái 'Đã chuyển đổi' trực tiếp. Vui lòng dùng chức năng Chuyển đổi thành khách hàng.";
                return false;
            }
            if (java.util.Objects.equals(trangThaiHienTai, trangThaiMoi))
            {
                loi.value = "";
                return true; // không đổi gì, cho phép (vô hại) để không chặn việc chỉ cập nhật ghi chú
            }
            Out<String[]> duocPhep = new Out<>();
            if (!tryGetValue(ChuyenTrangThaiHopLeLead, nz(trangThaiHienTai, ""), duocPhep) ||
                indexOf(duocPhep.value, trangThaiMoi) < 0)
            {
                loi.value = ("Không thể chuyển Lead từ trạng thái '" + (trangThaiHienTai) + "' sang '" + (trangThaiMoi) + "'.");
                return false;
            }
            loi.value = "";
            return true;
        }


        // Thêm Lead mới. Trả về Id vừa tạo, 0 nếu lỗi (xem loi).
        public static long themLeadMoi(String hoTen, String sdt, String email, String nguonLead, String nguoiPhuTrach, String ghiChu, Out<String> loi) throws Exception {
            hoTen = (nz(hoTen, "")).strip();
            if (isNullOrEmpty(hoTen))
            {
                loi.value = "Họ tên Lead không được để trống.";
                return 0;
            }

            try (Connection conn = Database.moKetNoi())
            {
                String ngayGioHienTai = ngayGio("yyyy-MM-dd HH:mm:ss");

                try (Cmd cmd = new Cmd(conn, """

                    INSERT INTO Lead (HoTen, Sdt, Email, NguonLead, TrangThai, NguoiPhuTrach, GhiChu, NgayTao, NgayCapNhat)
                    VALUES (@ht, @sdt, @email, @nguon, @tt, @npt, @gc, @nt, @ncn);"""))
                {
                    cmd.set("@ht", hoTen);
                    cmd.set("@sdt", nz(sdt, ""));
                    cmd.set("@email", nz(email, ""));
                    cmd.set("@nguon", nz(nguonLead, ""));
                    cmd.set("@tt", "Mới");
                    cmd.set("@npt", nz(nguoiPhuTrach, ""));
                    cmd.set("@gc", nz(ghiChu, ""));
                    cmd.set("@nt", ngayGioHienTai);
                    cmd.set("@ncn", ngayGioHienTai);
                    cmd.exec();
                }

                try (Cmd cmdId = new Cmd(conn, "SELECT last_insert_rowid();"))
                {
                    long leadId = toLong(cmdId.scalar());
                    ghiLichSuCSKH(conn, leadId, "Tạo Lead mới" + (isNullOrEmpty(nguonLead) ? "." : (" từ nguồn " + (nguonLead) + ".")), nguoiPhuTrach);
                    loi.value = "";
                    DatabaseNhatKy.ghiNhatKy(nguoiPhuTrach, PhienDangNhap.getVaiTro(), "Lead", "Thêm mới", "Lead#" + leadId,
                        ("Tạo Lead \"" + (hoTen) + "\" (SĐT " + (sdt) + ", nguồn " + ((isNullOrEmpty(nguonLead) ? "—" : nguonLead)) + ")."));
                    return leadId;
                }
            }
        }


        // Cập nhật thông tin Lead theo Id.
        public static boolean capNhatLead(long id, String hoTen, String sdt, String email, String nguonLead, String nguoiPhuTrach, String ghiChu, Out<String> loi) throws Exception {
            hoTen = (nz(hoTen, "")).strip();
            if (isNullOrEmpty(hoTen))
            {
                loi.value = "Họ tên Lead không được để trống.";
                return false;
            }

            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, """

                    UPDATE Lead SET HoTen=@ht, Sdt=@sdt, Email=@email, NguonLead=@nguon,
                        NguoiPhuTrach=@npt, GhiChu=@gc, NgayCapNhat=@ncn
                    WHERE Id=@id;"""))
                {
                    cmd.set("@ht", hoTen);
                    cmd.set("@sdt", nz(sdt, ""));
                    cmd.set("@email", nz(email, ""));
                    cmd.set("@nguon", nz(nguonLead, ""));
                    cmd.set("@npt", nz(nguoiPhuTrach, ""));
                    cmd.set("@gc", nz(ghiChu, ""));
                    cmd.set("@ncn", ngayGio("yyyy-MM-dd HH:mm:ss"));
                    cmd.set("@id", id);

                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy Lead cần cập nhật.";
                        return false;
                    }
                }
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(nguoiPhuTrach, PhienDangNhap.getVaiTro(), "Lead", "Cập nhật", "Lead#" + id, ("Sửa thông tin Lead \"" + (hoTen) + "\"."));
            return true;
        }


        // Cập nhật trạng thái Lead (Mới, Đang liên hệ, Đã hẹn tư vấn...) và ghi lịch sử chăm sóc.
        public static boolean capNhatTrangThaiLead(long id, String trangThaiMoi, String ghiChuHanhDong, String nguoiThucHien, Out<String> loi) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                String trangThaiHienTai;
                try (Cmd cmdHt = new Cmd(conn, "SELECT TrangThai FROM Lead WHERE Id=@id;"))
                {
                    cmdHt.set("@id", id);
                    Object kq = cmdHt.scalar();
                    if (kq == null)
                    {
                        loi.value = "Không tìm thấy Lead cần cập nhật trạng thái.";
                        return false;
                    }
                    trangThaiHienTai = str(kq);
                }

                if (!kiemTraChuyenTrangThaiLead(trangThaiHienTai, trangThaiMoi, loi))
                {
                    return false;
                }

                try (Cmd cmd = new Cmd(conn, "UPDATE Lead SET TrangThai=@tt, NgayCapNhat=@ncn WHERE Id=@id;"))
                {
                    cmd.set("@tt", nz(trangThaiMoi, ""));
                    cmd.set("@ncn", ngayGio("yyyy-MM-dd HH:mm:ss"));
                    cmd.set("@id", id);

                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy Lead cần cập nhật trạng thái.";
                        return false;
                    }
                }

                String noiDung = ("Chuyển trạng thái sang '" + (trangThaiMoi) + "'.") +
                    (isNullOrWhiteSpace(ghiChuHanhDong) ? "" : (" Ghi chú: " + (ghiChuHanhDong)));
                ghiLichSuCSKH(conn, id, noiDung, nguoiThucHien);
                loi.value = "";
                DatabaseNhatKy.ghiNhatKy(nguoiThucHien, PhienDangNhap.getVaiTro(), "Lead", "Đổi trạng thái", "Lead#" + id, noiDung);
                return true;
            }
        }


        // Ghi 1 dòng lịch sử chăm sóc khách hàng cho Lead (nội bộ, dùng chung connection đang mở).
        static void ghiLichSuCSKH(Connection conn, long leadId, String noiDung, String nguoiThucHien) throws Exception {
            try (Cmd cmd = new Cmd(conn, "INSERT INTO LichSuCSKH (LeadId, NoiDung, NguoiThucHien, ThoiGian) VALUES (@lid,@nd,@ntu,@tg);"))
            {
                cmd.set("@lid", leadId);
                cmd.set("@nd", nz(noiDung, ""));
                cmd.set("@ntu", nz(nguoiThucHien, ""));
                cmd.set("@tg", ngayGio("yyyy-MM-dd HH:mm:ss"));
                cmd.exec();
            }
        }


        // Thêm 1 ghi chú/hành động chăm sóc cho Lead (dùng khi UI mở kết nối riêng).
        public static void themLichSuCSKH(long leadId, String noiDung, String nguoiThucHien) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                ghiLichSuCSKH(conn, leadId, noiDung, nguoiThucHien);
            }
            DatabaseNhatKy.ghiNhatKy(nguoiThucHien, PhienDangNhap.getVaiTro(), "Lead", "Ghi chú CSKH", "Lead#" + leadId, noiDung);
        }


        // Lấy toàn bộ lịch sử chăm sóc của 1 Lead, mới nhất lên trước.
        public static List<Map<String, Object>> layLichSuCSKH(long leadId) throws Exception {
            var ketQua = new ArrayList<Map<String, Object>>();
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "SELECT Id, NoiDung, NguoiThucHien, ThoiGian FROM LichSuCSKH WHERE LeadId=@lid ORDER BY Id DESC;"))
                {
                    cmd.set("@lid", leadId);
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


        // Tìm Lead theo tên/sđt, lọc thêm theo trạng thái (rỗng/null = tất cả).
        public static List<Map<String, Object>> timLead(String tuKhoa, String trangThai) throws Exception {
            var ketQua = new ArrayList<Map<String, Object>>();
            try (Connection conn = Database.moKetNoi())
            {
                String sql = """
SELECT Id, HoTen, Sdt, Email, NguonLead, TrangThai, NguoiPhuTrach, KhachHangId, NgayTao, NgayCapNhat
                                FROM Lead
                                WHERE (@kw = '' OR HoTen LIKE @like OR Sdt LIKE @like)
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
                            ketQua.add(JsonHelper.obj("id", reader.lng("Id"), "hoten", reader.str("HoTen"), "sdt", reader.str("Sdt"), "email", reader.str("Email"), "nguonlead", reader.str("NguonLead"), "trangthai", reader.str("TrangThai"), "nguoiphutrach", reader.str("NguoiPhuTrach"), "khachhangid", reader.isNull("KhachHangId") ? 0 : reader.lng("KhachHangId"), "ngaytao", reader.str("NgayTao"), "ngaycapnhat", reader.str("NgayCapNhat")));
                        }
                    }
                }
            }
            return ketQua;
        }


        // 
        // Kiểm tra Lead đã đủ điều kiện chuyển đổi thành Khách hàng chưa: phải có ít nhất
        // 1 lần chăm sóc THẬT (ngoài ghi chú tự động lúc tạo Lead) VÀ có ít nhất 1 lịch hẹn
        // đã ở trạng thái "Hoàn thành". Trả về true nếu đủ điều kiện, false kèm lý do trong loi.
        // 
        public static boolean leadDuDieuKienChuyenDoi(long leadId, Out<String> loi) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                long soLanChamSoc;
                try (Cmd cmdCs = new Cmd(conn, "SELECT COUNT(*) FROM LichSuCSKH WHERE LeadId=@id;"))
                {
                    cmdCs.set("@id", leadId);
                    soLanChamSoc = toLong(cmdCs.scalar());
                }
                // Bản ghi đầu tiên luôn là ghi chú tự động "Tạo Lead mới" — phải có thêm
                // ít nhất 1 lần chăm sóc thật sự (soLanChamSoc >= 2) mới coi là đã chăm sóc.
                if (soLanChamSoc < 2)
                {
                    loi.value = "Lead chưa được chăm sóc lần nào. Vui lòng ghi nhận ít nhất 1 lần chăm sóc trước khi chuyển đổi.";
                    return false;
                }

                long soLichHenHoanThanh;
                try (Cmd cmdLh = new Cmd(conn, "SELECT COUNT(*) FROM LichHen WHERE LeadId=@id AND TrangThai='Hoàn thành';"))
                {
                    cmdLh.set("@id", leadId);
                    soLichHenHoanThanh = toLong(cmdLh.scalar());
                }
                if (soLichHenHoanThanh < 1)
                {
                    loi.value = "Lead chưa có lịch hẹn nào ở trạng thái \"Hoàn thành\". Vui lòng hoàn thành ít nhất 1 lịch hẹn trước khi chuyển đổi.";
                    return false;
                }

                loi.value = "";
                return true;
            }
        }


        // 
        // Chuyển đổi 1 Lead thành Khách hàng chính thức: tạo bản ghi KhachHang,
        // liên kết KhachHangId vào Lead và đổi trạng thái sang "Đã chuyển đổi".
        // Bắt buộc Lead đã qua chăm sóc + có lịch hẹn hoàn thành (xem LeadDuDieuKienChuyenDoi).
        // Trả về Id Khách hàng vừa tạo, 0 nếu lỗi (xem loi).
        // 
        public static long chuyenDoiLeadThanhKhachHang(long leadId, String diaChi, String ngaySinh, Out<String> loi) throws Exception {
            if (!leadDuDieuKienChuyenDoi(leadId, loi))
                return 0;

            try (Connection conn = Database.moKetNoi())
            {
                String hoTen, sdt, email;
                try (Cmd cmdLead = new Cmd(conn, "SELECT HoTen, Sdt, Email, KhachHangId FROM Lead WHERE Id=@id;"))
                {
                    cmdLead.set("@id", leadId);
                    try (Rows reader = cmdLead.query())
                    {
                        if (!reader.read())
                        {
                            loi.value = "Không tìm thấy Lead cần chuyển đổi.";
                            return 0;
                        }
                        if (!reader.isNull("KhachHangId"))
                        {
                            loi.value = "Lead này đã được chuyển đổi thành khách hàng trước đó.";
                            return 0;
                        }
                        hoTen = reader.str("HoTen");
                        sdt = reader.str("Sdt");
                        email = reader.str("Email");
                    }
                }

                long khachHangId;
                try (Cmd cmdInsert = new Cmd(conn, """

                    INSERT INTO KhachHang (Ten, Sdt, NgaySinh, Email, DiaChi)
                    VALUES (@ten, @sdt, @ns, @email, @dc);"""))
                {
                    cmdInsert.set("@ten", hoTen);
                    cmdInsert.set("@sdt", nz(sdt, ""));
                    cmdInsert.set("@ns", nz(ngaySinh, ""));
                    cmdInsert.set("@email", nz(email, ""));
                    cmdInsert.set("@dc", nz(diaChi, ""));
                    cmdInsert.exec();
                }
                try (Cmd cmdId = new Cmd(conn, "SELECT last_insert_rowid();"))
                {
                    khachHangId = toLong(cmdId.scalar());
                }

                try (Cmd cmdUpdate = new Cmd(conn, "UPDATE Lead SET KhachHangId=@khid, TrangThai='Đã chuyển đổi', NgayCapNhat=@ncn WHERE Id=@id;"))
                {
                    cmdUpdate.set("@khid", khachHangId);
                    cmdUpdate.set("@ncn", ngayGio("yyyy-MM-dd HH:mm:ss"));
                    cmdUpdate.set("@id", leadId);
                    cmdUpdate.exec();
                }

                ghiLichSuCSKH(conn, leadId, ("Chuyển đổi thành công thành khách hàng (Id=" + (khachHangId) + ")."), "Hệ thống");

                loi.value = "";
                DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Lead", "Chuyển đổi", "Lead#" + leadId,
                    ("Chuyển Lead \"" + (hoTen) + "\" thành Khách hàng #" + (khachHangId) + "."));
                return khachHangId;
            }
        }


        // Lấy nhanh Họ tên Lead theo Id — dùng để ghi nhật ký hệ thống rõ ràng hơn (thay vì chỉ "Lead#12").
        public static String layTenLead(long id) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "SELECT HoTen FROM Lead WHERE Id=@id;"))
                {
                    cmd.set("@id", id);
                    Object ket = cmd.scalar();
                    return ket != null ? str(ket) : ("Lead#" + id);
                }
            }
        }


        // Xóa Lead theo Id. Chặn xóa nếu Lead đã chuyển đổi thành khách hàng.
        public static boolean xoaLead(long id, Out<String> loi) throws Exception {
            String tenLead = layTenLead(id);
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmdKt = new Cmd(conn, "SELECT KhachHangId FROM Lead WHERE Id=@id;"))
                {
                    cmdKt.set("@id", id);
                    Object ketQua = cmdKt.scalar();
                    if (ketQua == null)
                    {
                        loi.value = "Không tìm thấy Lead cần xóa.";
                        return false;
                    }
                    if (ketQua != null)
                    {
                        loi.value = "Không thể xóa: Lead này đã được chuyển đổi thành khách hàng.";
                        return false;
                    }
                }

                try (Cmd cmdXoaLichSu = new Cmd(conn, "DELETE FROM LichSuCSKH WHERE LeadId=@id;"))
                {
                    cmdXoaLichSu.set("@id", id);
                    cmdXoaLichSu.exec();
                }

                try (Cmd cmd = new Cmd(conn, "DELETE FROM Lead WHERE Id=@id;"))
                {
                    cmd.set("@id", id);
                    cmd.exec();
                }
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Lead", "Xóa", "Lead#" + id, ("Xoá Lead \"" + (tenLead) + "\"."));
            return true;
        }
}
