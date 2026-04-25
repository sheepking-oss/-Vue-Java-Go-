package com.approval.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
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

    @Version
    private Integer version;

    private Long parentTaskId;

    private String addSignType;

    private Integer nodeStatus;

    public static final int TASK_STATUS_PENDING = 1;
    public static final int TASK_STATUS_PROCESSING = 2;
    public static final int TASK_STATUS_APPROVED = 3;
    public static final int TASK_STATUS_REJECTED = 4;
    public static final int TASK_STATUS_WITHDRAWN = 5;
    public static final int TASK_STATUS_TRANSFERRED = 6;
    public static final int TASK_STATUS_ADD_SIGN_BEFORE = 7;
    public static final int TASK_STATUS_ADD_SIGN_AFTER = 8;

    public static final int NODE_STATUS_NORMAL = 0;
    public static final int NODE_STATUS_ADD_SIGN_LOCKED = 1;
    public static final int NODE_STATUS_TRANSFER_LOCKED = 2;
    public static final int NODE_STATUS_APPROVE_LOCKED = 3;
}
