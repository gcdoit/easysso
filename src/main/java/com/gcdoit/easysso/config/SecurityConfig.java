package com.gcdoit.easysso.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.savedrequest.RequestCache;

/**
 * Web 安全配置
 * 处理登录页、管理页等普通请求的安全配置
 *
 * @author EasySSO
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * 默认安全过滤链（处理登录页、管理页等普通请求）
     * Order(2) 确保优先级低于授权服务器的 SecurityFilterChain
     */
    @Bean
    @Order(2)
    public SecurityFilterChain defaultSecurityFilterChain(HttpSecurity http) throws Exception {
        http
            // 配置授权规则
            .authorizeHttpRequests((authorize) -> authorize
                // 公开访问的路径
                .requestMatchers(
                    "/login",
                    "/logout-success",
                    "/css/**",
                    "/js/**",
                    "/img/**",
                    "/webjars/**",
                    "/error",
                    "/actuator/health",
                    "/favicon.ico"  // 添加 favicon.ico
                ).permitAll()
                // 管理后台需要 ADMIN 角色
                .requestMatchers("/admin/**").hasRole("ADMIN")
                // 其他所有请求都需要认证
                .anyRequest().authenticated()
            )
            // 配置表单登录
            .formLogin(form -> form
                .loginPage("/login")  // 自定义登录页
                .permitAll()
            )
            // 配置登出
            .logout(logout -> logout
                .logoutSuccessUrl("/logout-success")
                .permitAll()
            )
            // 配置 RequestCache，过滤掉浏览器自动请求
            .requestCache(cache -> cache
                .requestCache(smartRequestCache())
            );

        return http.build();
    }

    /**
     * 智能请求缓存：只缓存真正的用户请求，过滤掉浏览器自动请求
     */
    @Bean
    public RequestCache smartRequestCache() {
        HttpSessionRequestCache requestCache = new HttpSessionRequestCache() {
            @Override
            public void saveRequest(HttpServletRequest request, jakarta.servlet.http.HttpServletResponse response) {
                String requestURI = request.getRequestURI();
                
                // 过滤掉浏览器自动请求的资源
                if (shouldNotCache(requestURI)) {
                    return;  // 不保存这些请求
                }
                
                // 只保存真正的用户请求
                super.saveRequest(request, response);
            }
            
            private boolean shouldNotCache(String uri) {
                // Chrome DevTools 配置
                if (uri.contains(".well-known/appspecific")) {
                    return true;
                }
                // 常见的浏览器自动请求
                if (uri.endsWith("/favicon.ico") || 
                    uri.endsWith("/robots.txt") ||
                    uri.endsWith("/sitemap.xml") ||
                    uri.contains("/apple-touch-icon")) {
                    return true;
                }
                // 静态资源
                if (uri.matches(".+\\.(css|js|png|jpg|jpeg|gif|svg|woff|woff2|ttf|eot|ico|map)$")) {
                    return true;
                }
                return false;
            }
        };
        
        // 只缓存 GET 请求（默认行为）
        requestCache.setMatchingRequestParameterName(null);
        
        return requestCache;
    }

    /**
     * 密码编码器（BCrypt）
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
