package com.approval.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("approval_template")
public class ApprovalTemplate extends BaseEntity {

    private static final long serialVersionUID = 1L;

    private String name;

    private String code;

    private String icon;

    private String description;

    private String category;

    private Integer sort;

    private Integer status;

    private Long processId;

    private String formConfig;

    private String permissionConfig;

    private String remark;
}
