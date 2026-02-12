package com.gcdoit.easysso.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.util.Set;

/**
 * 用户创建请求 DTO
 *
 * @author EasySSO
 */
@Data
public class UserCreateRequest {

    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 50, message = "用户名长度必须在 3-50 个字符之间")
    @Pattern(regexp = "^[a-zA-Z0-9_-]+$", message = "用户名只能包含字母、数字、下划线和横线")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 8, max = 100, message = "密码长度必须在 8-100 个字符之间")
    @Pattern(
        regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,}$",
        message = "密码必须包含大小写字母、数字和特殊字符"
    )
    private String password;

    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    private String email;

    @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    @NotBlank(message = "显示名称不能为空")
    @Size(max = 100, message = "显示名称不能超过 100 个字符")
    private String displayName;

    @NotNull(message = "部门不能为空")
    private Long departmentId;

    @NotEmpty(message = "角色不能为空")
    @Size(min = 1, message = "至少选择一个角色")
    private Set<Long> roleIds;
}
