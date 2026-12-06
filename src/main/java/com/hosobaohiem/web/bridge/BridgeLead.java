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
public class BridgeLead implements BridgeModule {


        // Tìm Lead theo tên/SĐT, lọc theo trạng thái. Trả JSON danh sách Lead.
        public String layDanhSachLead(String tuKhoa, String trangThai) throws Exception {
            try
            {
                var list = DatabaseLead.timLead(tuKhoa, trangThai);
                return JsonHelper.serialize(list);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayDanhSachLead")));
            }
        }


        // Thêm Lead mới. Nhận JSON {hoten,sdt,email,nguonlead,nguoiphutrach,ghichu}. Trả {success,id} hoặc {success:false,message}.
        public String themLead(String jsonLead) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonLead);
                Out<String> loi = new Out<>();
                long id = DatabaseLead.themLeadMoi(
                    Cs.layChuoi(d, "hoten"), Cs.layChuoi(d, "sdt"), Cs.layChuoi(d, "email"),
                    Cs.layChuoi(d, "nguonlead"), Cs.layChuoi(d, "nguoiphutrach"), Cs.layChuoi(d, "ghichu"),
                    loi);

                if (id == 0 && !isNullOrEmpty(loi.value))
                    return JsonHelper.serialize(JsonHelper.obj("success", false, "message", loi.value));

                return JsonHelper.serialize(JsonHelper.obj("success", true, "id", id));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "ThemLead")));
            }
        }


        // Cập nhật Lead. Nhận JSON {id,hoten,sdt,email,nguonlead,nguoiphutrach,ghichu}. Trả {success,message}.
        public String capNhatLead(String jsonLead) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonLead);
                long id = d.containsKey("id") && d.get("id") != null ? toLong(d.get("id")) : 0;

                Out<String> loi = new Out<>();
                boolean ok = DatabaseLead.capNhatLead(
                    id, Cs.layChuoi(d, "hoten"), Cs.layChuoi(d, "sdt"), Cs.layChuoi(d, "email"),
                    Cs.layChuoi(d, "nguonlead"), Cs.layChuoi(d, "nguoiphutrach"), Cs.layChuoi(d, "ghichu"),
                    loi);

                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "CapNhatLead")));
            }
        }


        // Cập nhật trạng thái Lead + ghi lịch sử. Nhận JSON {id,trangthai,ghichu}. Người thực hiện lấy từ phiên đăng nhập (KHÔNG tin giá trị client gửi lên). Trả {success,message}.
        public String capNhatTrangThaiLead(String jsonDuLieu) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonDuLieu);
                long id = d.containsKey("id") && d.get("id") != null ? toLong(d.get("id")) : 0;

                Out<String> loi = new Out<>();
                boolean ok = DatabaseLead.capNhatTrangThaiLead(
                    id, Cs.layChuoi(d, "trangthai"), Cs.layChuoi(d, "ghichu"), PhienDangNhap.getHoTen(),
                    loi);

                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "CapNhatTrangThaiLead")));
            }
        }


        // Lấy lịch sử chăm sóc của 1 Lead. Trả JSON danh sách [{id,noidung,nguoithuchien,thoigian}].
        public String layLichSuLead(int leadId) throws Exception {
            try
            {
                var list = DatabaseLead.layLichSuCSKH(leadId);
                return JsonHelper.serialize(list);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayLichSuLead")));
            }
        }


        // Chuyển đổi Lead thành khách hàng. Nhận JSON {id,ngaysinh,diachi}. Trả {success,khachHangId,message}.
        public String chuyenDoiLead(String jsonDuLieu) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonDuLieu);
                long id = d.containsKey("id") && d.get("id") != null ? toLong(d.get("id")) : 0;

                Out<String> loi = new Out<>();
                long khachHangId = DatabaseLead.chuyenDoiLeadThanhKhachHang(
                    id, Cs.layChuoi(d, "diachi"), Cs.layChuoi(d, "ngaysinh"), loi);

                if (khachHangId == 0 && !isNullOrEmpty(loi.value))
                    return JsonHelper.serialize(JsonHelper.obj("success", false, "message", loi.value));

                return JsonHelper.serialize(JsonHelper.obj("success", true, "khachHangId", khachHangId));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "ChuyenDoiLead")));
            }
        }


        // Xóa Lead theo Id. Trả {success,message}.
        public String xoaLead(int id) throws Exception {
            try
            {
                String tenLead = DatabaseLead.layTenLead(id);
                Out<String> loi = new Out<>();
                boolean ok = DatabaseLead.xoaLead(id, loi);

                if (ok)
                    DatabaseNhatKy.ghiNhatKyPhienHienTai("Lead", "Xóa Lead", tenLead, "");

                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "XoaLead")));
            }
        }
}
