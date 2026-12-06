package com.hosobaohiem.web.enrollment;

import java.util.Map;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataAccessException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice(basePackages = "com.hosobaohiem.web.enrollment")
@Order(0)
public class EnrollmentErrors {
  @ExceptionHandler(EnrollmentException.class)
  public ResponseEntity<?> business(EnrollmentException e) {
    return ResponseEntity.status(e.status).body(Map.of("code", e.code, "message", e.getMessage()));
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<?> malformed(Exception e) {
    return ResponseEntity.badRequest()
        .body(
            Map.of(
                "code",
                "INVALID_JSON",
                "message",
                "Dữ liệu gửi lên không hợp lệ. Kiểm tra số tiền, ngày tháng và các trường được"
                    + " phép."));
  }

  @ExceptionHandler(DataAccessException.class)
  public ResponseEntity<?> persistence(Exception e) {
    return ResponseEntity.status(500)
        .body(
            Map.of(
                "code",
                "SAVE_FAILED",
                "message",
                "Không thể lưu yêu cầu. Giao dịch chưa hoàn tất; phương án vẫn được giữ. Vui lòng"
                    + " thử lại."));
  }
}
