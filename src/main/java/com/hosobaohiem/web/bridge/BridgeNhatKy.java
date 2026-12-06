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
public class BridgeNhatKy implements BridgeModule {


        // 
        // Tra cứu nhật ký hệ thống. Chỉ Quản trị viên được xem. Nhận (tuKhoa, module, tuNgay, denNgay).
        // Trả JSON danh sách hoặc {error} nếu không đủ quyền / có lỗi.
        // 
        public String layNhatKyHeThong(String tuKhoa, String moduleNv, String tuNgay, String denNgay) throws Exception {
            try
            {
                if (!"Quản trị viên".equals(PhienDangNhap.getVaiTro()))
                    return JsonHelper.serialize(JsonHelper.obj("error", "Chỉ Quản trị viên mới có quyền xem nhật ký hệ thống."));

                var list = DatabaseNhatKy.timNhatKy(tuKhoa, moduleNv, tuNgay, denNgay);
                return JsonHelper.serialize(list);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayNhatKyHeThong")));
            }
        }


        // Danh sách tên module để đổ vào combobox lọc.
        public String layDanhSachModuleNhatKy() throws Exception {
            return JsonHelper.serialize(DatabaseNhatKy.DANH_SACH_MODULE_NHAT_KY);
        }
}
