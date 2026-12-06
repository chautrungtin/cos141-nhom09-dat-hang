/* ================================================================
   sidebar-nav.js
   Danh sách menu bên trái + hàm render dùng chung cho TẤT CẢ các trang
   (index.html, trangchu.html, leads.html, khachhang.html, ...).

   Mỗi trang chỉ cần:
     1) Có sẵn <div id="sidebar-nav"></div> bên trong <aside class="sidebar">
     2) <script src="sidebar-nav.js"></script>
     3) Gọi renderSidebar(); sau khi DOM đã có mặt

   Vì tất cả các trang cùng nằm trong 1 web API, chuyển trang chỉ đơn
   giản là gán location.href = "ten-file.html" — không cần gọi qua C#.

   File này CŨNG tự đồng bộ tên hiển thị / avatar / màu giao diện của
   tài khoản đang đăng nhập (qua PhienDangNhap ở phía C#), để không còn
   hardcode "Nguyễn Văn A" trên mọi trang. Dùng riêng 1 kênh bridge nội bộ
   (id dạng "nav_N") để không xung đột với goiBridge() mà từng trang tự khai báo.
   ================================================================ */

// 4 nhóm module lớn theo đúng khung "Phạm vi sản phẩm" / "Quy trình nghiệp vụ xuyên suốt":
//   1) QUAN HỆ KHÁCH HÀNG -> 2) TƯ VẤN VÀ BÁN HÀNG -> 3) HỒ SƠ VÀ HỢP ĐỒNG -> 4) VẬN HÀNH
// Mỗi mục có thêm "group" để sidebar vẽ tiêu đề nhóm, giúp thấy rõ các module nối
// tiếp nhau theo hành trình khách hàng thay vì 1 danh sách 13 mục rời rạc, khó phân biệt.
const menuItems = [
    { icon: "📊", label: "Tổng quan", href: "trangchu.html", group: null },
    { icon: "🧭", label: "Trung tâm điều hành", href: "tonghop.html", group: null },

    { icon: "🎯", label: "Leads", href: "leads.html", group: "Quan hệ khách hàng" },
    { icon: "👥", label: "Khách hàng", href: "khachhang.html", group: "Quan hệ khách hàng" },
    { icon: "📅", label: "Lịch hẹn", href: "lichhen.html", group: "Quan hệ khách hàng" },

    { icon: "🧮", label: "Nhu cầu tài chính (FNA)", href: "fna.html", group: "Tư vấn và bán hàng" },
    { icon: "📦", label: "Sản phẩm", href: "sanpham.html", group: "Tư vấn và bán hàng" },
    { icon: "💰", label: "Báo giá", href: "baogia.html", group: "Tư vấn và bán hàng" },

    { icon: "🛡️", label: "Đăng ký tham gia BHNT", href: "thamgia.html", group: "Hồ sơ và hợp đồng" },
    { icon: "📝", label: "Hồ sơ yêu cầu", href: "index.html", group: "Hồ sơ và hợp đồng" },
    { icon: "🗂️", label: "Xử lý hồ sơ", href: "hosoxuly.html", group: "Hồ sơ và hợp đồng" },
    { icon: "📄", label: "Hợp đồng", href: "hopdong.html", group: "Hồ sơ và hợp đồng" },

    { icon: "🛎️", label: "Dịch vụ sau bán hàng", href: "dichvusaubanhang.html", group: "Vận hành" },
    { icon: "📈", label: "Báo cáo", href: "baocao.html", group: "Vận hành" },
    { icon: "⚙️", label: "Cài đặt", href: "caidat.html", group: "Vận hành" },

    // "Nhật ký hệ thống" ghi lại hoạt động của TOÀN BỘ hệ thống (mọi module: Lead, Khách
    // hàng, Hợp đồng, Hồ sơ...), không riêng gì "Vận hành" — nên tách khỏi nhóm "Vận hành"
    // để tránh gây hiểu lầm là nó chỉ lưu nhật ký của mỗi nhóm module đó.
    { icon: "🗒️", label: "Nhật ký hệ thống", href: "nhatky.html", group: null },
];

