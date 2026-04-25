package com.approval.controller;

import com.approval.dto.Result;
import com.approval.entity.FormField;
import com.approval.service.FormFieldService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/approval/form")
public class FormFieldController {

    private final FormFieldService formFieldService;

    public FormFieldController(FormFieldService formFieldService) {
        this.formFieldService = formFieldService;
    }

    @GetMapping("/fields/{templateId}")
    public Result<List<FormField>> getFieldsByTemplateId(@PathVariable Long templateId) {
        return formFieldService.getFieldsByTemplateId(templateId);
    }

    @GetMapping("/config/{templateId}")
    public Result<Map<String, Object>> getFormConfig(@PathVariable Long templateId) {
        return formFieldService.getFormConfig(templateId);
    }

    @PostMapping("/field")
    public Result<FormField> createField(@RequestBody FormField field) {
        return formFieldService.createField(field);
    }

    @PutMapping("/field")
    public Result<FormField> updateField(@RequestBody FormField field) {
        return formFieldService.updateField(field);
    }

    @DeleteMapping("/field/{id}")
    public Result<Boolean> deleteField(@PathVariable Long id) {
        return formFieldService.deleteField(id);
    }

    @PostMapping("/fields/batch/{templateId}")
    public Result<Boolean> batchSaveFields(
            @PathVariable Long templateId,
            @RequestBody List<FormField> fields) {
        return formFieldService.batchSaveFields(templateId, fields);
    }

    @PostMapping("/validate/{templateId}")
    public Result<Boolean> validateFormData(
            @PathVariable Long templateId,
            @RequestBody Map<String, Object> formData) {
        return formFieldService.validateFormData(templateId, formData);
    }
}
