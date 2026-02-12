package com.gcdoit.easysso.repository;

import com.gcdoit.easysso.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

/**
 * 审计日志仓储接口
 *
 * @author EasySSO
 */
@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    /**
     * 根据操作人ID查询审计日志(分页)
     *
     * @param userId 操作人ID
     * @param pageable 分页参数
     * @return 审计日志分页列表
     */
    Page<AuditLog> findByUserId(Long userId, Pageable pageable);

    /**
     * 根据时间范围查询审计日志(分页)
     *
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param pageable 分页参数
     * @return 审计日志分页列表
     */
    Page<AuditLog> findByCreatedAtBetween(LocalDateTime startTime, LocalDateTime endTime, Pageable pageable);

    /**
     * 根据操作类型查询审计日志(分页)
     *
     * @param action 操作类型
     * @param pageable 分页参数
     * @return 审计日志分页列表
     */
    Page<AuditLog> findByAction(String action, Pageable pageable);

    /**
     * 根据操作类型和时间范围查询审计日志(分页)
     *
     * @param action 操作类型
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param pageable 分页参数
     * @return 审计日志分页列表
     */
    Page<AuditLog> findByActionAndCreatedAtBetween(String action, LocalDateTime startTime, LocalDateTime endTime, Pageable pageable);
}
