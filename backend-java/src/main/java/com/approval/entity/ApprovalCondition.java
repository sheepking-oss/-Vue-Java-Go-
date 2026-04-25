package com.approval.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("approval_condition")
public class ApprovalCondition extends BaseEntity {

    private static final long serialVersionUID = 1L;

    private Long nodeId;

    private Long processId;

    private String name;

    private Integer sort;

    private String field;

    private String operator;

    private String value;

    private String valueType;

    private String logicOp;

    private Long groupId;

    private String conditionExpr;

    private String targetNodeId;

    private String targetNodeName;

    private Integer status;

    private String remark;
}
