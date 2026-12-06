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
public class BridgeSanPham implements BridgeModule {


        // Tìm sản phẩm theo tên, lọc theo nhóm/trạng thái. Trả JSON danh sách sản phẩm (không kèm gói).
        public String layDanhSachSanPham(String tuKhoa, String nhom, String trangThai) throws Exception {
            try
            {
                var list = DatabaseSanPham.timSanPham(tuKhoa, nhom, trangThai);
                return JsonHelper.serialize(list);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayDanhSachSanPham")));
            }
        }


        // Lấy chi tiết 1 sản phẩm kèm danh sách gói. Trả JSON object hoặc {error}.
        public String laySanPhamChiTiet(int id) throws Exception {
            try
            {
                var sp = DatabaseSanPham.laySanPhamTheoId(id);
                if (sp == null) return JsonHelper.serialize(JsonHelper.obj("error", "Không tìm thấy sản phẩm."));
                return JsonHelper.serialize(sp);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LaySanPhamChiTiet")));
            }
        }


        // Thêm sản phẩm mới. Nhận JSON {tensanpham,nhom,mota,thoihanbh,thoihandongphi}. Trả {success,id} hoặc {success:false,message}.
        public String themSanPham(String jsonSp) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonSp);
                Out<String> loi = new Out<>();
                long id = DatabaseSanPham.themSanPhamMoi(
                    Cs.layChuoi(d, "tensanpham"), Cs.layChuoi(d, "nhom"), Cs.layChuoi(d, "mota"),
                    Cs.layChuoi(d, "thoihanbh"), Cs.layChuoi(d, "thoihandongphi"), loi);

                if (id == 0 && !isNullOrEmpty(loi.value))
                    return JsonHelper.serialize(JsonHelper.obj("success", false, "message", loi.value));

                return JsonHelper.serialize(JsonHelper.obj("success", true, "id", id));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "ThemSanPham")));
            }
        }


        // Cập nhật sản phẩm. Nhận JSON {id,tensanpham,nhom,mota,thoihanbh,thoihandongphi}. Trả {success,message}.
        public String capNhatSanPham(String jsonSp) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonSp);
                long id = d.containsKey("id") && d.get("id") != null ? toLong(d.get("id")) : 0;

                Out<String> loi = new Out<>();
                boolean ok = DatabaseSanPham.capNhatSanPham(
                    id, Cs.layChuoi(d, "tensanpham"), Cs.layChuoi(d, "nhom"), Cs.layChuoi(d, "mota"),
                    Cs.layChuoi(d, "thoihanbh"), Cs.layChuoi(d, "thoihandongphi"), loi);

                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "CapNhatSanPham")));
            }
        }


        // Đổi trạng thái sản phẩm (Đang bán / Ngừng bán). Nhận JSON {id,trangthai}. Trả {success,message}.
        public String capNhatTrangThaiSanPham(String jsonDuLieu) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonDuLieu);
                long id = d.containsKey("id") && d.get("id") != null ? toLong(d.get("id")) : 0;

                Out<String> loi = new Out<>();
                boolean ok = DatabaseSanPham.capNhatTrangThaiSanPham(id, Cs.layChuoi(d, "trangthai"), loi);

                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "CapNhatTrangThaiSanPham")));
            }
        }


        // Xóa sản phẩm theo Id. Trả {success,message}.
        public String xoaSanPham(int id) throws Exception {
            try
            {
                Out<String> loi = new Out<>();
                boolean ok = DatabaseSanPham.xoaSanPham(id, loi);
                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "XoaSanPham")));
            }
        }


        // Thêm gói cho sản phẩm. Nhận JSON {sanphamid,tengoi,sotienbaohiem,phidinhky,quyenloi}. Trả {success,id}.
        public String themGoiSanPham(String jsonGoi) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonGoi);
                long spId = d.containsKey("sanphamid") && d.get("sanphamid") != null ? toLong(d.get("sanphamid")) : 0;

                Out<String> loi = new Out<>();
                long id = DatabaseSanPham.themGoiSanPham(
                    spId, Cs.layChuoi(d, "tengoi"), Cs.layChuoi(d, "sotienbaohiem"),
                    Cs.layChuoi(d, "phidinhky"), Cs.layChuoi(d, "quyenloi"), loi);

                if (id == 0 && !isNullOrEmpty(loi.value))
                    return JsonHelper.serialize(JsonHelper.obj("success", false, "message", loi.value));

                return JsonHelper.serialize(JsonHelper.obj("success", true, "id", id));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "ThemGoiSanPham")));
            }
        }


        // Cập nhật gói sản phẩm. Nhận JSON {id,tengoi,sotienbaohiem,phidinhky,quyenloi}. Trả {success,message}.
        public String capNhatGoiSanPham(String jsonGoi) throws Exception {
            try
            {
                var d = JsonHelper.deserializeMap(jsonGoi);
                long id = d.containsKey("id") && d.get("id") != null ? toLong(d.get("id")) : 0;

                Out<String> loi = new Out<>();
                boolean ok = DatabaseSanPham.capNhatGoiSanPham(
                    id, Cs.layChuoi(d, "tengoi"), Cs.layChuoi(d, "sotienbaohiem"),
                    Cs.layChuoi(d, "phidinhky"), Cs.layChuoi(d, "quyenloi"), loi);

                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "CapNhatGoiSanPham")));
            }
        }


        // Xóa 1 gói sản phẩm theo Id. Trả {success,message}.
        public String xoaGoiSanPham(int id) throws Exception {
            try
            {
                Out<String> loi = new Out<>();
                boolean ok = DatabaseSanPham.xoaGoiSanPham(id, loi);
                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "XoaGoiSanPham")));
            }
        }
}
