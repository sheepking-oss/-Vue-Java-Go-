package com.approval.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("approval_node")
public class ApprovalNode extends BaseEntity {

    private static final long serialVersionUID = 1L;

    private Long processId;

    private String name;

    private String type;

    private String code;

    private Integer sort;

    private Long parentId;

    private String approverType;

    private String approvers;

    private String conditionExpr;

    private String conditionConfig;

    private String ccType;

    private String ccUsers;

    private String nodeConfig;

    private Integer status;

    private String remark;
}
