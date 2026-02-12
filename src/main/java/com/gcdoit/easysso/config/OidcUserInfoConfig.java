package com.gcdoit.easysso.config;

import com.gcdoit.easysso.entity.SysRole;
import com.gcdoit.easysso.repository.SysUserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.oidc.OidcScopes;
import org.springframework.security.oauth2.core.oidc.OidcUserInfo;
import org.springframework.security.oauth2.server.authorization.oidc.authentication.OidcUserInfoAuthenticationContext;

import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * OIDC UserInfo 端点自定义配置
 * 根据请求的 scope 动态返回用户信息
 *
 * @author EasySSO
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class OidcUserInfoConfig {

    private final SysUserRepository userRepository;

    /**
     * 自定义 UserInfo Mapper
     * 根据授权的 scope 返回相应的用户信息
     */
    @Bean
    public Function<OidcUserInfoAuthenticationContext, OidcUserInfo> userInfoMapper() {
        return context -> {
            // 获取用户名和授权的 scopes
            String username = context.getAuthorization().getPrincipalName();
            Set<String> scopes = context.getAccessToken().getScopes();
            
            log.debug("构建 UserInfo for 用户: {}, scopes: {}", username, scopes);

            // 构建 UserInfo Builder（subject 是必需的）
            OidcUserInfo.Builder builder = OidcUserInfo.builder()
                    .subject(username);

            // 从数据库查询用户完整信息
            userRepository.findByUsername(username).ifPresent(user -> {
                // profile scope: 返回用户基本信息
                if (scopes.contains(OidcScopes.PROFILE)) {
                    builder.preferredUsername(user.getUsername());
                    if (user.getDisplayName() != null) {
                        builder.claim("display_name", user.getDisplayName());
                        builder.name(user.getDisplayName());  // 标准 OIDC name claim
                    }
                }

                // email scope: 返回邮箱信息
                if (scopes.contains(OidcScopes.EMAIL)) {
                    if (user.getEmail() != null) {
                        builder.email(user.getEmail());
                        // 可以添加 email_verified claim
                        builder.emailVerified(true);
                    }
                }

                // phone scope: 返回手机号
                if (scopes.contains(OidcScopes.PHONE)) {
                    if (user.getPhone() != null) {
                        builder.phoneNumber(user.getPhone());
                        // 可以添加 phone_number_verified claim
                        builder.phoneNumberVerified(true);
                    }
                }

                // roles scope: 返回角色列表（自定义扩展）
                if (scopes.contains("roles")) {
                    if (user.getRoles() != null && !user.getRoles().isEmpty()) {
                        builder.claim("roles", 
                            user.getRoles().stream()
                                .map(SysRole::getCode)
                                .collect(Collectors.toList())
                        );
                    }
                }

                // department scope: 返回部门信息（自定义扩展）
                if (scopes.contains("department")) {
                    if (user.getDepartment() != null) {
                        builder.claim("department", user.getDepartment().getName());
                    }
                }
            });

            return builder.build();
        };
    }
}
