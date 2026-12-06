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
public class BridgeCore implements BridgeModule {


        // Tìm khách hàng theo tên/SĐT. Trả JSON: [{id,ten,sdt,ngaysinh,email,diachi}, ...]
        public String layDanhSachKhachHang(String tuKhoa) throws Exception {
            try
            {
                var list = DatabaseKhachHang.timKhachHang(tuKhoa);
                return JsonHelper.serialize(list);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayDanhSachKhachHang")));
            }
        }


        // Thêm khách hàng mới. Nhận JSON {ten,sdt,ngaysinh,email,diachi}. Trả {success,id} hoặc {success:false,message}.
        public String themKhachHang(String jsonKh) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonKh);
                Out<String> loi = new Out<>();
                long id = DatabaseKhachHang.themKhachHangMoi(
                    Cs.layChuoi(d, "ten"), Cs.layChuoi(d, "sdt"), Cs.layChuoi(d, "ngaysinh"),
                    Cs.layChuoi(d, "email"), Cs.layChuoi(d, "diachi"), loi);

                if (id == 0 && !isNullOrEmpty(loi.value))
                    return JsonHelper.serialize(JsonHelper.obj("success", false, "message", loi.value));

                return JsonHelper.serialize(JsonHelper.obj("success", true, "id", id));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "ThemKhachHang")));
            }
        }


        // Cập nhật khách hàng. Nhận JSON {id,ten,sdt,ngaysinh,email,diachi}. Trả {success,message}.
        public String capNhatKhachHang(String jsonKh) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonKh);
                long id = d.containsKey("id") && d.get("id") != null ? toLong(d.get("id")) : 0;

                Out<String> loi = new Out<>();
                boolean ok = DatabaseKhachHang.capNhatKhachHang(
                    id, Cs.layChuoi(d, "ten"), Cs.layChuoi(d, "sdt"), Cs.layChuoi(d, "ngaysinh"),
                    Cs.layChuoi(d, "email"), Cs.layChuoi(d, "diachi"), loi);

                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "CapNhatKhachHang")));
            }
        }


        // Xóa khách hàng theo Id. Trả {success,message}.
        public String xoaKhachHang(int id) throws Exception {
            try
            {
                String tenKh = DatabaseKhachHang.layTenKhachHang(id);
                Out<String> loi = new Out<>();
                boolean ok = DatabaseKhachHang.xoaKhachHang(id, loi);

                if (ok)
                    DatabaseNhatKy.ghiNhatKyPhienHienTai("Khách hàng", "Xóa khách hàng", tenKh, "");

                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "XoaKhachHang")));
            }
        }


        // 2.5 Customer History: lấy lịch sử thao tác của 1 khách hàng. Trả JSON danh sách.
        public String layLichSuKhachHang(int id) throws Exception {
            try
            {
                var list = DatabaseKhachHang.layLichSuKhachHang(id);
                return JsonHelper.serialize(list);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayLichSuKhachHang")));
            }
        }


        // 2.4 Manage Beneficiary: lấy danh sách người thụ hưởng của 1 khách hàng. Trả JSON danh sách.
        public String layNguoiThuHuongTheoKhachHang(int khachHangId) throws Exception {
            try
            {
                var list = DatabaseKhachHang.layNguoiThuHuongTheoKhachHang(khachHangId);
                return JsonHelper.serialize(list);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayNguoiThuHuongTheoKhachHang")));
            }
        }


        // 
        // 2.4 Manage Beneficiary: thêm người thụ hưởng mới cho khách hàng. Nhận JSON
        // {khachhangid,hoten,ngaysinh,gioitinh,quanhe,cccd,sdt,tylethuhuong,ghichu}.
        // Trả {success,id} hoặc {success:false,message}.
        // 
        public String themNguoiThuHuong(String jsonNth) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonNth);
                long khachHangId = d.containsKey("khachhangid") && d.get("khachhangid") != null ? toLong(d.get("khachhangid")) : 0;

                Out<String> loi = new Out<>();
                long id = DatabaseKhachHang.themNguoiThuHuong(
                    khachHangId, Cs.layChuoi(d, "hoten"), Cs.layChuoi(d, "ngaysinh"), Cs.layChuoi(d, "gioitinh"),
                    Cs.layChuoi(d, "quanhe"), Cs.layChuoi(d, "cccd"), Cs.layChuoi(d, "sdt"),
                    Cs.layChuoi(d, "tylethuhuong"), Cs.layChuoi(d, "ghichu"), loi);

                if (id == 0 && !isNullOrEmpty(loi.value))
                    return JsonHelper.serialize(JsonHelper.obj("success", false, "message", loi.value));

                return JsonHelper.serialize(JsonHelper.obj("success", true, "id", id));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "ThemNguoiThuHuong")));
            }
        }


        // 2.4 Manage Beneficiary: cập nhật người thụ hưởng. Nhận JSON {id,hoten,ngaysinh,gioitinh,quanhe,cccd,sdt,tylethuhuong,ghichu}. Trả {success,message}.
        public String capNhatNguoiThuHuong(String jsonNth) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonNth);
                long id = d.containsKey("id") && d.get("id") != null ? toLong(d.get("id")) : 0;

                Out<String> loi = new Out<>();
                boolean ok = DatabaseKhachHang.capNhatNguoiThuHuong(
                    id, Cs.layChuoi(d, "hoten"), Cs.layChuoi(d, "ngaysinh"), Cs.layChuoi(d, "gioitinh"),
                    Cs.layChuoi(d, "quanhe"), Cs.layChuoi(d, "cccd"), Cs.layChuoi(d, "sdt"),
                    Cs.layChuoi(d, "tylethuhuong"), Cs.layChuoi(d, "ghichu"), loi);

                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "CapNhatNguoiThuHuong")));
            }
        }


        // 2.4 Manage Beneficiary: xóa người thụ hưởng theo Id. Trả {success,message}.
        public String xoaNguoiThuHuong(int id) throws Exception {
            try
            {
                Out<String> loi = new Out<>();
                boolean ok = DatabaseKhachHang.xoaNguoiThuHuong(id, loi);
                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "XoaNguoiThuHuong")));
            }
        }


        // 2.3 Manage Insured Person: lấy danh sách người được bảo hiểm của 1 khách hàng. Trả JSON danh sách.
        public String layNguoiDuocBaoHiemTheoKhachHang(int khachHangId) throws Exception {
            try
            {
                var list = DatabaseKhachHang.layNguoiDuocBaoHiemTheoKhachHang(khachHangId);
                return JsonHelper.serialize(list);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayNguoiDuocBaoHiemTheoKhachHang")));
            }
        }


        // 
        // 2.3 Manage Insured Person: thêm người được bảo hiểm mới cho khách hàng. Nhận JSON
        // {khachhangid,hoten,ngaysinh,gioitinh,quanhe,cccd,sdt,nghenghiep,ghichu}.
        // Trả {success,id} hoặc {success:false,message}.
        // 
        public String themNguoiDuocBaoHiem(String jsonNdbh) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonNdbh);
                long khachHangId = d.containsKey("khachhangid") && d.get("khachhangid") != null ? toLong(d.get("khachhangid")) : 0;

                Out<String> loi = new Out<>();
                long id = DatabaseKhachHang.themNguoiDuocBaoHiem(
                    khachHangId, Cs.layChuoi(d, "hoten"), Cs.layChuoi(d, "ngaysinh"), Cs.layChuoi(d, "gioitinh"),
                    Cs.layChuoi(d, "quanhe"), Cs.layChuoi(d, "cccd"), Cs.layChuoi(d, "sdt"),
                    Cs.layChuoi(d, "nghenghiep"), Cs.layChuoi(d, "ghichu"), loi);

                if (id == 0 && !isNullOrEmpty(loi.value))
                    return JsonHelper.serialize(JsonHelper.obj("success", false, "message", loi.value));

                return JsonHelper.serialize(JsonHelper.obj("success", true, "id", id));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "ThemNguoiDuocBaoHiem")));
            }
        }


        // 2.3 Manage Insured Person: cập nhật người được bảo hiểm. Nhận JSON {id,hoten,ngaysinh,gioitinh,quanhe,cccd,sdt,nghenghiep,ghichu}. Trả {success,message}.
        public String capNhatNguoiDuocBaoHiem(String jsonNdbh) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonNdbh);
                long id = d.containsKey("id") && d.get("id") != null ? toLong(d.get("id")) : 0;

                Out<String> loi = new Out<>();
                boolean ok = DatabaseKhachHang.capNhatNguoiDuocBaoHiem(
                    id, Cs.layChuoi(d, "hoten"), Cs.layChuoi(d, "ngaysinh"), Cs.layChuoi(d, "gioitinh"),
                    Cs.layChuoi(d, "quanhe"), Cs.layChuoi(d, "cccd"), Cs.layChuoi(d, "sdt"),
                    Cs.layChuoi(d, "nghenghiep"), Cs.layChuoi(d, "ghichu"), loi);

                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "CapNhatNguoiDuocBaoHiem")));
            }
        }


        // 2.3 Manage Insured Person: xóa người được bảo hiểm theo Id. Trả {success,message}.
        public String xoaNguoiDuocBaoHiem(int id) throws Exception {
            try
            {
                Out<String> loi = new Out<>();
                boolean ok = DatabaseKhachHang.xoaNguoiDuocBaoHiem(id, loi);
                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "XoaNguoiDuocBaoHiem")));
            }
        }


        // 
        // Nhận JSON dữ liệu hồ sơ từ JS, lưu vào DB.
        // Trả JSON: {success:true, maHoSo:"..."} hoặc {success:false, message:"..."}
        // 
        public String taoHoSo(String jsonHoSo) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonHoSo);
                String maHoSo = DatabaseHoSoYeuCau.taoHoSoYeuCau(d);
                return JsonHelper.serialize(JsonHelper.obj("success", true, "maHoSo", maHoSo));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "TaoHoSo")));
            }
        }


        // Tra cứu hồ sơ đã tạo theo mã hồ sơ hoặc tên người được BH.
        public String timHoSo(String tuKhoa) throws Exception {
            try
            {
                var list = DatabaseHoSoYeuCau.timHoSo(tuKhoa);
                return JsonHelper.serialize(list);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "TimHoSo")));
            }
        }


        // Lấy toàn bộ dữ liệu 1 hồ sơ để mở lại wizard và sửa. Trả JSON object hoặc {error}.
        public String layHoSoDayDuTheoMa(String maHoSo) throws Exception {
            try
            {
                var hoSo = DatabaseHoSoYeuCau.layHoSoDayDuTheoMa(maHoSo);
                if (hoSo == null) return JsonHelper.serialize(JsonHelper.obj("error", "Không tìm thấy hồ sơ."));
                return JsonHelper.serialize(hoSo);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayHoSoDayDuTheoMa")));
            }
        }


        // Lưu lại toàn bộ nội dung wizard cho 1 hồ sơ đã tồn tại (sửa). Nhận JSON giống payload TaoHoSo kèm "mahoso". Trả {success,message}.
        public String capNhatHoSoDayDu(String jsonHoSo) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonHoSo);
                String maHoSo = Cs.layChuoi(d, "mahoso");
                Out<String> loi = new Out<>();
                boolean ok = DatabaseHoSoYeuCau.capNhatHoSoDayDu(maHoSo, d, loi);
                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value, "maHoSo", maHoSo));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "CapNhatHoSoDayDu")));
            }
        }


        // Xoá hẳn 1 hồ sơ theo mã hồ sơ. Trả {success,message}.
        public String xoaHoSo(String maHoSo) throws Exception {
            try
            {
                Out<String> loi = new Out<>();
                boolean ok = DatabaseHoSoYeuCau.xoaHoSoYeuCau(maHoSo, loi);
                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "XoaHoSo")));
            }
        }


        // 
        // Mở hộp thoại chọn file (native Windows), copy các file được chọn vào
        // thư mục Data\HoSoFiles\{draftId}\ rồi ghi nhận vào DB.
        // Trả JSON: [{name:"..."}] danh sách file vừa lưu thành công.
        // 




        // ===================== 8. DOCUMENT MANAGEMENT (tab "Tài liệu" trong hosoxuly.html) =====================

        // Lấy toàn bộ tài liệu đính kèm (mọi phiên bản) của 1 hồ sơ theo mã hồ sơ. Trả JSON danh sách.
        public String layTaiLieuTheoHoSo(String maHoSo) throws Exception {
            try
            {
                var list = DatabaseHoSoYeuCau.layTaiLieuTheoHoSo(maHoSo);
                return JsonHelper.serialize(list);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayTaiLieuTheoHoSo")));
            }
        }


        // Cập nhật phân loại tài liệu (8.3). Nhận JSON {id,loaitailieu}. Trả {success,message}.
        public String capNhatLoaiTaiLieu(String jsonDl) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonDl);
                long id = d.containsKey("id") && d.get("id") != null ? toLong(d.get("id")) : 0;

                Out<String> loi = new Out<>();
                boolean ok = DatabaseHoSoYeuCau.capNhatLoaiTaiLieu(id, Cs.layChuoi(d, "loaitailieu"), loi);
                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "CapNhatLoaiTaiLieu")));
            }
        }


        // Đánh dấu / bỏ đánh dấu tài liệu đã xác minh (8.2). Nhận JSON {id,daxacminh}. Trả {success,message}.
        public String capNhatXacMinhTaiLieu(String jsonDl) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonDl);
                long id = d.containsKey("id") && d.get("id") != null ? toLong(d.get("id")) : 0;
                boolean daXacMinh = d.containsKey("daxacminh") && d.get("daxacminh") != null && toBool(d.get("daxacminh"));

                Out<String> loi = new Out<>();
                boolean ok = DatabaseHoSoYeuCau.capNhatXacMinhTaiLieu(id, daXacMinh, loi);
                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "CapNhatXacMinhTaiLieu")));
            }
        }


        // Xóa 1 bản ghi tài liệu (giữ file vật lý trong kho lưu trữ). Trả {success,message}.
        public String xoaTaiLieuHoSo(int id) throws Exception {
            try
            {
                Out<String> loi = new Out<>();
                boolean ok = DatabaseHoSoYeuCau.xoaTaiLieuHoSo(id, loi);
                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "XoaTaiLieuHoSo")));
            }
        }


        // Mở 1 file tài liệu đính kèm bằng ứng dụng mặc định của Windows. Trả {success,message}.


        // Danh sách loại tài liệu chuẩn hoá, dùng để vẽ combobox phân loại bên JS. Trả JSON mảng chuỗi.
        public String layDanhSachLoaiTaiLieu() throws Exception {
            return JsonHelper.serialize(DatabaseHoSoYeuCau.DanhSachLoaiTaiLieu);
        }
}
