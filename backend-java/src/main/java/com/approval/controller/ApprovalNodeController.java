package com.approval.controller;

import com.approval.dto.ProcessNodeDTO;
import com.approval.dto.Result;
import com.approval.service.ApprovalNodeService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/approval/process/node")
public class ApprovalNodeController {

    private final ApprovalNodeService approvalNodeService;

    public ApprovalNodeController(ApprovalNodeService approvalNodeService) {
        this.approvalNodeService = approvalNodeService;
    }

    @GetMapping("/list/{processId}")
    public Result<List<ProcessNodeDTO>> getNodesByProcessId(@PathVariable Long processId) {
        return approvalNodeService.getNodesByProcessId(processId);
    }

    @GetMapping("/tree/{processId}")
    public Result<Map<String, Object>> getProcessTree(@PathVariable Long processId) {
        return approvalNodeService.getProcessTree(processId);
    }

    @GetMapping("/{id}")
    public Result<ProcessNodeDTO> getNodeById(@PathVariable Long id) {
        return approvalNodeService.getById(id) != null 
            ? Result.success(convertToDTO(approvalNodeService.getById(id))) 
            : Result.error("节点不存在");
    }

    @PostMapping
    public Result<ProcessNodeDTO> createNode(@RequestBody ProcessNodeDTO nodeDTO) {
        return approvalNodeService.createNode(nodeDTO);
    }

    @PutMapping
    public Result<ProcessNodeDTO> updateNode(@RequestBody ProcessNodeDTO nodeDTO) {
        return approvalNodeService.updateNode(nodeDTO);
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> deleteNode(@PathVariable Long id) {
        return approvalNodeService.deleteNode(id);
    }

    @PostMapping("/batch/{processId}")
    public Result<Boolean> batchSaveNodes(
            @PathVariable Long processId,
            @RequestBody List<ProcessNodeDTO> nodes) {
        return approvalNodeService.batchSaveNodes(processId, nodes);
    }

    @PostMapping("/evaluate/{nodeId}")
    public Result<Boolean> evaluateCondition(
            @PathVariable Long nodeId,
            @RequestBody Map<String, Object> formData) {
        return approvalNodeService.evaluateCondition(nodeId, formData);
    }

    @GetMapping("/approvers/{nodeId}")
    public Result<List<Long>> getApproverIds(
            @PathVariable Long nodeId,
            @RequestParam(required = false) Long applicantId) {
        return approvalNodeService.getApproverIds(nodeId, applicantId);
    }

    @GetMapping("/cc-users/{nodeId}")
    public Result<List<Long>> getCcUserIds(
            @PathVariable Long nodeId,
            @RequestParam(required = false) Long applicantId) {
        return approvalNodeService.getCcUserIds(nodeId, applicantId);
    }
}
