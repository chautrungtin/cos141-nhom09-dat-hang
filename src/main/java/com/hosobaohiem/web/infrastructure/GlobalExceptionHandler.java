package com.hosobaohiem.web.infrastructure;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Tuong duong app.UseExceptionHandler trong Program.cs: loi khong luong truoc duoc tra ve 500
 * voi thong bao tieng Viet an toan (JSON cho /api/, text cho trang thuong). Cac loi chuan cua
 * Spring MVC (400, 405...) van do ResponseEntityExceptionHandler xu ly dung ma trang thai.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> xuLyLoiKhongMongDoi(Exception ex, HttpServletRequest request) {
        ex.printStackTrace();
        String path = request.getRequestURI() == null ? "" : request.getRequestURI();
        if (path.toLowerCase(Locale.ROOT).startsWith("/api/")) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(JsonHelper.obj("message", "Máy chủ gặp lỗi khi xử lý yêu cầu. Vui lòng thử lại."));
        }
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .contentType(MediaType.TEXT_PLAIN)
                .body("Máy chủ gặp lỗi khi xử lý yêu cầu. Vui lòng tải lại trang.");
    }
}
