package com.gcdoit.easysso.controller.admin;

import com.gcdoit.easysso.dto.response.AuditLogResponse;
import com.gcdoit.easysso.service.AuditService;
import com.gcdoit.easysso.service.ClientService;
import com.gcdoit.easysso.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

/**
 * 管理后台 - 仪表盘控制器
 *
 * @author EasySSO
 */
@Slf4j
@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class DashboardController {

    private final UserService userService;
    private final ClientService clientService;
    private final AuditService auditService;

    /**
     * 仪表盘首页
     */
    @GetMapping({"", "/", "/dashboard"})
    public String dashboard(Model model) {
        // 统计数据
        long totalUsers = userService.countTotalUsers();
        long totalClients = clientService.countTotalClients();
        long lockedUsers = userService.countLockedUsers();
        
        // 今日登录次数（暂时使用 0，后续可以从 login_attempt 表统计）
        long todayLogins = 0;
        
        // 最近 10 条审计日志
        List<AuditLogResponse> recentAuditLogs = auditService.getRecentAuditLogs(10);
        
        model.addAttribute("totalUsers", totalUsers);
        model.addAttribute("totalClients", totalClients);
        model.addAttribute("todayLogins", todayLogins);
        model.addAttribute("lockedUsers", lockedUsers);
        model.addAttribute("recentAuditLogs", recentAuditLogs);
        
        return "admin/dashboard";
    }
}
