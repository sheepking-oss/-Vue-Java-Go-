package com.approval.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("approval_application")
public class Application extends BaseEntity {

    private static final long serialVersionUID = 1L;

    private String applicationNo;

    private String title;

    private Long templateId;

    private Long processId;

    private Long applicantId;

    private String applicantName;

    private Long applicantDeptId;

    private String formData;

    private Integer status;

    private Long currentNodeId;

    private String currentNodeName;

    private LocalDateTime submitTime;

    private LocalDateTime finishTime;

    private String remark;
}
