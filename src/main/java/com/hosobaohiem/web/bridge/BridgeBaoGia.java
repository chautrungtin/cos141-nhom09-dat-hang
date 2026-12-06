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
public class BridgeBaoGia implements BridgeModule {


        // Tìm báo giá theo mã/tên khách hàng, lọc theo trạng thái. Trả JSON danh sách báo giá.
        public String layDanhSachBaoGia(String tuKhoa, String trangThai) throws Exception {
            try
            {
                var list = DatabaseBaoGia.timBaoGia(tuKhoa, trangThai);
                return JsonHelper.serialize(list);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayDanhSachBaoGia")));
            }
        }


        // Lấy chi tiết đầy đủ 1 báo giá. Trả JSON object hoặc {error}.
        public String layBaoGiaChiTiet(int id) throws Exception {
            try
            {
                var bg = DatabaseBaoGia.layBaoGiaTheoId(id);
                if (bg == null) return JsonHelper.serialize(JsonHelper.obj("error", "Không tìm thấy báo giá."));
                return JsonHelper.serialize(bg);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayBaoGiaChiTiet")));
            }
        }


        // 
        // Tạo báo giá mới. Nhận JSON
        // {tenkhachhang,sdtkhachhang,khachhangid,leadid,sanphamid,goiid,sotienbaohiem,phidinhky,thoihanbh,thoihandongphi,nguoiphutrach,ngayhethan,ghichu}.
        // Trả {success,maBaoGia} hoặc {success:false,message}.
        // 
        public String themBaoGia(String jsonBg) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonBg);
                Out<String> loi = new Out<>();
                String maBaoGia = DatabaseBaoGia.taoBaoGiaMoi(
                    Cs.layChuoi(d, "tenkhachhang"), Cs.layChuoi(d, "sdtkhachhang"),
                    Cs.laySo(d, "khachhangid"), Cs.laySo(d, "leadid"),
                    Cs.laySo(d, "sanphamid"), Cs.laySo(d, "goiid"),
                    Cs.layChuoi(d, "sotienbaohiem"), Cs.layChuoi(d, "phidinhky"),
                    Cs.layChuoi(d, "thoihanbh"), Cs.layChuoi(d, "thoihandongphi"),
                    Cs.layChuoi(d, "nguoiphutrach"), Cs.layChuoi(d, "ngayhethan"), Cs.layChuoi(d, "ghichu"),
                    loi);

                if (maBaoGia == null)
                    return JsonHelper.serialize(JsonHelper.obj("success", false, "message", loi.value));

                return JsonHelper.serialize(JsonHelper.obj("success", true, "maBaoGia", maBaoGia));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "ThemBaoGia")));
            }
        }


        // 
        // Cập nhật báo giá. Nhận JSON {id,tenkhachhang,sdtkhachhang,sotienbaohiem,phidinhky,thoihanbh,thoihandongphi,nguoiphutrach,ngayhethan,ghichu}.
        // Trả {success,message}.
        // 
        public String capNhatBaoGia(String jsonBg) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonBg);
                long id = d.containsKey("id") && d.get("id") != null ? toLong(d.get("id")) : 0;

                Out<String> loi = new Out<>();
                boolean ok = DatabaseBaoGia.capNhatBaoGia(
                    id, Cs.layChuoi(d, "tenkhachhang"), Cs.layChuoi(d, "sdtkhachhang"),
                    Cs.layChuoi(d, "sotienbaohiem"), Cs.layChuoi(d, "phidinhky"),
                    Cs.layChuoi(d, "thoihanbh"), Cs.layChuoi(d, "thoihandongphi"),
                    Cs.layChuoi(d, "nguoiphutrach"), Cs.layChuoi(d, "ngayhethan"), Cs.layChuoi(d, "ghichu"),
                    loi);

                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "CapNhatBaoGia")));
            }
        }


        // Cập nhật trạng thái báo giá. Nhận JSON {id,trangthai}. Trả {success,message}.
        public String capNhatTrangThaiBaoGia(String jsonDuLieu) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonDuLieu);
                long id = d.containsKey("id") && d.get("id") != null ? toLong(d.get("id")) : 0;

                Out<String> loi = new Out<>();
                boolean ok = DatabaseBaoGia.capNhatTrangThaiBaoGia(id, Cs.layChuoi(d, "trangthai"), loi);

                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "CapNhatTrangThaiBaoGia")));
            }
        }


        // Xóa báo giá theo Id. Trả {success,message}.
        public String xoaBaoGia(int id) throws Exception {
            try
            {
                Out<String> loi = new Out<>();
                boolean ok = DatabaseBaoGia.xoaBaoGia(id, loi);
                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "XoaBaoGia")));
            }
        }


        // 
        // 5.4 Attach Illustration: Mở hộp thoại chọn file minh họa (native Windows), copy các file
        // được chọn vào thư mục Data\BaoGiaFiles\{maBaoGia}\ rồi ghi nhận vào DB.
        // Trả JSON: [{name:"..."}] danh sách file vừa lưu thành công, hoặc {error} nếu lỗi.
        // 


        // Lấy danh sách file minh họa đã đính kèm của 1 báo giá. Trả JSON danh sách.
        public String layDanhSachMinhHoaBaoGia(int baoGiaId) throws Exception {
            try
            {
                var list = DatabaseBaoGia.layMinhHoaTheoBaoGia(baoGiaId);
                return JsonHelper.serialize(list);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayDanhSachMinhHoaBaoGia")));
            }
        }


        // Xóa 1 file minh họa đã đính kèm (chỉ xóa bản ghi, giữ nguyên file vật lý). Trả {success,message}.
        public String xoaMinhHoaBaoGia(int id) throws Exception {
            try
            {
                Out<String> loi = new Out<>();
                boolean ok = DatabaseBaoGia.xoaMinhHoaBaoGia(id, loi);
                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "XoaMinhHoaBaoGia")));
            }
        }
}
