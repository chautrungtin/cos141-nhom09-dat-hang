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
public class BridgeXuLyHoSo implements BridgeModule {


        // Lấy chi tiết đầy đủ 1 hồ sơ theo mã (kèm người thẩm định/quản lý hiện tại). Trả JSON object hoặc {error}.
        public String layHoSoTheoMa(String maHoSo) throws Exception {
            try
            {
                var hoSo = DatabaseHoSoYeuCau.layHoSoTheoMa(maHoSo);
                if (hoSo == null) return JsonHelper.serialize(JsonHelper.obj("error", "Không tìm thấy hồ sơ."));
                return JsonHelper.serialize(hoSo);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayHoSoTheoMa")));
            }
        }


        // Lấy lịch sử tiến trình xử lý của 1 hồ sơ. Trả JSON danh sách.
        public String layLichSuHoSo(String maHoSo) throws Exception {
            try
            {
                var list = DatabaseHoSoYeuCau.layLichSuHoSo(maHoSo);
                return JsonHelper.serialize(list);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayLichSuHoSo")));
            }
        }


        // Cập nhật trạng thái xử lý hồ sơ. Nhận JSON {mahoso,trangthai,ghichu}. Trả {success,message}.
        public String capNhatTrangThaiHoSo(String jsonDuLieu) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonDuLieu);
                Out<String> loi = new Out<>();
                boolean ok = DatabaseHoSoYeuCau.capNhatTrangThaiHoSo(
                    Cs.layChuoi(d, "mahoso"), Cs.layChuoi(d, "trangthai"),
                    PhienDangNhap.getHoTen(), Cs.layChuoi(d, "ghichu"), loi);

                if (ok)
                    DatabaseNhatKy.ghiNhatKyPhienHienTai("Hồ sơ yêu cầu", "Đổi trạng thái hồ sơ (thẩm định)",
                        Cs.layChuoi(d, "mahoso"), ("Trạng thái mới: " + (Cs.layChuoi(d, "trangthai"))));

                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "CapNhatTrangThaiHoSo")));
            }
        }


        // Gán người thẩm định / người quản lý cho hồ sơ. Nhận JSON {mahoso,nguoithamdinh,nguoiquanly}. Trả {success,message}.
        public String capNhatNguoiPhuTrachHoSo(String jsonDuLieu) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonDuLieu);
                Out<String> loi = new Out<>();
                boolean ok = DatabaseHoSoYeuCau.capNhatNguoiPhuTrachHoSo(
                    Cs.layChuoi(d, "mahoso"), Cs.layChuoi(d, "nguoithamdinh"),
                    Cs.layChuoi(d, "nguoiquanly"), PhienDangNhap.getHoTen(), loi);

                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "CapNhatNguoiPhuTrachHoSo")));
            }
        }


        // Danh sách trạng thái hồ sơ chuẩn hoá, dùng cho combobox ở trang xử lý.
        public String layDanhSachTrangThaiHoSo() throws Exception {
            return JsonHelper.serialize(DatabaseHoSoYeuCau.DanhSachTrangThaiHoSo);
        }
}
