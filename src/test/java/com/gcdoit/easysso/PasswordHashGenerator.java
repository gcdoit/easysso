package com.gcdoit.easysso;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * 密码哈希生成工具
 */
public class PasswordHashGenerator {
    
    public static void main(String[] args) {
        BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder(10);
        
        String password = "Admin@123456";
        String hash = passwordEncoder.encode(password);
        
        System.out.println("===========================================");
        System.out.println("密码哈希生成工具");
        System.out.println("===========================================");
        System.out.println("明文密码: " + password);
        System.out.println("BCrypt 哈希 (cost=10):");
        System.out.println(hash);
        System.out.println("===========================================");
        System.out.println("验证: " + (passwordEncoder.matches(password, hash) ? "✓ 通过" : "✗ 失败"));
        System.out.println("===========================================");
    }
}
