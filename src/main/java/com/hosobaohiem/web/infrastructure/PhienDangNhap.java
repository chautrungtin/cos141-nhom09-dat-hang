package com.hosobaohiem.web.infrastructure;

/**
 * Thong tin nguoi dung dang dang nhap trong request hien tai (tuong duong Phiendangnhap.cs,
 * ban C# dung AsyncLocal; ban Java dung ThreadLocal vi moi request chay tren 1 thread).
 * AuthFilter nap thong tin o dau request va xoa o cuoi request.
 */
public final class PhienDangNhap {

    private PhienDangNhap() {
    }

    private static final class PhienData {
        long id;
        String tenDangNhap = "";
        String hoTen = "";
        String avatar = "";
        String mauGiaoDien = "blue";
        String vaiTro = "Tư vấn viên";
    }

    private static final ThreadLocal<PhienData> CURRENT = ThreadLocal.withInitial(PhienData::new);

    public static long getId() {
        return CURRENT.get().id;
    }

    public static String getTenDangNhap() {
        return CURRENT.get().tenDangNhap;
    }

    public static String getHoTen() {
        return CURRENT.get().hoTen;
    }

    public static String getAvatar() {
        return CURRENT.get().avatar;
    }

    public static String getMauGiaoDien() {
        return CURRENT.get().mauGiaoDien;
    }

    public static String getVaiTro() {
        return CURRENT.get().vaiTro;
    }

    public static void thietLap(long id, String tenDangNhap, String hoTen, String avatar, String mauGiaoDien, String vaiTro) {
        PhienData d = CURRENT.get();
        d.id = id;
        d.tenDangNhap = tenDangNhap == null ? "" : tenDangNhap;
        d.hoTen = hoTen == null ? "" : hoTen;
        d.avatar = avatar == null ? "" : avatar;
        d.mauGiaoDien = (mauGiaoDien == null || mauGiaoDien.isEmpty()) ? "blue" : mauGiaoDien;
        d.vaiTro = (vaiTro == null || vaiTro.isEmpty()) ? "Tư vấn viên" : vaiTro;
    }

    public static void capNhatHoTen(String v) {
        CURRENT.get().hoTen = v == null ? "" : v;
    }

    public static void capNhatAvatar(String v) {
        CURRENT.get().avatar = v == null ? "" : v;
    }

    public static void capNhatMauGiaoDien(String v) {
        CURRENT.get().mauGiaoDien = (v == null || v.isEmpty()) ? "blue" : v;
    }

    public static void xoaPhien() {
        CURRENT.remove();
    }
}