// Bảng màu giao diện có thể chọn ở trang Cài đặt. Xuất ra window để caidat.html
// dùng lại khi vẽ các ô màu, tránh khai báo trùng ở 2 nơi.
const chuDeMauDanhSach = [
    { key: "blue", ten: "Xanh dương", mau: "#3b5bdb" },
    { key: "green", ten: "Xanh lá", mau: "#16a34a" },
    { key: "purple", ten: "Tím", mau: "#7c3aed" },
    { key: "orange", ten: "Cam", mau: "#ea580c" },
    { key: "pink", ten: "Hồng", mau: "#db2777" },
    { key: "teal", ten: "Ngọc lam", mau: "#0d9488" },
];

// QUAN TRỌNG: mỗi theme giờ có thêm navy/navy2/navyActive (nền tối của sidebar +
// gradient màn Đăng nhập/Tra cứu). Trước đây các trang này luôn hardcode --navy
// trong style.css nên đổi theme chỉ đổi được --blue (nút, viền active...) mà
// KHÔNG đổi được nền cột sidebar — đây chính là lỗi "chỉ đổi vài chi tiết nhỏ".
const chuDeMauChiTiet = {
    blue: { blue: "#3b5bdb", blueDark: "#2f4bc7", blueSoft: "#eaf0ff", navy: "#0f1b3d", navy2: "#152452", navyActive: "#1e3a8a" },
    green: { blue: "#16a34a", blueDark: "#0f7d38", blueSoft: "#e8f8ee", navy: "#0f2618", navy2: "#123a22", navyActive: "#15803d" },
    purple: { blue: "#7c3aed", blueDark: "#6423c9", blueSoft: "#f1e9fe", navy: "#1e1140", navy2: "#2c1a5c", navyActive: "#6d28d9" },
    orange: { blue: "#ea580c", blueDark: "#c2450a", blueSoft: "#ffedd9", navy: "#2b1608", navy2: "#40220c", navyActive: "#c2410c" },
    pink: { blue: "#db2777", blueDark: "#b3195f", blueSoft: "#fde8f0", navy: "#2b0f1f", navy2: "#401530", navyActive: "#be185d" },
    teal: { blue: "#0d9488", blueDark: "#0b7b71", blueSoft: "#e0f5f3", navy: "#07211f", navy2: "#0d332f", navyActive: "#0f766e" },
};

// Áp dụng màu đã lưu ngay khi trang mở để giao diện không bị nháy về màu xanh mặc định.
try {
    const mauDaLuu = localStorage.getItem("HoSoYeuCau.MauGiaoDien");
    if (mauDaLuu && chuDeMauChiTiet[mauDaLuu]) apDungMauGiaoDien(mauDaLuu);
} catch (_) { }

function _hexSangRgba(hex, alpha) {
    const h = (hex || "").replace("#", "");
    const bigint = parseInt(h, 16);
    const r = (bigint >> 16) & 255;
    const g = (bigint >> 8) & 255;
    const b = bigint & 255;
    return `rgba(${r}, ${g}, ${b}, ${alpha})`;
}

function apDungMauGiaoDien(ten) {
    const t = chuDeMauChiTiet[ten] || chuDeMauChiTiet.blue;
    const r = document.documentElement.style;
    r.setProperty("--blue", t.blue);
    r.setProperty("--blue-dark", t.blueDark);
    r.setProperty("--blue-soft", t.blueSoft);
    // Trước đây thiếu 3 dòng này => sidebar/nền màn đăng nhập luôn giữ nguyên
    // xanh dương đậm mặc định dù đã chọn theme khác.
    r.setProperty("--navy", t.navy);
    r.setProperty("--navy-2", t.navy2);
    r.setProperty("--navy-active", t.navyActive);
    // Nền mục menu đang active (sidebar nền tối) cần alpha riêng, không thể suy ra
    // trực tiếp từ --blue-soft (quá sáng) nên tính rgba từ mã hex của theme.
    r.setProperty("--nav-active-bg", _hexSangRgba(t.blue, 0.22));
}

