package com.hosobaohiem.web.db;

import static com.hosobaohiem.web.infrastructure.Cs.*;
import com.hosobaohiem.web.infrastructure.*;
import com.hosobaohiem.web.db.*;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

public final class DatabaseKhachHang {

        // Tạo bảng KhachHang và index liên quan. Gọi từ KhoiTao() trong Database.Core.cs.
        public static void khoiTaoKhachHang(Connection conn) throws Exception {
            Database.thucThi(conn, """

                CREATE TABLE IF NOT EXISTS KhachHang (
                    Id INTEGER PRIMARY KEY AUTOINCREMENT,
                    Ten TEXT NOT NULL,
                    Sdt TEXT,
                    NgaySinh TEXT,
                    Email TEXT,
                    DiaChi TEXT
                );""");

            Database.thucThi(conn, "CREATE INDEX IF NOT EXISTS idx_khachhang_ten ON KhachHang(Ten);");

            // 2.5 CUSTOMER HISTORY: bảng lịch sử thao tác trên hồ sơ khách hàng (tương tự LichSuCSKH của Lead).
            Database.thucThi(conn, """

                CREATE TABLE IF NOT EXISTS LichSuKhachHang (
                    Id INTEGER PRIMARY KEY AUTOINCREMENT,
                    KhachHangId INTEGER NOT NULL,
                    NoiDung TEXT,
                    NguoiThucHien TEXT,
                    ThoiGian TEXT
                );""");
            Database.thucThi(conn, "CREATE INDEX IF NOT EXISTS idx_lskh_khid ON LichSuKhachHang(KhachHangId);");

            // 2.4 MANAGE BENEFICIARY: bảng người thụ hưởng gắn với 1 khách hàng
            // (1 khách hàng có thể có nhiều người thụ hưởng, mỗi người có tỉ lệ thụ hưởng riêng).
            Database.thucThi(conn, """

                CREATE TABLE IF NOT EXISTS NguoiThuHuong (
                    Id INTEGER PRIMARY KEY AUTOINCREMENT,
                    KhachHangId INTEGER NOT NULL,
                    HoTen TEXT NOT NULL,
                    NgaySinh TEXT,
                    GioiTinh TEXT,
                    QuanHe TEXT,
                    Cccd TEXT,
                    Sdt TEXT,
                    TyLeThuHuong TEXT,
                    GhiChu TEXT,
                    NgayTao TEXT
                );""");
            Database.thucThi(conn, "CREATE INDEX IF NOT EXISTS idx_nguoithuhuong_khid ON NguoiThuHuong(KhachHangId);");

            // 2.3 MANAGE INSURED PERSON: bảng người được bảo hiểm gắn với 1 khách hàng
            // (người được bảo hiểm có thể chính là khách hàng, hoặc người thân của khách hàng — VD mua BH cho con).
            Database.thucThi(conn, """

                CREATE TABLE IF NOT EXISTS NguoiDuocBaoHiem (
                    Id INTEGER PRIMARY KEY AUTOINCREMENT,
                    KhachHangId INTEGER NOT NULL,
                    HoTen TEXT NOT NULL,
                    NgaySinh TEXT,
                    GioiTinh TEXT,
                    QuanHe TEXT,
                    Cccd TEXT,
                    Sdt TEXT,
                    NgheNghiep TEXT,
                    GhiChu TEXT,
                    NgayTao TEXT
                );""");
            Database.thucThi(conn, "CREATE INDEX IF NOT EXISTS idx_nguoiduocbaohiem_khid ON NguoiDuocBaoHiem(KhachHangId);");
        }


