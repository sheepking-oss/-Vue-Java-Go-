package com.approval.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("approval_process")
public class ApprovalProcess extends BaseEntity {

    private static final long serialVersionUID = 1L;

    private String name;

    private String code;

    private String description;

    private String processConfig;

    private Integer status;

    private Integer version;

    private String remark;
}
