package com.hosobaohiem.web.infrastructure;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.DateTimeException;
import java.util.Locale;

/**
 * Chuyen exception ky thuat (Java/SQLite...) thanh thong bao tieng Viet an toan de hien thi cho nguoi dung.
 * Chi tiet loi goc (message + stack trace) luon duoc ghi ra server log de phuc vu debug,
 * nhung KHONG bao gio duoc tra thang ra giao dien (tranh lo thong tin ky thuat/nhay cam).
 */
public final class ErrorMessages {

    private ErrorMessages() {
    }

    /**
     * @param ex      Exception bat duoc.
     * @param context Ten ham/nghiep vu dang xu ly, dung de ghi log cho de truy vet.
     */
    public static String friendly(Throwable ex, String context) {
        try {
            StringWriter sw = new StringWriter();
            ex.printStackTrace(new PrintWriter(sw));
            System.err.println("[" + context + "] " + ex.getClass().getSimpleName() + ": " + ex.getMessage() + "\n" + sw);
        } catch (Exception ignored) {
            // Khong de viec ghi log lam hong luong xu ly chinh.
        }

        String msg = ex.getMessage() == null ? "" : ex.getMessage().toLowerCase(Locale.ROOT);

        if (msg.contains("unique constraint")) {
            return "Dữ liệu đã tồn tại. Vui lòng kiểm tra lại thông tin (có thể bị trùng).";
        }
        if (msg.contains("foreign key constraint")) {
            return "Không thể thực hiện vì dữ liệu này đang được sử dụng hoặc liên kết với dữ liệu khác.";
        }
        if (msg.contains("not null constraint")) {
            return "Thiếu thông tin bắt buộc. Vui lòng kiểm tra lại các trường đã nhập.";
        }
        if (ex instanceof IOException || ex instanceof SecurityException) {
            return "Không thể truy cập tệp/thư mục. Vui lòng thử lại hoặc liên hệ quản trị viên.";
        }
        if (ex instanceof IllegalStateException || ex instanceof IllegalArgumentException || ex instanceof DateTimeException) {
            return "Dữ liệu không hợp lệ. Vui lòng kiểm tra lại thông tin đã nhập.";
        }
        return "Không thể thực hiện thao tác này. Vui lòng thử lại hoặc liên hệ quản trị viên.";
    }
}
