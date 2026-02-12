package com.gcdoit.easysso.controller.admin;

import com.gcdoit.easysso.dto.request.ClientCreateRequest;
import com.gcdoit.easysso.dto.request.ClientUpdateRequest;
import com.gcdoit.easysso.dto.response.ClientResponse;
import com.gcdoit.easysso.dto.response.PageResponse;
import com.gcdoit.easysso.service.ClientService;
import com.gcdoit.easysso.util.IpUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.beanvalidation.SpringValidatorAdapter;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * 管理后台 - 客户端管理控制器
 *
 * @author EasySSO
 */
@Slf4j
@Controller
@RequestMapping("/admin/clients")
@RequiredArgsConstructor
public class ClientAdminController {

    private final ClientService clientService;
    private final Validator validator;

    /**
     * 客户端列表页面
     */
    @GetMapping
    public String listClients(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Model model) {

        PageResponse<ClientResponse> pageResponse = clientService.listClients(page, size);

        model.addAttribute("clients", pageResponse);
        model.addAttribute("currentPage", page);

        return "admin/clients";
    }

    /**
     * 创建客户端表单页面
     */
    @GetMapping("/create")
    public String createClientForm(Model model) {
        model.addAttribute("client", new ClientCreateRequest());
        model.addAttribute("isEdit", false);
        return "admin/client-form";
    }

    /**
     * 处理创建客户端提交
     */
    @PostMapping
    public String createClient(
            @ModelAttribute("client") ClientCreateRequest request,
            @RequestParam(value = "redirectUrisText", required = false) String redirectUrisText,
            @RequestParam(value = "postLogoutRedirectUrisText", required = false) String postLogoutRedirectUrisText,
            Authentication authentication,
            HttpServletRequest httpRequest,
            RedirectAttributes redirectAttributes,
            Model model) {

        // 处理 textarea 字段：将换行分隔的 URL 转换为 Set
        if (redirectUrisText != null && !redirectUrisText.trim().isEmpty()) {
            request.setRedirectUris(Arrays.stream(redirectUrisText.split("\\r?\\n"))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.toSet()));
        }

