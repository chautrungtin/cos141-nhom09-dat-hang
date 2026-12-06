package com.hosobaohiem.web.db;

import static com.hosobaohiem.web.infrastructure.Cs.*;
import com.hosobaohiem.web.infrastructure.*;
import com.hosobaohiem.web.db.*;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

public final class DatabaseSanPham {

        // Tạo bảng SanPham, SanPhamGoi và index liên quan. Gọi từ KhoiTao() trong Database.Core.cs.
        public static void khoiTaoSanPham(Connection conn) throws Exception {
            Database.thucThi(conn, """

                CREATE TABLE IF NOT EXISTS SanPham (
                    Id INTEGER PRIMARY KEY AUTOINCREMENT,
                    MaSanPham TEXT UNIQUE,
                    TenSanPham TEXT NOT NULL,
                    Nhom TEXT,
                    MoTa TEXT,
                    ThoiHanBH TEXT,
                    ThoiHanDongPhi TEXT,
                    TrangThai TEXT,
                    NgayTao TEXT
                );""");

            Database.thucThi(conn, """

                CREATE TABLE IF NOT EXISTS SanPhamGoi (
                    Id INTEGER PRIMARY KEY AUTOINCREMENT,
                    SanPhamId INTEGER NOT NULL,
                    TenGoi TEXT NOT NULL,
                    SoTienBaoHiem TEXT,
                    PhiDinhKy TEXT,
                    QuyenLoi TEXT
                );""");

            Database.thucThi(conn, "CREATE INDEX IF NOT EXISTS idx_sanpham_ten ON SanPham(TenSanPham);");
            Database.thucThi(conn, "CREATE INDEX IF NOT EXISTS idx_sanpham_nhom ON SanPham(Nhom);");
            Database.thucThi(conn, "CREATE INDEX IF NOT EXISTS idx_sanphamgoi_spid ON SanPhamGoi(SanPhamId);");
        }


        // Danh sách nhóm sản phẩm chuẩn hoá dùng chung cho UI (combobox, filter...)
        public static final String[] DanhSachNhomSanPham = new String[] {"Nhân thọ", "Sức khỏe", "Tai nạn", "Hưu trí", "Giáo dục", "Đầu tư"};


        // Tìm sản phẩm theo tên, lọc thêm theo nhóm/trạng thái (rỗng = tất cả). Không kèm danh sách gói.
        public static List<Map<String, Object>> timSanPham(String tuKhoa, String nhom, String trangThai) throws Exception {
            var ketQua = new ArrayList<Map<String, Object>>();
            try (Connection conn = Database.moKetNoi())
            {
                String sql = """
SELECT Id, MaSanPham, TenSanPham, Nhom, MoTa, ThoiHanBH, ThoiHanDongPhi, TrangThai, NgayTao
                                FROM SanPham
                                WHERE (@kw = '' OR TenSanPham LIKE @like OR MaSanPham LIKE @like)
                                  AND (@nhom = '' OR Nhom = @nhom)
                                  AND (@tt = '' OR TrangThai = @tt)
                                ORDER BY Id DESC;""";
                try (Cmd cmd = new Cmd(conn, sql))
                {
                    cmd.set("@kw", nz(tuKhoa, ""));
                    cmd.set("@like", "%" + (nz(tuKhoa, "")) + "%");
                    cmd.set("@nhom", nz(nhom, ""));
                    cmd.set("@tt", nz(trangThai, ""));
                    try (Rows reader = cmd.query())
                    {
                        while (reader.read())
                        {
                            ketQua.add(JsonHelper.obj("id", reader.lng("Id"), "masanpham", reader.str("MaSanPham"), "tensanpham", reader.str("TenSanPham"), "nhom", reader.str("Nhom"), "mota", reader.str("MoTa"), "thoihanbh", reader.str("ThoiHanBH"), "thoihandongphi", reader.str("ThoiHanDongPhi"), "trangthai", reader.str("TrangThai"), "ngaytao", reader.str("NgayTao")));
                        }
                    }
                }
            }
            return ketQua;
        }


