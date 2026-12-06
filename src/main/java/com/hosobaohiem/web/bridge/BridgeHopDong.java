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
public class BridgeHopDong implements BridgeModule {


        // Tìm hợp đồng theo mã/tên khách hàng, lọc theo trạng thái. Trả JSON danh sách hợp đồng.
        public String layDanhSachHopDong(String tuKhoa, String trangThai) throws Exception {
            try
            {
                var list = DatabaseHopDong.timHopDong(tuKhoa, trangThai);
                return JsonHelper.serialize(list);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayDanhSachHopDong")));
            }
        }


        // Lấy chi tiết đầy đủ 1 hợp đồng kèm các kỳ thanh toán. Trả JSON object hoặc {error}.
        public String layHopDongChiTiet(int id) throws Exception {
            try
            {
                var hd = DatabaseHopDong.layHopDongTheoId(id);
                if (hd == null) return JsonHelper.serialize(JsonHelper.obj("error", "Không tìm thấy hợp đồng."));
                return JsonHelper.serialize(hd);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayHopDongChiTiet")));
            }
        }


        // 
        // Tạo hợp đồng mới. Nhận JSON
        // {tenkhachhang,sdtkhachhang,khachhangid,baogiaid,tensanpham,tengoi,sotienbaohiem,phidinhky,thoihanbh,thoihandongphi,ngayky,ngayhieuluc,ngayhethan,nguoiphutrach,ghichu}.
        // Trả {success,maHopDong} hoặc {success:false,message}.
        // 
        public String themHopDong(String jsonHd) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonHd);
                Out<String> loi = new Out<>();
                String maHopDong = DatabaseHopDong.taoHopDongMoi(
                    Cs.layChuoi(d, "tenkhachhang"), Cs.layChuoi(d, "sdtkhachhang"),
                    Cs.laySo(d, "khachhangid"), Cs.laySo(d, "baogiaid"),
                    Cs.layChuoi(d, "tensanpham"), Cs.layChuoi(d, "tengoi"),
                    Cs.layChuoi(d, "sotienbaohiem"), Cs.layChuoi(d, "phidinhky"),
                    Cs.layChuoi(d, "thoihanbh"), Cs.layChuoi(d, "thoihandongphi"),
                    Cs.layChuoi(d, "ngayky"), Cs.layChuoi(d, "ngayhieuluc"), Cs.layChuoi(d, "ngayhethan"),
                    Cs.layChuoi(d, "nguoiphutrach"), Cs.layChuoi(d, "ghichu"), loi);

                if (maHopDong == null)
                    return JsonHelper.serialize(JsonHelper.obj("success", false, "message", loi.value));

                DatabaseNhatKy.ghiNhatKyPhienHienTai("Hợp đồng", "Phát hành hợp đồng", maHopDong,
                    ("Khách hàng: " + (Cs.layChuoi(d, "tenkhachhang")) + ", Sản phẩm: " + (Cs.layChuoi(d, "tensanpham"))));

                return JsonHelper.serialize(JsonHelper.obj("success", true, "maHopDong", maHopDong));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "ThemHopDong")));
            }
        }


        // Cập nhật hợp đồng (Điều chỉnh hợp đồng - 9.3 Policy Amendment). Nhận JSON đầy đủ các trường (trừ mã hợp đồng). Trả {success,message}.
        public String capNhatHopDong(String jsonHd) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonHd);
                long id = d.containsKey("id") && d.get("id") != null ? toLong(d.get("id")) : 0;

                var nhanTruoc = DatabaseHopDong.layNhanHopDong(id);

                Out<String> loi = new Out<>();
                boolean ok = DatabaseHopDong.capNhatHopDong(
                    id, Cs.layChuoi(d, "tenkhachhang"), Cs.layChuoi(d, "sdtkhachhang"),
                    Cs.layChuoi(d, "tensanpham"), Cs.layChuoi(d, "tengoi"),
                    Cs.layChuoi(d, "sotienbaohiem"), Cs.layChuoi(d, "phidinhky"),
                    Cs.layChuoi(d, "thoihanbh"), Cs.layChuoi(d, "thoihandongphi"),
                    Cs.layChuoi(d, "ngayky"), Cs.layChuoi(d, "ngayhieuluc"), Cs.layChuoi(d, "ngayhethan"),
                    Cs.layChuoi(d, "nguoiphutrach"), Cs.layChuoi(d, "ghichu"), loi);

                if (ok)
                {
                    String maHopDong = isNullOrEmpty(nhanTruoc.maHopDong()) ? ("Id=" + id) : nhanTruoc.maHopDong();
                    DatabaseNhatKy.ghiNhatKyPhienHienTai("Hợp đồng", "Điều chỉnh hợp đồng", maHopDong,
                        ("Đã sửa thông tin hợp đồng: STBH " + (Cs.layChuoi(d, "sotienbaohiem")) + ", phí định kỳ " + (Cs.layChuoi(d, "phidinhky")) + ", thời hạn BH " + (Cs.layChuoi(d, "thoihanbh")) + "."));
                }

                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "CapNhatHopDong")));
            }
        }


        // Cập nhật trạng thái hợp đồng. Nhận JSON {id,trangthai}. Trả {success,message}.
        public String capNhatTrangThaiHopDong(String jsonDuLieu) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonDuLieu);
                long id = d.containsKey("id") && d.get("id") != null ? toLong(d.get("id")) : 0;

                var nhan = DatabaseHopDong.layNhanHopDong(id);
                Out<String> loi = new Out<>();
                boolean ok = DatabaseHopDong.capNhatTrangThaiHopDong(id, Cs.layChuoi(d, "trangthai"), loi);

                if (ok)
                    DatabaseNhatKy.ghiNhatKyPhienHienTai("Hợp đồng", "Đổi trạng thái hợp đồng",
                        ("" + (nhan.maHopDong()) + " — " + (nhan.tenKhachHang())), ("Trạng thái mới: " + (Cs.layChuoi(d, "trangthai"))));

                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "CapNhatTrangThaiHopDong")));
            }
        }


        // Xóa hợp đồng theo Id. Trả {success,message}.
        public String xoaHopDong(int id) throws Exception {
            try
            {
                var nhan = DatabaseHopDong.layNhanHopDong(id);
                Out<String> loi = new Out<>();
                boolean ok = DatabaseHopDong.xoaHopDong(id, loi);

                if (ok)
                    DatabaseNhatKy.ghiNhatKyPhienHienTai("Hợp đồng", "Xóa hợp đồng",
                        ("" + (nhan.maHopDong()) + " — " + (nhan.tenKhachHang())), "");

                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "XoaHopDong")));
            }
        }


        // Thêm kỳ thanh toán. Nhận JSON {hopdongid,kythu,ngaydongphi,sotien,trangthai,ghichu}. Trả {success,id}.
        public String themKyThanhToan(String jsonKy) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonKy);
                long hdId = d.containsKey("hopdongid") && d.get("hopdongid") != null ? toLong(d.get("hopdongid")) : 0;

                Out<String> loi = new Out<>();
                long id = DatabaseHopDong.themKyThanhToan(
                    hdId, Cs.layChuoi(d, "kythu"), Cs.layChuoi(d, "ngaydongphi"),
                    Cs.layChuoi(d, "sotien"), Cs.layChuoi(d, "trangthai"), Cs.layChuoi(d, "ghichu"),
                    Cs.layChuoi(d, "sohoadon"), Cs.layChuoi(d, "phuongthuctt"),
                    Cs.layChuoi(d, "trangthaidoisoat"), Cs.layChuoi(d, "loaighinhan"), loi);

                if (id == 0 && !isNullOrEmpty(loi.value))
                    return JsonHelper.serialize(JsonHelper.obj("success", false, "message", loi.value));

                return JsonHelper.serialize(JsonHelper.obj("success", true, "id", id));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "ThemKyThanhToan")));
            }
        }


        // Cập nhật kỳ thanh toán. Nhận JSON {id,kythu,ngaydongphi,sotien,trangthai,ghichu}. Trả {success,message}.
        public String capNhatKyThanhToan(String jsonKy) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonKy);
                long id = d.containsKey("id") && d.get("id") != null ? toLong(d.get("id")) : 0;

                Out<String> loi = new Out<>();
                boolean ok = DatabaseHopDong.capNhatKyThanhToan(
                    id, Cs.layChuoi(d, "kythu"), Cs.layChuoi(d, "ngaydongphi"),
                    Cs.layChuoi(d, "sotien"), Cs.layChuoi(d, "trangthai"), Cs.layChuoi(d, "ghichu"),
                    Cs.layChuoi(d, "sohoadon"), Cs.layChuoi(d, "phuongthuctt"),
                    Cs.layChuoi(d, "trangthaidoisoat"), Cs.layChuoi(d, "loaighinhan"), loi);

                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "CapNhatKyThanhToan")));
            }
        }


        // Xóa 1 kỳ thanh toán theo Id. Trả {success,message}.
        public String xoaKyThanhToan(int id) throws Exception {
            try
            {
                Out<String> loi = new Out<>();
                boolean ok = DatabaseHopDong.xoaKyThanhToan(id, loi);
                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "XoaKyThanhToan")));
            }
        }
}