window.chuDeMauDanhSach = chuDeMauDanhSach;
window.apDungMauGiaoDien = apDungMauGiaoDien;

// Các trang bị ẩn khỏi menu theo từng vai trò — dùng làm giá trị DỰ PHÒNG khi chưa lấy được
// dữ liệu phân quyền từ DB (vd: web API chưa sẵn sàng). Nguồn "thật" giờ nằm ở bảng
// QuyenTrangByRole (13.3 Permission Management), Quản trị viên chỉnh được ở Cài đặt > Phân quyền.
const menuBiAnTheoVaiTro = {
    "Tư vấn viên": ["hopdong.html", "baocao.html", "hosoxuly.html", "nhatky.html"],
    "Quản lý": ["nhatky.html"],
};

function menuChoPhep(vaiTro) {
    const an = menuBiAnTheoVaiTro[vaiTro] || [];
    return an.length === 0 ? menuItems : menuItems.filter(m => !an.includes(m.href));
}

function renderSidebar() {
    _veLaiMenu(menuItems); // vẽ tạm đủ menu trước, tránh giật khi chờ phiên đăng nhập tải xong
    _dongBoThongTinNguoiDung();
    _batDauKiemTraNhacHen();
}

/* ================= NHẮC LỊCH HẸN TOÀN CỤC (3.5 Set Reminder) =================
   Chạy nền trên MỌI trang (không chỉ lichhen.html) để không bỏ lỡ lịch hẹn sắp tới.
   Dùng kênh bridge nội bộ (_navGoiBridge) để không đụng goiBridge() riêng của từng trang. */
let _daNhacHenId = new Set();

async function _kiemTraNhacHenToanCuc() {
    try {
        const list = await _navGoiBridge('LayLichHenCanNhac');
        if (!Array.isArray(list)) return;
        for (const lh of list) {
            if (_daNhacHenId.has(lh.id)) continue;
            _daNhacHenId.add(lh.id);
            const gio = lh.giohen ? ` lúc ${lh.giohen}` : '';
            const msg = `⏰ Sắp tới lịch hẹn "${lh.tieude || lh.tenkhachhang}"${gio} (còn ${lh.phutconlai} phút)`;
            if (typeof window.showToast === 'function') window.showToast(msg, false);
        }
    } catch (e) {
        // Bỏ qua im lặng nếu chưa có bridge hoặc lỗi tạm thời.
    }
}

function _batDauKiemTraNhacHen() {
    if (window._daBatDauNhacHen) return; // tránh set nhiều interval nếu renderSidebar() gọi lại
    window._daBatDauNhacHen = true;
    _kiemTraNhacHenToanCuc();
    setInterval(_kiemTraNhacHenToanCuc, 60000);
}

function _veLaiMenu(danhSach) {
    const el = document.getElementById("sidebar-nav");
    if (!el) return;

    // Lấy tên file hiện tại từ URL (vd: "khachhang.html"); rỗng thì coi như index.html
    let current = location.pathname.split("/").pop();
    if (!current) current = "index.html";

    let nhomTruoc = undefined; // undefined khác null để chắc chắn nhóm null (Tổng quan) không in tiêu đề
    let html = "";
    danhSach.forEach(m => {
        if (m.group !== nhomTruoc) {
            if (m.group) html += `<div class="nav-group-title">${m.group}</div>`;
            nhomTruoc = m.group;
        }
        const active = m.href === current ? " active" : "";
        html += `<button type="button" class="nav-item${active}" onclick="dieuHuong('${m.href}')" title="${m.label}">
                    <span class="ic">${m.icon}</span><span class="nav-label">${m.label}</span>
                </button>`;
    });
    el.innerHTML = html;
}

