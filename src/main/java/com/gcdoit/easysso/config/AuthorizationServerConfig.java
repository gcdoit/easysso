package com.gcdoit.easysso.config;

import com.gcdoit.easysso.entity.SysRole;
import com.gcdoit.easysso.repository.SysUserRepository;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.authorization.JdbcOAuth2AuthorizationConsentService;
import org.springframework.security.oauth2.server.authorization.JdbcOAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationConsentService;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.client.JdbcRegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.config.annotation.web.configuration.OAuth2AuthorizationServerConfiguration;
import org.springframework.security.oauth2.server.authorization.config.annotation.web.configurers.OAuth2AuthorizationServerConfigurer;
import org.springframework.security.oauth2.server.authorization.settings.AuthorizationServerSettings;
import org.springframework.security.oauth2.server.authorization.token.JwtEncodingContext;
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenCustomizer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.util.matcher.MediaTypeRequestMatcher;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * OIDC 授权服务器核心配置
 *
 * @author EasySSO
 */
@Slf4j
@Configuration
public class AuthorizationServerConfig {

    /**
     * 授权服务器安全过滤链（处理 OAuth2/OIDC 协议端点）
     * Order(1) 确保优先级高于默认的 SecurityFilterChain
     */
    @Bean
    @Order(1)
    public SecurityFilterChain authorizationServerSecurityFilterChain(HttpSecurity http) throws Exception {
        // 应用 OAuth2 授权服务器默认配置
        OAuth2AuthorizationServerConfigurer authorizationServerConfigurer =
                OAuth2AuthorizationServerConfigurer.authorizationServer();

        http
            // 使用授权服务器配置器的端点匹配器
            .securityMatcher(authorizationServerConfigurer.getEndpointsMatcher())
            .with(authorizationServerConfigurer, (authorizationServer) ->
                authorizationServer
                    // 启用 OIDC 支持（含 /userinfo, discovery 等端点）
                    .oidc(Customizer.withDefaults())
                    // 配置自定义同意页
                    .authorizationEndpoint(endpoint -> 
                        endpoint.consentPage("/oauth2/consent")
                    )
            )
            // 所有授权服务器端点都需要认证
            .authorizeHttpRequests((authorize) ->
                authorize.anyRequest().authenticated()
            )
            // 未认证的请求（HTML 类型）重定向到登录页
            .exceptionHandling((exceptions) -> exceptions
                .defaultAuthenticationEntryPointFor(
                    new LoginUrlAuthenticationEntryPoint("/login"),
                    new MediaTypeRequestMatcher(MediaType.TEXT_HTML)
                )
            );

        return http.build();
    }

    /**
     * 客户端注册仓库（从数据库加载，支持动态管理）
     * 使用默认配置即可，Spring Security 会自动处理序列化
     */
    @Bean
    public RegisteredClientRepository registeredClientRepository(JdbcTemplate jdbcTemplate) {
        return new JdbcRegisteredClientRepository(jdbcTemplate);
    }

    /**
     * 授权信息存储（持久化到数据库）
     */
    @Bean
    public OAuth2AuthorizationService authorizationService(
            JdbcTemplate jdbcTemplate, 
            RegisteredClientRepository registeredClientRepository) {
        return new JdbcOAuth2AuthorizationService(jdbcTemplate, registeredClientRepository);
    }

    /**
     * 授权同意记录存储（持久化到数据库）
     */
    @Bean
    public OAuth2AuthorizationConsentService authorizationConsentService(
            JdbcTemplate jdbcTemplate, 
            RegisteredClientRepository registeredClientRepository) {
        return new JdbcOAuth2AuthorizationConsentService(jdbcTemplate, registeredClientRepository);
    }

    /**
     * JWT 签名密钥源（RSA 密钥对）
     * 注意：开发环境使用动态生成的密钥对
     * 生产环境应从安全存储（如 Vault、HSM、环境变量）中加载预生成的密钥
     */
    @Bean
    public JWKSource<SecurityContext> jwkSource() {
        KeyPair keyPair = generateRsaKey();
        RSAPublicKey publicKey = (RSAPublicKey) keyPair.getPublic();
        RSAPrivateKey privateKey = (RSAPrivateKey) keyPair.getPrivate();
        
        RSAKey rsaKey = new RSAKey.Builder(publicKey)
                .privateKey(privateKey)
                .keyID(UUID.randomUUID().toString())
                .build();
        
        JWKSet jwkSet = new JWKSet(rsaKey);
        log.info("JWT 签名密钥已生成 (开发环境): kid={}", rsaKey.getKeyID());
        
        return new ImmutableJWKSet<>(jwkSet);
    }

    /**
     * 生成 RSA 密钥对（2048-bit）
     */
    private static KeyPair generateRsaKey() {
        KeyPair keyPair;
        try {
            KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA");
            keyPairGenerator.initialize(2048);
            keyPair = keyPairGenerator.generateKeyPair();
        } catch (Exception ex) {
            throw new IllegalStateException("无法生成 RSA 密钥对", ex);
        }
        return keyPair;
    }

    /**
     * JWT 解码器（用于验证 JWT）
     */
    @Bean
    public JwtDecoder jwtDecoder(JWKSource<SecurityContext> jwkSource) {
        return OAuth2AuthorizationServerConfiguration.jwtDecoder(jwkSource);
    }

    /**
     * 授权服务器设置（依赖 application.yml 中的 issuer 配置）
     */
    @Bean
    public AuthorizationServerSettings authorizationServerSettings() {
        return AuthorizationServerSettings.builder().build();
    }

    /**
     * 自定义 JWT Claims（向令牌中添加业务信息）
     * 对 ID Token 和 Access Token 生效
     */
    @Bean
    public OAuth2TokenCustomizer<JwtEncodingContext> jwtTokenCustomizer(SysUserRepository userRepository) {
        return context -> {
            // 仅对 ID Token 和 Access Token 添加自定义 claims
            if (context.getTokenType().getValue().equals("id_token") ||
                context.getTokenType().getValue().equals("access_token")) {
                
                String username = context.getPrincipal().getName();
                log.debug("为用户 {} 添加自定义 JWT Claims", username);
                
                userRepository.findByUsername(username).ifPresent(user -> {
                    // 添加显示名称
                    if (user.getDisplayName() != null) {
                        context.getClaims().claim("display_name", user.getDisplayName());
                    }
                    
                    // 添加角色列表
                    if (user.getRoles() != null && !user.getRoles().isEmpty()) {
                        context.getClaims().claim("roles", 
                            user.getRoles().stream()
                                .map(SysRole::getCode)
                                .collect(Collectors.toList())
                        );
                    }
                    
                    // 添加部门信息
                    if (user.getDepartment() != null) {
                        context.getClaims().claim("department", user.getDepartment().getName());
                    }
                });
            }
        };
    }
}