        if (postLogoutRedirectUrisText != null && !postLogoutRedirectUrisText.trim().isEmpty()) {
            request.setPostLogoutRedirectUris(Arrays.stream(postLogoutRedirectUrisText.split("\\r?\\n"))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.toSet()));
        }

        // 手动验证（在设置完所有字段之后）
        SpringValidatorAdapter validatorAdapter = new SpringValidatorAdapter(validator);
        BindingResult bindingResult = new org.springframework.validation.BeanPropertyBindingResult(request, "client");
        validatorAdapter.validate(request, bindingResult);
        
        log.info("创建客户端请求：{}", request);
        if (bindingResult.hasErrors()) {
            log.error("创建客户端请求存在错误：{}", bindingResult.getAllErrors());
            model.addAttribute("isEdit", false);
            return "admin/client-form";
        }

        try {
            String operator = authentication.getName();
            String ipAddress = IpUtils.getClientIp(httpRequest);

            ClientResponse response = clientService.createClient(request, operator, ipAddress);

            // 创建成功后，显示 client_secret（这是唯一的机会）
            redirectAttributes.addFlashAttribute("successMessage",
                    "客户端创建成功！Client Secret: " + request.getClientSecret() + "（请妥善保存，后续无法查看）");
            redirectAttributes.addFlashAttribute("clientSecret", request.getClientSecret());

            return "redirect:/admin/clients";
        } catch (Exception e) {
            log.error("创建客户端失败", e);
            model.addAttribute("errorMessage", e.getMessage());
            model.addAttribute("isEdit", false);
            return "admin/client-form";
        }
    }

    /**
     * 编辑客户端表单页面
     */
    @GetMapping("/{id}/edit")
    public String editClientForm(@PathVariable String id, Model model) {
        ClientResponse clientResponse = clientService.getClientById(id);

        // 转换为 UpdateRequest 对象，确保表单绑定一致
        ClientUpdateRequest request = new ClientUpdateRequest();
        request.setClientName(clientResponse.getClientName());
        request.setRedirectUris(clientResponse.getRedirectUris());
        request.setPostLogoutRedirectUris(clientResponse.getPostLogoutRedirectUris());
        request.setScopes(clientResponse.getScopes());
        request.setAuthorizationGrantTypes(clientResponse.getAuthorizationGrantTypes());
        request.setRequireAuthorizationConsent(clientResponse.getRequireAuthorizationConsent());
        request.setAccessTokenTtlMinutes(clientResponse.getAccessTokenTtlMinutes());
        request.setRefreshTokenTtlDays(clientResponse.getRefreshTokenTtlDays());

        model.addAttribute("client", request);
        model.addAttribute("clientDatabaseId", clientResponse.getId());  // 数据库主键，用于表单 action
        model.addAttribute("clientId", clientResponse.getClientId());  // OAuth2 client_id，用于显示
        model.addAttribute("isEdit", true);

        return "admin/client-form";
    }

    /**
     * 处理更新客户端提交
     */
    @PostMapping("/{id}")
    public String updateClient(
            @PathVariable String id,
            @ModelAttribute("client") ClientUpdateRequest request,
            @RequestParam(value = "redirectUrisText", required = false) String redirectUrisText,
            @RequestParam(value = "postLogoutRedirectUrisText", required = false) String postLogoutRedirectUrisText,
            Authentication authentication,
            HttpServletRequest httpRequest,
            RedirectAttributes redirectAttributes,
            Model model) {

        // 处理 textarea 字段：将换行分隔的 URL 转换为 Set
        if (redirectUrisText != null && !redirectUrisText.trim().isEmpty()) {
            request.setRedirectUris(Arrays.stream(redirectUrisText.split("\\r?\\n"))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.toSet()));
        } else {
            request.setRedirectUris(new java.util.HashSet<>());
        }

        if (postLogoutRedirectUrisText != null && !postLogoutRedirectUrisText.trim().isEmpty()) {
            request.setPostLogoutRedirectUris(Arrays.stream(postLogoutRedirectUrisText.split("\\r?\\n"))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.toSet()));
        } else {
            request.setPostLogoutRedirectUris(new java.util.HashSet<>());
        }

        // 注意：scopes 和 authorizationGrantTypes 由 checkbox 提交
        // checkbox 未勾选时不会提交值，Spring MVC 会自动收集勾选的值到 Set
        // 如果没有任何勾选，request 中的 Set 会是空的（已在 DTO 中初始化）

        // 手动验证（在设置完所有字段之后）
        SpringValidatorAdapter validatorAdapter = new SpringValidatorAdapter(validator);
        BindingResult bindingResult = new org.springframework.validation.BeanPropertyBindingResult(request, "client");
        validatorAdapter.validate(request, bindingResult);
        
        if (bindingResult.hasErrors()) {
            // 验证失败，保留用户输入的数据
            ClientResponse existingClient = clientService.getClientById(id);
            model.addAttribute("client", request);
            model.addAttribute("clientDatabaseId", existingClient.getId());  // 数据库主键
            model.addAttribute("clientId", existingClient.getClientId());  // OAuth2 client_id
            model.addAttribute("isEdit", true);
            return "admin/client-form";
        }

        try {
            String operator = authentication.getName();
            String ipAddress = IpUtils.getClientIp(httpRequest);

            clientService.updateClient(id, request, operator, ipAddress);

            redirectAttributes.addFlashAttribute("successMessage", "客户端更新成功");
            return "redirect:/admin/clients";
        } catch (Exception e) {
            log.error("更新客户端失败", e);
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/clients/" + id + "/edit";
        }
    }

    /**
     * 删除客户端
     */
    @PostMapping("/{id}/delete")
    public String deleteClient(
            @PathVariable String id,
            Authentication authentication,
            HttpServletRequest httpRequest,
            RedirectAttributes redirectAttributes) {

        try {
            String operator = authentication.getName();
            String ipAddress = IpUtils.getClientIp(httpRequest);

            clientService.deleteClient(id, operator, ipAddress);

            redirectAttributes.addFlashAttribute("successMessage", "客户端删除成功");
        } catch (Exception e) {
            log.error("删除客户端失败", e);
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }

        return "redirect:/admin/clients";
    }
}
