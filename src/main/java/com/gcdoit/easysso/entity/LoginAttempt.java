package com.gcdoit.easysso.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 登录尝试记录实体
 *
 * @author EasySSO
 */
@Data
@Entity
@Table(name = "login_attempt")
public class LoginAttempt {

    /**
     * 主键ID
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 尝试的用户名
     */
    @Column(name = "username", nullable = false, length = 50)
    private String username;

    /**
     * 来源IP
     */
    @Column(name = "ip_address", length = 50)
    private String ipAddress;

    /**
     * 是否成功
     */
    @Column(name = "success", nullable = false)
    private Boolean success;

    /**
     * 失败原因
     */
    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    /**
     * 尝试时间
     */
    @Column(name = "attempt_time", nullable = false)
    private LocalDateTime attemptTime;

    @PrePersist
    protected void onCreate() {
        if (attemptTime == null) {
            attemptTime = LocalDateTime.now();
        }
    }
}
