package com.approval.controller;

import com.approval.dto.PageResult;
import com.approval.dto.Result;
import com.approval.entity.ApprovalTemplate;
import com.approval.service.ApprovalTemplateService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/approval/template")
public class ApprovalTemplateController {

    private final ApprovalTemplateService approvalTemplateService;

    public ApprovalTemplateController(ApprovalTemplateService approvalTemplateService) {
        this.approvalTemplateService = approvalTemplateService;
    }

    @GetMapping("/list")
    public Result<PageResult<ApprovalTemplate>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String code,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Integer status) {
        
        Result<Page<ApprovalTemplate>> result = approvalTemplateService.getTemplatePage(page, size, name, code, category, status);
        if (result.getCode() == 200) {
            Page<ApprovalTemplate> templatePage = result.getData();
            PageResult<ApprovalTemplate> pageResult = new PageResult<>(
                templatePage.getRecords(),
                templatePage.getTotal(),
                templatePage.getSize(),
                templatePage.getCurrent()
            );
            return Result.success(pageResult);
        }
        return Result.error(result.getMessage());
    }

    @GetMapping("/enabled")
    public Result<List<ApprovalTemplate>> getEnabledTemplates() {
        return approvalTemplateService.getEnabledTemplates();
    }

    @GetMapping("/category/{category}")
    public Result<List<ApprovalTemplate>> getTemplatesByCategory(@PathVariable String category) {
        return approvalTemplateService.getTemplatesByCategory(category);
    }

    @GetMapping("/{id}")
    public Result<ApprovalTemplate> getById(@PathVariable Long id) {
        return approvalTemplateService.getTemplateById(id);
    }

    @GetMapping("/detail/{id}")
    public Result<Map<String, Object>> getDetail(@PathVariable Long id) {
        return approvalTemplateService.getTemplateDetail(id);
    }

    @PostMapping
    public Result<ApprovalTemplate> create(@RequestBody ApprovalTemplate template) {
        return approvalTemplateService.createTemplate(template);
    }

    @PutMapping
    public Result<ApprovalTemplate> update(@RequestBody ApprovalTemplate template) {
        return approvalTemplateService.updateTemplate(template);
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        return approvalTemplateService.deleteTemplate(id);
    }

    @PutMapping("/{id}/enable")
    public Result<Boolean> enable(@PathVariable Long id) {
        return approvalTemplateService.enableTemplate(id);
    }

    @PutMapping("/{id}/disable")
    public Result<Boolean> disable(@PathVariable Long id) {
        return approvalTemplateService.disableTemplate(id);
    }

    @PutMapping("/{id}/form-config")
    public Result<Boolean> saveFormConfig(@PathVariable Long id, @RequestBody Map<String, Object> params) {
        String formConfig = (String) params.get("formConfig");
        return approvalTemplateService.saveFormConfig(id, formConfig);
    }

    @PutMapping("/{id}/permission-config")
    public Result<Boolean> savePermissionConfig(@PathVariable Long id, @RequestBody Map<String, Object> params) {
        String permissionConfig = (String) params.get("permissionConfig");
        return approvalTemplateService.savePermissionConfig(id, permissionConfig);
    }
}
