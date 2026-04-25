package com.approval.service;

import com.approval.dto.Result;
import com.approval.entity.FormField;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;
import java.util.Map;

public interface FormFieldService extends IService<FormField> {

    Result<List<FormField>> getFieldsByTemplateId(Long templateId);

    Result<FormField> createField(FormField field);

    Result<FormField> updateField(FormField field);

    Result<Boolean> deleteField(Long id);

    Result<Boolean> batchSaveFields(Long templateId, List<FormField> fields);

    Result<Boolean> validateFormData(Long templateId, Map<String, Object> formData);

    Result<Map<String, Object>> getFormConfig(Long templateId);
}
