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
public class BridgeDacs implements BridgeModule {


        public String taoHoSoDacsDraft(String jsonHoSo) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonHoSo);
                Out<String> loi = new Out<>();
                String ma = DatabaseHoSoYeuCauDacs.taoHoSoDacsDraft(d, loi);
                return JsonHelper.serialize(JsonHelper.obj("success", !isNullOrEmpty(ma), "maHoSo", ma, "message", loi.value));
            }
            catch (Exception ex) { return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "TaoHoSoDacsDraft"))); }
        }


        public String capNhatHoSoDacs(String jsonHoSo) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonHoSo);
                String ma = Cs.layChuoi(d, "mahoso");
                int stage = 1;
                stage = (int) tryParseLong(Cs.layChuoi(d, "stage"), 0);
                String status = Cs.layChuoi(d, "status");
                Out<String> loi = new Out<>();
                boolean ok = DatabaseHoSoYeuCauDacs.capNhatHoSoDacs(ma, d, stage, status, Cs.layChuoi(d, "ghichu"), loi);
                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value, "maHoSo", ma, "stage", stage, "status", status));
            }
            catch (Exception ex) { return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "CapNhatHoSoDacs"))); }
        }


        public String layDanhSachHoSoDacs(String tuKhoa) throws Exception {
            try { return JsonHelper.serialize(DatabaseHoSoYeuCauDacs.layDanhSachHoSoDacs(nz(tuKhoa, ""))); }
            catch (Exception ex) { return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayDanhSachHoSoDacs"))); }
        }


        public String layHoSoDacsTheoMa(String maHoSo) throws Exception {
            try
            {
                var hs = DatabaseHoSoYeuCauDacs.layHoSoDacsTheoMa(maHoSo);
                return hs == null ? JsonHelper.serialize(JsonHelper.obj("error", "Không tìm thấy hồ sơ.")) : JsonHelper.serialize(hs);
            }
            catch (Exception ex) { return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayHoSoDacsTheoMa"))); }
        }


        public String layDacsTrangThai() throws Exception {
            return JsonHelper.serialize(DatabaseHoSoYeuCauDacs.layDacsTrangThai());
        }


        static String s(Map<String, Object> d, String key) throws Exception {
            return d != null && d.containsKey(key) && d.get(key) != null ? str(d.get(key)) : "";
        }
}
