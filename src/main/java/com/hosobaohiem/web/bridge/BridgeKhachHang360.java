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
public class BridgeKhachHang360 implements BridgeModule {


        // Lấy toàn bộ hành trình 360° của 1 khách hàng theo Id. Trả JSON object hoặc {error}.
        public String layHanhTrinh360(long khachHangId) throws Exception {
            try
            {
                var ketQua = DatabaseKhachHang360.layHanhTrinh360(khachHangId);
                if (ketQua == null) return JsonHelper.serialize(JsonHelper.obj("error", "Không tìm thấy khách hàng."));
                return JsonHelper.serialize(ketQua);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayHanhTrinh360")));
            }
        }


        // 
        // Bước "Hồ sơ đã duyệt -> Phát hành hợp đồng" trong quy trình xuyên suốt.
        // Nhận mã hồ sơ, tự lấy lại dữ liệu từ hồ sơ để tạo hợp đồng, không bắt nhập lại tay.
        // Trả {success,maHopDong} hoặc {success:false,message}.
        // 
        public String taoHopDongTuHoSo(String maHoSo) throws Exception {
            try
            {
                Out<String> loi = new Out<>();
                String maHopDong = DatabaseHopDong.taoHopDongTuHoSo(maHoSo, PhienDangNhap.getHoTen(), loi);

                if (maHopDong == null)
                    return JsonHelper.serialize(JsonHelper.obj("success", false, "message", loi.value));

                DatabaseNhatKy.ghiNhatKyPhienHienTai("Hợp đồng", "Phát hành hợp đồng từ hồ sơ",
                    maHopDong + " (từ " + maHoSo + ")", "");

                return JsonHelper.serialize(JsonHelper.obj("success", true, "maHopDong", maHopDong));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "TaoHopDongTuHoSo")));
            }
        }
}
