package com.gcdoit.easysso.controller.admin;

import com.gcdoit.easysso.dto.response.AuditLogResponse;
import com.gcdoit.easysso.dto.response.PageResponse;
import com.gcdoit.easysso.service.AuditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;

/**
 * 管理后台 - 审计日志控制器
 *
 * @author EasySSO
 */
@Slf4j
@Controller
@RequestMapping("/admin/audit-logs")
@RequiredArgsConstructor
public class AuditAdminController {

    private final AuditService auditService;

    /**
     * 审计日志列表页面
     */
    @GetMapping
    public String listAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime,
            Model model) {
        
        PageResponse<AuditLogResponse> pageResponse = auditService.listAuditLogs(
                page, size, action, startTime, endTime);
        
        model.addAttribute("auditLogs", pageResponse);
        model.addAttribute("currentPage", page);
        model.addAttribute("action", action);
        model.addAttribute("startTime", startTime);
        model.addAttribute("endTime", endTime);
        
        return "admin/audit-logs";
    }
}
