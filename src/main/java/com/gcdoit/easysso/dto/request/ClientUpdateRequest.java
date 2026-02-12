package com.gcdoit.easysso.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.util.HashSet;
import java.util.Set;

/**
 * 客户端更新请求 DTO
 *
 * @author EasySSO
 */
@Data
public class ClientUpdateRequest {

    @NotBlank(message = "客户端名称不能为空")
    private String clientName;

    @NotEmpty(message = "回调地址不能为空")
    private Set<String> redirectUris;

    private Set<String> postLogoutRedirectUris;

    @NotEmpty(message = "Scope 不能为空")
    private Set<String> scopes = new HashSet<>();

    @NotEmpty(message = "授权类型不能为空")
    private Set<String> authorizationGrantTypes = new HashSet<>();

    @NotNull(message = "是否需要用户同意不能为空")
    private Boolean requireAuthorizationConsent;

    @Positive(message = "Access Token 有效期必须为正数")
    private Integer accessTokenTtlMinutes;

    @Positive(message = "Refresh Token 有效期必须为正数")
    private Integer refreshTokenTtlDays;
}
