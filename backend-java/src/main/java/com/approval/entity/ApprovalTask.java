package com.approval.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("approval_task")
public class ApprovalTask extends BaseEntity {

    private static final long serialVersionUID = 1L;

    private Long applicationId;

    private String applicationNo;

    private Long nodeId;

    private String nodeName;

    private String nodeType;

    private Long assigneeId;

    private String assigneeName;

    private Integer status;

    private LocalDateTime assignTime;

    private LocalDateTime finishTime;

    private Integer urgeCount;

    private LocalDateTime lastUrgeTime;

    private String remark;
}
