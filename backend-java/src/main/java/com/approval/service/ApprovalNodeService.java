package com.approval.service;

import com.approval.dto.ProcessNodeDTO;
import com.approval.dto.Result;
import com.approval.entity.ApprovalNode;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;
import java.util.Map;

public interface ApprovalNodeService extends IService<ApprovalNode> {

    Result<List<ProcessNodeDTO>> getNodesByProcessId(Long processId);

    Result<ProcessNodeDTO> createNode(ProcessNodeDTO nodeDTO);

    Result<ProcessNodeDTO> updateNode(ProcessNodeDTO nodeDTO);

    Result<Boolean> deleteNode(Long id);

    Result<Boolean> batchSaveNodes(Long processId, List<ProcessNodeDTO> nodes);

    Result<Long> getNextNodeId(Long processId, Long currentNodeId, Map<String, Object> formData);

    Result<Boolean> evaluateCondition(Long nodeId, Map<String, Object> formData);

    Result<Map<String, Object>> getProcessTree(Long processId);

    Result<List<Long>> getApproverIds(Long nodeId, Long applicantId);

    Result<List<Long>> getCcUserIds(Long nodeId, Long applicantId);
}
