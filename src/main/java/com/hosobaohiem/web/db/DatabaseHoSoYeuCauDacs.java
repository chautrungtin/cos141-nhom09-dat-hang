package com.hosobaohiem.web.db;

import static com.hosobaohiem.web.infrastructure.Cs.*;
import com.hosobaohiem.web.infrastructure.*;
import com.hosobaohiem.web.db.*;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

public final class DatabaseHoSoYeuCauDacs {

        // 
        // Phần mở rộng lifecycle DACS cho HoSoYeuCau. Không tạo bảng Case thứ hai;
        // toàn bộ dữ liệu vẫn nằm trên cùng một hồ sơ hiện hữu.
        // 
        public static void khoiTaoHoSoDacs(Connection conn) throws Exception {
            Database.themCotNeuChua(conn, "HoSoYeuCau", "DacsStage", "INTEGER DEFAULT 1");
            Database.themCotNeuChua(conn, "HoSoYeuCau", "DacsStatus", "TEXT DEFAULT 'Đang chuẩn bị'");
            Database.themCotNeuChua(conn, "HoSoYeuCau", "DacsCustomerName", "TEXT");
            Database.themCotNeuChua(conn, "HoSoYeuCau", "DacsPhone", "TEXT");
            Database.themCotNeuChua(conn, "HoSoYeuCau", "DacsEmail", "TEXT");
            Database.themCotNeuChua(conn, "HoSoYeuCau", "DacsAdviser", "TEXT");
            Database.themCotNeuChua(conn, "HoSoYeuCau", "PartiesJson", "TEXT DEFAULT '[]'");
            Database.themCotNeuChua(conn, "HoSoYeuCau", "FinancialJson", "TEXT DEFAULT '{}'");
            Database.themCotNeuChua(conn, "HoSoYeuCau", "HealthJson", "TEXT DEFAULT '{}'");
            Database.themCotNeuChua(conn, "HoSoYeuCau", "ConsentJson", "TEXT DEFAULT '{}'");
            Database.themCotNeuChua(conn, "HoSoYeuCau", "SignatureStatus", "TEXT DEFAULT 'Chưa gửi'");
            Database.themCotNeuChua(conn, "HoSoYeuCau", "EkycStatus", "TEXT DEFAULT 'Chưa thực hiện'");
            Database.themCotNeuChua(conn, "HoSoYeuCau", "PaymentStatus", "TEXT DEFAULT 'Chưa thanh toán'");
            Database.themCotNeuChua(conn, "HoSoYeuCau", "PaymentAmount", "TEXT DEFAULT '0'");
            Database.themCotNeuChua(conn, "HoSoYeuCau", "PaymentMethod", "TEXT DEFAULT 'Chuyển khoản'");
            Database.themCotNeuChua(conn, "HoSoYeuCau", "PaymentReference", "TEXT");
            Database.themCotNeuChua(conn, "HoSoYeuCau", "NewBusinessReference", "TEXT");
            Database.themCotNeuChua(conn, "HoSoYeuCau", "RequirementsJson", "TEXT DEFAULT '[]'");
            Database.themCotNeuChua(conn, "HoSoYeuCau", "DecisionJson", "TEXT DEFAULT '{}'");
            Database.themCotNeuChua(conn, "HoSoYeuCau", "CancellationJson", "TEXT DEFAULT '{}'");
            Database.themCotNeuChua(conn, "HoSoYeuCau", "RidersJson", "TEXT DEFAULT '[]'");
            Database.themCotNeuChua(conn, "HoSoYeuCau", "SubmittedAt", "TEXT");
            Database.themCotNeuChua(conn, "HoSoYeuCau", "Version", "INTEGER DEFAULT 1");

            Database.thucThi(conn, "UPDATE HoSoYeuCau SET DacsStage=CASE WHEN DacsStage IS NULL OR DacsStage<1 THEN 1 ELSE DacsStage END;");
            Database.thucThi(conn, "UPDATE HoSoYeuCau SET DacsStatus=CASE WHEN DacsStatus IS NULL OR DacsStatus='' THEN CASE WHEN TrangThai IN ('Chờ thẩm định','Đang thẩm định') THEN 'Đang thẩm định' ELSE 'Đang chuẩn bị' END ELSE DacsStatus END;");
            Database.thucThi(conn, "UPDATE HoSoYeuCau SET SignatureStatus=COALESCE(NULLIF(SignatureStatus,''),'Chưa gửi'), EkycStatus=COALESCE(NULLIF(EkycStatus,''),'Chưa thực hiện'), PaymentStatus=COALESCE(NULLIF(PaymentStatus,''),'Chưa thanh toán'), Version=COALESCE(Version,1);");
            Database.thucThi(conn, "CREATE INDEX IF NOT EXISTS idx_hoso_dacs_stage ON HoSoYeuCau(DacsStage,DacsStatus);");
        }


