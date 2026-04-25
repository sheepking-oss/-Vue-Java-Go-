package com.approval.service.impl;

import com.approval.entity.ApprovalTask;
import com.approval.repository.ApprovalTaskRepository;
import com.approval.service.NodeLockService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class NodeLockServiceImpl implements NodeLockService {

    private final ApprovalTaskRepository approvalTaskRepository;

    public NodeLockServiceImpl(ApprovalTaskRepository approvalTaskRepository) {
        this.approvalTaskRepository = approvalTaskRepository;
    }

    @Override
    public boolean tryLockForAddSign(ApprovalTask task) {
        if (task == null || task.getId() == null) {
            return false;
        }

        if (task.getNodeStatus() != null && task.getNodeStatus() != ApprovalTask.NODE_STATUS_NORMAL) {
            log.warn("节点已被锁定，无法加签: taskId={}, nodeStatus={}", task.getId(), task.getNodeStatus());
            return false;
        }

        int lockedCount = approvalTaskRepository.countLockedNodes(task.getApplicationId(), task.getNodeId());
        if (lockedCount > 0) {
            log.warn("节点存在其他锁定的任务，无法加签: applicationId={}, nodeId={}, lockedCount={}",
                    task.getApplicationId(), task.getNodeId(), lockedCount);
            return false;
        }

        int affected = approvalTaskRepository.lockNodeStatus(
                task.getId(),
                ApprovalTask.NODE_STATUS_ADD_SIGN_LOCKED,
                task.getVersion() != null ? task.getVersion() : 0
        );

        if (affected > 0) {
            log.info("节点加签锁定成功: taskId={}, applicationId={}, nodeId={}",
                    task.getId(), task.getApplicationId(), task.getNodeId());
            return true;
        } else {
            log.warn("节点加签锁定失败，可能并发冲突: taskId={}, version={}", task.getId(), task.getVersion());
            return false;
        }
    }

    @Override
    public boolean tryLockForTransfer(ApprovalTask task) {
        if (task == null || task.getId() == null) {
            return false;
        }

        if (task.getNodeStatus() != null && task.getNodeStatus() != ApprovalTask.NODE_STATUS_NORMAL) {
            log.warn("节点已被锁定，无法转交: taskId={}, nodeStatus={}", task.getId(), task.getNodeStatus());
            return false;
        }

        int lockedCount = approvalTaskRepository.countLockedNodes(task.getApplicationId(), task.getNodeId());
        if (lockedCount > 0) {
            log.warn("节点存在其他锁定的任务，无法转交: applicationId={}, nodeId={}, lockedCount={}",
                    task.getApplicationId(), task.getNodeId(), lockedCount);
            return false;
        }

        int affected = approvalTaskRepository.lockNodeStatus(
                task.getId(),
                ApprovalTask.NODE_STATUS_TRANSFER_LOCKED,
                task.getVersion() != null ? task.getVersion() : 0
        );

        if (affected > 0) {
            log.info("节点转交锁定成功: taskId={}, applicationId={}, nodeId={}",
                    task.getId(), task.getApplicationId(), task.getNodeId());
            return true;
        } else {
            log.warn("节点转交锁定失败，可能并发冲突: taskId={}, version={}", task.getId(), task.getVersion());
            return false;
        }
    }

    @Override
    public boolean tryLockForApprove(ApprovalTask task) {
        if (task == null || task.getId() == null) {
            return false;
        }

        if (task.getNodeStatus() != null && task.getNodeStatus() != ApprovalTask.NODE_STATUS_NORMAL) {
            log.warn("节点已被锁定，无法审批: taskId={}, nodeStatus={}", task.getId(), task.getNodeStatus());
            return false;
        }

        int lockedCount = approvalTaskRepository.countLockedNodes(task.getApplicationId(), task.getNodeId());
        if (lockedCount > 0) {
            log.warn("节点存在其他锁定的任务，无法审批: applicationId={}, nodeId={}, lockedCount={}",
                    task.getApplicationId(), task.getNodeId(), lockedCount);
            return false;
        }

        int affected = approvalTaskRepository.lockNodeStatus(
                task.getId(),
                ApprovalTask.NODE_STATUS_APPROVE_LOCKED,
                task.getVersion() != null ? task.getVersion() : 0
        );

        if (affected > 0) {
            log.info("节点审批锁定成功: taskId={}, applicationId={}, nodeId={}",
                    task.getId(), task.getApplicationId(), task.getNodeId());
            return true;
        } else {
            log.warn("节点审批锁定失败，可能并发冲突: taskId={}, version={}", task.getId(), task.getVersion());
            return false;
        }
    }

    @Override
    public void unlockNode(Long applicationId, Long nodeId) {
        if (applicationId == null || nodeId == null) {
            return;
        }

        int affected = approvalTaskRepository.unlockAllNodes(applicationId, nodeId);
        log.info("解锁节点: applicationId={}, nodeId={}, affected={}", applicationId, nodeId, affected);
    }

    @Override
    public boolean isNodeLocked(Long applicationId, Long nodeId) {
        if (applicationId == null || nodeId == null) {
            return false;
        }

        int lockedCount = approvalTaskRepository.countLockedNodes(applicationId, nodeId);
        return lockedCount > 0;
    }

    @Override
    public String getLockStatusText(Integer nodeStatus) {
        if (nodeStatus == null) {
            return "未知";
        }
        switch (nodeStatus) {
            case ApprovalTask.NODE_STATUS_NORMAL:
                return "正常";
            case ApprovalTask.NODE_STATUS_ADD_SIGN_LOCKED:
                return "加签锁定";
            case ApprovalTask.NODE_STATUS_TRANSFER_LOCKED:
                return "转交锁定";
            case ApprovalTask.NODE_STATUS_APPROVE_LOCKED:
                return "审批锁定";
            default:
                return "未知(" + nodeStatus + ")";
        }
    }
}
