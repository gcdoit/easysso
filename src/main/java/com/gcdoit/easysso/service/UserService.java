package com.gcdoit.easysso.service;

import com.gcdoit.easysso.dto.request.UserCreateRequest;
import com.gcdoit.easysso.dto.request.UserUpdateRequest;
import com.gcdoit.easysso.dto.response.PageResponse;
import com.gcdoit.easysso.dto.response.UserResponse;
import com.gcdoit.easysso.entity.SysDepartment;
import com.gcdoit.easysso.entity.SysRole;
import com.gcdoit.easysso.entity.SysUser;
import com.gcdoit.easysso.exception.BusinessException;
import com.gcdoit.easysso.exception.ErrorCode;
import com.gcdoit.easysso.repository.SysDepartmentRepository;
import com.gcdoit.easysso.repository.SysRoleRepository;
import com.gcdoit.easysso.repository.SysUserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 用户管理服务
 *
 * @author EasySSO
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final SysUserRepository userRepository;
    private final SysRoleRepository roleRepository;
    private final SysDepartmentRepository departmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    /**
     * 分页查询用户列表
     *
     * @param page    页码（从0开始）
     * @param size    每页大小
     * @param keyword 关键词（用户名或显示名称）
     * @return 分页结果
     */
    @Transactional(readOnly = true)
    public PageResponse<UserResponse> listUsers(int page, int size, String keyword) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        
        Page<SysUser> userPage;
        
        if (StringUtils.hasText(keyword)) {
            // 使用 Specification 实现模糊查询
            Specification<SysUser> spec = (root, query, cb) -> cb.or(
                    cb.like(root.get("username"), "%" + keyword + "%"),
                    cb.like(root.get("displayName"), "%" + keyword + "%")
            );
            userPage = userRepository.findAll(spec, pageable);
        } else {
            userPage = userRepository.findAll(pageable);
        }
        
        List<UserResponse> content = userPage.getContent().stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
        
        return PageResponse.<UserResponse>builder()
                .content(content)
                .totalElements(userPage.getTotalElements())
                .totalPages(userPage.getTotalPages())
                .currentPage(userPage.getNumber())
                .pageSize(userPage.getSize())
                .build();
    }

    /**
     * 查询用户详情
     *
     * @param id 用户ID
     * @return 用户详情
     */
    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id) {
        SysUser user = userRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        return convertToResponse(user);
    }

    /**
     * 创建用户
     *
     * @param request 创建请求
     * @return 用户详情
     */
    @Transactional
    public UserResponse createUser(UserCreateRequest request, String operator, String ipAddress) {
        // 检查用户名唯一性
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new BusinessException(ErrorCode.USERNAME_ALREADY_EXISTS);
        }
        
        // 查询部门
        SysDepartment department = departmentRepository.findById(request.getDepartmentId())
                .orElseThrow(() -> new BusinessException(ErrorCode.DEPARTMENT_NOT_FOUND));
        
        // 查询角色
        Set<SysRole> roles = new HashSet<>();
        for (Long roleId : request.getRoleIds()) {
            SysRole role = roleRepository.findById(roleId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.ROLE_NOT_FOUND));
            roles.add(role);
        }
        
        // 创建用户
        SysUser user = new SysUser();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setDisplayName(request.getDisplayName());
        user.setDepartment(department);
        user.setRoles(roles);
        user.setEnabled(true);
        user.setAccountLocked(false);
        user.setFailedLoginAttempts(0);
        user.setPasswordChangedAt(LocalDateTime.now());
        
        SysUser savedUser = userRepository.save(user);
        
        // 记录审计日志
        auditService.log(operator, "CREATE_USER", "User", savedUser.getId().toString(),
                "创建用户: " + savedUser.getUsername(), ipAddress);
        
        log.info("用户创建成功: id={}, username={}", savedUser.getId(), savedUser.getUsername());
        
        return convertToResponse(savedUser);
    }

    /**
     * 更新用户
     *
     * @param id      用户ID
     * @param request 更新请求
     * @return 用户详情
     */
    @Transactional
    public UserResponse updateUser(Long id, UserUpdateRequest request, String operator, String ipAddress) {
        SysUser user = userRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        
        StringBuilder changes = new StringBuilder();
        
        // 更新邮箱
        if (StringUtils.hasText(request.getEmail()) && !request.getEmail().equals(user.getEmail())) {
            user.setEmail(request.getEmail());
            changes.append("邮箱: ").append(request.getEmail()).append("; ");
        }
        
        // 更新手机号
        if (StringUtils.hasText(request.getPhone()) && !request.getPhone().equals(user.getPhone())) {
            user.setPhone(request.getPhone());
            changes.append("手机: ").append(request.getPhone()).append("; ");
        }
        
        // 更新显示名称
        if (StringUtils.hasText(request.getDisplayName()) && !request.getDisplayName().equals(user.getDisplayName())) {
            user.setDisplayName(request.getDisplayName());
            changes.append("显示名称: ").append(request.getDisplayName()).append("; ");
        }
        
        // 更新部门
        if (request.getDepartmentId() != null && !request.getDepartmentId().equals(user.getDepartment().getId())) {
            SysDepartment department = departmentRepository.findById(request.getDepartmentId())
                    .orElseThrow(() -> new BusinessException(ErrorCode.DEPARTMENT_NOT_FOUND));
            user.setDepartment(department);
            changes.append("部门: ").append(department.getName()).append("; ");
        }
        
        // 更新角色
        if (request.getRoleIds() != null && !request.getRoleIds().isEmpty()) {
            Set<SysRole> roles = new HashSet<>();
            for (Long roleId : request.getRoleIds()) {
                SysRole role = roleRepository.findById(roleId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.ROLE_NOT_FOUND));
                roles.add(role);
            }
            user.setRoles(roles);
            changes.append("角色已更新; ");
        }
        
        // 更新启用状态
        if (request.getEnabled() != null && !request.getEnabled().equals(user.getEnabled())) {
            user.setEnabled(request.getEnabled());
            changes.append("状态: ").append(request.getEnabled() ? "启用" : "禁用").append("; ");
        }
        
        SysUser updatedUser = userRepository.save(user);
        
        // 记录审计日志
        if (changes.length() > 0) {
            auditService.log(operator, "UPDATE_USER", "User", updatedUser.getId().toString(),
                    "更新用户 " + updatedUser.getUsername() + ": " + changes.toString(), ipAddress);
        }
        
        log.info("用户更新成功: id={}, username={}", updatedUser.getId(), updatedUser.getUsername());
        
        return convertToResponse(updatedUser);
    }

    /**
     * 删除用户
     *
     * @param id 用户ID
     */
    @Transactional
    public void deleteUser(Long id, String operator, String ipAddress) {
        SysUser user = userRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        
        // 不允许删除 admin 用户
        if ("admin".equals(user.getUsername())) {
            throw new BusinessException(ErrorCode.CANNOT_DELETE_ADMIN);
        }
        
        String username = user.getUsername();
        userRepository.delete(user);
        
        // 记录审计日志
        auditService.log(operator, "DELETE_USER", "User", id.toString(),
                "删除用户: " + username, ipAddress);
        
        log.info("用户删除成功: id={}, username={}", id, username);
    }

    /**
     * 重置用户密码
     *
     * @param id          用户ID
     * @param newPassword 新密码
     */
    @Transactional
    public void resetPassword(Long id, String newPassword, String operator, String ipAddress) {
        SysUser user = userRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setPasswordChangedAt(LocalDateTime.now());
        userRepository.save(user);
        
        // 记录审计日志
        auditService.log(operator, "RESET_PASSWORD", "User", user.getId().toString(),
                "重置用户密码: " + user.getUsername(), ipAddress);
        
        log.info("用户密码重置成功: id={}, username={}", user.getId(), user.getUsername());
    }

    /**
     * 启用/禁用用户
     *
     * @param id      用户ID
     * @param enabled 是否启用
     */
    @Transactional
    public void toggleUserStatus(Long id, boolean enabled, String operator, String ipAddress) {
        SysUser user = userRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        
        user.setEnabled(enabled);
        userRepository.save(user);
        
        // 记录审计日志
        auditService.log(operator, enabled ? "ENABLE_USER" : "DISABLE_USER", "User", user.getId().toString(),
                (enabled ? "启用" : "禁用") + "用户: " + user.getUsername(), ipAddress);
        
        log.info("用户状态更新成功: id={}, username={}, enabled={}", user.getId(), user.getUsername(), enabled);
    }

    /**
     * 手动解锁用户
     *
     * @param id 用户ID
     */
    @Transactional
    public void unlockUser(Long id, String operator, String ipAddress) {
        SysUser user = userRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        
        user.setAccountLocked(false);
        user.setLockedUntil(null);
        user.setFailedLoginAttempts(0);
        userRepository.save(user);
        
        // 记录审计日志
        auditService.log(operator, "UNLOCK_USER", "User", user.getId().toString(),
                "解锁用户: " + user.getUsername(), ipAddress);
        
        log.info("用户解锁成功: id={}, username={}", user.getId(), user.getUsername());
    }

    /**
     * 统计用户总数
     */
    @Transactional(readOnly = true)
    public long countTotalUsers() {
        return userRepository.count();
    }

    /**
     * 统计当前锁定的账户数
     */
    @Transactional(readOnly = true)
    public long countLockedUsers() {
        // 使用 Specification 查询锁定的用户
        Specification<SysUser> spec = (root, query, cb) -> cb.equal(root.get("accountLocked"), true);
        return userRepository.count(spec);
    }

    /**
     * 转换为响应 DTO
     */
    private UserResponse convertToResponse(SysUser user) {
        List<UserResponse.RoleInfo> roleInfos = user.getRoles().stream()
                .map(role -> UserResponse.RoleInfo.builder()
                        .id(role.getId())
                        .code(role.getCode())
                        .name(role.getName())
                        .build())
                .collect(Collectors.toList());
        
        return UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .phone(user.getPhone())
                .displayName(user.getDisplayName())
                .departmentId(user.getDepartment() != null ? user.getDepartment().getId() : null)
                .departmentName(user.getDepartment() != null ? user.getDepartment().getName() : null)
                .roles(roleInfos)
                .enabled(user.getEnabled())
                .accountLocked(user.getAccountLocked())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }
}
