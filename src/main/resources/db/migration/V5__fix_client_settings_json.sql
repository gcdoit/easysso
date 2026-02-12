-- V5__fix_client_settings_json.sql
-- 修复 OAuth2 客户端配置中的 JSON 格式
-- 问题: Boolean 类型使用了完整的类型信息 {"@class":"java.lang.Boolean","value":false}
--      导致 Spring Security 反序列化失败(不在白名单中)
-- 解决: 使用简单的 boolean 值 (false/true)

UPDATE oauth2_registered_client
SET 
    client_settings = '{"@class":"java.util.Collections$UnmodifiableMap","settings.client.require-proof-key":false,"settings.client.require-authorization-consent":true}',
    token_settings = '{"@class":"java.util.Collections$UnmodifiableMap","settings.token.reuse-refresh-tokens":false,"settings.token.id-token-signature-algorithm":"RS256","settings.token.access-token-time-to-live":["java.time.Duration",1800.000000000],"settings.token.refresh-token-time-to-live":["java.time.Duration",604800.000000000]}'
WHERE client_id = 'demo-client';
