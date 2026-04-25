package com.approval.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("approval_form_field")
public class FormField extends BaseEntity {

    private static final long serialVersionUID = 1L;

    private Long templateId;

    private String field;

    private String label;

    private String type;

    private String placeholder;

    private String defaultValue;

    private String options;

    private String rules;

    private Integer sort;

    private Boolean required;

    private Boolean hidden;

    private Boolean readonly;

    private String config;

    private String remark;
}
