package com.hosobaohiem.web.db;

import static com.hosobaohiem.web.infrastructure.Cs.*;
import com.hosobaohiem.web.infrastructure.*;
import com.hosobaohiem.web.db.*;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

public final class DatabasePhanHoi {

        // Tạo bảng PhanHoi và index liên quan. Gọi từ KhoiTao() trong Database.Core.cs.
        public static void khoiTaoPhanHoi(Connection conn) throws Exception {
            Database.thucThi(conn, """

                CREATE TABLE IF NOT EXISTS PhanHoi (
                    Id INTEGER PRIMARY KEY AUTOINCREMENT,
                    MaHoSo TEXT,
                    HoTen TEXT,
                    Sdt TEXT,
                    Diem INTEGER,
                    NoiDung TEXT,
                    ThoiGian TEXT
                );""");
            Database.thucThi(conn, "CREATE INDEX IF NOT EXISTS idx_phanhoi_mahoso ON PhanHoi(MaHoSo);");
        }


        // Khách hàng gửi phản hồi mới (công khai, không cần đăng nhập). Trả về Id vừa tạo, out loi nếu có lỗi.
        public static long themPhanHoi(String maHoSo, String hoTen, String sdt, int diem, String noiDung, Out<String> loi) throws Exception {
            noiDung = (nz(noiDung, "")).strip();
            if (diem < 1 || diem > 5)
            {
                loi.value = "Điểm đánh giá không hợp lệ (phải từ 1 đến 5 sao).";
                return 0;
            }
            if (isNullOrEmpty(noiDung))
            {
                loi.value = "Vui lòng nhập nội dung phản hồi.";
                return 0;
            }

            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, """

                    INSERT INTO PhanHoi (MaHoSo, HoTen, Sdt, Diem, NoiDung, ThoiGian)
                    VALUES (@mhs, @ht, @sdt, @diem, @nd, @tg);
                    SELECT last_insert_rowid();"""))
                {
                    cmd.set("@mhs", nz(maHoSo, ""));
                    cmd.set("@ht", nz(hoTen, ""));
                    cmd.set("@sdt", nz(sdt, ""));
                    cmd.set("@diem", diem);
                    cmd.set("@nd", noiDung);
                    cmd.set("@tg", ngayGio("yyyy-MM-dd HH:mm:ss"));

                    long idMoi = toLong(cmd.scalar());
                    loi.value = "";
                    // Phản hồi gửi công khai (không đăng nhập) nên ghi tên người gửi thay vì PhienDangNhap.
                    DatabaseNhatKy.ghiNhatKy(isNullOrEmpty(hoTen) ? "Khách hàng ẩn danh" : hoTen, "Khách hàng", "Phản hồi", "Thêm mới", "PhanHoi#" + idMoi,
                        ("Gửi phản hồi " + (diem) + " sao cho hồ sơ " + (maHoSo) + "."));
                    return idMoi;
                }
            }
        }


        // Lấy danh sách phản hồi khách hàng (nội bộ), mới nhất lên trước. tuKhoa lọc theo Mã hồ sơ hoặc Họ tên.
        public static List<Map<String, Object>> layDanhSachPhanHoi(String tuKhoa) throws Exception {
            var ketQua = new ArrayList<Map<String, Object>>();
            try (Connection conn = Database.moKetNoi())
            {
                String sql = """
SELECT Id, MaHoSo, HoTen, Sdt, Diem, NoiDung, ThoiGian FROM PhanHoi
                                WHERE (@kw = '' OR MaHoSo LIKE @like OR HoTen LIKE @like)
                                ORDER BY Id DESC;""";
                try (Cmd cmd = new Cmd(conn, sql))
                {
                    cmd.set("@kw", nz(tuKhoa, ""));
                    cmd.set("@like", "%" + (nz(tuKhoa, "")) + "%");
                    try (Rows reader = cmd.query())
                    {
                        while (reader.read())
                        {
                            ketQua.add(JsonHelper.obj("id", reader.lng("Id"), "mahoso", reader.str("MaHoSo"), "hoten", reader.str("HoTen"), "sdt", reader.str("Sdt"), "diem", reader.integer("Diem"), "noidung", reader.str("NoiDung"), "thoigian", reader.str("ThoiGian")));
                        }
                    }
                }
            }
            return ketQua;
        }
}