        // Thêm 1 người được bảo hiểm cho khách hàng. Trả về Id vừa tạo, out loi nếu có lỗi.
        public static long themNguoiDuocBaoHiem(long khachHangId, String hoTen, String ngaySinh, String gioiTinh, String quanHe, String cccd, String sdt, String ngheNghiep, String ghiChu, Out<String> loi) throws Exception {
            hoTen = (nz(hoTen, "")).strip();
            if (isNullOrEmpty(hoTen))
            {
                loi.value = "Họ tên người được bảo hiểm không được để trống.";
                return 0;
            }

            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, """

                    INSERT INTO NguoiDuocBaoHiem
                        (KhachHangId, HoTen, NgaySinh, GioiTinh, QuanHe, Cccd, Sdt, NgheNghiep, GhiChu, NgayTao)
                    VALUES
                        (@khid, @ten, @ns, @gt, @qh, @cccd, @sdt, @nn, @gc, @nt);
                    SELECT last_insert_rowid();"""))
                {
                    cmd.set("@khid", khachHangId);
                    cmd.set("@ten", hoTen);
                    cmd.set("@ns", nz(ngaySinh, ""));
                    cmd.set("@gt", nz(gioiTinh, ""));
                    cmd.set("@qh", nz(quanHe, ""));
                    cmd.set("@cccd", nz(cccd, ""));
                    cmd.set("@sdt", nz(sdt, ""));
                    cmd.set("@nn", nz(ngheNghiep, ""));
                    cmd.set("@gc", nz(ghiChu, ""));
                    cmd.set("@nt", ngayGio("yyyy-MM-dd HH:mm:ss"));

                    long idMoi = toLong(cmd.scalar());
                    loi.value = "";
                    DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Khách hàng", "Thêm người được BH", "KhachHang#" + khachHangId, ("Thêm người được bảo hiểm \"" + (hoTen) + "\" cho khách hàng #" + (khachHangId) + "."));
                    return idMoi;
                }
            }
        }


        // Lấy danh sách người được bảo hiểm của 1 khách hàng.
        public static List<Map<String, Object>> layNguoiDuocBaoHiemTheoKhachHang(long khachHangId) throws Exception {
            var ketQua = new ArrayList<Map<String, Object>>();
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, """

                    SELECT Id, HoTen, NgaySinh, GioiTinh, QuanHe, Cccd, Sdt, NgheNghiep, GhiChu, NgayTao
                    FROM NguoiDuocBaoHiem WHERE KhachHangId=@khid ORDER BY Id DESC;"""))
                {
                    cmd.set("@khid", khachHangId);
                    try (Rows reader = cmd.query())
                    {
                        while (reader.read())
                        {
                            ketQua.add(JsonHelper.obj("id", reader.lng("Id"), "hoten", reader.str("HoTen"), "ngaysinh", reader.str("NgaySinh"), "gioitinh", reader.str("GioiTinh"), "quanhe", reader.str("QuanHe"), "cccd", reader.str("Cccd"), "sdt", reader.str("Sdt"), "nghenghiep", reader.str("NgheNghiep"), "ghichu", reader.str("GhiChu"), "ngaytao", reader.str("NgayTao")));
                        }
                    }
                }
            }
            return ketQua;
        }


        // Cập nhật 1 người được bảo hiểm theo Id.
        public static boolean capNhatNguoiDuocBaoHiem(long id, String hoTen, String ngaySinh, String gioiTinh, String quanHe, String cccd, String sdt, String ngheNghiep, String ghiChu, Out<String> loi) throws Exception {
            hoTen = (nz(hoTen, "")).strip();
            if (isNullOrEmpty(hoTen))
            {
                loi.value = "Họ tên người được bảo hiểm không được để trống.";
                return false;
            }

            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, """

                    UPDATE NguoiDuocBaoHiem SET
                        HoTen=@ten, NgaySinh=@ns, GioiTinh=@gt, QuanHe=@qh,
                        Cccd=@cccd, Sdt=@sdt, NgheNghiep=@nn, GhiChu=@gc
                    WHERE Id=@id;"""))
                {
                    cmd.set("@ten", hoTen);
                    cmd.set("@ns", nz(ngaySinh, ""));
                    cmd.set("@gt", nz(gioiTinh, ""));
                    cmd.set("@qh", nz(quanHe, ""));
                    cmd.set("@cccd", nz(cccd, ""));
                    cmd.set("@sdt", nz(sdt, ""));
                    cmd.set("@nn", nz(ngheNghiep, ""));
                    cmd.set("@gc", nz(ghiChu, ""));
                    cmd.set("@id", id);

                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy người được bảo hiểm cần cập nhật.";
                        return false;
                    }
                }
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Khách hàng", "Sửa người được BH", "NguoiDuocBaoHiem#" + id, ("Sửa thông tin người được bảo hiểm \"" + (hoTen) + "\"."));
            return true;
        }


        // Xóa 1 người được bảo hiểm theo Id.
        public static boolean xoaNguoiDuocBaoHiem(long id, Out<String> loi) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "DELETE FROM NguoiDuocBaoHiem WHERE Id=@id;"))
                {
                    cmd.set("@id", id);
                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy người được bảo hiểm cần xóa.";
                        return false;
                    }
                }
            }
            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Khách hàng", "Xóa người được BH", "NguoiDuocBaoHiem#" + id, "Xoá 1 người được bảo hiểm.");
            return true;
        }


        // Thêm 1 người thụ hưởng cho khách hàng. Trả về Id vừa tạo, out loi nếu có lỗi.
        public static long themNguoiThuHuong(long khachHangId, String hoTen, String ngaySinh, String gioiTinh, String quanHe, String cccd, String sdt, String tyLeThuHuong, String ghiChu, Out<String> loi) throws Exception {
            hoTen = (nz(hoTen, "")).strip();
            if (isNullOrEmpty(hoTen))
            {
                loi.value = "Họ tên người thụ hưởng không được để trống.";
                return 0;
            }

            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, """

                    INSERT INTO NguoiThuHuong
                        (KhachHangId, HoTen, NgaySinh, GioiTinh, QuanHe, Cccd, Sdt, TyLeThuHuong, GhiChu, NgayTao)
                    VALUES
                        (@khid, @ten, @ns, @gt, @qh, @cccd, @sdt, @tyle, @gc, @nt);
                    SELECT last_insert_rowid();"""))
                {
                    cmd.set("@khid", khachHangId);
                    cmd.set("@ten", hoTen);
                    cmd.set("@ns", nz(ngaySinh, ""));
                    cmd.set("@gt", nz(gioiTinh, ""));
                    cmd.set("@qh", nz(quanHe, ""));
                    cmd.set("@cccd", nz(cccd, ""));
                    cmd.set("@sdt", nz(sdt, ""));
                    cmd.set("@tyle", nz(tyLeThuHuong, ""));
                    cmd.set("@gc", nz(ghiChu, ""));
                    cmd.set("@nt", ngayGio("yyyy-MM-dd HH:mm:ss"));

                    long idMoi = toLong(cmd.scalar());
                    loi.value = "";
                    DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Khách hàng", "Thêm người thụ hưởng", "KhachHang#" + khachHangId, ("Thêm người thụ hưởng \"" + (hoTen) + "\" (" + (tyLeThuHuong) + "%) cho khách hàng #" + (khachHangId) + "."));
                    return idMoi;
                }
            }
        }


        // Lấy danh sách người thụ hưởng của 1 khách hàng.
        public static List<Map<String, Object>> layNguoiThuHuongTheoKhachHang(long khachHangId) throws Exception {
            var ketQua = new ArrayList<Map<String, Object>>();
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, """

                    SELECT Id, HoTen, NgaySinh, GioiTinh, QuanHe, Cccd, Sdt, TyLeThuHuong, GhiChu, NgayTao
                    FROM NguoiThuHuong WHERE KhachHangId=@khid ORDER BY Id DESC;"""))
                {
                    cmd.set("@khid", khachHangId);
                    try (Rows reader = cmd.query())
                    {
                        while (reader.read())
                        {
                            ketQua.add(JsonHelper.obj("id", reader.lng("Id"), "hoten", reader.str("HoTen"), "ngaysinh", reader.str("NgaySinh"), "gioitinh", reader.str("GioiTinh"), "quanhe", reader.str("QuanHe"), "cccd", reader.str("Cccd"), "sdt", reader.str("Sdt"), "tylethuhuong", reader.str("TyLeThuHuong"), "ghichu", reader.str("GhiChu"), "ngaytao", reader.str("NgayTao")));
                        }
                    }
                }
            }
            return ketQua;
        }


        // Cập nhật 1 người thụ hưởng theo Id.
        public static boolean capNhatNguoiThuHuong(long id, String hoTen, String ngaySinh, String gioiTinh, String quanHe, String cccd, String sdt, String tyLeThuHuong, String ghiChu, Out<String> loi) throws Exception {
            hoTen = (nz(hoTen, "")).strip();
            if (isNullOrEmpty(hoTen))
            {
                loi.value = "Họ tên người thụ hưởng không được để trống.";
                return false;
            }

            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, """

                    UPDATE NguoiThuHuong SET
                        HoTen=@ten, NgaySinh=@ns, GioiTinh=@gt, QuanHe=@qh,
                        Cccd=@cccd, Sdt=@sdt, TyLeThuHuong=@tyle, GhiChu=@gc
                    WHERE Id=@id;"""))
                {
                    cmd.set("@ten", hoTen);
                    cmd.set("@ns", nz(ngaySinh, ""));
                    cmd.set("@gt", nz(gioiTinh, ""));
                    cmd.set("@qh", nz(quanHe, ""));
                    cmd.set("@cccd", nz(cccd, ""));
                    cmd.set("@sdt", nz(sdt, ""));
                    cmd.set("@tyle", nz(tyLeThuHuong, ""));
                    cmd.set("@gc", nz(ghiChu, ""));
                    cmd.set("@id", id);

                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy người thụ hưởng cần cập nhật.";
                        return false;
                    }
                }
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Khách hàng", "Sửa người thụ hưởng", "NguoiThuHuong#" + id, ("Sửa thông tin người thụ hưởng \"" + (hoTen) + "\"."));
            return true;
        }


        // Xóa 1 người thụ hưởng theo Id.
        public static boolean xoaNguoiThuHuong(long id, Out<String> loi) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "DELETE FROM NguoiThuHuong WHERE Id=@id;"))
                {
                    cmd.set("@id", id);
                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy người thụ hưởng cần xóa.";
                        return false;
                    }
                }
            }
            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Khách hàng", "Xóa người thụ hưởng", "NguoiThuHuong#" + id, "Xoá 1 người thụ hưởng.");
            return true;
        }


        // Ghi 1 dòng lịch sử cho khách hàng (tạo mới/cập nhật/xóa...).
        static void ghiLichSuKhachHang(Connection conn, long khachHangId, String noiDung, String nguoiThucHien) throws Exception {
            try (Cmd cmd = new Cmd(conn, """

                INSERT INTO LichSuKhachHang (KhachHangId, NoiDung, NguoiThucHien, ThoiGian)
                VALUES (@khid, @nd, @nth, @tg);"""))
            {
                cmd.set("@khid", khachHangId);
                cmd.set("@nd", nz(noiDung, ""));
                cmd.set("@nth", isNullOrEmpty(nguoiThucHien) ? "Hệ thống" : nguoiThucHien);
                cmd.set("@tg", ngayGio("yyyy-MM-dd HH:mm:ss"));
                cmd.exec();
            }
        }


        // Lấy lịch sử thao tác của 1 khách hàng, mới nhất lên trước.
        public static List<Map<String, Object>> layLichSuKhachHang(long khachHangId) throws Exception {
            var ketQua = new ArrayList<Map<String, Object>>();
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "SELECT Id, NoiDung, NguoiThucHien, ThoiGian FROM LichSuKhachHang WHERE KhachHangId=@id ORDER BY Id DESC;"))
                {
                    cmd.set("@id", khachHangId);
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


        static void themKhachHang(Connection conn, String ten, String sdt, String ngaySinh, String email, String diaChi) throws Exception {
            try (Cmd cmd = new Cmd(conn, "INSERT INTO KhachHang (Ten, Sdt, NgaySinh, Email, DiaChi) VALUES (@ten,@sdt,@ns,@email,@dc);"))
            {
                cmd.set("@ten", ten);
                cmd.set("@sdt", sdt);
                cmd.set("@ns", ngaySinh);
                cmd.set("@email", email);
                cmd.set("@dc", diaChi);
                cmd.exec();
            }
        }


        // Tìm khách hàng theo tên hoặc SĐT (rỗng = lấy tất cả), mới nhất lên trước.
        public static List<Map<String, Object>> timKhachHang(String tuKhoa) throws Exception {
            var ketQua = new ArrayList<Map<String, Object>>();
            try (Connection conn = Database.moKetNoi())
            {
                String sql = """
SELECT Id, Ten, Sdt, NgaySinh, Email, DiaChi FROM KhachHang
                                WHERE (@kw = '' OR Ten LIKE @like OR Sdt LIKE @like)
                                ORDER BY Id DESC;""";
                try (Cmd cmd = new Cmd(conn, sql))
                {
                    cmd.set("@kw", nz(tuKhoa, ""));
                    cmd.set("@like", "%" + (nz(tuKhoa, "")) + "%");
                    try (Rows reader = cmd.query())
                    {
                        while (reader.read())
                        {
                            ketQua.add(JsonHelper.obj("id", reader.lng("Id"), "ten", reader.str("Ten"), "sdt", reader.str("Sdt"), "ngaysinh", reader.str("NgaySinh"), "email", reader.str("Email"), "diachi", reader.str("DiaChi")));
                        }
                    }
                }
            }
            return ketQua;
        }


        // Thêm khách hàng mới (dùng cho trang Quản lý Khách hàng). Trả về Id vừa tạo, 0 nếu lỗi (xem loi).
        public static long themKhachHangMoi(String ten, String sdt, String ngaySinh, String email, String diaChi, Out<String> loi) throws Exception {
            ten = (nz(ten, "")).strip();
            if (isNullOrEmpty(ten))
            {
                loi.value = "Họ tên không được để trống.";
                return 0;
            }

            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "INSERT INTO KhachHang (Ten, Sdt, NgaySinh, Email, DiaChi) VALUES (@ten,@sdt,@ns,@email,@dc);"))
                {
                    cmd.set("@ten", ten);
                    cmd.set("@sdt", nz(sdt, ""));
                    cmd.set("@ns", nz(ngaySinh, ""));
                    cmd.set("@email", nz(email, ""));
                    cmd.set("@dc", nz(diaChi, ""));
                    cmd.exec();
                }

                try (Cmd cmdId = new Cmd(conn, "SELECT last_insert_rowid();"))
                {
                    long moiId = toLong(cmdId.scalar());
                    var chiTiet = new ArrayList<>(Arrays.asList(("Họ tên: \"" + (ten) + "\"")));
                    if (!isNullOrEmpty(sdt)) chiTiet.add(("SĐT: \"" + (sdt) + "\""));
                    if (!isNullOrEmpty(email)) chiTiet.add(("Email: \"" + (email) + "\""));
                    if (!isNullOrEmpty(diaChi)) chiTiet.add(("Địa chỉ: \"" + (diaChi) + "\""));
                    ghiLichSuKhachHang(conn, moiId, "Tạo hồ sơ khách hàng mới — " + join("; ", chiTiet), PhienDangNhap.getHoTen());
                    loi.value = "";
                    DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Khách hàng", "Thêm mới", "KhachHang#" + moiId,
                        "Tạo khách hàng mới — " + join("; ", chiTiet));
                    return moiId;
                }
            }
        }


        // Cập nhật thông tin khách hàng theo Id. Trả về false + lý do trong loi nếu thất bại.
        public static boolean capNhatKhachHang(long id, String ten, String sdt, String ngaySinh, String email, String diaChi, Out<String> loi) throws Exception {
            ten = (nz(ten, "")).strip();
            if (isNullOrEmpty(ten))
            {
                loi.value = "Họ tên không được để trống.";
                return false;
            }

            try (Connection conn = Database.moKetNoi())
            {
                // Đọc dữ liệu cũ TRƯỚC khi ghi đè, để so sánh và ghi lịch sử chi tiết từng trường đã đổi
                // (thay vì chỉ ghi chung chung "Cập nhật thông tin khách hàng.").
                String tenCu = "", sdtCu = "", ngaySinhCu = "", emailCu = "", diaChiCu = "";
                try (Cmd cmdCu = new Cmd(conn, "SELECT Ten, Sdt, NgaySinh, Email, DiaChi FROM KhachHang WHERE Id=@id;"))
                {
                    cmdCu.set("@id", id);
                    try (Rows readerCu = cmdCu.query())
                    {
                        if (readerCu.read())
                        {
                            tenCu = readerCu.str("Ten");
                            sdtCu = readerCu.str("Sdt");
                            ngaySinhCu = readerCu.str("NgaySinh");
                            emailCu = readerCu.str("Email");
                            diaChiCu = readerCu.str("DiaChi");
                        }
                    }
                }

                try (Cmd cmd = new Cmd(conn, "UPDATE KhachHang SET Ten=@ten, Sdt=@sdt, NgaySinh=@ns, Email=@email, DiaChi=@dc WHERE Id=@id;"))
                {
                    cmd.set("@ten", ten);
                    cmd.set("@sdt", nz(sdt, ""));
                    cmd.set("@ns", nz(ngaySinh, ""));
                    cmd.set("@email", nz(email, ""));
                    cmd.set("@dc", nz(diaChi, ""));
                    cmd.set("@id", id);

                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy khách hàng cần cập nhật.";
                        return false;
                    }
                }

                String noiDung = moTaThayDoiKhachHang(tenCu, sdtCu, ngaySinhCu, emailCu, diaChiCu,
                                                        ten, nz(sdt, ""), nz(ngaySinh, ""), nz(email, ""), nz(diaChi, ""));
                ghiLichSuKhachHang(conn, id, noiDung, PhienDangNhap.getHoTen());
                loi.value = "";
                DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Khách hàng", "Cập nhật", "KhachHang#" + id, noiDung);
                return true;
            }
        }


        // So sánh thông tin khách hàng trước/sau, dựng chuỗi mô tả CHÍNH XÁC trường nào đã đổi và đổi từ đâu sang đâu.
        static void soSanh(List<String> thayDoi, String nhan, String cu, String moi) {
            cu = nz(cu, ""); moi = nz(moi, "");
            if (!cu.equals(moi)) {
                if (isNullOrEmpty(cu)) thayDoi.add(nhan + ": (trống) → \"" + moi + "\"");
                else if (isNullOrEmpty(moi)) thayDoi.add(nhan + ": \"" + cu + "\" → (trống)");
                else thayDoi.add(nhan + ": \"" + cu + "\" → \"" + moi + "\"");
            }
        }

        static String moTaThayDoiKhachHang(String tenCu, String sdtCu, String ngaySinhCu, String emailCu, String diaChiCu, String tenMoi, String sdtMoi, String ngaySinhMoi, String emailMoi, String diaChiMoi) throws Exception {
            var thayDoi = new ArrayList<String>();

            soSanh(thayDoi, "Họ tên", tenCu, tenMoi);
            soSanh(thayDoi, "SĐT", sdtCu, sdtMoi);
            soSanh(thayDoi, "Ngày sinh", ngaySinhCu, ngaySinhMoi);
            soSanh(thayDoi, "Email", emailCu, emailMoi);
            soSanh(thayDoi, "Địa chỉ", diaChiCu, diaChiMoi);

            return thayDoi.size() == 0
                ? "Cập nhật thông tin khách hàng (không có trường nào thay đổi giá trị)."
                : "Cập nhật: " + join("; ", thayDoi);
        }


        // Lấy nhanh Tên khách hàng theo Id — dùng để ghi nhật ký hệ thống rõ ràng hơn (thay vì chỉ "KhachHang#12").
        public static String layTenKhachHang(long id) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "SELECT Ten FROM KhachHang WHERE Id=@id;"))
                {
                    cmd.set("@id", id);
                    Object ket = cmd.scalar();
                    return ket != null ? str(ket) : ("KhachHang#" + id);
                }
            }
        }


        // 
        // Xóa khách hàng theo Id. Chặn xóa nếu khách hàng đã có hồ sơ yêu cầu bảo hiểm
        // liên quan (toàn vẹn dữ liệu), trả về false + lý do trong loi.
        // 
        public static boolean xoaKhachHang(long id, Out<String> loi) throws Exception {
            String tenKH = layTenKhachHang(id);
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmdKt = new Cmd(conn, "SELECT COUNT(*) FROM HoSoYeuCau WHERE KhachHangId=@id;"))
                {
                    cmdKt.set("@id", id);
                    long soHoSo = toLong(cmdKt.scalar());
                    if (soHoSo > 0)
                    {
                        loi.value = "Không thể xóa: khách hàng này đang có " + soHoSo + " hồ sơ yêu cầu bảo hiểm liên quan.";
                        return false;
                    }
                }

                try (Cmd cmd = new Cmd(conn, "DELETE FROM KhachHang WHERE Id=@id;"))
                {
                    cmd.set("@id", id);
                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy khách hàng cần xóa.";
                        return false;
                    }
                }
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Khách hàng", "Xóa", "KhachHang#" + id, ("Xoá khách hàng \"" + (tenKH) + "\"."));
            return true;
        }
}
