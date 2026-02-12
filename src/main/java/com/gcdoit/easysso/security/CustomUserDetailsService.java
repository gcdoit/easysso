package com.gcdoit.easysso.security;

import com.gcdoit.easysso.entity.SysUser;
import com.gcdoit.easysso.repository.SysUserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.stream.Collectors;

/**
 * 自定义用户详情加载服务
 * 从数据库加载用户信息并处理账户锁定逻辑
 *
 * @author EasySSO
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final SysUserRepository userRepository;

    @Override
    @Transactional
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        log.debug("正在加载用户: {}", username);

        // 从数据库查询用户
        SysUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("用户不存在: " + username));

        // 检查账户锁定状态
        boolean accountLocked = checkAndUpdateLockStatus(user);

        // 转换角色为 Spring Security 的 GrantedAuthority
        Collection<GrantedAuthority> authorities = user.getRoles().stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.getCode()))
                .collect(Collectors.toList());

        log.debug("用户 {} 加载完成，角色: {}, 启用: {}, 锁定: {}", 
                username, authorities, user.getEnabled(), accountLocked);

        // 构建 Spring Security UserDetails
        return User.builder()
                .username(user.getUsername())
                .password(user.getPassword())
                .disabled(!user.getEnabled())
                .accountLocked(accountLocked)
                .accountExpired(false)
                .credentialsExpired(false)
                .authorities(authorities)
                .build();
    }

    /**
     * 检查并更新账户锁定状态
     * 如果锁定时间已过期，自动解锁账户
     *
     * @param user 用户对象
     * @return true-账户锁定, false-账户未锁定
     */
    private boolean checkAndUpdateLockStatus(SysUser user) {
        if (!user.getAccountLocked()) {
            return false;
        }

        // 检查锁定时间是否已过期
        LocalDateTime lockedUntil = user.getLockedUntil();
        if (lockedUntil != null && LocalDateTime.now().isAfter(lockedUntil)) {
            // 锁定时间已过期，自动解锁
            log.info("用户 {} 的锁定时间已过期，自动解锁", user.getUsername());
            user.setAccountLocked(false);
            user.setFailedLoginAttempts(0);
            user.setLockedUntil(null);
            userRepository.save(user);
            return false;
        }

        // 账户仍在锁定期内
        log.warn("用户 {} 账户已锁定，锁定至: {}", user.getUsername(), lockedUntil);
        return true;
    }
}
