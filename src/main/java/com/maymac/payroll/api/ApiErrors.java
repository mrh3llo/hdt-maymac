package com.maymac.payroll.api;

import java.util.Map;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.http.converter.HttpMessageNotReadableException;

@RestControllerAdvice
public class ApiErrors {
    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<?> status(ResponseStatusException e) {
        return ResponseEntity.status(e.getStatusCode()).body(Map.of("message", e.getReason() == null ? "Yêu cầu không hợp lệ." : e.getReason()));
    }
    @ExceptionHandler({IllegalArgumentException.class, ArithmeticException.class, HttpMessageNotReadableException.class, MethodArgumentNotValidException.class})
    ResponseEntity<?> invalid(Exception e) {
        String message = e instanceof IllegalArgumentException ? e.getMessage() : "Dữ liệu nhập thiếu hoặc không hợp lệ.";
        return ResponseEntity.badRequest().body(Map.of("message", message == null || message.startsWith("No enum constant") ? "Dữ liệu không hợp lệ." : message));
    }
    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<?> denied() { return ResponseEntity.status(403).body(Map.of("message","Bạn không có quyền thực hiện thao tác này.")); }
    @ExceptionHandler({IllegalStateException.class, DataIntegrityViolationException.class, OptimisticLockingFailureException.class, CannotAcquireLockException.class})
    ResponseEntity<?> conflict(Exception e) {
        return ResponseEntity.status(409).body(Map.of("message", e instanceof IllegalStateException ? e.getMessage() : "Dữ liệu trùng, đã thay đổi hoặc vi phạm ràng buộc. Hãy tải lại và kiểm tra."));
    }
    @ExceptionHandler(Exception.class)
    ResponseEntity<?> error() { return ResponseEntity.status(500).body(Map.of("message","Không xử lý được yêu cầu. Vui lòng thử lại hoặc liên hệ quản trị.")); }
}
