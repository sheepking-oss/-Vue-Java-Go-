package com.approval.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("approval_history")
public class ApprovalHistory extends BaseEntity {

    private static final long serialVersionUID = 1L;

    private Long applicationId;

    private String applicationNo;

    private Long nodeId;

    private String nodeName;

    private String nodeType;

    private Long operatorId;

    private String operatorName;

    private String action;

    private String comment;

    private LocalDateTime operateTime;

    private String formData;

    private String remark;
}
