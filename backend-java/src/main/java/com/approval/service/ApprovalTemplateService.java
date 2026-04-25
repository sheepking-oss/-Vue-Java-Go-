package com.approval.service;

import com.approval.dto.Result;
import com.approval.entity.ApprovalTemplate;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;
import java.util.Map;

public interface ApprovalTemplateService extends IService<ApprovalTemplate> {

    Result<Page<ApprovalTemplate>> getTemplatePage(int page, int size, String name, String code, String category, Integer status);

    Result<List<ApprovalTemplate>> getEnabledTemplates();

    Result<List<ApprovalTemplate>> getTemplatesByCategory(String category);

    Result<ApprovalTemplate> createTemplate(ApprovalTemplate template);

    Result<ApprovalTemplate> updateTemplate(ApprovalTemplate template);

    Result<Boolean> deleteTemplate(Long id);

    Result<ApprovalTemplate> getTemplateById(Long id);

    Result<Boolean> enableTemplate(Long id);

    Result<Boolean> disableTemplate(Long id);

    Result<Map<String, Object>> getTemplateDetail(Long id);

    Result<Boolean> saveFormConfig(Long id, String formConfig);

    Result<Boolean> savePermissionConfig(Long id, String permissionConfig);
}
