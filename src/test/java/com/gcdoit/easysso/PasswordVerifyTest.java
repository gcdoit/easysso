package com.gcdoit.easysso;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 密码哈希验证测试
 */
public class PasswordVerifyTest {

    @Test
    public void testPasswordMatch() {
        PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        
        // 数据库中的密码哈希
        String storedHash = "$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z2W69IFC01H6EqFPSN7B3ODK";
        
        // 用户输入的密码
        String inputPassword = "Admin@123456";
        
        // 验证密码
        boolean matches = passwordEncoder.matches(inputPassword, storedHash);
        
        System.out.println("===========================================");
        System.out.println("密码验证测试");
        System.out.println("===========================================");
        System.out.println("存储的哈希: " + storedHash);
        System.out.println("输入的密码: " + inputPassword);
        System.out.println("验证结果: " + (matches ? "✓ 匹配" : "✗ 不匹配"));
        System.out.println("===========================================");
        
        // 生成新的哈希用于比较
        String newHash = passwordEncoder.encode(inputPassword);
        System.out.println("新生成的哈希示例: " + newHash);
        System.out.println("新哈希验证: " + (passwordEncoder.matches(inputPassword, newHash) ? "✓ 匹配" : "✗ 不匹配"));
        System.out.println("===========================================");
    }
}
