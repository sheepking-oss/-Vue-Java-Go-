package com.approval.service;

import com.approval.dto.Result;
import com.approval.entity.ApprovalProcess;
import com.approval.entity.ApprovalTask;
import com.approval.entity.Application;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;
import java.util.Map;

public interface ApprovalProcessService extends IService<ApprovalProcess> {

    Result<Page<ApprovalProcess>> getProcessPage(int page, int size, String name, String code, Integer status);

    Result<ApprovalProcess> createProcess(ApprovalProcess process);

    Result<ApprovalProcess> updateProcess(ApprovalProcess process);

    Result<Boolean> deleteProcess(Long id);

    Result<ApprovalProcess> getProcessById(Long id);

    Result<Application> startProcess(Long templateId, Long userId, Map<String, Object> formData);

    Result<Boolean> approve(Long taskId, Long userId, String comment);

    Result<Boolean> reject(Long taskId, Long userId, String comment);

    Result<Boolean> transfer(Long taskId, Long fromUserId, Long toUserId, String comment);

    Result<Boolean> addSign(Long taskId, Long userId, Long signUserId, String comment);

    Result<Boolean> cc(Long applicationId, Long userId, List<Long> ccUserIds, String comment);

    Result<Boolean> urge(Long applicationId, Long userId, String comment);

    Result<Boolean> withdraw(Long applicationId, Long userId, String comment);

    Result<Map<String, Object>> getNodeStatus(Long applicationId, Long nodeId);

    Result<List<ApprovalTask>> getActiveTasksByNode(Long applicationId, Long nodeId);

    Result<Application> getApplicationDetail(Long applicationId);
}
