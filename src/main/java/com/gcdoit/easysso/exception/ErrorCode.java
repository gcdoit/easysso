package com.gcdoit.easysso.exception;

import lombok.Getter;

/**
 * 错误码枚举
 *
 * @author EasySSO
 */
@Getter
public enum ErrorCode {

    // 用户相关错误
    USER_NOT_FOUND("USER_NOT_FOUND", "用户不存在"),
    USERNAME_ALREADY_EXISTS("USERNAME_ALREADY_EXISTS", "用户名已存在"),
    INVALID_PASSWORD("INVALID_PASSWORD", "密码格式不正确"),
    CANNOT_DELETE_ADMIN("CANNOT_DELETE_ADMIN", "不能删除管理员账户"),
    USER_ALREADY_LOCKED("USER_ALREADY_LOCKED", "用户账户已被锁定"),

    // 客户端相关错误
    CLIENT_NOT_FOUND("CLIENT_NOT_FOUND", "客户端不存在"),
    CLIENT_ID_ALREADY_EXISTS("CLIENT_ID_ALREADY_EXISTS", "Client ID 已存在"),

    // 部门相关错误
    DEPARTMENT_NOT_FOUND("DEPARTMENT_NOT_FOUND", "部门不存在"),

    // 角色相关错误
    ROLE_NOT_FOUND("ROLE_NOT_FOUND", "角色不存在"),

    // 操作相关错误
    OPERATION_NOT_ALLOWED("OPERATION_NOT_ALLOWED", "不允许此操作"),
    INVALID_PARAMETER("INVALID_PARAMETER", "参数不合法"),

    // 系统错误
    INTERNAL_SERVER_ERROR("INTERNAL_SERVER_ERROR", "系统内部错误");

    private final String code;
    private final String message;

    ErrorCode(String code, String message) {
        this.code = code;
        this.message = message;
    }
}
