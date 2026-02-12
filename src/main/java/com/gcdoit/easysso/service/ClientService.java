package com.gcdoit.easysso.service;

import com.gcdoit.easysso.dto.request.ClientCreateRequest;
import com.gcdoit.easysso.dto.request.ClientUpdateRequest;
import com.gcdoit.easysso.dto.response.ClientResponse;
import com.gcdoit.easysso.dto.response.PageResponse;
import com.gcdoit.easysso.exception.BusinessException;
import com.gcdoit.easysso.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings;
import org.springframework.security.oauth2.server.authorization.settings.TokenSettings;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 客户端管理服务
 *
 * @author EasySSO
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ClientService {

    private final RegisteredClientRepository clientRepository;
    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    /**
     * 分页查询客户端列表
     * 由于 JdbcRegisteredClientRepository 不提供分页查询，直接查询数据库表
     *
     * @param page 页码（从0开始）
     * @param size 每页大小
     * @return 分页结果
     */
    @Transactional(readOnly = true)
    public PageResponse<ClientResponse> listClients(int page, int size) {
        // 查询总数
        Long total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM oauth2_registered_client", Long.class);
        
        if (total == null) {
            total = 0L;
        }
        
        // 分页查询
        int offset = page * size;
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT id, client_id, client_name, client_id_issued_at FROM oauth2_registered_client " +
                        "ORDER BY client_id_issued_at DESC LIMIT ? OFFSET ?", size, offset);
        
        List<ClientResponse> content = rows.stream()
                .map(row -> {
                    String id = (String) row.get("id");
                    RegisteredClient client = clientRepository.findById(id);
                    return client != null ? convertToResponse(client) : null;
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        
        int totalPages = (int) Math.ceil((double) total / size);
        
        return PageResponse.<ClientResponse>builder()
                .content(content)
                .totalElements(total)
                .totalPages(totalPages)
                .currentPage(page)
                .pageSize(size)
                .build();
    }

    /**
     * 查询客户端详情
     *
     * @param id 客户端ID
     * @return 客户端详情
     */
    @Transactional(readOnly = true)
    public ClientResponse getClientById(String id) {
        RegisteredClient client = clientRepository.findById(id);
        if (client == null) {
            throw new BusinessException(ErrorCode.CLIENT_NOT_FOUND);
        }
        return convertToResponse(client);
    }

    /**
     * 注册新客户端
     *
     * @param request 创建请求
     * @return 客户端详情（包含 client_secret 明文）
     */
    @Transactional
    public ClientResponse createClient(ClientCreateRequest request, String operator, String ipAddress) {
        // 检查 Client ID 唯一性
        if (clientRepository.findByClientId(request.getClientId()) != null) {
            throw new BusinessException(ErrorCode.CLIENT_ID_ALREADY_EXISTS);
        }
        
        // 构建 RegisteredClient
        RegisteredClient.Builder builder = RegisteredClient.withId(UUID.randomUUID().toString())
                .clientId(request.getClientId())
                .clientSecret("{bcrypt}" + passwordEncoder.encode(request.getClientSecret()))
                .clientName(request.getClientName())
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST);
        
        // 添加授权类型
        for (String grantType : request.getAuthorizationGrantTypes()) {
            builder.authorizationGrantType(new AuthorizationGrantType(grantType));
        }
        
        // 添加回调地址
        for (String redirectUri : request.getRedirectUris()) {
            builder.redirectUri(redirectUri);
        }
        
        // 添加登出回调地址
        if (request.getPostLogoutRedirectUris() != null) {
            for (String postLogoutRedirectUri : request.getPostLogoutRedirectUris()) {
                builder.postLogoutRedirectUri(postLogoutRedirectUri);
            }
        }
        
        // 添加 scope
        for (String scope : request.getScopes()) {
            builder.scope(scope);
        }
        
        // 配置 Token 设置
        TokenSettings tokenSettings = TokenSettings.builder()
                .accessTokenTimeToLive(Duration.ofMinutes(request.getAccessTokenTtlMinutes()))
                .refreshTokenTimeToLive(Duration.ofDays(request.getRefreshTokenTtlDays()))
                .reuseRefreshTokens(false)
                .build();
        
        // 配置客户端设置
        ClientSettings clientSettings = ClientSettings.builder()
                .requireAuthorizationConsent(request.getRequireAuthorizationConsent())
                .build();
        
        RegisteredClient client = builder
                .tokenSettings(tokenSettings)
                .clientSettings(clientSettings)
                .clientIdIssuedAt(Instant.now())
                .build();
        
        clientRepository.save(client);
        
        // 记录审计日志
        auditService.log(operator, "CREATE_CLIENT", "Client", client.getId(),
                "创建客户端: " + client.getClientId(), ipAddress);
        
        log.info("客户端创建成功: id={}, clientId={}", client.getId(), client.getClientId());
        
        // 返回响应（注意：这是唯一可以获取明文 secret 的机会）
        ClientResponse response = convertToResponse(client);
        // 这里无法获取明文 secret，但已经在创建时显示给用户了
        return response;
    }

    /**
     * 更新客户端
     *
     * @param id      客户端ID
     * @param request 更新请求
     * @return 客户端详情
     */
    @Transactional
    public ClientResponse updateClient(String id, ClientUpdateRequest request, String operator, String ipAddress) {
        RegisteredClient existingClient = clientRepository.findById(id);
        if (existingClient == null) {
            throw new BusinessException(ErrorCode.CLIENT_NOT_FOUND);
        }
        
        StringBuilder changes = new StringBuilder();
        
        // 重新构建客户端 - 基于原始客户端创建新builder，然后选择性添加字段
        RegisteredClient.Builder builder = RegisteredClient.withId(existingClient.getId())
                .clientId(existingClient.getClientId())
                .clientSecret(existingClient.getClientSecret())
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST);
        
        /*// 添加原有的授权类型
        existingClient.getAuthorizationGrantTypes().forEach(builder::authorizationGrantType);
        
        // 添加原有的回调地址（除非被新值替换）
        if (request.getRedirectUris() == null) {
            existingClient.getRedirectUris().forEach(builder::redirectUri);
        }
        
        // 添加原有的登出回调地址（除非被新值替换）
        if (request.getPostLogoutRedirectUris() == null) {
            existingClient.getPostLogoutRedirectUris().forEach(builder::postLogoutRedirectUri);
        }
        
        // 添加原有的scope（除非被新值替换）
        if (request.getScopes() == null) {
            existingClient.getScopes().forEach(builder::scope);
        }*/
        
        // 更新客户端名称
        if (StringUtils.hasText(request.getClientName())) {
            builder.clientName(request.getClientName());
            changes.append("名称: ").append(request.getClientName()).append("; ");
        } else {
            builder.clientName(existingClient.getClientName());
        }
        
        // 更新回调地址
        if (request.getRedirectUris() != null) {
            for (String redirectUri : request.getRedirectUris()) {
                builder.redirectUri(redirectUri);
            }
            changes.append("回调地址已更新; ");
        }
        
        // 更新登出回调地址
        if (request.getPostLogoutRedirectUris() != null) {
            for (String postLogoutRedirectUri : request.getPostLogoutRedirectUris()) {
                builder.postLogoutRedirectUri(postLogoutRedirectUri);
            }
            changes.append("登出回调地址已更新; ");
        }
        
        // 更新 scope
        if (request.getScopes() != null) {
            for (String scope : request.getScopes()) {
                builder.scope(scope);
            }
            changes.append("Scope 已更新; ");
        }

        // 更新 授权类型
        if (request.getAuthorizationGrantTypes() != null) {
            for (String authorizationGrantType : request.getAuthorizationGrantTypes()) {
                builder.authorizationGrantType(new AuthorizationGrantType(authorizationGrantType));
            }
            changes.append("授权类型 已更新; ");
        }
        
        // 更新 Token 设置
        TokenSettings.Builder tokenSettingsBuilder = TokenSettings.withSettings(existingClient.getTokenSettings().getSettings());
        if (request.getAccessTokenTtlMinutes() != null) {
            tokenSettingsBuilder.accessTokenTimeToLive(Duration.ofMinutes(request.getAccessTokenTtlMinutes()));
            changes.append("Access Token 有效期: ").append(request.getAccessTokenTtlMinutes()).append("分钟; ");
        }
        if (request.getRefreshTokenTtlDays() != null) {
            tokenSettingsBuilder.refreshTokenTimeToLive(Duration.ofDays(request.getRefreshTokenTtlDays()));
            changes.append("Refresh Token 有效期: ").append(request.getRefreshTokenTtlDays()).append("天; ");
        }
        builder.tokenSettings(tokenSettingsBuilder.build());
        
        // 更新客户端设置
        ClientSettings.Builder clientSettingsBuilder = ClientSettings.withSettings(existingClient.getClientSettings().getSettings());
        if (request.getRequireAuthorizationConsent() != null) {
            clientSettingsBuilder.requireAuthorizationConsent(request.getRequireAuthorizationConsent());
            changes.append("需要用户同意: ").append(request.getRequireAuthorizationConsent()).append("; ");
        }
        builder.clientSettings(clientSettingsBuilder.build());
        
        RegisteredClient updatedClient = builder.build();
        clientRepository.save(updatedClient);
        
        // 记录审计日志
        if (changes.length() > 0) {
            auditService.log(operator, "UPDATE_CLIENT", "Client", updatedClient.getId(),
                    "更新客户端 " + updatedClient.getClientId() + ": " + changes.toString(), ipAddress);
        }
        
        log.info("客户端更新成功: id={}, clientId={}", updatedClient.getId(), updatedClient.getClientId());
        
        return convertToResponse(updatedClient);
    }

    /**
     * 删除客户端
     *
     * @param id 客户端ID
     */
    @Transactional
    public void deleteClient(String id, String operator, String ipAddress) {
        RegisteredClient client = clientRepository.findById(id);
        if (client == null) {
            throw new BusinessException(ErrorCode.CLIENT_NOT_FOUND);
        }
        
        String clientId = client.getClientId();
        
        // 直接删除数据库记录
        jdbcTemplate.update("DELETE FROM oauth2_registered_client WHERE id = ?", id);
        
        // 记录审计日志
        auditService.log(operator, "DELETE_CLIENT", "Client", id,
                "删除客户端: " + clientId, ipAddress);
        
        log.info("客户端删除成功: id={}, clientId={}", id, clientId);
    }

    /**
     * 统计客户端总数
     */
    @Transactional(readOnly = true)
    public long countTotalClients() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM oauth2_registered_client", Long.class);
        return count != null ? count : 0L;
    }

    /**
     * 转换为响应 DTO
     */
    private ClientResponse convertToResponse(RegisteredClient client) {
        return ClientResponse.builder()
                .id(client.getId())
                .clientId(client.getClientId())
                .clientName(client.getClientName())
                .redirectUris(client.getRedirectUris())
                .postLogoutRedirectUris(client.getPostLogoutRedirectUris())
                .scopes(client.getScopes())
                .authorizationGrantTypes(client.getAuthorizationGrantTypes().stream()
                        .map(AuthorizationGrantType::getValue)
                        .collect(Collectors.toSet()))
                .requireAuthorizationConsent(client.getClientSettings().isRequireAuthorizationConsent())
                .accessTokenTtlMinutes((int) client.getTokenSettings().getAccessTokenTimeToLive().toMinutes())
                .refreshTokenTtlDays((int) client.getTokenSettings().getRefreshTokenTimeToLive().toDays())
                .clientIdIssuedAt(client.getClientIdIssuedAt())
                .build();
    }
}
