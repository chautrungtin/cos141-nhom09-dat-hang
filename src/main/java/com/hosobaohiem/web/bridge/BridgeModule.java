package com.hosobaohiem.web.bridge;

/**
 * Danh dau 1 lop chua cac ham nghiep vu goi tu frontend qua POST /api/bridge/{TenHam}.
 * Ban C# la 1 partial class WebMessageBridge chia theo module; ban Java moi module la 1 lop Bridge...
 * (BridgeCaiDat, BridgeKhachHang, ...) cung implements BridgeModule. Moi ham public cua lop duoc
 * dang ky theo ten viet hoa chu dau, vi du layThongTinDangNhap -> "LayThongTinDangNhap".
 */
public interface BridgeModule {
}
