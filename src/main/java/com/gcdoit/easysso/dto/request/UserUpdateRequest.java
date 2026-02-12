package com.gcdoit.easysso.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.Set;

/**
 * 用户更新请求 DTO
 *
 * @author EasySSO
 */
@Data
public class UserUpdateRequest {

    @Email(message = "邮箱格式不正确")
    private String email;

    @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    @Size(max = 100, message = "显示名称不能超过 100 个字符")
    private String displayName;

    private Long departmentId;

    private Set<Long> roleIds;

    private Boolean enabled;
}
