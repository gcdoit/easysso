package com.gcdoit.easysso.service;

import com.gcdoit.easysso.dto.response.AuditLogResponse;
import com.gcdoit.easysso.dto.response.PageResponse;
import com.gcdoit.easysso.entity.AuditLog;
import com.gcdoit.easysso.entity.SysUser;
import com.gcdoit.easysso.repository.AuditLogRepository;
import com.gcdoit.easysso.repository.SysUserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 审计日志服务
 *
 * @author EasySSO
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final SysUserRepository userRepository;

    /**
     * 记录审计日志
     *
     * @param username   操作用户名
     * @param action     操作类型
     * @param targetType 目标类型
     * @param targetId   目标ID
     * @param detail     详情
     * @param ipAddress  IP地址
     */
    @Transactional
    public void log(String username, String action, String targetType, String targetId, String detail, String ipAddress) {
        try {
            AuditLog auditLog = new AuditLog();
            
            // 查找用户
            userRepository.findByUsername(username).ifPresent(auditLog::setUser);
            
            auditLog.setAction(action);
            auditLog.setTargetType(targetType);
            auditLog.setTargetId(targetId);
            auditLog.setDetail(detail);
            auditLog.setIpAddress(ipAddress);
            
            auditLogRepository.save(auditLog);
            
            log.debug("审计日志已记录: user={}, action={}, target={}:{}", username, action, targetType, targetId);
        } catch (Exception e) {
            // 审计日志记录失败不应该影响业务流程
            log.error("记录审计日志失败", e);
        }
    }

    /**
     * 分页查询审计日志
     *
     * @param page      页码（从0开始）
     * @param size      每页大小
     * @param action    操作类型（可选）
     * @param startTime 开始时间（可选）
     * @param endTime   结束时间（可选）
     * @return 分页结果
     */
    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponse> listAuditLogs(int page, int size, String action, 
                                                         LocalDateTime startTime, LocalDateTime endTime) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        
        Page<AuditLog> auditLogPage;
        
        // 根据条件查询
        if (StringUtils.hasText(action) && startTime != null && endTime != null) {
            auditLogPage = auditLogRepository.findByActionAndCreatedAtBetween(action, startTime, endTime, pageable);
        } else if (StringUtils.hasText(action)) {
            auditLogPage = auditLogRepository.findByAction(action, pageable);
        } else if (startTime != null && endTime != null) {
            auditLogPage = auditLogRepository.findByCreatedAtBetween(startTime, endTime, pageable);
        } else {
            auditLogPage = auditLogRepository.findAll(pageable);
        }
        
        List<AuditLogResponse> content = auditLogPage.getContent().stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
        
        return PageResponse.<AuditLogResponse>builder()
                .content(content)
                .totalElements(auditLogPage.getTotalElements())
                .totalPages(auditLogPage.getTotalPages())
                .currentPage(auditLogPage.getNumber())
                .pageSize(auditLogPage.getSize())
                .build();
    }

    /**
     * 获取最近的审计日志
     *
     * @param limit 数量限制
     * @return 审计日志列表
     */
    @Transactional(readOnly = true)
    public List<AuditLogResponse> getRecentAuditLogs(int limit) {
        Pageable pageable = PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "createdAt"));
        return auditLogRepository.findAll(pageable).getContent().stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    /**
     * 转换为响应 DTO
     */
    private AuditLogResponse convertToResponse(AuditLog auditLog) {
        return AuditLogResponse.builder()
                .id(auditLog.getId())
                .username(auditLog.getUser() != null ? auditLog.getUser().getUsername() : "系统")
                .action(auditLog.getAction())
                .targetType(auditLog.getTargetType())
                .targetId(auditLog.getTargetId())
                .detail(auditLog.getDetail())
                .ipAddress(auditLog.getIpAddress())
                .createdAt(auditLog.getCreatedAt())
                .build();
    }
}
