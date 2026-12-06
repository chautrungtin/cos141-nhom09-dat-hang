package com.hosobaohiem.web.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.hosobaohiem.web.bridge.BridgeModule;
import com.hosobaohiem.web.infrastructure.JsonHelper;
import java.lang.reflect.Array;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Cong duy nhat frontend goi vao: POST /api/bridge/{TenHam}, body la mang doi so JSON
 * (tuong duong BridgeController.cs). Giu nguyen danh sach ham duoc phep; ham chua chuyen sang Java
 * se tra 404 "Khong tim thay ham" cho den khi module tuong ung duoc them.
 */
@RestController
@RequestMapping("/api/bridge")
public class BridgeController {

    private static final MediaType JSON_UTF8 = new MediaType("application", "json", StandardCharsets.UTF_8);
    private static final String LOI_CHUNG = "Không thể thực hiện thao tác này. Vui lòng thử lại hoặc liên hệ quản trị viên.";

    private static final Set<String> ALLOWED = new HashSet<>(Arrays.asList(
            "LayDanhSachKhachHang", "TaoHoSoDacsDraft", "CapNhatHoSoDacs", "LayDanhSachHoSoDacs",
            "LayHoSoDacsTheoMa", "LayDacsTrangThai", "TaoHoSo", "TimHoSo",
            "LayHoSoDayDuTheoMa", "CapNhatHoSoDayDu", "XoaHoSo", "LayTaiLieuTheoHoSo",
            "CapNhatLoaiTaiLieu", "CapNhatXacMinhTaiLieu", "XoaTaiLieuHoSo", "LayDanhSachLoaiTaiLieu",
            "ThemKhachHang", "CapNhatKhachHang", "XoaKhachHang", "LayLichSuKhachHang",
            "LayNguoiThuHuongTheoKhachHang", "ThemNguoiThuHuong", "CapNhatNguoiThuHuong", "XoaNguoiThuHuong",
            "LayNguoiDuocBaoHiemTheoKhachHang", "ThemNguoiDuocBaoHiem", "CapNhatNguoiDuocBaoHiem", "XoaNguoiDuocBaoHiem",
            "LayDanhSachLead", "ThemLead", "CapNhatLead", "CapNhatTrangThaiLead",
            "LayLichSuLead", "ChuyenDoiLead", "XoaLead", "LayDanhSachSanPham",
            "LaySanPhamChiTiet", "ThemSanPham", "CapNhatSanPham", "CapNhatTrangThaiSanPham",
            "XoaSanPham", "ThemGoiSanPham", "CapNhatGoiSanPham", "XoaGoiSanPham",
            "LayDanhSachLichHen", "ThemLichHen", "CapNhatLichHen", "CapNhatTrangThaiLichHen",
            "XoaLichHen", "LayLichHenCanNhac", "LayDanhSachPhutNhacTruoc", "LayDanhSachKetQuaCuocHen",
            "LayDanhSachFNA", "LayFNAChiTiet", "ThemFNA", "CapNhatFNA",
            "XoaFNA", "LayDanhSachBaoGia", "LayBaoGiaChiTiet", "ThemBaoGia",
            "CapNhatBaoGia", "CapNhatTrangThaiBaoGia", "XoaBaoGia", "LayDanhSachMinhHoaBaoGia",
            "XoaMinhHoaBaoGia", "LayDanhSachHopDong", "LayHopDongChiTiet", "ThemHopDong",
            "CapNhatHopDong", "CapNhatTrangThaiHopDong", "XoaHopDong", "ThemKyThanhToan",
            "CapNhatKyThanhToan", "XoaKyThanhToan", "LayHanhTrinh360", "TaoHopDongTuHoSo",
            "LayThongKeTongQuan", "ThongKeLeadTheoTrangThai", "ThongKeBaoGiaTheoTrangThai", "ThongKeHopDongTheoTrangThai",
            "ThongKeHopDongTheoSanPham", "ThongKeHieuSuatNguoiPhuTrach", "ThongKeHopDongTheoThang", "LayDanhSachPhanHoi",
            "LayDanhSachYeuCauDichVu", "ThemYeuCauDichVu", "CapNhatYeuCauDichVu", "CapNhatTrangThaiDichVu",
            "LayLichSuXuLyDichVu", "XoaYeuCauDichVu", "LayDanhSachTaiKhoan", "LayDanhSachVaiTro",
            "ThemTaiKhoan", "CapNhatVaiTroTaiKhoan", "DatLaiMatKhauTaiKhoan", "LayCauHinhHeThong",
            "CapNhatCauHinhHeThong", "LayThongTinDangNhap", "CapNhatTenHienThiCuaToi", "KhoiPhucAvatarMacDinh",
            "CapNhatMauGiaoDienCuaToi", "DoiMatKhau", "XoaTaiKhoan", "LayNhatKyHeThong",
            "LayDanhSachModuleNhatKy", "LayMaTranQuyen", "CapNhatQuyenTrang", "LayTrangBiAnTheoVaiTro",
            "LayHoSoTheoMa", "LayLichSuHoSo", "CapNhatTrangThaiHoSo", "CapNhatNguoiPhuTrachHoSo",
            "LayDanhSachTrangThaiHoSo", "CapNhatHoTenTaiKhoan"
    ));

    private record Handler(Object target, Method method) {
    }

    private final Map<String, Handler> handlers = new HashMap<>();

    public BridgeController(List<BridgeModule> modules) {
        for (BridgeModule module : modules) {
            for (Method m : module.getClass().getDeclaredMethods()) {
                if (Modifier.isPublic(m.getModifiers()) && !Modifier.isStatic(m.getModifiers())) {
                    String ten = Character.toUpperCase(m.getName().charAt(0)) + m.getName().substring(1);
                    handlers.put(ten, new Handler(module, m));
                }
            }
        }
    }

    @PostMapping("/{method}")
    public ResponseEntity<Object> invoke(@PathVariable("method") String method,
                                         @RequestBody(required = false) List<JsonNode> args) {
        if (!ALLOWED.contains(method)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(JsonHelper.obj("message", "Không hỗ trợ hàm: " + method));
        }
        Handler h = handlers.get(method);
        if (h == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(JsonHelper.obj("message", "Không tìm thấy hàm: " + method));
        }
        try {
            Class<?>[] loai = h.method().getParameterTypes();
            Type[] kieu = h.method().getGenericParameterTypes();
            Object[] actual = new Object[loai.length];
            for (int i = 0; i < loai.length; i++) {
                JsonNode node = (args == null || i >= args.size()) ? null : args.get(i);
                if (node == null || node.isNull()) {
                    actual[i] = loai[i].isPrimitive() ? Array.get(Array.newInstance(loai[i], 1), 0) : null;
                    continue;
                }
                actual[i] = JsonHelper.mapper().convertValue(node, JsonHelper.mapper().constructType(kieu[i]));
            }
            Object ketQua = h.method().invoke(h.target(), actual);
            String body = ketQua == null ? "null" : ketQua.toString();
            return ResponseEntity.ok().contentType(JSON_UTF8).body(body);
        } catch (InvocationTargetException ex) {
            Throwable goc = ex.getCause() != null ? ex.getCause() : ex;
            System.err.println("[BridgeController] " + method + ": " + goc.getMessage());
            goc.printStackTrace();
            return ResponseEntity.badRequest().body(JsonHelper.obj("message", LOI_CHUNG));
        } catch (Exception ex) {
            System.err.println("[BridgeController] " + method + ": " + ex.getMessage());
            ex.printStackTrace();
            return ResponseEntity.badRequest().body(JsonHelper.obj("message", LOI_CHUNG));
        }
    }
}
