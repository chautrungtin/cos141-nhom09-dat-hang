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
public class BridgeDichVuSauBanHang implements BridgeModule {


        // Tìm/lọc yêu cầu dịch vụ theo từ khoá, trạng thái, loại yêu cầu. Trả JSON danh sách.
        public String layDanhSachYeuCauDichVu(String tuKhoa, String trangThai, String loaiYeuCau) throws Exception {
            try
            {
                var list = DatabaseDichVuSauBanHang.timYeuCauDichVu(tuKhoa, trangThai, loaiYeuCau);
                return JsonHelper.serialize(list);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayDanhSachYeuCauDichVu")));
            }
        }


        // Tạo yêu cầu dịch vụ mới (11.1 Hỏi đáp / 11.2 Yêu cầu dịch vụ HĐ / 11.3 Thông báo bồi thường).
        // Nhận JSON {sohopdong,hoten,sdt,loaiyeucau,tieude,noidung,nguoiphutrach}. Trả {success,id} hoặc {success:false,message}.
        public String themYeuCauDichVu(String jsonDuLieu) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonDuLieu);
                Out<String> loi = new Out<>();
                long id = DatabaseDichVuSauBanHang.themYeuCauDichVu(
                    Cs.layChuoi(d, "sohopdong"), Cs.layChuoi(d, "hoten"), Cs.layChuoi(d, "sdt"),
                    Cs.layChuoi(d, "loaiyeucau"), Cs.layChuoi(d, "tieude"), Cs.layChuoi(d, "noidung"),
                    Cs.layChuoi(d, "nguoiphutrach"), loi,
                    Cs.laySo(d, "khachhangid"), Cs.laySo(d, "hopdongid"));

                if (id == 0 && !isNullOrEmpty(loi.value))
                    return JsonHelper.serialize(JsonHelper.obj("success", false, "message", loi.value));

                DatabaseNhatKy.ghiNhatKyPhienHienTai("Dịch vụ sau bán hàng", "Tạo yêu cầu dịch vụ", Cs.layChuoi(d, "hoten"), "");
                return JsonHelper.serialize(JsonHelper.obj("success", true, "id", id));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "ThemYeuCauDichVu")));
            }
        }


        // Cập nhật thông tin yêu cầu dịch vụ (không đổi trạng thái).
        // Nhận JSON {id,sohopdong,hoten,sdt,loaiyeucau,tieude,noidung,nguoiphutrach}. Trả {success,message}.
        public String capNhatYeuCauDichVu(String jsonDuLieu) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonDuLieu);
                long id = d.containsKey("id") && d.get("id") != null ? toLong(d.get("id")) : 0;

                Out<String> loi = new Out<>();
                boolean ok = DatabaseDichVuSauBanHang.capNhatYeuCauDichVu(
                    id, Cs.layChuoi(d, "sohopdong"), Cs.layChuoi(d, "hoten"), Cs.layChuoi(d, "sdt"),
                    Cs.layChuoi(d, "loaiyeucau"), Cs.layChuoi(d, "tieude"), Cs.layChuoi(d, "noidung"),
                    Cs.layChuoi(d, "nguoiphutrach"), loi,
                    Cs.laySo(d, "khachhangid"), Cs.laySo(d, "hopdongid"));

                if (ok)
                    DatabaseNhatKy.ghiNhatKyPhienHienTai("Dịch vụ sau bán hàng", "Cập nhật yêu cầu dịch vụ", Cs.layChuoi(d, "hoten"), "");

                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "CapNhatYeuCauDichVu")));
            }
        }


        // 11.4 Track Service Case: cập nhật trạng thái + ghi lịch sử xử lý. Nhận JSON {id,trangthai,ghichu}.
        // Người thực hiện lấy từ phiên đăng nhập (không tin giá trị client gửi lên). Trả {success,message}.
        public String capNhatTrangThaiDichVu(String jsonDuLieu) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonDuLieu);
                long id = d.containsKey("id") && d.get("id") != null ? toLong(d.get("id")) : 0;

                Out<String> loi = new Out<>();
                boolean ok = DatabaseDichVuSauBanHang.capNhatTrangThaiDichVu(
                    id, Cs.layChuoi(d, "trangthai"), Cs.layChuoi(d, "ghichu"), PhienDangNhap.getHoTen(), loi);

                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "CapNhatTrangThaiDichVu")));
            }
        }


        // 11.4 Track Service Case: lấy nhật ký xử lý của 1 ca dịch vụ.
        public String layLichSuXuLyDichVu(long id) throws Exception {
            try
            {
                var list = DatabaseDichVuSauBanHang.layLichSuXuLyDichVu(id);
                return JsonHelper.serialize(list);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayLichSuXuLyDichVu")));
            }
        }


        // Xoá yêu cầu dịch vụ theo Id. Trả {success,message}.
        public String xoaYeuCauDichVu(long id) throws Exception {
            try
            {
                String ten = DatabaseDichVuSauBanHang.layTenYeuCauDichVu(id);
                Out<String> loi = new Out<>();
                boolean ok = DatabaseDichVuSauBanHang.xoaYeuCauDichVu(id, loi);

                if (ok)
                    DatabaseNhatKy.ghiNhatKyPhienHienTai("Dịch vụ sau bán hàng", "Xoá yêu cầu dịch vụ", ten, "");

                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "XoaYeuCauDichVu")));
            }
        }
}
