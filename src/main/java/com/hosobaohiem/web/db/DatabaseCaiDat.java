package com.hosobaohiem.web.db;

import static com.hosobaohiem.web.infrastructure.Cs.*;
import com.hosobaohiem.web.infrastructure.*;
import com.hosobaohiem.web.db.*;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

public final class DatabaseCaiDat {

        // Lấy danh sách toàn bộ tài khoản (không kèm mật khẩu), dùng cho trang Cài đặt.
        public static List<Map<String, Object>> layDanhSachTaiKhoan() throws Exception {
            var ketQua = new ArrayList<Map<String, Object>>();
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "SELECT Id, TenDangNhap, HoTen, VaiTro, NgayTao FROM TaiKhoan ORDER BY Id ASC;"))
                {
                    try (Rows reader = cmd.query())
                    {
                        while (reader.read())
                        {
                            String vaiTro = reader.isNull("VaiTro") ? "" : reader.str("VaiTro");
                            ketQua.add(JsonHelper.obj("id", reader.lng("Id"), "tendangnhap", reader.str("TenDangNhap"), "hoten", reader.str("HoTen"), "vaitro", isNullOrEmpty(vaiTro) ? "Tư vấn viên" : vaiTro, "ngaytao", reader.str("NgayTao")));
                        }
                    }
                }
            }
            return ketQua;
        }


        // Lấy chi tiết 1 tài khoản (kèm avatar, màu giao diện). Trả null nếu không tìm thấy.
        public static Map<String, Object> layThongTinTaiKhoan(long id) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "SELECT Id, TenDangNhap, HoTen, Avatar, MauGiaoDien, NgayTao FROM TaiKhoan WHERE Id=@id;"))
                {
                    cmd.set("@id", id);
                    try (Rows reader = cmd.query())
                    {
                        if (!reader.read()) return null;

                        String mauSac = reader.isNull("MauGiaoDien") ? "" : reader.str("MauGiaoDien");
                        return JsonHelper.obj("id", reader.lng("Id"), "tendangnhap", reader.str("TenDangNhap"), "hoten", reader.str("HoTen"), "avatar", reader.isNull("Avatar") ? "" : reader.str("Avatar"), "mausac", isNullOrEmpty(mauSac) ? "blue" : mauSac, "ngaytao", reader.str("NgayTao"));
                    }
                }
            }
        }


        // Cập nhật đường dẫn avatar của 1 tài khoản (truyền rỗng để khôi phục avatar mặc định).
        public static boolean capNhatAvatarTaiKhoan(long id, String duongDanAvatar, Out<String> loi) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "UPDATE TaiKhoan SET Avatar=@av WHERE Id=@id;"))
                {
                    cmd.set("@av", nz(duongDanAvatar, ""));
                    cmd.set("@id", id);

                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy tài khoản.";
                        return false;
                    }
                }
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Tài khoản", "Đổi avatar", "TaiKhoan#" + id, isNullOrEmpty(duongDanAvatar) ? "Khôi phục avatar mặc định." : "Đổi avatar.");
            return true;
        }


        // Cập nhật màu giao diện ưa thích của 1 tài khoản (vd "blue","green","purple","orange","pink","teal").
        public static boolean capNhatMauGiaoDienTaiKhoan(long id, String mauGiaoDien, Out<String> loi) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "UPDATE TaiKhoan SET MauGiaoDien=@mgd WHERE Id=@id;"))
                {
                    cmd.set("@mgd", isNullOrEmpty(mauGiaoDien) ? "blue" : mauGiaoDien);
                    cmd.set("@id", id);

                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy tài khoản.";
                        return false;
                    }
                }
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Tài khoản", "Đổi màu giao diện", "TaiKhoan#" + id, ("Đổi màu giao diện sang \"" + (mauGiaoDien) + "\"."));
            return true;
        }


        // Cập nhật họ tên hiển thị của 1 tài khoản.
        public static boolean capNhatHoTenTaiKhoan(long id, String hoTen, Out<String> loi) throws Exception {
            hoTen = (nz(hoTen, "")).strip();
            if (isNullOrEmpty(hoTen))
            {
                loi.value = "Họ tên không được để trống.";
                return false;
            }

            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "UPDATE TaiKhoan SET HoTen=@ht WHERE Id=@id;"))
                {
                    cmd.set("@ht", hoTen);
                    cmd.set("@id", id);

                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy tài khoản cần cập nhật.";
                        return false;
                    }
                }
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Tài khoản", "Đổi họ tên hiển thị", "TaiKhoan#" + id, ("Đổi họ tên hiển thị thành \"" + (hoTen) + "\"."));
            return true;
        }


        // 
        // Đổi mật khẩu cho 1 tài khoản, xác thực bằng tên đăng nhập + mật khẩu hiện tại.
        // Trả false + lý do trong loi nếu sai mật khẩu hiện tại hoặc mật khẩu mới không hợp lệ.
        // 
        public static boolean doiMatKhau(String tenDangNhap, String matKhauHienTai, String matKhauMoi, Out<String> loi) throws Exception {
            tenDangNhap = (nz(tenDangNhap, "")).strip();
            if (isNullOrEmpty(tenDangNhap))
            {
                loi.value = "Vui lòng nhập tên đăng nhập.";
                return false;
            }
            if (isNullOrEmpty(matKhauMoi) || matKhauMoi.length() < 6)
            {
                loi.value = "Mật khẩu mới phải có ít nhất 6 ký tự.";
                return false;
            }

            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "SELECT Id, MatKhauHash FROM TaiKhoan WHERE TenDangNhap=@tk;"))
                {
                    cmd.set("@tk", tenDangNhap);
                    try (Rows reader = cmd.query())
                    {
                        if (!reader.read())
                        {
                            loi.value = "Không tìm thấy tài khoản với tên đăng nhập này.";
                            return false;
                        }

                        String hashHienTai = reader.str("MatKhauHash");
                        if (!Database.bamMatKhau(nz(matKhauHienTai, "")).equals(hashHienTai))
                        {
                            loi.value = "Mật khẩu hiện tại không đúng.";
                            return false;
                        }
                    }
                }

                try (Cmd cmdCapNhat = new Cmd(conn, "UPDATE TaiKhoan SET MatKhauHash=@mk WHERE TenDangNhap=@tk;"))
                {
                    cmdCapNhat.set("@mk", Database.bamMatKhau(matKhauMoi));
                    cmdCapNhat.set("@tk", tenDangNhap);
                    cmdCapNhat.exec();
                }
            }

            loi.value = "";
            // Không ghi mật khẩu (cũ/mới) vào nhật ký — chỉ ghi nhận SỰ KIỆN đổi mật khẩu để tra soát bảo mật.
            DatabaseNhatKy.ghiNhatKy(tenDangNhap, PhienDangNhap.getVaiTro(), "Tài khoản", "Đổi mật khẩu", "TaiKhoan:" + tenDangNhap, ("Tài khoản \"" + (tenDangNhap) + "\" tự đổi mật khẩu."));
            return true;
        }


        // 
        // Đặt lại mật khẩu cho 1 tài khoản theo Id, KHÔNG cần biết mật khẩu cũ.
        // Dùng bởi Quản trị viên khi có người quên mật khẩu (không có email/SMS để tự khôi phục).
        // 
        public static boolean datLaiMatKhauTaiKhoan(long id, String matKhauMoi, Out<String> loi) throws Exception {
            if (isNullOrEmpty(matKhauMoi) || matKhauMoi.length() < 6)
            {
                loi.value = "Mật khẩu mới phải có ít nhất 6 ký tự.";
                return false;
            }

            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "UPDATE TaiKhoan SET MatKhauHash=@mk WHERE Id=@id;"))
                {
                    cmd.set("@mk", Database.bamMatKhau(matKhauMoi));
                    cmd.set("@id", id);

                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy tài khoản cần đặt lại mật khẩu.";
                        return false;
                    }
                }
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Tài khoản", "Đặt lại mật khẩu", "TaiKhoan#" + id, "Quản trị viên đặt lại mật khẩu cho tài khoản này.");
            return true;
        }


        // 
        // Xóa tài khoản theo Id. Chặn xóa nếu đây là tài khoản cuối cùng trong hệ thống,
        // HOẶC nếu đây là Quản trị viên cuối cùng (dù vẫn còn tài khoản khác với vai trò thấp hơn) -
        // tránh khóa vĩnh viễn các chức năng quản trị (thêm tài khoản, đổi vai trò, đặt lại mật khẩu...).
        // 
        // Lấy nhanh "Họ tên (tên đăng nhập)" theo Id — dùng để ghi nhật ký hệ thống rõ ràng hơn (thay vì chỉ "TaiKhoan#12").
        public static String layNhanTaiKhoan(long id) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "SELECT TenDangNhap, HoTen FROM TaiKhoan WHERE Id=@id;"))
                {
                    cmd.set("@id", id);
                    try (Rows reader = cmd.query())
                    {
                        if (reader.read())
                        {
                            String ten = reader.str("TenDangNhap");
                            String hoTen = reader.str("HoTen");
                            return isNullOrEmpty(hoTen) ? ten : ("" + (hoTen) + " (" + (ten) + ")");
                        }
                    }
                }
            }
            return "TaiKhoan#" + id;
        }


        public static boolean xoaTaiKhoan(long id, Out<String> loi) throws Exception {
            String nhanTk = layNhanTaiKhoan(id);
            try (Connection conn = Database.moKetNoi())
            {
                long tongSo = toLong(Database.thucThiScalar(conn, "SELECT COUNT(*) FROM TaiKhoan;"));
                if (tongSo <= 1)
                {
                    loi.value = "Không thể xóa: hệ thống cần giữ lại ít nhất 1 tài khoản.";
                    return false;
                }

                try (Cmd cmdVt = new Cmd(conn, "SELECT VaiTro FROM TaiKhoan WHERE Id=@id;"))
                {
                    cmdVt.set("@id", id);
                    Object vaiTroObj = cmdVt.scalar();
                    if (vaiTroObj == null)
                    {
                        loi.value = "Không tìm thấy tài khoản cần xóa.";
                        return false;
                    }

                    String vaiTroDangXoa = vaiTroObj == null ? "" : str(vaiTroObj);
                    if ("Quản trị viên".equals(vaiTroDangXoa))
                    {
                        try (Cmd cmdDem = new Cmd(conn, "SELECT COUNT(*) FROM TaiKhoan WHERE VaiTro='Quản trị viên' AND Id != @id;"))
                        {
                            cmdDem.set("@id", id);
                            long soAdminConLai = toLong(cmdDem.scalar());
                            if (soAdminConLai == 0)
                            {
                                loi.value = "Không thể xóa: hệ thống cần giữ lại ít nhất 1 Quản trị viên.";
                                return false;
                            }
                        }
                    }
                }

                try (Cmd cmd = new Cmd(conn, "DELETE FROM TaiKhoan WHERE Id=@id;"))
                {
                    cmd.set("@id", id);
                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy tài khoản cần xóa.";
                        return false;
                    }
                }
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Tài khoản", "Xóa", "TaiKhoan#" + id, ("Xoá tài khoản \"" + (nhanTk) + "\"."));
            return true;
        }


        // ===================== 13.5 SYSTEM CONFIGURATION (CauHinhHeThong: key-value cấp toàn hệ thống) =====================

        // Tạo bảng CauHinhHeThong (key-value) nếu chưa có. Gọi từ KhoiTao() trong Database.cs.
        public static void khoiTaoCauHinhHeThong(Connection conn) throws Exception {
            Database.thucThi(conn, """

                CREATE TABLE IF NOT EXISTS CauHinhHeThong (
                    Khoa TEXT PRIMARY KEY,
                    GiaTri TEXT,
                    NgayCapNhat TEXT
                );""");
        }


        // Các khóa cấu hình hệ thống chuẩn hoá + giá trị mặc định, dùng khi seed / khi UI chưa từng lưu.
        public static final Map<String, String> CauHinhMacDinh = mapOf("TenCongTy", "Công ty Bảo hiểm Nhân thọ", "LogoDuongDan", "", "MuiGio", "GMT+7 (Việt Nam)", "TienToHoSo", "HS-", "TienToHopDong", "HD-", "DonViTienTe", "VND");


        // Lấy toàn bộ cấu hình hệ thống hiện tại (đã gộp với giá trị mặc định cho khóa chưa từng lưu).
        public static Map<String, String> layCauHinhHeThong() throws Exception {
            var ketQua = new LinkedHashMap<String, String>(CauHinhMacDinh);

            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "SELECT Khoa, GiaTri FROM CauHinhHeThong;"); Rows reader = cmd.query())
                {
                    while (reader.read())
                    {
                        ketQua.put(reader.str("Khoa"), reader.isNull("GiaTri") ? "" : reader.str("GiaTri"));
                    }
                }
            }

            return ketQua;
        }


        // Ghi đè (upsert) nhiều cặp khóa/giá trị cấu hình hệ thống cùng lúc. Trả false nếu có lỗi.
        public static boolean capNhatCauHinhHeThong(Map<String, String> capNhat, Out<String> loi) throws Exception {
            if (capNhat == null || capNhat.size() == 0)
            {
                loi.value = "Không có dữ liệu cấu hình để lưu.";
                return false;
            }

            try (Connection conn = Database.moKetNoi())
            {
                String ngayGio = ngayGio("yyyy-MM-dd HH:mm:ss");

                for (var kv : capNhat.entrySet())
                {
                    try (Cmd cmd = new Cmd(conn, """

                        INSERT INTO CauHinhHeThong (Khoa, GiaTri, NgayCapNhat) VALUES (@k, @v, @nc)
                        ON CONFLICT(Khoa) DO UPDATE SET GiaTri=excluded.GiaTri, NgayCapNhat=excluded.NgayCapNhat;"""))
                    {
                        cmd.set("@k", kv.getKey());
                        cmd.set("@v", nz(kv.getValue(), ""));
                        cmd.set("@nc", ngayGio);
                        cmd.exec();
                    }
                }
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Cài đặt hệ thống", "Cập nhật", "CauHinhHeThong",
                "Sửa cấu hình hệ thống: " + join("; ", capNhat.keySet()));
            return true;
        }
}
