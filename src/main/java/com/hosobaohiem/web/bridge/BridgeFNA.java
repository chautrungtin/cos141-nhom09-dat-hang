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
public class BridgeFNA implements BridgeModule {


        // Tìm FNA theo mã hoặc tên khách hàng. Trả JSON danh sách FNA.
        public String layDanhSachFNA(String tuKhoa) throws Exception {
            try
            {
                var list = DatabaseFNA.timFNA(tuKhoa);
                return JsonHelper.serialize(list);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayDanhSachFNA")));
            }
        }


        // Lấy chi tiết đầy đủ 1 bản ghi FNA. Trả JSON object hoặc {error}.
        public String layFNAChiTiet(int id) throws Exception {
            try
            {
                var fna = DatabaseFNA.layFNATheoId(id);
                if (fna == null) return JsonHelper.serialize(JsonHelper.obj("error", "Không tìm thấy bản ghi FNA."));
                return JsonHelper.serialize(fna);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayFNAChiTiet")));
            }
        }


        // 
        // Tạo bản ghi FNA mới, hệ thống tự tính số tiền bảo hiểm đề xuất. Nhận JSON
        // {tenkhachhang,sdtkhachhang,khachhangid,thunhaphangthang,chitieuhangthang,songuoiphuthuoc,
        //  sonambaovemongmuon,nohienco,taisantichluy,baohiemhienco,muctieutaichinh,ghichu,nguoiphutrach}.
        // Trả {success,maFNA} hoặc {success:false,message}.
        // 
        public String themFNA(String jsonFna) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonFna);
                Out<String> loi = new Out<>();
                String nguoiPhuTrach = Cs.layChuoi(d, "nguoiphutrach");
                if (isNullOrWhiteSpace(nguoiPhuTrach)) nguoiPhuTrach = PhienDangNhap.getHoTen();

                String maFNA = DatabaseFNA.taoFNAMoi(
                    Cs.layChuoi(d, "tenkhachhang"), Cs.layChuoi(d, "sdtkhachhang"), Cs.laySo(d, "khachhangid"),
                    Cs.layChuoi(d, "thunhaphangthang"), Cs.layChuoi(d, "chitieuhangthang"),
                    Cs.layChuoi(d, "songuoiphuthuoc"), Cs.layChuoi(d, "sonambaovemongmuon"),
                    Cs.layChuoi(d, "nohienco"), Cs.layChuoi(d, "taisantichluy"), Cs.layChuoi(d, "baohiemhienco"),
                    Cs.layChuoi(d, "muctieutaichinh"), Cs.layChuoi(d, "ghichu"), nguoiPhuTrach,
                    loi);

                if (maFNA == null)
                    return JsonHelper.serialize(JsonHelper.obj("success", false, "message", loi.value));

                return JsonHelper.serialize(JsonHelper.obj("success", true, "maFNA", maFNA));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "ThemFNA")));
            }
        }


        // Cập nhật 1 bản ghi FNA theo Id, hệ thống tự tính lại số tiền đề xuất. Trả {success,message}.
        public String capNhatFNA(String jsonFna) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonFna);
                long id = d.containsKey("id") && d.get("id") != null ? toLong(d.get("id")) : 0;

                Out<String> loi = new Out<>();
                boolean ok = DatabaseFNA.capNhatFNA(
                    id, Cs.layChuoi(d, "tenkhachhang"), Cs.layChuoi(d, "sdtkhachhang"),
                    Cs.layChuoi(d, "thunhaphangthang"), Cs.layChuoi(d, "chitieuhangthang"),
                    Cs.layChuoi(d, "songuoiphuthuoc"), Cs.layChuoi(d, "sonambaovemongmuon"),
                    Cs.layChuoi(d, "nohienco"), Cs.layChuoi(d, "taisantichluy"), Cs.layChuoi(d, "baohiemhienco"),
                    Cs.layChuoi(d, "muctieutaichinh"), Cs.layChuoi(d, "ghichu"), Cs.layChuoi(d, "nguoiphutrach"),
                    loi);

                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "CapNhatFNA")));
            }
        }


        // Xóa 1 bản ghi FNA theo Id. Trả {success,message}.
        public String xoaFNA(int id) throws Exception {
            try
            {
                Out<String> loi = new Out<>();
                boolean ok = DatabaseFNA.xoaFNA(id, loi);
                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "XoaFNA")));
            }
        }
}
