package com.gcdoit.easysso.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.oauth2.core.endpoint.OAuth2ParameterNames;
import org.springframework.security.oauth2.core.oidc.OidcScopes;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationConsent;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationConsentService;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.security.Principal;
import java.util.*;

/**
 * 登录和授权控制器
 * 处理登录页面、授权同意页面请求
 *
 * @author EasySSO
 */
@Slf4j
@Controller
@RequiredArgsConstructor
public class LoginController {

    private final RegisteredClientRepository registeredClientRepository;
    private final OAuth2AuthorizationConsentService authorizationConsentService;

    /**
     * 登录页面
     */
    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    /**
     * 登出成功页面
     */
    @GetMapping("/logout-success")
    public String logoutSuccessPage() {
        return "logout-success";
    }

    /**
     * 授权同意页面
     */
    @GetMapping("/oauth2/consent")
    public String consentPage(
            Principal principal,
            Model model,
            @RequestParam(OAuth2ParameterNames.CLIENT_ID) String clientId,
            @RequestParam(OAuth2ParameterNames.SCOPE) String scope,
            @RequestParam(OAuth2ParameterNames.STATE) String state) {
        
        log.debug("处理授权同意请求: clientId={}, scope={}, user={}", clientId, scope, principal.getName());

        // 查询客户端信息
        RegisteredClient registeredClient = registeredClientRepository.findByClientId(clientId);
        if (registeredClient == null) {
            log.error("客户端不存在: {}", clientId);
            return "error/404";
        }

        // 解析请求的 scopes
        Set<String> scopesToApprove = new HashSet<>(Arrays.asList(scope.split(" ")));
        
        // 查询已授权的 scopes
        Set<String> previouslyApprovedScopes = new HashSet<>();
        OAuth2AuthorizationConsent consent = authorizationConsentService.findById(
                registeredClient.getId(), principal.getName());
        if (consent != null) {
            previouslyApprovedScopes = consent.getScopes();
        }

        // 构建 scope 显示列表
        List<ScopeInfo> scopeInfoList = new ArrayList<>();
        for (String scopeName : scopesToApprove) {
            ScopeInfo info = new ScopeInfo();
            info.setScope(scopeName);
            info.setDisplayName(getScopeDisplayName(scopeName));
            info.setDescription(getScopeDescription(scopeName));
            info.setPreviouslyApproved(previouslyApprovedScopes.contains(scopeName));
            scopeInfoList.add(info);
        }

        // 传递数据到模板
        model.addAttribute("clientName", registeredClient.getClientName());
        model.addAttribute("clientId", clientId);
        model.addAttribute("state", state);
        model.addAttribute("scopes", scopeInfoList);
        model.addAttribute("principalName", principal.getName());

        return "consent";
    }

    /**
     * 获取 scope 的显示名称
     */
    private String getScopeDisplayName(String scope) {
        return switch (scope) {
            case OidcScopes.OPENID -> "基本身份信息";
            case OidcScopes.PROFILE -> "个人资料";
            case OidcScopes.EMAIL -> "邮箱地址";
            case OidcScopes.PHONE -> "手机号码";
            case "roles" -> "角色权限";
            case "department" -> "部门信息";
            default -> scope;
        };
    }

    /**
     * 获取 scope 的详细描述
     */
    private String getScopeDescription(String scope) {
        return switch (scope) {
            case OidcScopes.OPENID -> "访问您的唯一标识符";
            case OidcScopes.PROFILE -> "访问您的姓名、头像等基本信息";
            case OidcScopes.EMAIL -> "访问您的邮箱地址";
            case OidcScopes.PHONE -> "访问您的手机号码";
            case "roles" -> "访问您的角色和权限信息";
            case "department" -> "访问您的部门信息";
            default -> "访问" + scope + "相关信息";
        };
    }

    /**
     * Scope 信息内部类
     */
    public static class ScopeInfo {
        private String scope;
        private String displayName;
        private String description;
        private boolean previouslyApproved;

        public String getScope() {
            return scope;
        }

        public void setScope(String scope) {
            this.scope = scope;
        }

        public String getDisplayName() {
            return displayName;
        }

        public void setDisplayName(String displayName) {
            this.displayName = displayName;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }

        public boolean isPreviouslyApproved() {
            return previouslyApproved;
        }

        public void setPreviouslyApproved(boolean previouslyApproved) {
            this.previouslyApproved = previouslyApproved;
        }
    }
}
