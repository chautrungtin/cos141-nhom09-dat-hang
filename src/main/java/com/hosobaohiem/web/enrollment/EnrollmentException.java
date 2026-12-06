package com.hosobaohiem.web.enrollment;

import org.springframework.http.HttpStatus;

public class EnrollmentException extends RuntimeException {
  final HttpStatus status;
  final String code;

  public EnrollmentException(HttpStatus status, String code, String message) {
    super(message);
    this.status = status;
    this.code = code;
  }

  static EnrollmentException invalid(String message) {
    return new EnrollmentException(HttpStatus.BAD_REQUEST, "INVALID_APPLICATION", message);
  }

  static EnrollmentException conflict(String message) {
    return new EnrollmentException(HttpStatus.CONFLICT, "QUOTE_CHANGED", message);
  }
}
