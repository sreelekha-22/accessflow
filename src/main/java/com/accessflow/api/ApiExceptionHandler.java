package com.accessflow.api;
import java.util.Map;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
@RestControllerAdvice
public class ApiExceptionHandler {
 @ExceptionHandler(OptimisticLockingFailureException.class)
 public ResponseEntity<Map<String,String>> handleOptimisticLockingFailure(OptimisticLockingFailureException exception) {
  return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error","REQUEST_MODIFIED_CONCURRENTLY",
   "message","This request was changed by another operation. Refresh and try again."));
 }
}