function dieuHuong(tenFile) {
    // Điều hướng ngay trong cùng 1 web API sang file HTML khác nằm cùng thư mục.
    // hosobridge (nếu đã được đăng ký ở C#) vẫn tồn tại xuyên suốt các lần điều hướng này.
    location.href = tenFile;
}

/* ================= API ================= */
function _navGoiBridge(tenHam, ...thamSo) { return window.goiBridge(tenHam, ...thamSo); }

/* ================= ĐỒNG BỘ TÊN / AVATAR / MÀU GIAO DIỆN ================= */
async function _dongBoThongTinNguoiDung() {
    try {
        const info = await _navGoiBridge("LayThongTinDangNhap");
        if (!info) return;

        const chuCaiDau = (info.hoten || info.tendangnhap || "U").trim().charAt(0).toUpperCase();

        const logo = document.querySelector(".sidebar .brand .logo");
        if (logo) {
            if (info.avatarurl) {
                logo.textContent = "";
                const avatarUrl = info.avatarurl + (info.avatarurl.includes("?") ? "&" : "?") + "v=" + Date.now();
                logo.classList.add("has-avatar");
                logo.style.setProperty("--avatar-image", `url("${avatarUrl}")`);
            } else {
                logo.classList.remove("has-avatar");
                logo.style.removeProperty("--avatar-image");
                logo.textContent = chuCaiDau;
            }
        }

        const brandName = document.getElementById('brandUserName') || document.querySelector('.sidebar .brand .name');
        if (brandName) brandName.textContent = info.hoten || 'InsureFlow';

        const sub = document.getElementById('brandUserRole') || document.querySelector('.sidebar .brand .sub');
        if (sub) sub.textContent = info.vaitro || 'Chưa xác định vai trò';

        // Cho phép bấm vào cả khối brand để mở nhanh trang Cài đặt (đổi tên/avatar/màu)
        const brand = document.querySelector(".sidebar .brand");
        if (brand) {
            brand.style.cursor = "pointer";
            brand.title = "Xem/đổi thông tin cá nhân";
            brand.onclick = () => dieuHuong("caidat.html");
        }

        // Đồng bộ luôn ô người dùng ở góc trên bên phải (nếu trang có)
        const userChip = document.querySelector(".user-chip");
        if (userChip && info.hoten) {
            const avatarHtml = info.avatarurl ? `<span class="avatar" style="background-image:url('${info.avatarurl + (info.avatarurl.includes("?") ? "&" : "?") + "v=" + Date.now()}');background-size:cover;background-position:center;color:transparent">${chuCaiDau}</span>` : `<span class="avatar">${chuCaiDau}</span>`;
            userChip.innerHTML = `${avatarHtml} ${info.hoten}`;
        }

        // Các form có trường người phụ trách/tư vấn viên sẽ tự lấy đúng người đang đăng nhập.
        document.querySelectorAll('input[placeholder="Tên tư vấn viên"], input[name="adviser"]').forEach(el => {
            if (!el.value && info.hoten) el.value = info.hoten;
        });

        const mauHienTai = info.mausac || "blue";
        apDungMauGiaoDien(mauHienTai);
        try { localStorage.setItem("HoSoYeuCau.MauGiaoDien", mauHienTai); } catch (_) { }

        // Sidebar luôn hiển thị đầy đủ các module nghiệp vụ.
        // Quyền thao tác vẫn được kiểm tra ở API/bridge; không dùng ẩn menu để thay thế phân quyền.
        _veLaiMenu(menuItems);

    } catch (e) {
        // Bỏ qua nếu API phiên chưa sẵn sàng; menu đầy đủ đã được vẽ từ đầu.
    }
}