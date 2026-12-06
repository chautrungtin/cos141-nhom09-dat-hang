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
public class BridgeLichHen implements BridgeModule {


        // Tìm lịch hẹn theo tên/SĐT, lọc theo trạng thái + khoảng ngày. Trả JSON danh sách lịch hẹn.
        public String layDanhSachLichHen(String tuKhoa, String trangThai, String tuNgay, String denNgay) throws Exception {
            try
            {
                var list = DatabaseLichHen.timLichHen(tuKhoa, trangThai, tuNgay, denNgay);
                return JsonHelper.serialize(list);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayDanhSachLichHen")));
            }
        }


        // 
        // Thêm lịch hẹn mới. Nhận JSON
        // {tenkhachhang,sdtkhachhang,khachhangid,leadid,tieude,ngayhen,giohen,diadiem,noidung,nguoiphutrach,ghichu}.
        // Trả {success,id} hoặc {success:false,message}.
        // 
        public String themLichHen(String jsonLh) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonLh);
                Out<String> loi = new Out<>();
                long id = DatabaseLichHen.themLichHenMoi(
                    Cs.layChuoi(d, "tenkhachhang"), Cs.layChuoi(d, "sdtkhachhang"),
                    Cs.laySo(d, "khachhangid"), Cs.laySo(d, "leadid"),
                    Cs.layChuoi(d, "tieude"), Cs.layChuoi(d, "ngayhen"), Cs.layChuoi(d, "giohen"),
                    Cs.layChuoi(d, "diadiem"), Cs.layChuoi(d, "noidung"), Cs.layChuoi(d, "nguoiphutrach"),
                    Cs.layChuoi(d, "ghichu"), (int)Cs.laySo(d, "phutnhactruoc"), loi);

                if (id == 0 && !isNullOrEmpty(loi.value))
                    return JsonHelper.serialize(JsonHelper.obj("success", false, "message", loi.value));

                return JsonHelper.serialize(JsonHelper.obj("success", true, "id", id));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "ThemLichHen")));
            }
        }


        // 
        // Cập nhật lịch hẹn. Nhận JSON {id,tenkhachhang,sdtkhachhang,tieude,ngayhen,giohen,diadiem,noidung,nguoiphutrach,ghichu}.
        // Trả {success,message}.
        // 
        public String capNhatLichHen(String jsonLh) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonLh);
                long id = d.containsKey("id") && d.get("id") != null ? toLong(d.get("id")) : 0;

                Out<String> loi = new Out<>();
                boolean ok = DatabaseLichHen.capNhatLichHen(
                    id, Cs.layChuoi(d, "tenkhachhang"), Cs.layChuoi(d, "sdtkhachhang"),
                    Cs.layChuoi(d, "tieude"), Cs.layChuoi(d, "ngayhen"), Cs.layChuoi(d, "giohen"),
                    Cs.layChuoi(d, "diadiem"), Cs.layChuoi(d, "noidung"), Cs.layChuoi(d, "nguoiphutrach"),
                    Cs.layChuoi(d, "ghichu"), (int)Cs.laySo(d, "phutnhactruoc"), loi);

                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "CapNhatLichHen")));
            }
        }


        // Cập nhật trạng thái lịch hẹn. Nhận JSON {id,trangthai}. Trả {success,message}.
        public String capNhatTrangThaiLichHen(String jsonDuLieu) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonDuLieu);
                long id = d.containsKey("id") && d.get("id") != null ? toLong(d.get("id")) : 0;

                Out<String> loi = new Out<>();
                boolean ok = DatabaseLichHen.capNhatTrangThaiLichHen(id, Cs.layChuoi(d, "trangthai"), Cs.layChuoi(d, "ketquacuochen"), loi);

                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "CapNhatTrangThaiLichHen")));
            }
        }


        // 3.4 Record Meeting Result: danh sách kết quả cuộc hẹn chuẩn hoá cho combobox. Trả JSON mảng chuỗi.
        public String layDanhSachKetQuaCuocHen() throws Exception {
            return JsonHelper.serialize(DatabaseLichHen.DanhSachKetQuaCuocHen);
        }


        // 3.5 Set Reminder: lấy các lịch hẹn cần nhắc ngay bây giờ. Trả JSON danh sách.
        public String layLichHenCanNhac() throws Exception {
            try
            {
                var list = DatabaseLichHen.layLichHenCanNhac();
                return JsonHelper.serialize(list);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayLichHenCanNhac")));
            }
        }


        // Danh sách mốc phút nhắc trước chuẩn hoá, dùng cho combobox.
        public String layDanhSachPhutNhacTruoc() throws Exception {
            return JsonHelper.serialize(DatabaseLichHen.DanhSachPhutNhacTruoc);
        }


        // Xóa lịch hẹn theo Id. Trả {success,message}.
        public String xoaLichHen(int id) throws Exception {
            try
            {
                Out<String> loi = new Out<>();
                boolean ok = DatabaseLichHen.xoaLichHen(id, loi);
                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "XoaLichHen")));
            }
        }
}
