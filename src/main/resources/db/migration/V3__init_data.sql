-- V3__init_data.sql
-- 插入初始数据

-- 1. 插入默认部门:总部
INSERT INTO sys_department (id, name, parent_id, sort_order) VALUES (1, '总部', NULL, 0);

-- 2. 插入默认角色
INSERT INTO sys_role (code, name, description) VALUES 
    ('ADMIN', '管理员', '系统管理员,拥有所有权限'),
    ('USER', '普通用户', '普通用户,基本访问权限');

-- 3. 插入默认管理员账户
-- 用户名: admin
-- 密码: Admin@123456 (BCrypt 加密, cost=10)
-- BCrypt 哈希: $2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z2W69IFC01H6EqFPSN7B3ODK
INSERT INTO sys_user (
    username, 
    password, 
    email, 
    display_name, 
    department_id, 
    enabled, 
    account_locked,
    password_changed_at
) VALUES (
    'admin',
    '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z2W69IFC01H6EqFPSN7B3ODK',
    'admin@gcdoit.com',
    '系统管理员',
    1,
    TRUE,
    FALSE,
    NOW()
);

-- 4. 为管理员分配 ADMIN 角色
INSERT INTO sys_user_role (user_id, role_id) 
SELECT u.id, r.id 
FROM sys_user u, sys_role r 
WHERE u.username = 'admin' AND r.code = 'ADMIN';

-- 5. 插入测试 OIDC 客户端
-- client_id: demo-client
-- client_secret: demo-secret (BCrypt 加密, 需要带 {bcrypt} 前缀)
-- BCrypt 哈希: $2a$10$TM0QTtTf4P.HrRuFq6vhGeTFlIrF3c6zZvVaI8.QL/3Y3G8FBPGnW
INSERT INTO oauth2_registered_client (
    id,
    client_id,
    client_id_issued_at,
    client_secret,
    client_name,
    client_authentication_methods,
    authorization_grant_types,
    redirect_uris,
    post_logout_redirect_uris,
    scopes,
    client_settings,
    token_settings
) VALUES (
    'demo-client-id',
    'demo-client',
    NOW(),
    '{bcrypt}$2a$10$TM0QTtTf4P.HrRuFq6vhGeTFlIrF3c6zZvVaI8.QL/3Y3G8FBPGnW',
    'Demo Client Application',
    'client_secret_basic',
    'authorization_code,refresh_token',
    'http://127.0.0.1:8080/login/oauth2/code/sso',
    'http://127.0.0.1:8080/',
    'openid,profile,email,roles,department',
    '{"@class":"java.util.Collections$UnmodifiableMap","settings.client.require-proof-key":{"@class":"java.lang.Boolean","value":false},"settings.client.require-authorization-consent":{"@class":"java.lang.Boolean","value":true}}',
    '{"@class":"java.util.Collections$UnmodifiableMap","settings.token.reuse-refresh-tokens":{"@class":"java.lang.Boolean","value":false},"settings.token.id-token-signature-algorithm":{"@class":"org.springframework.security.oauth2.jose.jws.SignatureAlgorithm","value":"RS256"},"settings.token.access-token-time-to-live":{"@class":"java.time.Duration","value":1800.000000000},"settings.token.refresh-token-time-to-live":{"@class":"java.time.Duration","value":604800.000000000}}'
);
