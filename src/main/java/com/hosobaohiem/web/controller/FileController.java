package com.hosobaohiem.web.controller;

import com.hosobaohiem.web.db.Database;
import com.hosobaohiem.web.db.DatabaseBaoGia;
import com.hosobaohiem.web.db.DatabaseCaiDat;
import com.hosobaohiem.web.db.DatabaseHoSoYeuCau;
import com.hosobaohiem.web.db.Out;
import com.hosobaohiem.web.infrastructure.JsonHelper;
import com.hosobaohiem.web.infrastructure.PhienDangNhap;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Upload / tai file (tuong duong FileController.cs). Bat buoc dang nhap (AuthFilter) tru GET avatar/{id}.
 * File luu trong Data/HoSoFiles, Data/BaoGiaFiles, Data/Avatars (cung thu muc voi ban C#).
 */
@RestController
@RequestMapping("/api/files")
public class FileController {

    private static ResponseEntity<Object> loi(HttpStatus st, String message) {
        return ResponseEntity.status(st).body(JsonHelper.obj("message", message));
    }

    @PostMapping("/ho-so/{maHoSo}/{docIndex}")
    public ResponseEntity<Object> uploadHoSo(@PathVariable("maHoSo") String maHoSo, @PathVariable("docIndex") int docIndex,
                                             @RequestParam(value = "file", required = false) MultipartFile file) throws Exception {
        if (file == null || file.getSize() == 0) {
            return ResponseEntity.badRequest().body(JsonHelper.obj("message", "Chưa chọn file."));
        }
        if (file.getSize() > 10L * 1024 * 1024) {
            return ResponseEntity.badRequest().body(JsonHelper.obj("message", "File vượt quá 10MB."));
        }
        Path dir = Database.thuMucUngDung().resolve("Data").resolve("HoSoFiles").resolve(safeSegment(maHoSo));
        Files.createDirectories(dir);
        String safe = tenFile(file.getOriginalFilename());
        Path path = dir.resolve(safe);
        luu(file, path);
        DatabaseHoSoYeuCau.ghiNhanFile(maHoSo, docIndex, safe, path.toString(), "", PhienDangNhap.getHoTen());
        return ResponseEntity.ok(JsonHelper.obj("success", true, "name", safe));
    }

    @PostMapping("/bao-gia/{baoGiaId}/{maBaoGia}")
    public ResponseEntity<Object> uploadBaoGia(@PathVariable("baoGiaId") long baoGiaId, @PathVariable("maBaoGia") String maBaoGia,
                                               @RequestParam(value = "file", required = false) MultipartFile file) throws Exception {
        if (file == null || file.getSize() == 0) {
            return ResponseEntity.badRequest().body(JsonHelper.obj("message", "Chưa chọn file."));
        }
        String ten = (maBaoGia == null || maBaoGia.isBlank()) ? Long.toString(baoGiaId) : maBaoGia;
        Path dir = Database.thuMucUngDung().resolve("Data").resolve("BaoGiaFiles").resolve(safeSegment(ten));
        Files.createDirectories(dir);
        List<Object> ketQua = new ArrayList<>();
        if (file.getSize() <= 10L * 1024 * 1024) {
            String safe = tenFile(file.getOriginalFilename());
            Path path = dir.resolve(safe);
            luu(file, path);
            DatabaseBaoGia.themMinhHoaBaoGia(baoGiaId, safe, path.toString(), PhienDangNhap.getHoTen());
            ketQua.add(JsonHelper.obj("name", safe));
        }
        return ResponseEntity.ok(ketQua);
    }

    @PostMapping("/avatar")
    public ResponseEntity<Object> uploadAvatar(@RequestParam(value = "file", required = false) MultipartFile file) {
        try {
            if (PhienDangNhap.getId() <= 0) {
                return loi(HttpStatus.UNAUTHORIZED, "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.");
            }
            if (file == null || file.getSize() == 0) {
                return ResponseEntity.badRequest().body(JsonHelper.obj("message", "Vui lòng chọn ảnh đại diện."));
            }
            if (file.getSize() > 5L * 1024 * 1024) {
                return ResponseEntity.badRequest().body(JsonHelper.obj("message", "Ảnh đại diện không được vượt quá 5 MB."));
            }

            String ten = tenFile(file.getOriginalFilename());
            int dot = ten.lastIndexOf('.');
            String ext = dot >= 0 ? ten.substring(dot).toLowerCase(Locale.ROOT) : "";
            if (!ext.equals(".jpg") && !ext.equals(".jpeg") && !ext.equals(".png") && !ext.equals(".bmp")) {
                return ResponseEntity.badRequest().body(JsonHelper.obj("message", "Chỉ chấp nhận ảnh JPG, PNG hoặc BMP."));
            }

            Path dir = Database.thuMucUngDung().resolve("Data").resolve("Avatars");
            Files.createDirectories(dir);
            String tenAvatar = "taikhoan_" + PhienDangNhap.getId() + ext;
            Path path = dir.resolve(tenAvatar);
            String relativePath = Paths.get("Data", "Avatars", tenAvatar).toString();

            luu(file, path);

            Out<String> loiMsg = new Out<>();
            if (!DatabaseCaiDat.capNhatAvatarTaiKhoan(PhienDangNhap.getId(), relativePath, loiMsg)) {
                try {
                    Files.deleteIfExists(path);
                } catch (Exception ignored) {
                    // bo qua
                }
                String m = (loiMsg.value == null || loiMsg.value.isBlank()) ? "Không thể cập nhật ảnh đại diện." : loiMsg.value;
                return ResponseEntity.badRequest().body(JsonHelper.obj("message", m));
            }

            PhienDangNhap.capNhatAvatar(relativePath);
            return ResponseEntity.ok(JsonHelper.obj("success", true, "avatarurl", "/api/files/avatar/" + PhienDangNhap.getId()));
        } catch (Exception e) {
            // Upload loi chi tra JSON ve trinh duyet; khong de exception lam dung may chu.
            return loi(HttpStatus.INTERNAL_SERVER_ERROR, "Không thể cập nhật ảnh đại diện. Vui lòng thử lại.");
        }
    }

    @GetMapping("/avatar/{id}")
    public ResponseEntity<Object> avatar(@PathVariable("id") long id) {
        try {
            Map<String, Object> x = DatabaseCaiDat.layThongTinTaiKhoan(id);
            if (x == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
            }
            Object raw = x.get("avatar");
            String stored = raw == null ? "" : raw.toString();
            if (stored.isBlank()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
            }

            // Ho tro ca du lieu cu luu duong dan tuyet doi va du lieu moi luu duong dan tuong doi.
            Path goc = Paths.get(stored.replace('\\', '/'));
            Path fullPath = (Paths.get(stored).isAbsolute() ? Paths.get(stored) : Database.thuMucUngDung().resolve(goc)).toAbsolutePath().normalize();
            String avatarRoot = Database.thuMucUngDung().resolve("Data").resolve("Avatars").toAbsolutePath().normalize().toString() + java.io.File.separator;
            if (!fullPath.toString().toLowerCase(Locale.ROOT).startsWith(avatarRoot.toLowerCase(Locale.ROOT))) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
            }
            if (!Files.exists(fullPath)) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
            }
            return ResponseEntity.ok().contentType(MediaType.parseMediaType(mime(fullPath.toString()))).body(new FileSystemResource(fullPath));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    @GetMapping("/open")
    public ResponseEntity<Object> open(@RequestParam(value = "path", required = false) String path) {
        if (path == null || path.isBlank()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        Path full = Paths.get(path).toAbsolutePath().normalize();
        String root = Database.thuMucUngDung().resolve("Data").toAbsolutePath().normalize().toString() + java.io.File.separator;
        if (!full.toString().toLowerCase(Locale.ROOT).startsWith(root.toLowerCase(Locale.ROOT)) || !Files.exists(full)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(mime(full.toString()))).body(new FileSystemResource(full));
    }

    // ----------------------------------------------------------------------------------------------

    private static void luu(MultipartFile file, Path path) throws IOException {
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, path, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** Path.GetFileName(file.FileName): chi lay phan ten file, bo thu muc. */
    private static String tenFile(String ten) {
        String s = ten == null ? "" : ten;
        int i = Math.max(s.lastIndexOf('/'), s.lastIndexOf('\\'));
        return i >= 0 ? s.substring(i + 1) : s;
    }

    private static String safeSegment(String s) {
        String r = s == null ? "" : s;
        for (char c : "<>:\"/\\|?*".toCharArray()) {
            r = r.replace(c, '_');
        }
        return r.replace("..", "_");
    }

    private static String mime(String ten) {
        int dot = ten.lastIndexOf('.');
        String e = dot >= 0 ? ten.substring(dot).toLowerCase(Locale.ROOT) : "";
        return switch (e) {
            case ".pdf" -> "application/pdf";
            case ".jpg", ".jpeg" -> "image/jpeg";
            case ".png" -> "image/png";
            case ".bmp" -> "image/bmp";
            case ".xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case ".docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            default -> "application/octet-stream";
        };
    }
}
