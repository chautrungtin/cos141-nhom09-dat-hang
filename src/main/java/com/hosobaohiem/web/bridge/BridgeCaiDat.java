package com.hosobaohiem.web.bridge;

import static com.hosobaohiem.web.infrastructure.Cs.*;
import com.hosobaohiem.web.infrastructure.*;
import com.hosobaohiem.web.db.*;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import org.springframework.stereotype.Component;

@Component
public class BridgeCaiDat implements BridgeModule {


        // 
        // Lấy thông tin tài khoản ĐANG ĐĂNG NHẬP trong phiên hiện tại (đọc từ bộ nhớ qua
        // PhienDangNhap, không cần truy vấn lại DB). Dùng để đồng bộ sidebar/topbar trên mọi trang.
        // Trả JSON {id,tendangnhap,hoten,avatarurl,mausac}.
        // 
        public String layThongTinDangNhap() throws Exception {
            try
            {
                String avatarUrl = "";
                if (!isNullOrWhiteSpace(PhienDangNhap.getAvatar()))
                {
                    var stored = PhienDangNhap.getAvatar().replace('\\', '/');
                    java.nio.file.Path goc = java.nio.file.Path.of(PhienDangNhap.getAvatar());
                    java.nio.file.Path full = goc.isAbsolute() ? goc : Database.thuMucUngDung().resolve(stored);
                    if (java.nio.file.Files.exists(full)) avatarUrl = "/api/files/avatar/" + PhienDangNhap.getId();
                }

                return JsonHelper.serialize(JsonHelper.obj("id", PhienDangNhap.getId(), "tendangnhap", PhienDangNhap.getTenDangNhap(), "hoten", PhienDangNhap.getHoTen(), "avatarurl", avatarUrl, "mausac", PhienDangNhap.getMauGiaoDien(), "vaitro", PhienDangNhap.getVaiTro()));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayThongTinDangNhap")));
            }
        }


