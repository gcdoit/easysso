package com.gcdoit.easysso.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.util.Set;

/**
 * 客户端创建请求 DTO
 *
 * @author EasySSO
 */
@Data
public class ClientCreateRequest {

    @NotBlank(message = "Client ID 不能为空")
    private String clientId;

    @NotBlank(message = "Client Secret 不能为空")
    private String clientSecret;

    @NotBlank(message = "客户端名称不能为空")
    private String clientName;

    @NotEmpty(message = "回调地址不能为空")
    private Set<String> redirectUris;

    private Set<String> postLogoutRedirectUris;

    @NotEmpty(message = "Scope 不能为空")
    private Set<String> scopes;

    @NotEmpty(message = "授权类型不能为空")
    private Set<String> authorizationGrantTypes;

    @NotNull(message = "是否需要用户同意不能为空")
    private Boolean requireAuthorizationConsent = true;

    @Positive(message = "Access Token 有效期必须为正数")
    private Integer accessTokenTtlMinutes = 30;

    @Positive(message = "Refresh Token 有效期必须为正数")
    private Integer refreshTokenTtlDays = 7;
}
