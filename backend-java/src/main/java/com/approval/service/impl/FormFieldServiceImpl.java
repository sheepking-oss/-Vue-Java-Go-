package com.approval.service.impl;

import com.alibaba.fastjson2.JSON;
import com.approval.dto.Result;
import com.approval.entity.FormField;
import com.approval.repository.FormFieldRepository;
import com.approval.service.FormFieldService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.*;

@Slf4j
@Service
public class FormFieldServiceImpl extends ServiceImpl<FormFieldRepository, FormField> implements FormFieldService {

    private static final Set<String> FIELD_TYPES = new HashSet<>(Arrays.asList(
            "input", "textarea", "number", "money", "date", "daterange",
            "radio", "checkbox", "select", "user", "department", "file", "image"
    ));

    @Override
    public Result<List<FormField>> getFieldsByTemplateId(Long templateId) {
        List<FormField> fields = baseMapper.findByTemplateId(templateId);
        return Result.success(fields);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<FormField> createField(FormField field) {
        if (!FIELD_TYPES.contains(field.getType())) {
            return Result.error("不支持的字段类型");
        }

        FormField existField = baseMapper.findByTemplateIdAndField(field.getTemplateId(), field.getField());
        if (existField != null) {
            return Result.error("字段名已存在");
        }

        if (field.getSort() == null) {
            long count = count(new LambdaQueryWrapper<FormField>()
                    .eq(FormField::getTemplateId, field.getTemplateId()));
            field.setSort((int) count);
        }

        if (field.getRequired() == null) {
            field.setRequired(false);
        }
        if (field.getHidden() == null) {
            field.setHidden(false);
        }
        if (field.getReadonly() == null) {
            field.setReadonly(false);
        }

        save(field);
        log.info("创建表单字段成功: id={}, field={}", field.getId(), field.getField());
        return Result.success("创建成功", field);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<FormField> updateField(FormField field) {
        FormField existField = getById(field.getId());
        if (existField == null) {
            return Result.error("字段不存在");
        }

        if (field.getType() != null && !FIELD_TYPES.contains(field.getType())) {
            return Result.error("不支持的字段类型");
        }

        updateById(field);
        log.info("更新表单字段成功: id={}", field.getId());
        return Result.success("更新成功", field);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Boolean> deleteField(Long id) {
        FormField field = getById(id);
        if (field == null) {
            return Result.error("字段不存在");
        }

        removeById(id);
        log.info("删除表单字段成功: id={}", id);
        return Result.success("删除成功", true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Boolean> batchSaveFields(Long templateId, List<FormField> fields) {
        if (CollectionUtils.isEmpty(fields)) {
            return Result.error("字段列表为空");
        }

        remove(new LambdaQueryWrapper<FormField>().eq(FormField::getTemplateId, templateId));

        for (int i = 0; i < fields.size(); i++) {
            FormField field = fields.get(i);
            field.setTemplateId(templateId);
            field.setId(null);
            if (field.getSort() == null) {
                field.setSort(i);
            }
            if (field.getRequired() == null) {
                field.setRequired(false);
            }
            if (field.getHidden() == null) {
                field.setHidden(false);
            }
            if (field.getReadonly() == null) {
                field.setReadonly(false);
            }
        }

        saveBatch(fields);
        log.info("批量保存表单字段成功: templateId={}, count={}", templateId, fields.size());
        return Result.success("保存成功", true);
    }

    @Override
    public Result<Boolean> validateFormData(Long templateId, Map<String, Object> formData) {
        List<FormField> fields = baseMapper.findByTemplateId(templateId);
        
        if (CollectionUtils.isEmpty(fields)) {
            return Result.success(true);
        }

        for (FormField field : fields) {
            if (Boolean.TRUE.equals(field.getHidden())) {
                continue;
            }

            String fieldName = field.getField();
            Object value = formData.get(fieldName);

            if (Boolean.TRUE.equals(field.getRequired())) {
                if (value == null) {
                    return Result.error(field.getLabel() + "不能为空");
                }
                if (value instanceof String && !StringUtils.hasText((String) value)) {
                    return Result.error(field.getLabel() + "不能为空");
                }
                if (value instanceof Collection && ((Collection<?>) value).isEmpty()) {
                    return Result.error(field.getLabel() + "不能为空");
                }
                if (value.getClass().isArray() && ((Object[]) value).length == 0) {
                    return Result.error(field.getLabel() + "不能为空");
                }
            }

            if (value != null) {
                String typeError = validateFieldType(field.getType(), value);
                if (typeError != null) {
                    return Result.error(field.getLabel() + typeError);
                }

                if (StringUtils.hasText(field.getRules())) {
                    try {
                        Map<String, Object> rules = JSON.parseObject(field.getRules());
                        String ruleError = validateFieldRules(value, rules);
                        if (ruleError != null) {
                            return Result.error(field.getLabel() + ruleError);
                        }
                    } catch (Exception e) {
                        log.warn("校验规则解析失败: {}", field.getRules());
                    }
                }
            }
        }

        return Result.success(true);
    }

    private String validateFieldType(String type, Object value) {
        String strValue = value.toString();
        
        switch (type) {
            case "number":
            case "money":
                try {
                    Double.parseDouble(strValue);
                } catch (NumberFormatException e) {
                    return "格式错误，应为数字类型";
                }
                break;
            case "date":
            case "daterange":
                if (strValue.trim().isEmpty()) {
                    return "格式错误，日期不能为空";
                }
                break;
            default:
                break;
        }
        return null;
    }

    private String validateFieldRules(Object value, Map<String, Object> rules) {
        String strValue = value.toString();

        if (rules.containsKey("minLength")) {
            int minLength = ((Number) rules.get("minLength")).intValue();
            if (strValue.length() < minLength) {
                return "长度不能小于" + minLength + "个字符";
            }
        }

        if (rules.containsKey("maxLength")) {
            int maxLength = ((Number) rules.get("maxLength")).intValue();
            if (strValue.length() > maxLength) {
                return "长度不能超过" + maxLength + "个字符";
            }
        }

        if (rules.containsKey("min")) {
            try {
                double min = ((Number) rules.get("min")).doubleValue();
                double numValue = Double.parseDouble(strValue);
                if (numValue < min) {
                    return "值不能小于" + min;
                }
            } catch (NumberFormatException e) {
                return "格式错误";
            }
        }

        if (rules.containsKey("max")) {
            try {
                double max = ((Number) rules.get("max")).doubleValue();
                double numValue = Double.parseDouble(strValue);
                if (numValue > max) {
                    return "值不能超过" + max;
                }
            } catch (NumberFormatException e) {
                return "格式错误";
            }
        }

        if (rules.containsKey("pattern")) {
            String pattern = rules.get("pattern").toString();
            if (!strValue.matches(pattern)) {
                String message = rules.containsKey("message") 
                    ? rules.get("message").toString() 
                    : "格式不正确";
                return message;
            }
        }

        return null;
    }

    @Override
    public Result<Map<String, Object>> getFormConfig(Long templateId) {
        List<FormField> fields = baseMapper.findByTemplateId(templateId);
        
        Map<String, Object> result = new HashMap<>();
        result.put("fields", fields);
        result.put("fieldTypes", FIELD_TYPES);
        
        return Result.success(result);
    }
}
