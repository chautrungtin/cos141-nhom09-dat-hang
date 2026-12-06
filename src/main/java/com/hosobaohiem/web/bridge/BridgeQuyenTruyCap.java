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
public class BridgeQuyenTruyCap implements BridgeModule {


        // Lấy ma trận quyền (vai trò x trang) để vẽ giao diện Cài đặt > Phân quyền. Chỉ Admin.
        public String layMaTranQuyen() throws Exception {
            try
            {
                if (!"Quản trị viên".equals(PhienDangNhap.getVaiTro()))
                    return JsonHelper.serialize(JsonHelper.obj("error", "Chỉ Quản trị viên mới có quyền xem/sửa phân quyền."));

                return JsonHelper.serialize(DatabaseQuyenTruyCap.layMaTranQuyen());
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayMaTranQuyen")));
            }
        }


        // Bật/tắt quyền của 1 vai trò với 1 trang. Nhận (vaitro, trang, chophep). Chỉ Admin.
        public String capNhatQuyenTrang(String vaiTro, String trangHtml, boolean choPhep) throws Exception {
            try
            {
                if (!"Quản trị viên".equals(PhienDangNhap.getVaiTro()))
                    return JsonHelper.serialize(JsonHelper.obj("success", false, "message", "Chỉ Quản trị viên mới có quyền sửa phân quyền."));

                if ("Quản trị viên".equals(vaiTro))
                    return JsonHelper.serialize(JsonHelper.obj("success", false, "message", "Không thể giới hạn quyền của Quản trị viên."));

                Out<String> loi = new Out<>();
                boolean ok = DatabaseQuyenTruyCap.capNhatQuyenTrang(vaiTro, trangHtml, choPhep, loi);

                if (ok)
                    DatabaseNhatKy.ghiNhatKyPhienHienTai("Cài đặt", "Đổi phân quyền",
                        ("" + (vaiTro) + " / " + (trangHtml)), choPhep ? "Cho phép truy cập" : "Chặn truy cập");

                return JsonHelper.serialize(JsonHelper.obj("success", ok, "message", loi.value));
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("success", false, "message", ErrorMessages.friendly(ex, "CapNhatQuyenTrang")));
            }
        }


        // 
        // Dùng ở sidebar-nav.js (mọi trang) để biết trang nào cần ẩn/khóa với vai trò hiện tại.
        // Không yêu cầu quyền Admin vì bản thân người dùng cần biết trang nào mình được vào.
        // 
        public String layTrangBiAnTheoVaiTro(String vaiTro) throws Exception {
            try
            {
                var list = DatabaseQuyenTruyCap.layTrangBiAnTheoVaiTro(vaiTro);
                return JsonHelper.serialize(list);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayTrangBiAnTheoVaiTro")));
            }
        }
}
