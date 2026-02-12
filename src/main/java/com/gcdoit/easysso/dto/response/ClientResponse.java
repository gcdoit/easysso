package com.gcdoit.easysso.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Set;

/**
 * 客户端响应 DTO
 *
 * @author EasySSO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClientResponse {

    private String id;
    private String clientId;
    private String clientName;
    private Set<String> redirectUris;
    private Set<String> postLogoutRedirectUris;
    private Set<String> scopes;
    private Set<String> authorizationGrantTypes;
    private Boolean requireAuthorizationConsent;
    private Integer accessTokenTtlMinutes;
    private Integer refreshTokenTtlDays;
    private Instant clientIdIssuedAt;
}
