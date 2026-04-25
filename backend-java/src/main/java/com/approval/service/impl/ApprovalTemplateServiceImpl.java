package com.approval.service.impl;

import com.approval.dto.Result;
import com.approval.entity.ApprovalTemplate;
import com.approval.repository.ApprovalTemplateRepository;
import com.approval.service.ApprovalTemplateService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class ApprovalTemplateServiceImpl extends ServiceImpl<ApprovalTemplateRepository, ApprovalTemplate> implements ApprovalTemplateService {

    @Override
    public Result<Page<ApprovalTemplate>> getTemplatePage(int page, int size, String name, String code, String category, Integer status) {
        Page<ApprovalTemplate> pageParam = new Page<>(page, size);
        
        LambdaQueryWrapper<ApprovalTemplate> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(name), ApprovalTemplate::getName, name)
               .eq(StringUtils.hasText(code), ApprovalTemplate::getCode, code)
               .eq(StringUtils.hasText(category), ApprovalTemplate::getCategory, category)
               .eq(status != null, ApprovalTemplate::getStatus, status)
               .orderByAsc(ApprovalTemplate::getSort)
               .orderByDesc(ApprovalTemplate::getCreateTime);
        
        Page<ApprovalTemplate> result = page(pageParam, wrapper);
        return Result.success(result);
    }

    @Override
    public Result<List<ApprovalTemplate>> getEnabledTemplates() {
        List<ApprovalTemplate> templates = baseMapper.findAllEnabled();
        return Result.success(templates);
    }

    @Override
    public Result<List<ApprovalTemplate>> getTemplatesByCategory(String category) {
        List<ApprovalTemplate> templates = baseMapper.findByCategory(category);
        return Result.success(templates);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<ApprovalTemplate> createTemplate(ApprovalTemplate template) {
        ApprovalTemplate existTemplate = baseMapper.findByCode(template.getCode());
        if (existTemplate != null) {
            return Result.error("模板编码已存在");
        }
        
        template.setStatus(1);
        save(template);
        
        log.info("创建审批模板成功: id={}, name={}", template.getId(), template.getName());
        return Result.success("创建成功", template);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<ApprovalTemplate> updateTemplate(ApprovalTemplate template) {
        ApprovalTemplate existTemplate = getById(template.getId());
        if (existTemplate == null) {
            return Result.error("模板不存在");
        }
        
        if (StringUtils.hasText(template.getCode()) && !template.getCode().equals(existTemplate.getCode())) {
            ApprovalTemplate codeTemplate = baseMapper.findByCode(template.getCode());
            if (codeTemplate != null && !codeTemplate.getId().equals(template.getId())) {
                return Result.error("模板编码已存在");
            }
        }
        
        updateById(template);
        
        log.info("更新审批模板成功: id={}", template.getId());
        return Result.success("更新成功", template);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Boolean> deleteTemplate(Long id) {
        ApprovalTemplate template = getById(id);
        if (template == null) {
            return Result.error("模板不存在");
        }
        
        removeById(id);
        
        log.info("删除审批模板成功: id={}", id);
        return Result.success("删除成功", true);
    }

    @Override
    public Result<ApprovalTemplate> getTemplateById(Long id) {
        ApprovalTemplate template = getById(id);
        if (template == null) {
            return Result.error("模板不存在");
        }
        return Result.success(template);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Boolean> enableTemplate(Long id) {
        ApprovalTemplate template = getById(id);
        if (template == null) {
            return Result.error("模板不存在");
        }
        
        template.setStatus(1);
        updateById(template);
        
        log.info("启用审批模板成功: id={}", id);
        return Result.success("启用成功", true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Boolean> disableTemplate(Long id) {
        ApprovalTemplate template = getById(id);
        if (template == null) {
            return Result.error("模板不存在");
        }
        
        template.setStatus(0);
        updateById(template);
        
        log.info("禁用审批模板成功: id={}", id);
        return Result.success("禁用成功", true);
    }

    @Override
    public Result<Map<String, Object>> getTemplateDetail(Long id) {
        ApprovalTemplate template = getById(id);
        if (template == null) {
            return Result.error("模板不存在");
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("template", template);
        
        return Result.success(result);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Boolean> saveFormConfig(Long id, String formConfig) {
        ApprovalTemplate template = getById(id);
        if (template == null) {
            return Result.error("模板不存在");
        }
        
        template.setFormConfig(formConfig);
        updateById(template);
        
        log.info("保存表单配置成功: id={}", id);
        return Result.success("保存成功", true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Boolean> savePermissionConfig(Long id, String permissionConfig) {
        ApprovalTemplate template = getById(id);
        if (template == null) {
            return Result.error("模板不存在");
        }
        
        template.setPermissionConfig(permissionConfig);
        updateById(template);
        
        log.info("保存权限配置成功: id={}", id);
        return Result.success("保存成功", true);
    }
}