        // Đổi tên hiển thị của tài khoản ĐANG ĐĂNG NHẬP (tự lấy Id từ phiên). Trả {success,message}.
        public String capNhatTenHienThiCuaToi(String hoTenMoi) throws Exception {
            try
            {
                Out<String> loi = new Out<>();
                boolean ok = DatabaseCaiDat.capNhatHoTenTaiKhoan(PhienDangNhap.getId(), hoTenMoi, loi);
                if (ok) PhienDangNhap.capNhatHoTen(hoTenMoi);
                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "CapNhatTenHienThiCuaToi")));
            }
        }


        // 
        // Mở hộp thoại chọn ảnh (native Windows), lưu làm avatar cho tài khoản đang đăng nhập.
        // Trả JSON {success,avatarurl} khi thành công, {success:false,message} khi lỗi,
        // hoặc {success:false} (không kèm message) nếu người dùng bấm Hủy trên hộp thoại.
        // 


        // Khôi phục avatar mặc định (chữ cái đầu tên) cho tài khoản đang đăng nhập. Trả {success,message}.
        public String khoiPhucAvatarMacDinh() throws Exception {
            try
            {
                Out<String> loi = new Out<>();
                boolean ok = DatabaseCaiDat.capNhatAvatarTaiKhoan(PhienDangNhap.getId(), "", loi);
                if (ok) PhienDangNhap.capNhatAvatar("");
                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "KhoiPhucAvatarMacDinh")));
            }
        }


        // Đổi màu giao diện cho tài khoản đang đăng nhập (vd "blue","green","purple"...). Trả {success,message}.
        public String capNhatMauGiaoDienCuaToi(String mauMoi) throws Exception {
            try
            {
                Out<String> loi = new Out<>();
                boolean ok = DatabaseCaiDat.capNhatMauGiaoDienTaiKhoan(PhienDangNhap.getId(), mauMoi, loi);
                if (ok) PhienDangNhap.capNhatMauGiaoDien(mauMoi);
                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "CapNhatMauGiaoDienCuaToi")));
            }
        }


        // Chỉ Quản trị viên mới được thêm/xóa/đổi vai trò tài khoản khác.
        static boolean laQuanTriVien() throws Exception {
            return  "Quản trị viên".equals(PhienDangNhap.getVaiTro());
        }


        // Lấy danh sách tài khoản (không kèm mật khẩu). Trả JSON danh sách.
        public String layDanhSachTaiKhoan() throws Exception {
            try
            {
                var list = DatabaseCaiDat.layDanhSachTaiKhoan();
                return JsonHelper.serialize(list);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayDanhSachTaiKhoan")));
            }
        }


        // Danh sách vai trò hợp lệ, dùng để vẽ combobox bên JS. Trả JSON mảng chuỗi.
        public String layDanhSachVaiTro() throws Exception {
            return JsonHelper.serialize(DatabaseTaiKhoan.DANH_SACH_VAI_TRO);
        }


        // Thêm tài khoản mới kèm vai trò. Nhận JSON {tendangnhap,matkhau,hoten,vaitro}. Trả {success,message}.
        public String themTaiKhoan(String jsonTk) throws Exception {
            try
            {
                if (!laQuanTriVien())
                    return JsonHelper.serialize(JsonHelper.obj("success", false, "message", "Chỉ Quản trị viên mới có quyền thêm tài khoản."));

                var d = JsonHelper.deserializeMap(jsonTk);
                Out<String> loi = new Out<>();
                boolean ok = DatabaseTaiKhoan.themTaiKhoanVoiVaiTro(
                    Cs.layChuoi(d, "tendangnhap"), Cs.layChuoi(d, "matkhau"), Cs.layChuoi(d, "hoten"),
                    Cs.layChuoi(d, "vaitro"), loi);

                if (ok)
                    DatabaseNhatKy.ghiNhatKyPhienHienTai("Tài khoản", "Thêm tài khoản",
                        Cs.layChuoi(d, "tendangnhap"), ("Vai trò: " + (Cs.layChuoi(d, "vaitro"))));

                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "ThemTaiKhoan")));
            }
        }


        // Đổi vai trò 1 tài khoản. Nhận JSON {id,vaitro}. Chỉ Quản trị viên được gọi. Trả {success,message}.
        public String capNhatVaiTroTaiKhoan(String jsonTk) throws Exception {
            try
            {
                if (!laQuanTriVien())
                    return JsonHelper.serialize(JsonHelper.obj("success", false, "message", "Chỉ Quản trị viên mới có quyền đổi vai trò."));

                var d = JsonHelper.deserializeMap(jsonTk);
                long id = d.containsKey("id") && d.get("id") != null ? toLong(d.get("id")) : 0;

                Out<String> loi = new Out<>();
                boolean ok = DatabaseTaiKhoan.capNhatVaiTroTaiKhoan(id, Cs.layChuoi(d, "vaitro"), loi);

                if (ok)
                    DatabaseNhatKy.ghiNhatKyPhienHienTai("Tài khoản", "Đổi vai trò",
                        DatabaseCaiDat.layNhanTaiKhoan(id), ("Vai trò mới: " + (Cs.layChuoi(d, "vaitro"))));

                if (ok && id == PhienDangNhap.getId())
                {
                    // Tự đổi vai trò của chính mình (hiếm khi xảy ra) - đồng bộ lại phiên hiện tại
                    PhienDangNhap.thietLap(PhienDangNhap.getId(), PhienDangNhap.getTenDangNhap(), PhienDangNhap.getHoTen(),
                        PhienDangNhap.getAvatar(), PhienDangNhap.getMauGiaoDien(), Cs.layChuoi(d, "vaitro"));
                }

                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "CapNhatVaiTroTaiKhoan")));
            }
        }


        // Cập nhật họ tên tài khoản KHÁC (dùng bởi Quản trị viên trong danh sách tài khoản). Nhận JSON {id,hoten}. Trả {success,message}.
        public String capNhatHoTenTaiKhoan(String jsonTk) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonTk);
                long id = d.containsKey("id") && d.get("id") != null ? toLong(d.get("id")) : 0;

                if (id != PhienDangNhap.getId() && !laQuanTriVien())
                    return JsonHelper.serialize(JsonHelper.obj("success", false, "message", "Bạn không có quyền sửa tài khoản khác."));

                Out<String> loi = new Out<>();
                boolean ok = DatabaseCaiDat.capNhatHoTenTaiKhoan(id, Cs.layChuoi(d, "hoten"), loi);
                if (ok && id == PhienDangNhap.getId()) PhienDangNhap.capNhatHoTen(Cs.layChuoi(d, "hoten"));

                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "CapNhatHoTenTaiKhoan")));
            }
        }


        // Đổi mật khẩu. Nhận JSON {tendangnhap,matkhauhientai,matkhaumoi}. Trả {success,message}.
        public String doiMatKhau(String jsonDuLieu) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonDuLieu);
                Out<String> loi = new Out<>();
                boolean ok = DatabaseCaiDat.doiMatKhau(
                    Cs.layChuoi(d, "tendangnhap"), Cs.layChuoi(d, "matkhauhientai"), Cs.layChuoi(d, "matkhaumoi"), loi);

                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "DoiMatKhau")));
            }
        }


        // Đặt lại mật khẩu cho 1 tài khoản (không cần mật khẩu cũ). Nhận JSON {id,matkhaumoi}. Chỉ Quản trị viên được gọi. Trả {success,message}.
        public String datLaiMatKhauTaiKhoan(String jsonDuLieu) throws Exception {
            try
            {
                if (!laQuanTriVien())
                    return JsonHelper.serialize(JsonHelper.obj("success", false, "message", "Chỉ Quản trị viên mới có quyền đặt lại mật khẩu cho người khác."));

                var d = JsonHelper.deserializeMap(jsonDuLieu);
                long id = d.containsKey("id") && d.get("id") != null ? toLong(d.get("id")) : 0;

                Out<String> loi = new Out<>();
                boolean ok = DatabaseCaiDat.datLaiMatKhauTaiKhoan(id, Cs.layChuoi(d, "matkhaumoi"), loi);
                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "DatLaiMatKhauTaiKhoan")));
            }
        }


        // Xóa tài khoản theo Id. Chỉ Quản trị viên được gọi. Trả {success,message}.
        public String xoaTaiKhoan(int id) throws Exception {
            try
            {
                if (!laQuanTriVien())
                    return JsonHelper.serialize(JsonHelper.obj("success", false, "message", "Chỉ Quản trị viên mới có quyền xóa tài khoản."));

                if (id == PhienDangNhap.getId())
                    return JsonHelper.serialize(JsonHelper.obj("success", false, "message", "Không thể tự xóa tài khoản đang đăng nhập."));

                Out<String> loi = new Out<>();
                String nhanTk = DatabaseCaiDat.layNhanTaiKhoan(id);
                boolean ok = DatabaseCaiDat.xoaTaiKhoan(id, loi);

                if (ok)
                    DatabaseNhatKy.ghiNhatKyPhienHienTai("Tài khoản", "Xóa tài khoản", nhanTk, "");

                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "XoaTaiKhoan")));
            }
        }


        // ===================== 13.5 SYSTEM CONFIGURATION =====================

        // Lấy toàn bộ cấu hình hệ thống (Tên công ty, Logo, Múi giờ, Tiền tố hồ sơ/hợp đồng, Đơn vị tiền tệ). Trả JSON object.
        public String layCauHinhHeThong() throws Exception {
            try
            {
                var cauHinh = DatabaseCaiDat.layCauHinhHeThong();
                return JsonHelper.serialize(cauHinh);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayCauHinhHeThong")));
            }
        }


        // Cập nhật cấu hình hệ thống. Nhận JSON object {khoa: giatri, ...}. Chỉ Quản trị viên được gọi. Trả {success,message}.
        public String capNhatCauHinhHeThong(String jsonCauHinh) throws Exception {
            try
            {
                if (!laQuanTriVien())
                    return JsonHelper.serialize(JsonHelper.obj("success", false, "message", "Chỉ Quản trị viên mới có quyền thay đổi cấu hình hệ thống."));

                var d = JsonHelper.deserializeMap(jsonCauHinh);
                var capNhat = new LinkedHashMap<String, String>();
                for (var kv : d.entrySet()) capNhat.put(kv.getKey(), kv.getValue() == null ? "" : str(kv.getValue()));

                Out<String> loi = new Out<>();
                boolean ok = DatabaseCaiDat.capNhatCauHinhHeThong(capNhat, loi);

                if (ok)
                    DatabaseNhatKy.ghiNhatKyPhienHienTai("Cấu hình hệ thống", "Cập nhật cấu hình", "Cấu hình toàn hệ thống", "");

                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "CapNhatCauHinhHeThong")));
            }
        }
}
