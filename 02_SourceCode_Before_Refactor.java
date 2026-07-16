package com.example.service;

import com.example.model.User;
import com.example.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    public User createUser(User user) {
        // Validation logic rải rác và gộp chung trong service (Vi phạm Single Responsibility Principle - SRP)
        if (user.getUsername() == null || user.getUsername().isEmpty()) {
            throw new RuntimeException("Username không được để trống"); // Ném Exception chung chung (Bad smell)
        }
        if (user.getPassword() == null || user.getPassword().length() < 6) {
            throw new RuntimeException("Password phải có ít nhất 6 ký tự");
        }
        if (user.getEmail() == null || !user.getEmail().contains("@")) {
            throw new RuntimeException("Email không hợp lệ");
        }

        // Business logic
        if (userRepository.existsByUsername(user.getUsername())) {
            throw new RuntimeException("Username đã tồn tại"); 
        }
        
        System.out.println("Bắt đầu tạo user: " + user.getUsername()); // Dùng System.out thay vì Logger (Technical Debt)

        try {
            User savedUser = userRepository.save(user);
            System.out.println("Tạo user thành công");
            return savedUser;
        } catch (Exception e) {
            System.out.println("Lỗi khi tạo user: " + e.getMessage());
            throw new RuntimeException("Lỗi server");
        }
    }
}
