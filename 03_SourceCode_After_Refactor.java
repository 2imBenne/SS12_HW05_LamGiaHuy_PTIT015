// 1. ErrorResponse DTO
package com.example.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ErrorResponse {
    private int status;
    private String message;
    private long timestamp;
}

// 2. Custom Exceptions
package com.example.exception;

public class ValidationException extends RuntimeException {
    public ValidationException(String message) {
        super(message);
    }
}

public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }
}

// 3. GlobalExceptionHandler
package com.example.exception;

import com.example.dto.ErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ErrorResponse> handleValidationException(ValidationException ex) {
        log.warn("Validation Error: {}", ex.getMessage());
        ErrorResponse error = new ErrorResponse(HttpStatus.BAD_REQUEST.value(), ex.getMessage(), System.currentTimeMillis());
        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusinessException(BusinessException ex) {
        log.warn("Business Error: {}", ex.getMessage());
        ErrorResponse error = new ErrorResponse(HttpStatus.CONFLICT.value(), ex.getMessage(), System.currentTimeMillis());
        return new ResponseEntity<>(error, HttpStatus.CONFLICT);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGlobalException(Exception ex) {
        log.error("Internal Server Error: ", ex);
        ErrorResponse error = new ErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR.value(), "Lỗi hệ thống không xác định", System.currentTimeMillis());
        return new ResponseEntity<>(error, HttpStatus.INTERNAL_SERVER_ERROR);
    }
}

// 4. UserValidator (Tách lớp Validation)
package com.example.validator;

import com.example.model.User;
import com.example.exception.ValidationException;
import org.springframework.stereotype.Component;

@Component
public class UserValidator {
    public void validateForCreation(User user) {
        if (user.getUsername() == null || user.getUsername().trim().isEmpty()) {
            throw new ValidationException("Username không được để trống");
        }
        if (user.getPassword() == null || user.getPassword().length() < 6) {
            throw new ValidationException("Password phải có ít nhất 6 ký tự");
        }
        if (user.getEmail() == null || !user.getEmail().contains("@")) {
            throw new ValidationException("Email không hợp lệ");
        }
    }
}

// 5. UserService (Refactored)
package com.example.service;

import com.example.model.User;
import com.example.repository.UserRepository;
import com.example.validator.UserValidator;
import com.example.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final UserValidator userValidator;

    public User createUser(User user) {
        log.info("Bắt đầu xử lý tạo mới user với username: {}", user.getUsername());
        
        // 1. Validation logic đã được tách ra ngoài
        userValidator.validateForCreation(user);

        // 2. Business logic
        if (userRepository.existsByUsername(user.getUsername())) {
            log.warn("Tạo user thất bại: Username '{}' đã tồn tại", user.getUsername());
            throw new BusinessException("Username đã tồn tại");
        }
        
        // 3. Save to database
        try {
            User savedUser = userRepository.save(user);
            log.info("Tạo user thành công với ID: {}", savedUser.getId());
            return savedUser;
        } catch (Exception e) {
            log.error("Lỗi không xác định khi lưu user '{}' vào database", user.getUsername(), e);
            throw e; // Ném ra cho GlobalExceptionHandler xử lý
        }
    }
}