        // Lấy chi tiết 1 sản phẩm kèm danh sách gói. Trả null nếu không tìm thấy.
        public static Map<String, Object> laySanPhamTheoId(long id) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                Map<String, Object> sanPham = null;

                try (Cmd cmd = new Cmd(conn, "SELECT Id, MaSanPham, TenSanPham, Nhom, MoTa, ThoiHanBH, ThoiHanDongPhi, TrangThai, NgayTao FROM SanPham WHERE Id=@id;"))
                {
                    cmd.set("@id", id);
                    try (Rows reader = cmd.query())
                    {
                        if (reader.read())
                        {
                            sanPham = JsonHelper.obj("id", reader.lng("Id"), "masanpham", reader.str("MaSanPham"), "tensanpham", reader.str("TenSanPham"), "nhom", reader.str("Nhom"), "mota", reader.str("MoTa"), "thoihanbh", reader.str("ThoiHanBH"), "thoihandongphi", reader.str("ThoiHanDongPhi"), "trangthai", reader.str("TrangThai"), "ngaytao", reader.str("NgayTao"));
                        }
                    }
                }

                if (sanPham != null)
                {
                    sanPham.put("goi", layGoiTheoSanPhamNoiBo(conn, id));
                }

                return sanPham;
            }
        }


        // Thêm sản phẩm mới. Trả về Id vừa tạo, 0 nếu lỗi (xem loi).
        public static long themSanPhamMoi(String tenSanPham, String nhom, String moTa, String thoiHanBH, String thoiHanDongPhi, Out<String> loi) throws Exception {
            tenSanPham = (nz(tenSanPham, "")).strip();
            if (isNullOrEmpty(tenSanPham))
            {
                loi.value = "Tên sản phẩm không được để trống.";
                return 0;
            }

            try (Connection conn = Database.moKetNoi())
            {
                String maSanPham = "SP-" + ngayGio("yyMMddHHmmss");

                try (Cmd cmd = new Cmd(conn, """

                    INSERT INTO SanPham (MaSanPham, TenSanPham, Nhom, MoTa, ThoiHanBH, ThoiHanDongPhi, TrangThai, NgayTao)
                    VALUES (@ma, @ten, @nhom, @mota, @thbh, @thdp, 'Đang bán', @nt);"""))
                {
                    cmd.set("@ma", maSanPham);
                    cmd.set("@ten", tenSanPham);
                    cmd.set("@nhom", nz(nhom, ""));
                    cmd.set("@mota", nz(moTa, ""));
                    cmd.set("@thbh", nz(thoiHanBH, ""));
                    cmd.set("@thdp", nz(thoiHanDongPhi, ""));
                    cmd.set("@nt", ngayGio("yyyy-MM-dd HH:mm:ss"));
                    cmd.exec();
                }

                try (Cmd cmdId = new Cmd(conn, "SELECT last_insert_rowid();"))
                {
                    loi.value = "";
                    long spId = toLong(cmdId.scalar());
                    DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Sản phẩm", "Thêm mới", maSanPham, ("Tạo sản phẩm \"" + (tenSanPham) + "\" (" + (maSanPham) + ")."));
                    return spId;
                }
            }
        }


        // Cập nhật thông tin sản phẩm theo Id.
        public static boolean capNhatSanPham(long id, String tenSanPham, String nhom, String moTa, String thoiHanBH, String thoiHanDongPhi, Out<String> loi) throws Exception {
            tenSanPham = (nz(tenSanPham, "")).strip();
            if (isNullOrEmpty(tenSanPham))
            {
                loi.value = "Tên sản phẩm không được để trống.";
                return false;
            }

            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, """

                    UPDATE SanPham SET TenSanPham=@ten, Nhom=@nhom, MoTa=@mota, ThoiHanBH=@thbh, ThoiHanDongPhi=@thdp
                    WHERE Id=@id;"""))
                {
                    cmd.set("@ten", tenSanPham);
                    cmd.set("@nhom", nz(nhom, ""));
                    cmd.set("@mota", nz(moTa, ""));
                    cmd.set("@thbh", nz(thoiHanBH, ""));
                    cmd.set("@thdp", nz(thoiHanDongPhi, ""));
                    cmd.set("@id", id);

                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy sản phẩm cần cập nhật.";
                        return false;
                    }
                }
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Sản phẩm", "Cập nhật", "SanPham#" + id, ("Sửa thông tin sản phẩm \"" + (tenSanPham) + "\"."));
            return true;
        }


        // Đổi trạng thái sản phẩm (Đang bán / Ngừng bán).
        public static boolean capNhatTrangThaiSanPham(long id, String trangThaiMoi, Out<String> loi) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "UPDATE SanPham SET TrangThai=@tt WHERE Id=@id;"))
                {
                    cmd.set("@tt", nz(trangThaiMoi, ""));
                    cmd.set("@id", id);

                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy sản phẩm cần cập nhật trạng thái.";
                        return false;
                    }
                }
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Sản phẩm", "Đổi trạng thái", "SanPham#" + id, ("Chuyển trạng thái sản phẩm sang \"" + (trangThaiMoi) + "\"."));
            return true;
        }


        // 
        // Xóa sản phẩm theo Id. Chặn xóa nếu sản phẩm đã được dùng trong hồ sơ yêu cầu bảo hiểm
        // (so khớp theo tên sản phẩm, vì HoSoYeuCau lưu tên chứ không lưu khóa ngoại).
        // 
        public static boolean xoaSanPham(long id, Out<String> loi) throws Exception {
            String tenSanPham = null;
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmdTen = new Cmd(conn, "SELECT TenSanPham FROM SanPham WHERE Id=@id;"))
                {
                    cmdTen.set("@id", id);
                    Object ketQua = cmdTen.scalar();
                    if (ketQua == null)
                    {
                        loi.value = "Không tìm thấy sản phẩm cần xóa.";
                        return false;
                    }
                    tenSanPham = str(ketQua);
                }

                try (Cmd cmdKt = new Cmd(conn, "SELECT COUNT(*) FROM HoSoYeuCau WHERE Sp_SanPham=@ten;"))
                {
                    cmdKt.set("@ten", tenSanPham);
                    long soHoSo = toLong(cmdKt.scalar());
                    if (soHoSo > 0)
                    {
                        loi.value = "Không thể xóa: sản phẩm này đang được dùng trong " + soHoSo + " hồ sơ yêu cầu bảo hiểm.";
                        return false;
                    }
                }

                try (Cmd cmdXoaGoi = new Cmd(conn, "DELETE FROM SanPhamGoi WHERE SanPhamId=@id;"))
                {
                    cmdXoaGoi.set("@id", id);
                    cmdXoaGoi.exec();
                }

                try (Cmd cmd = new Cmd(conn, "DELETE FROM SanPham WHERE Id=@id;"))
                {
                    cmd.set("@id", id);
                    cmd.exec();
                }
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Sản phẩm", "Xóa", "SanPham#" + id, ("Xoá sản phẩm \"" + (tenSanPham) + "\" (kèm các gói liên quan)."));
            return true;
        }


        // ===================== GÓI SẢN PHẨM (SanPhamGoi) =====================

        static List<Map<String, Object>> layGoiTheoSanPhamNoiBo(Connection conn, long sanPhamId) throws Exception {
            var ketQua = new ArrayList<Map<String, Object>>();
            try (Cmd cmd = new Cmd(conn, "SELECT Id, TenGoi, SoTienBaoHiem, PhiDinhKy, QuyenLoi FROM SanPhamGoi WHERE SanPhamId=@id ORDER BY Id ASC;"))
            {
                cmd.set("@id", sanPhamId);
                try (Rows reader = cmd.query())
                {
                    while (reader.read())
                    {
                        ketQua.add(JsonHelper.obj("id", reader.lng("Id"), "tengoi", reader.str("TenGoi"), "sotienbaohiem", reader.str("SoTienBaoHiem"), "phidinhky", reader.str("PhiDinhKy"), "quyenloi", reader.str("QuyenLoi")));
                    }
                }
            }
            return ketQua;
        }


        // Lấy danh sách gói của 1 sản phẩm (dùng khi UI mở kết nối riêng).
        public static List<Map<String, Object>> layGoiTheoSanPham(long sanPhamId) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                return layGoiTheoSanPhamNoiBo(conn, sanPhamId);
            }
        }


        // Thêm 1 gói cho sản phẩm. Trả về Id gói vừa tạo, 0 nếu lỗi (xem loi).
        public static long themGoiSanPham(long sanPhamId, String tenGoi, String soTienBaoHiem, String phiDinhKy, String quyenLoi, Out<String> loi) throws Exception {
            tenGoi = (nz(tenGoi, "")).strip();
            if (isNullOrEmpty(tenGoi))
            {
                loi.value = "Tên gói không được để trống.";
                return 0;
            }

            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmdKt = new Cmd(conn, "SELECT COUNT(*) FROM SanPham WHERE Id=@id;"))
                {
                    cmdKt.set("@id", sanPhamId);
                    long soLuong = toLong(cmdKt.scalar());
                    if (soLuong == 0)
                    {
                        loi.value = "Không tìm thấy sản phẩm tương ứng.";
                        return 0;
                    }
                }

                try (Cmd cmd = new Cmd(conn, """

                    INSERT INTO SanPhamGoi (SanPhamId, TenGoi, SoTienBaoHiem, PhiDinhKy, QuyenLoi)
                    VALUES (@spid, @ten, @stbh, @pdk, @ql);"""))
                {
                    cmd.set("@spid", sanPhamId);
                    cmd.set("@ten", tenGoi);
                    cmd.set("@stbh", nz(soTienBaoHiem, ""));
                    cmd.set("@pdk", nz(phiDinhKy, ""));
                    cmd.set("@ql", nz(quyenLoi, ""));
                    cmd.exec();
                }

                try (Cmd cmdId = new Cmd(conn, "SELECT last_insert_rowid();"))
                {
                    loi.value = "";
                    long goiId = toLong(cmdId.scalar());
                    DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Sản phẩm", "Thêm gói", "SanPham#" + sanPhamId, ("Thêm gói \"" + (tenGoi) + "\" cho sản phẩm #" + (sanPhamId) + "."));
                    return goiId;
                }
            }
        }


        // Cập nhật 1 gói sản phẩm theo Id.
        public static boolean capNhatGoiSanPham(long id, String tenGoi, String soTienBaoHiem, String phiDinhKy, String quyenLoi, Out<String> loi) throws Exception {
            tenGoi = (nz(tenGoi, "")).strip();
            if (isNullOrEmpty(tenGoi))
            {
                loi.value = "Tên gói không được để trống.";
                return false;
            }

            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, """

                    UPDATE SanPhamGoi SET TenGoi=@ten, SoTienBaoHiem=@stbh, PhiDinhKy=@pdk, QuyenLoi=@ql
                    WHERE Id=@id;"""))
                {
                    cmd.set("@ten", tenGoi);
                    cmd.set("@stbh", nz(soTienBaoHiem, ""));
                    cmd.set("@pdk", nz(phiDinhKy, ""));
                    cmd.set("@ql", nz(quyenLoi, ""));
                    cmd.set("@id", id);

                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy gói cần cập nhật.";
                        return false;
                    }
                }
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Sản phẩm", "Cập nhật gói", "GoiSanPham#" + id, ("Sửa gói \"" + (tenGoi) + "\"."));
            return true;
        }


        // Xóa 1 gói sản phẩm theo Id.
        public static boolean xoaGoiSanPham(long id, Out<String> loi) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "DELETE FROM SanPhamGoi WHERE Id=@id;"))
                {
                    cmd.set("@id", id);
                    int soDong = cmd.exec();
                    if (soDong == 0)
                    {
                        loi.value = "Không tìm thấy gói cần xóa.";
                        return false;
                    }
                }
            }

            loi.value = "";
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Sản phẩm", "Xóa gói", "GoiSanPham#" + id, "Xoá 1 gói sản phẩm.");
            return true;
        }
}
