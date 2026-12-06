package com.hosobaohiem.web.controller;

import com.hosobaohiem.web.db.Database;
import com.hosobaohiem.web.db.DatabaseHoSoYeuCau;
import com.hosobaohiem.web.db.DatabasePhanHoi;
import com.hosobaohiem.web.db.Out;
import com.hosobaohiem.web.infrastructure.JsonHelper;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Cac API cong khai (tra cuu ho so, gui phan hoi) va cong tuong thich cu (tuong duong LegacyController.cs). */
@RestController
@RequestMapping("/api/legacy")
public class LegacyController {

    private static final char T = '\u0001';
    private static final String LOI_CHUNG = "Không thể thực hiện thao tác này. Vui lòng thử lại hoặc liên hệ quản trị viên.";

    @PostMapping("/message")
    public ResponseEntity<Object> message(@RequestBody(required = false) String raw) {
        String[] p = (raw == null ? "" : raw).split(String.valueOf(T), -1);
        String loai = p.length > 0 ? p[0] : "";
        try {
            switch (loai) {
                case "DANG_NHAP":
                    return ResponseEntity.ok("LEGACY_UNSUPPORTED" + T + "Hãy dùng /api/auth/login");
                case "DANG_KY":
                    return ResponseEntity.ok("LEGACY_UNSUPPORTED" + T + "Hãy dùng /api/auth/register");
                case "DOI_MAT_KHAU":
                    return ResponseEntity.ok("LEGACY_UNSUPPORTED" + T + "Hãy dùng /api/auth/change-password");
                case "TRA_CUU_HOSO": {
                    Database.khoiTao();
                    Map<String, Object> q = DatabaseHoSoYeuCau.traCuuHoSoCongKhai(decode(p, 1), decode(p, 2));
                    return ResponseEntity.ok("KET_QUA_TRA_CUU" + T + escapeDataString(q == null ? "null" : JsonHelper.serialize(q)));
                }
                case "GUI_PHAN_HOI": {
                    Database.khoiTao();
                    Out<String> loi = new Out<>();
                    long id = DatabasePhanHoi.themPhanHoi(decode(p, 1), decode(p, 2), decode(p, 3),
                            Integer.parseInt(decode(p, 4).trim()), decode(p, 5), loi);
                    String l = loi.value == null ? "" : loi.value;
                    return ResponseEntity.ok((id == 0 && !l.isEmpty() ? "LOI_PHAN_HOI" : "OK_PHAN_HOI") + T + escapeDataString(l));
                }
                default:
                    return ResponseEntity.badRequest().body("Không hỗ trợ yêu cầu.");
            }
        } catch (Exception ex) {
            System.err.println("[LegacyController] " + loai + ": " + ex.getMessage());
            ex.printStackTrace();
            return ResponseEntity.badRequest().body(LOI_CHUNG);
        }
    }

    @PostMapping("/tra-cuu")
    public ResponseEntity<Object> traCuu(@RequestBody(required = false) TraCuuRequest req) throws Exception {
        if (req == null || req.maHoSo == null || req.maHoSo.isBlank() || req.sdt == null || req.sdt.isBlank()) {
            return ResponseEntity.badRequest().body(JsonHelper.obj("message", "Vui lòng nhập đầy đủ mã hồ sơ và số điện thoại."));
        }
        Database.khoiTao();
        Map<String, Object> q = DatabaseHoSoYeuCau.traCuuHoSoCongKhai(req.maHoSo.strip(), req.sdt.strip());
        if (q == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(JsonHelper.obj("message", "Không tìm thấy hồ sơ khớp với thông tin đã nhập."));
        }
        return ResponseEntity.ok(q);
    }

    @PostMapping("/phan-hoi")
    public ResponseEntity<Object> phanHoi(@RequestBody(required = false) PhanHoiRequest req) throws Exception {
        if (req == null) {
            return ResponseEntity.badRequest().body(JsonHelper.obj("message", "Thiếu dữ liệu."));
        }
        Database.khoiTao();
        Out<String> loi = new Out<>();
        long id = DatabasePhanHoi.themPhanHoi(nz(req.maHoSo), nz(req.hoTen), nz(req.email), req.diem, nz(req.noiDung), loi);
        String l = loi.value == null ? "" : loi.value;
        if (id == 0 && !l.isEmpty()) {
            return ResponseEntity.badRequest().body(JsonHelper.obj("success", false, "message", l));
        }
        return ResponseEntity.ok(JsonHelper.obj("success", true, "id", id, "message", l));
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private static String decode(String[] p, int i) {
        return p.length > i ? unescapeDataString(nz(p[i])) : "";
    }

    /** Uri.EscapeDataString cua .NET: khoang trang -> %20, giu nguyen A-Z a-z 0-9 - _ . ~ */
    private static String escapeDataString(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8).replace("+", "%20").replace("*", "%2A").replace("%7E", "~");
    }

    private static String unescapeDataString(String s) {
        return URLDecoder.decode(s.replace("+", "%2B"), StandardCharsets.UTF_8);
    }

    public static class TraCuuRequest {
        public String maHoSo;
        public String sdt;
    }

    public static class PhanHoiRequest {
        public String maHoSo;
        public String hoTen;
        public String email;
        public int diem;
        public String noiDung;
    }
}
