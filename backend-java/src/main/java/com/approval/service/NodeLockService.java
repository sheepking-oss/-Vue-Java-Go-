package com.approval.service;

import com.approval.entity.ApprovalTask;

public interface NodeLockService {

    boolean tryLockForAddSign(ApprovalTask task);

    boolean tryLockForTransfer(ApprovalTask task);

    boolean tryLockForApprove(ApprovalTask task);

    void unlockNode(Long applicationId, Long nodeId);

    boolean isNodeLocked(Long applicationId, Long nodeId);

    String getLockStatusText(Integer nodeStatus);
}
