package com.gcdoit.easysso.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 审计日志实体
 *
 * @author EasySSO
 */
@Data
@Entity
@Table(name = "audit_log")
public class AuditLog {

    /**
     * 主键ID
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 操作人
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private SysUser user;

    /**
     * 操作类型
     */
    @Column(name = "action", nullable = false, length = 100)
    private String action;

    /**
     * 目标对象类型
     */
    @Column(name = "target_type", length = 100)
    private String targetType;

    /**
     * 目标对象ID
     */
    @Column(name = "target_id", length = 100)
    private String targetId;

    /**
     * 操作详情
     */
    @Column(name = "detail", columnDefinition = "TEXT")
    private String detail;

    /**
     * 来源IP
     */
    @Column(name = "ip_address", length = 50)
    private String ipAddress;

    /**
     * 操作时间
     */
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
