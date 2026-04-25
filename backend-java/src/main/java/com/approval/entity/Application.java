package com.approval.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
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

    @Version
    private Integer version;

    private String currentAssigneeIds;

    private String currentAssigneeNames;

    public static final int STATUS_DRAFT = 0;
    public static final int STATUS_PENDING = 1;
    public static final int STATUS_PROCESSING = 2;
    public static final int STATUS_APPROVED = 3;
    public static final int STATUS_REJECTED = 4;
    public static final int STATUS_WITHDRAWN = 5;
}