        public static String taoHoSoDacsDraft(Map<String, Object> d, Out<String> loi) throws Exception {
            loi.value = "";
            String ma = "HSYCBH-" + ngayGio("yyyyMMdd-HHmmssfff");
            String customer = Database.getStr(d, "customerName");
            String phone = Database.getStr(d, "phone");
            String email = Database.getStr(d, "email");
            String adviser = isNullOrWhiteSpace(Database.getStr(d, "adviser")) ? "Nguyễn Văn A" : Database.getStr(d, "adviser");
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, """

                    INSERT INTO HoSoYeuCau
                    (MaHoSo,DraftId,KhachHangId,NgayTao,TrangThai,DacsStage,DacsStatus,
                     DacsCustomerName,DacsPhone,DacsEmail,DacsAdviser,PartiesJson,
                     FinancialJson,HealthJson,ConsentJson,SignatureStatus,EkycStatus,
                     PaymentStatus,PaymentAmount,PaymentMethod,PaymentReference,
                     NewBusinessReference,RequirementsJson,DecisionJson,CancellationJson,RidersJson,Version)
                    VALUES
                    (@ma,@draft,@kh,@ngay,'Đang chuẩn bị',1,'Đang chuẩn bị',
                     @customer,@phone,@email,@adviser,@parties,
                     @fin,@health,@cons,'Chưa gửi','Chưa thực hiện',
                     'Chưa thanh toán','0','Chuyển khoản','',
                     '',@req,@dec,@cancel,@riders,1);"""))
                {
                    cmd.set("@ma", ma);
                    cmd.set("@draft", Database.getStr(d, "draftId"));
                    cmd.set("@kh", Database.getLong(d, "khachHangId"));
                    cmd.set("@ngay", ngayGio("yyyy-MM-dd HH:mm:ss"));
                    cmd.set("@customer", customer);
                    cmd.set("@phone", phone);
                    cmd.set("@email", email);
                    cmd.set("@adviser", adviser);
                    cmd.set("@parties", isNullOrWhiteSpace(Database.getStr(d, "partiesJson")) ? "[]" : Database.getStr(d, "partiesJson"));
                    cmd.set("@fin", isNullOrWhiteSpace(Database.getStr(d, "financialJson")) ? "{}" : Database.getStr(d, "financialJson"));
                    cmd.set("@health", isNullOrWhiteSpace(Database.getStr(d, "healthJson")) ? "{}" : Database.getStr(d, "healthJson"));
                    cmd.set("@cons", isNullOrWhiteSpace(Database.getStr(d, "consentJson")) ? "{}" : Database.getStr(d, "consentJson"));
                    cmd.set("@req", isNullOrWhiteSpace(Database.getStr(d, "requirementsJson")) ? "[]" : Database.getStr(d, "requirementsJson"));
                    cmd.set("@dec", isNullOrWhiteSpace(Database.getStr(d, "decisionJson")) ? "{}" : Database.getStr(d, "decisionJson"));
                    cmd.set("@cancel", isNullOrWhiteSpace(Database.getStr(d, "cancellationJson")) ? "{}" : Database.getStr(d, "cancellationJson"));
                    cmd.set("@riders", isNullOrWhiteSpace(Database.getStr(d, "ridersJson")) ? "[]" : Database.getStr(d, "ridersJson"));
                    cmd.exec();
                }
                DatabaseHoSoYeuCau.ghiLichSuHoSoNoiBo(conn, ma, "Đang chuẩn bị", adviser, "Tạo hồ sơ nháp theo lifecycle DACS.");
            }
            // 14.1 Nhật ký hệ thống: ghi lại việc tạo hồ sơ để quản trị viên tra soát ở trang Nhật ký.
            DatabaseNhatKy.ghiNhatKy(PhienDangNhap.getHoTen(), PhienDangNhap.getVaiTro(), "Hồ sơ yêu cầu", "Thêm mới",
                ma, ("Tạo hồ sơ nháp cho khách hàng \"" + (customer) + "\" (SĐT " + (phone) + ")."));
            return ma;
        }


        public static boolean capNhatHoSoDacs(String maHoSo, Map<String, Object> d, int stage, String status, String ghiChu, Out<String> loi) throws Exception {
            loi.value = "";
            if (isNullOrWhiteSpace(maHoSo)) { loi.value = "Thiếu mã hồ sơ."; return false; }
            if (stage < 1 || stage > 7) { loi.value = "Stage hồ sơ phải từ 1 đến 7."; return false; }
            status = isNullOrWhiteSpace(status) ? "Đang chuẩn bị" : status;

            try (Connection conn = Database.moKetNoi())
            {
                conn.setAutoCommit(false);
                {
                    final String sql = """
UPDATE HoSoYeuCau SET
                        KhachHangId=@khid,DacsCustomerName=@customer,DacsPhone=@phone,DacsEmail=@demail,DacsAdviser=@adviser,PartiesJson=@parties,
                        Ndbh_HoTen=@hoten,Ndbh_NgaySinh=@ngaysinh,Ndbh_GioiTinh=@gioitinh,Ndbh_Cccd=@cccd,Ndbh_NgayCap=@ngaycap,Ndbh_NoiCap=@noicap,Ndbh_Email=@email,Ndbh_Sdt=@sdt,Ndbh_DiaChi=@diachi,Ndbh_NgheNghiep=@nghenghiep,
                        Sp_Nhom=@nhom,Sp_SanPham=@sanpham,Sp_ThoiHanBH=@thoihanbh,Sp_ThoiHanDP=@thoihandp,
                        Kh_Plan=@plan,Kh_SoTien=@sotien,Kh_PhiDinhKy=@phidinhky,Kh_PhuongThuc=@phuongthuc,Kh_NgayDong=@ngaydong,
                        SucKhoe_Q1=@q1,SucKhoe_Q2=@q2,SucKhoe_Q3=@q3,SucKhoe_Q4=@q4,
                        FinancialJson=@fin,HealthJson=@health,ConsentJson=@cons,SignatureStatus=@sig,EkycStatus=@ekyc,
                        PaymentStatus=@pay,PaymentAmount=@payamt,PaymentMethod=@paymethod,PaymentReference=@payref,
                        NewBusinessReference=@nb,RequirementsJson=@req,DecisionJson=@dec,CancellationJson=@cancel,RidersJson=@riders,
                        DacsStage=@stage,DacsStatus=@status,TrangThai=@legacy,
                        SubmittedAt=CASE WHEN @submitted<>'' THEN @submitted ELSE SubmittedAt END,
                        Version=COALESCE(Version,1)+1
                        WHERE MaHoSo=@ma;""";
                    try (Cmd cmd = new Cmd(conn, sql))
                    {
                        cmd.set("@ma", maHoSo);
                        cmd.set("@khid", Database.getLong(d, "khachHangId"));
                        cmd.set("@customer", Database.getStr(d, "customerName"));
                        cmd.set("@phone", Database.getStr(d, "phone"));
                        cmd.set("@demail", Database.getStr(d, "email"));
                        cmd.set("@adviser", Database.getStr(d, "adviser"));
                        cmd.set("@parties", safeJson(d, "partiesJson", "[]"));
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
                        cmd.set("@fin", safeJson(d, "financialJson", "{}"));
                        cmd.set("@health", safeJson(d, "healthJson", "{}"));
                        cmd.set("@cons", safeJson(d, "consentJson", "{}"));
                        cmd.set("@sig", emptyDefault(d, "signatureStatus", "Chưa gửi"));
                        cmd.set("@ekyc", emptyDefault(d, "ekycStatus", "Chưa thực hiện"));
                        cmd.set("@pay", emptyDefault(d, "paymentStatus", "Chưa thanh toán"));
                        cmd.set("@payamt", Database.getStr(d, "paymentAmount"));
                        cmd.set("@paymethod", emptyDefault(d, "paymentMethod", "Chuyển khoản"));
                        cmd.set("@payref", Database.getStr(d, "paymentReference"));
                        cmd.set("@nb", Database.getStr(d, "newBusinessReference"));
                        cmd.set("@req", safeJson(d, "requirementsJson", "[]"));
                        cmd.set("@dec", safeJson(d, "decisionJson", "{}"));
                        cmd.set("@cancel", safeJson(d, "cancellationJson", "{}"));
                        cmd.set("@riders", safeJson(d, "ridersJson", "[]"));
                        cmd.set("@stage", stage);
                        cmd.set("@status", status);
                        cmd.set("@legacy", mapLegacyStatus(status));
                        cmd.set("@submitted", stage == 7 && "Đã nộp".equals(status) ? ngayGio("yyyy-MM-dd HH:mm:ss") : "");
                        if (cmd.exec() == 0) { loi.value = "Không tìm thấy hồ sơ."; conn.rollback(); return false; }
                    }
                    DatabaseHoSoYeuCau.ghiLichSuHoSoNoiBo(conn, maHoSo, status, Database.getStr(d, "nguoitao"), nz(ghiChu, ("Cập nhật stage " + stage + ".")));
                    conn.commit();
                }
            }
            // 14.1 Nhật ký hệ thống: ghi chi tiết lần sửa này (stage/trạng thái mới + ghi chú) —
            // trước đây bảng NhatKyHeThong không hề được ghi từ module Hồ sơ nên trang Nhật ký
            // luôn trống với mọi thao tác sửa hồ sơ.
            String nguoiSua = isNullOrWhiteSpace(Database.getStr(d, "nguoitao")) ? PhienDangNhap.getHoTen() : Database.getStr(d, "nguoitao");
            DatabaseNhatKy.ghiNhatKy(nguoiSua, PhienDangNhap.getVaiTro(), "Hồ sơ yêu cầu", "Cập nhật",
                maHoSo, ("Chuyển sang stage " + (stage) + "/7, trạng thái \"" + (status) + "\"." + ((isNullOrWhiteSpace(ghiChu) ? "" : " " + ghiChu))));
            return true;
        }


        public static List<Map<String, Object>> layDanhSachHoSoDacs(String tuKhoa) throws Exception {
            var result = new ArrayList<Map<String, Object>>();
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, """

                    SELECT MaHoSo,DacsCustomerName,DacsPhone,DacsEmail,DacsAdviser,Ndbh_HoTen,Sp_SanPham,Kh_SoTien,NgayTao,
                           COALESCE(NULLIF(DacsStatus,''),'Đang chuẩn bị') AS DacsStatus,
                           COALESCE(DacsStage,1) AS DacsStage,COALESCE(Version,1) AS Version
                    FROM HoSoYeuCau
                    WHERE (@kw='' OR MaHoSo LIKE @like OR DacsCustomerName LIKE @like OR Ndbh_HoTen LIKE @like OR DacsPhone LIKE @like)
                    ORDER BY Id DESC;"""))
                {
                    String kw = nz(tuKhoa, "");
                    cmd.set("@kw", kw);
                    cmd.set("@like", "%" + kw + "%");
                    try (Rows r = cmd.query())
                    {
                        while (r.read())
                        {
                            result.add(JsonHelper.obj("mahoso", s(r, "MaHoSo"), "customerName", first(r, "DacsCustomerName", "Ndbh_HoTen"), "phone", first(r, "DacsPhone", "Ndbh_Sdt"), "email", first(r, "DacsEmail", "Ndbh_Email"), "adviser", s(r, "DacsAdviser"), "hoten", s(r, "Ndbh_HoTen"), "sanpham", s(r, "Sp_SanPham"), "sotien", s(r, "Kh_SoTien"), "ngaytao", s(r, "NgayTao"), "dacsStatus", s(r, "DacsStatus"), "dacsStage", r.integer("DacsStage"), "version", r.integer("Version")));
                        }
                    }
                }
            }
            return result;
        }


        public static Map<String, Object> layHoSoDacsTheoMa(String maHoSo) throws Exception {
            try (Connection conn = Database.moKetNoi())
            {
                try (Cmd cmd = new Cmd(conn, "SELECT * FROM HoSoYeuCau WHERE MaHoSo=@ma LIMIT 1;"))
                {
                    cmd.set("@ma", nz(maHoSo, ""));
                    try (Rows r = cmd.query())
                    {
                        if (!r.read()) return null;
                        return JsonHelper.obj("mahoso", s(r,"MaHoSo"), "draftId", s(r,"DraftId"), "khachHangId", lng(r,"KhachHangId"), "customerName", first(r,"DacsCustomerName","Ndbh_HoTen"), "phone", first(r,"DacsPhone","Ndbh_Sdt"), "email", first(r,"DacsEmail","Ndbh_Email"), "adviser", s(r,"DacsAdviser"), "hoten", s(r,"Ndbh_HoTen"), "ngaysinh", s(r,"Ndbh_NgaySinh"), "gioitinh", s(r,"Ndbh_GioiTinh"), "cccd", s(r,"Ndbh_Cccd"), "ngaycap", s(r,"Ndbh_NgayCap"), "noicap", s(r,"Ndbh_NoiCap"), "sdt", s(r,"Ndbh_Sdt"), "diachi", s(r,"Ndbh_DiaChi"), "nghenghiep", s(r,"Ndbh_NgheNghiep"), "nhom", s(r,"Sp_Nhom"), "sanpham", s(r,"Sp_SanPham"), "thoihanbh", s(r,"Sp_ThoiHanBH"), "thoihandp", s(r,"Sp_ThoiHanDP"), "plan", s(r,"Kh_Plan"), "sotien", s(r,"Kh_SoTien"), "phidinhky", s(r,"Kh_PhiDinhKy"), "phuongthuc", s(r,"Kh_PhuongThuc"), "ngaydong", s(r,"Kh_NgayDong"), "q1", s(r,"SucKhoe_Q1"), "q2", s(r,"SucKhoe_Q2"), "q3", s(r,"SucKhoe_Q3"), "q4", s(r,"SucKhoe_Q4"), "dacsStage", integer(r,"DacsStage",1), "dacsStatus", emptyDefaultValue(r,"DacsStatus","Đang chuẩn bị"), "version", integer(r,"Version",1), "partiesJson", emptyDefaultValue(r,"PartiesJson","[]"), "financialJson", emptyDefaultValue(r,"FinancialJson","{}"), "healthJson", emptyDefaultValue(r,"HealthJson","{}"), "consentJson", emptyDefaultValue(r,"ConsentJson","{}"), "signatureStatus", emptyDefaultValue(r,"SignatureStatus","Chưa gửi"), "ekycStatus", emptyDefaultValue(r,"EkycStatus","Chưa thực hiện"), "paymentStatus", emptyDefaultValue(r,"PaymentStatus","Chưa thanh toán"), "paymentAmount", s(r,"PaymentAmount"), "paymentMethod", emptyDefaultValue(r,"PaymentMethod","Chuyển khoản"), "paymentReference", s(r,"PaymentReference"), "newBusinessReference", s(r,"NewBusinessReference"), "requirementsJson", emptyDefaultValue(r,"RequirementsJson","[]"), "decisionJson", emptyDefaultValue(r,"DecisionJson","{}"), "cancellationJson", emptyDefaultValue(r,"CancellationJson","{}"), "ridersJson", emptyDefaultValue(r,"RidersJson","[]"), "submittedAt", s(r,"SubmittedAt"));
                    }
                }
            }
        }


        public static String[] layDacsTrangThai() throws Exception {
            return new String[] {"Đang chuẩn bị", "Đã sẵn sàng ký", "Đã ký", "Đã thanh toán", "Đủ điều kiện nộp", "Đã nộp", "Đang thẩm định", "Yêu cầu bổ sung", "Chờ khách hàng xác nhận điều kiện", "Đã phát hành", "Từ chối", "Đã hủy"};
        }


        static String safeJson(Map<String, Object> d, String key, String fallback) throws Exception {
            String s = Database.getStr(d,key);
            return isNullOrWhiteSpace(s) ? fallback : s;
        }

        static String emptyDefault(Map<String, Object> d, String key, String fallback) throws Exception {
            String s = Database.getStr(d,key); return isNullOrWhiteSpace(s) ? fallback : s;
        }

        static String s(Rows r, String name) throws Exception {
            return  r.isNull(name) ? "" : r.str(name);
        }

        static long lng(Rows r, String name) throws Exception {
            return  r.isNull(name) ? 0L : r.lng(name);
        }

        static int integer(Rows r, String name, int fallback) throws Exception {
            return  r.isNull(name) ? fallback : r.integer(name);
        }

        static String first(Rows r, String a, String b) throws Exception {
            return  isNullOrWhiteSpace(s(r,a)) ? s(r,b) : s(r,a);
        }

        static String emptyDefaultValue(Rows r, String name, String fallback) throws Exception { String s=s(r,name); return isNullOrWhiteSpace(s)?fallback:s; }


        static String mapLegacyStatus(String s) throws Exception {
            switch (s)
            {
                case "Đã nộp": return "Chờ thẩm định";
                case "Đang thẩm định": return "Đang thẩm định";
                case "Yêu cầu bổ sung": return "Yêu cầu bổ sung";
                case "Đã phát hành": return "Đã phát hành hợp đồng";
                case "Từ chối": return "Từ chối";
                case "Đã hủy": return "Đã hủy";
                default: return "Đang chuẩn bị";
            }
        }
}
