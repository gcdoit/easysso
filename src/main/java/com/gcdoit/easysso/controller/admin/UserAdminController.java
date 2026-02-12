package com.gcdoit.easysso.controller.admin;

import com.gcdoit.easysso.dto.request.UserCreateRequest;
import com.gcdoit.easysso.dto.request.UserUpdateRequest;
import com.gcdoit.easysso.dto.response.PageResponse;
import com.gcdoit.easysso.dto.response.UserResponse;
import com.gcdoit.easysso.entity.SysDepartment;
import com.gcdoit.easysso.entity.SysRole;
import com.gcdoit.easysso.service.DepartmentService;
import com.gcdoit.easysso.service.UserService;
import com.gcdoit.easysso.repository.SysRoleRepository;
import com.gcdoit.easysso.util.IpUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * 管理后台 - 用户管理控制器
 *
 * @author EasySSO
 */
@Slf4j
@Controller
@RequestMapping("/admin/users")
@RequiredArgsConstructor
public class UserAdminController {

    private final UserService userService;
    private final DepartmentService departmentService;
    private final SysRoleRepository roleRepository;

    /**
     * 用户列表页面
     */
    @GetMapping
    public String listUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword,
            Model model) {

        PageResponse<UserResponse> pageResponse = userService.listUsers(page, size, keyword);

        model.addAttribute("users", pageResponse);
        model.addAttribute("keyword", keyword);
        model.addAttribute("currentPage", page);

        return "admin/users";
    }

    /**
     * 创建用户表单页面
     */
    @GetMapping("/create")
    public String createUserForm(Model model) {
        List<SysDepartment> departments = departmentService.listAllDepartments();
        List<SysRole> roles = roleRepository.findAll();

        model.addAttribute("departments", departments);
        model.addAttribute("roles", roles);
        model.addAttribute("user", new UserCreateRequest());
        model.addAttribute("isEdit", false);

        return "admin/user-form";
    }

    /**
     * 处理创建用户提交
     */
    @PostMapping
    public String createUser(
            @Valid @ModelAttribute("user") UserCreateRequest request,
            BindingResult bindingResult,
            Authentication authentication,
            HttpServletRequest httpRequest,
            RedirectAttributes redirectAttributes,
            Model model) {

        log.info("创建用户请求：{}", request);

        if (bindingResult.hasErrors()) {
            log.error("创建用户时存在错误：{}", bindingResult.getAllErrors());
            List<SysDepartment> departments = departmentService.listAllDepartments();
            List<SysRole> roles = roleRepository.findAll();
            model.addAttribute("departments", departments);
            model.addAttribute("roles", roles);
            model.addAttribute("isEdit", false);
            return "admin/user-form";
        }

        try {
            String operator = authentication.getName();
            String ipAddress = IpUtils.getClientIp(httpRequest);

            userService.createUser(request, operator, ipAddress);

            redirectAttributes.addFlashAttribute("successMessage", "用户创建成功");
            return "redirect:/admin/users";
        } catch (Exception e) {
            log.error("创建用户失败", e);
            model.addAttribute("errorMessage", e.getMessage());

            List<SysDepartment> departments = departmentService.listAllDepartments();
            List<SysRole> roles = roleRepository.findAll();
            model.addAttribute("departments", departments);
            model.addAttribute("roles", roles);
            model.addAttribute("isEdit", false);

            return "admin/user-form";
        }
    }

    /**
     * 编辑用户表单页面
     */
    @GetMapping("/{id}/edit")
    public String editUserForm(@PathVariable Long id, Model model) {
        UserResponse user = userService.getUserById(id);
        List<SysDepartment> departments = departmentService.listAllDepartments();
        List<SysRole> roles = roleRepository.findAll();

        model.addAttribute("user", user);
        model.addAttribute("departments", departments);
        model.addAttribute("roles", roles);
        model.addAttribute("isEdit", true);

        return "admin/user-form";
    }

    /**
     * 处理更新用户提交
     */
    @PostMapping("/{id}")
    public String updateUser(
            @PathVariable Long id,
            @Valid @ModelAttribute("user") UserUpdateRequest request,
            BindingResult bindingResult,
            Authentication authentication,
            HttpServletRequest httpRequest,
            RedirectAttributes redirectAttributes,
            Model model) {

        if (bindingResult.hasErrors()) {
            UserResponse user = userService.getUserById(id);
            List<SysDepartment> departments = departmentService.listAllDepartments();
            List<SysRole> roles = roleRepository.findAll();

            model.addAttribute("user", user);
            model.addAttribute("departments", departments);
            model.addAttribute("roles", roles);
            model.addAttribute("isEdit", true);

            return "admin/user-form";
        }

        try {
            String operator = authentication.getName();
            String ipAddress = IpUtils.getClientIp(httpRequest);

            userService.updateUser(id, request, operator, ipAddress);

            redirectAttributes.addFlashAttribute("successMessage", "用户更新成功");
            return "redirect:/admin/users";
        } catch (Exception e) {
            log.error("更新用户失败", e);
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/users/" + id + "/edit";
        }
    }

    /**
     * 删除用户
     */
    @PostMapping("/{id}/delete")
    public String deleteUser(
            @PathVariable Long id,
            Authentication authentication,
            HttpServletRequest httpRequest,
            RedirectAttributes redirectAttributes) {

        try {
            String operator = authentication.getName();
            String ipAddress = IpUtils.getClientIp(httpRequest);

            userService.deleteUser(id, operator, ipAddress);

            redirectAttributes.addFlashAttribute("successMessage", "用户删除成功");
        } catch (Exception e) {
            log.error("删除用户失败", e);
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }

        return "redirect:/admin/users";
    }

    /**
     * 启用/禁用用户
     */
    @PostMapping("/{id}/toggle-status")
    public String toggleUserStatus(
            @PathVariable Long id,
            @RequestParam boolean enabled,
            Authentication authentication,
            HttpServletRequest httpRequest,
            RedirectAttributes redirectAttributes) {

        try {
            String operator = authentication.getName();
            String ipAddress = IpUtils.getClientIp(httpRequest);

            userService.toggleUserStatus(id, enabled, operator, ipAddress);

            redirectAttributes.addFlashAttribute("successMessage",
                    enabled ? "用户已启用" : "用户已禁用");
        } catch (Exception e) {
            log.error("切换用户状态失败", e);
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }

        return "redirect:/admin/users";
    }

    /**
     * 解锁用户
     */
    @PostMapping("/{id}/unlock")
    public String unlockUser(
            @PathVariable Long id,
            Authentication authentication,
            HttpServletRequest httpRequest,
            RedirectAttributes redirectAttributes) {

        try {
            String operator = authentication.getName();
            String ipAddress = IpUtils.getClientIp(httpRequest);

            userService.unlockUser(id, operator, ipAddress);

            redirectAttributes.addFlashAttribute("successMessage", "用户已解锁");
        } catch (Exception e) {
            log.error("解锁用户失败", e);
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }

        return "redirect:/admin/users";
    }

    /**
     * 重置用户密码
     */
    @PostMapping("/{id}/reset-password")
    public String resetPassword(
            @PathVariable Long id,
            @RequestParam String newPassword,
            Authentication authentication,
            HttpServletRequest httpRequest,
            RedirectAttributes redirectAttributes) {

        try {
            String operator = authentication.getName();
            String ipAddress = IpUtils.getClientIp(httpRequest);

            userService.resetPassword(id, newPassword, operator, ipAddress);

            redirectAttributes.addFlashAttribute("successMessage", "密码重置成功");
        } catch (Exception e) {
            log.error("重置密码失败", e);
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }

        return "redirect:/admin/users";
    }
}
