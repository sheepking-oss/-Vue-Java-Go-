package com.approval.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

@Data
public class ProcessNodeDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long processId;

    private String name;

    private String type;

    private String code;

    private Integer sort;

    private Long parentId;

    private String approverType;

    private List<Long> approverIds;

    private List<String> approverNames;

    private List<ApprovalConditionDTO> conditions;

    private String conditionExpr;

    private String ccType;

    private List<Long> ccUserIds;

    private List<String> ccUserNames;

    private Map<String, Object> nodeConfig;

    private Integer status;

    private List<ProcessNodeDTO> children;

    public static class ApprovalConditionDTO implements Serializable {
        private static final long serialVersionUID = 1L;

        private Long id;
        private String name;
        private String field;
        private String operator;
        private String value;
        private String valueType;
        private String logicOp;
        private Long groupId;
        private String conditionExpr;
        private String targetNodeId;
        private String targetNodeName;
    }
}
