package com.gcdoit.easysso.repository;

import com.gcdoit.easysso.entity.LoginAttempt;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 登录尝试记录仓储接口
 *
 * @author EasySSO
 */
@Repository
public interface LoginAttemptRepository extends JpaRepository<LoginAttempt, Long> {

    /**
     * 查询指定用户名的最近N条登录尝试记录
     *
     * @param username 用户名
     * @param pageable 分页参数
     * @return 登录尝试记录列表
     */
    List<LoginAttempt> findByUsernameOrderByAttemptTimeDesc(String username, Pageable pageable);

    /**
     * 查询指定用户名在指定时间之后的失败登录次数
     *
     * @param username 用户名
     * @param after 起始时间
     * @param success 是否成功
     * @return 失败登录次数
     */
    long countByUsernameAndAttemptTimeAfterAndSuccess(String username, LocalDateTime after, Boolean success);
}
