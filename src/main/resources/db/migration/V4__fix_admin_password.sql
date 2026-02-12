-- V4__fix_admin_password.sql
-- 修复默认管理员账户的密码哈希
-- 原因: V3 中的密码哈希不正确,导致无法使用 Admin@123456 登录

-- 更新 admin 用户的密码为正确的 BCrypt 哈希
-- 密码: Admin@123456
-- BCrypt 哈希: $2a$10$Zu6AhrNySYYacfatKYzQAe3v1SfFNmRjsXoIXehra9lnMDVsAbaHi
UPDATE sys_user 
SET 
    password = '$2a$10$Zu6AhrNySYYacfatKYzQAe3v1SfFNmRjsXoIXehra9lnMDVsAbaHi',
    password_changed_at = NOW(),
    updated_at = NOW()
WHERE username = 'admin';
