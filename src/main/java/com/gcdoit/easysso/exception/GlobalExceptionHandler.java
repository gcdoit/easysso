package com.gcdoit.easysso.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * 全局异常处理器
 *
 * @author EasySSO
 */
@Slf4j
@ControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 常见的浏览器自动请求资源，不记录日志
     */
    private static final Set<String> IGNORED_RESOURCES = Set.of(
        "favicon.ico",
        ".well-known/appspecific/com.chrome.devtools.json",
        "robots.txt",
        "sitemap.xml",
        "apple-touch-icon.png",
        "apple-touch-icon-precomposed.png"
    );

    /**
     * 处理资源未找到异常（404）
     * 过滤掉浏览器自动请求的常见资源，避免日志噪音
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public String handleNoResourceFoundException(NoResourceFoundException ex, 
                                                   HttpServletRequest request,
                                                   Model model) {
        String requestPath = request.getRequestURI();
        
        // 检查是否是常见的浏览器请求，如果是则静默处理
        boolean isIgnoredResource = IGNORED_RESOURCES.stream()
                .anyMatch(resource -> requestPath.endsWith(resource) || requestPath.contains(resource));
        
        if (isIgnoredResource) {
            // 静默处理，不记录日志
            log.trace("忽略浏览器自动请求: {}", requestPath);
            model.addAttribute("statusCode", 404);
            model.addAttribute("errorCode", "NOT_FOUND");
            model.addAttribute("errorMessage", "资源未找到");
            return "error";
        }
        
        // 其他 404 错误记录日志
        log.warn("资源未找到: {}", requestPath);
        model.addAttribute("errorCode", "NOT_FOUND");
        model.addAttribute("errorMessage", "您访问的资源不存在");
        model.addAttribute("requestPath", requestPath);
        model.addAttribute("statusCode", 404);
        return "error";
    }

    /**
     * 处理业务异常
     */
    @ExceptionHandler(BusinessException.class)
    public String handleBusinessException(BusinessException ex, Model model, RedirectAttributes redirectAttributes) {
        log.warn("业务异常: code={}, message={}", ex.getErrorCode().getCode(), ex.getCustomMessage());
        
        // 如果是表单提交导致的错误，使用 redirect attributes
        redirectAttributes.addFlashAttribute("error", ex.getCustomMessage());
        
        // 返回错误页面
        model.addAttribute("errorCode", ex.getErrorCode().getCode());
        model.addAttribute("errorMessage", ex.getCustomMessage());
        return "error";
    }

    /**
     * 处理参数校验异常
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public String handleValidationException(MethodArgumentNotValidException ex, Model model) {
        log.warn("参数校验异常: {}", ex.getMessage());
        
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
        });
        
        model.addAttribute("errorCode", "VALIDATION_ERROR");
        model.addAttribute("errorMessage", "参数校验失败");
        model.addAttribute("validationErrors", errors);
        return "error";
    }

    /**
     * 处理访问拒绝异常
     */
    @ExceptionHandler(AccessDeniedException.class)
    public String handleAccessDeniedException(AccessDeniedException ex, Model model) {
        log.warn("访问被拒绝: {}", ex.getMessage());
        
        model.addAttribute("errorCode", "ACCESS_DENIED");
        model.addAttribute("errorMessage", "您没有权限访问此资源");
        model.addAttribute("statusCode", 403);
        return "error";
    }

    /**
     * 处理通用异常
     */
    @ExceptionHandler(Exception.class)
    public String handleException(Exception ex, Model model) {
        log.error("系统异常", ex);
        
        model.addAttribute("errorCode", "INTERNAL_SERVER_ERROR");
        model.addAttribute("errorMessage", "系统内部错误，请稍后重试");
        model.addAttribute("statusCode", 500);
        return "error";
    }
}
