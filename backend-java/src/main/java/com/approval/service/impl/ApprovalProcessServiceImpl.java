package com.approval.service.impl;

import com.alibaba.fastjson2.JSON;
import com.approval.dto.Result;
import com.approval.entity.*;
import com.approval.repository.*;
import com.approval.service.*;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ApprovalProcessServiceImpl extends ServiceImpl<ApprovalProcessRepository, ApprovalProcess> implements ApprovalProcessService {

    @Value("${notification.service.url:http://localhost:8081}")
    private String notificationServiceUrl;

    private final ApprovalProcessRepository approvalProcessRepository;
    private final ApplicationRepository applicationRepository;
    private final ApprovalTaskRepository approvalTaskRepository;
    private final ApprovalHistoryRepository approvalHistoryRepository;
    private final ApprovalTemplateService approvalTemplateService;
    private final UserService userService;
    private final NodeLockService nodeLockService;
    private final RestTemplate restTemplate;

    public ApprovalProcessServiceImpl(ApprovalProcessRepository approvalProcessRepository,
                                      ApplicationRepository applicationRepository,
                                      ApprovalTaskRepository approvalTaskRepository,
                                      ApprovalHistoryRepository approvalHistoryRepository,
                                      ApprovalTemplateService approvalTemplateService,
                                      UserService userService,
                                      NodeLockService nodeLockService,
                                      RestTemplate restTemplate) {
        this.approvalProcessRepository = approvalProcessRepository;
        this.applicationRepository = applicationRepository;
        this.approvalTaskRepository = approvalTaskRepository;
        this.approvalHistoryRepository = approvalHistoryRepository;
        this.approvalTemplateService = approvalTemplateService;
        this.userService = userService;
        this.nodeLockService = nodeLockService;
        this.restTemplate = restTemplate;
    }

    @Override
    public Result<Page<ApprovalProcess>> getProcessPage(int page, int size, String name, String code, Integer status) {
        Page<ApprovalProcess> pageParam = new Page<>(page, size);
        
        LambdaQueryWrapper<ApprovalProcess> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(name), ApprovalProcess::getName, name)
               .eq(StringUtils.hasText(code), ApprovalProcess::getCode, code)
               .eq(status != null, ApprovalProcess::getStatus, status)
               .orderByDesc(ApprovalProcess::getCreateTime);
        
        Page<ApprovalProcess> result = page(pageParam, wrapper);
        return Result.success(result);
    }

    @Override
    public Result<ApprovalProcess> createProcess(ApprovalProcess process) {
        ApprovalProcess existProcess = approvalProcessRepository.findByCode(process.getCode());
        if (existProcess != null) {
            return Result.error("流程编码已存在");
        }
        
        process.setStatus(1);
        process.setVersion(1);
        save(process);
        
        log.info("创建审批流程成功: id={}, name={}", process.getId(), process.getName());
        return Result.success("创建成功", process);
    }

    @Override
    public Result<ApprovalProcess> updateProcess(ApprovalProcess process) {
        ApprovalProcess existProcess = getById(process.getId());
        if (existProcess == null) {
            return Result.error("流程不存在");
        }
        
        updateById(process);
        log.info("更新审批流程成功: id={}", process.getId());
        return Result.success("更新成功", process);
    }

    @Override
    public Result<Boolean> deleteProcess(Long id) {
        ApprovalProcess process = getById(id);
        if (process == null) {
            return Result.error("流程不存在");
        }
        
        removeById(id);
        log.info("删除审批流程成功: id={}", id);
        return Result.success("删除成功", true);
    }

    @Override
    public Result<ApprovalProcess> getProcessById(Long id) {
        ApprovalProcess process = getById(id);
        if (process == null) {
            return Result.error("流程不存在");
        }
        return Result.success(process);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Application> startProcess(Long templateId, Long userId, Map<String, Object> formData) {
        ApprovalTemplate template = approvalTemplateService.getById(templateId);
        if (template == null) {
            return Result.error("模板不存在");
        }
        
        if (template.getStatus() != 1) {
            return Result.error("模板未启用");
        }

        User user = userService.getById(userId);
        if (user == null) {
            return Result.error("用户不存在");
        }

        String applicationNo = generateApplicationNo(template.getCode());
        
        Application application = new Application();
        application.setApplicationNo(applicationNo);
        application.setTitle(template.getName() + "申请");
        application.setTemplateId(templateId);
        application.setProcessId(template.getProcessId());
        application.setApplicantId(userId);
        application.setApplicantName(user.getName());
        application.setApplicantDeptId(user.getDepartmentId());
        application.setFormData(JSON.toJSONString(formData));
        application.setStatus(Application.STATUS_PENDING);
        application.setSubmitTime(LocalDateTime.now());
        application.setVersion(0);
        
        applicationRepository.insert(application);
        
        createInitialApprovalTasks(application);
        
        log.info("发起审批流程成功: applicationId={}, applicationNo={}", application.getId(), applicationNo);
        
        return Result.success("发起成功", application);
    }

    private String generateApplicationNo(String templateCode) {
        String dateStr = java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd"));
        String randomStr = String.format("%06d", new Random().nextInt(999999));
        return (templateCode != null ? templateCode.toUpperCase() : "AP") + dateStr + randomStr;
    }

    private void createInitialApprovalTasks(Application application) {
        log.info("创建初始审批任务: applicationId={}", application.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Boolean> approve(Long taskId, Long userId, String comment) {
        log.info("开始执行审批操作: taskId={}, userId={}", taskId, userId);

        ApprovalTask task = approvalTaskRepository.selectById(taskId);
        if (task == null) {
            log.error("任务不存在: taskId={}", taskId);
            return Result.error("任务不存在");
        }
        
        if (!task.getAssigneeId().equals(userId)) {
            log.error("不是您的审批任务: taskId={}, userId={}, assigneeId={}", 
                taskId, userId, task.getAssigneeId());
            return Result.error("不是您的审批任务");
        }
        
        if (task.getStatus() != ApprovalTask.TASK_STATUS_PENDING) {
            log.error("任务状态不正确: taskId={}, status={}", taskId, task.getStatus());
            return Result.error("任务状态不正确，当前状态=" + getTaskStatusText(task.getStatus()));
        }

        if (nodeLockService.isNodeLocked(task.getApplicationId(), task.getNodeId())) {
            log.warn("节点已被锁定，无法审批: taskId={}", taskId);
            return Result.error("节点正在被其他操作占用，请稍后重试");
        }

        boolean locked = nodeLockService.tryLockForApprove(task);
        if (!locked) {
            log.warn("获取审批锁失败，可能并发冲突: taskId={}", taskId);
            return Result.error("系统繁忙，请稍后重试");
        }

        try {
            task = approvalTaskRepository.selectById(taskId);
            task.setStatus(ApprovalTask.TASK_STATUS_APPROVED);
            task.setFinishTime(LocalDateTime.now());
            task.setRemark("审批通过");
            approvalTaskRepository.updateById(task);

            Application application = applicationRepository.findById(task.getApplicationId());
            if (application != null) {
                updateApplicationAssignees(application);
                
                ApprovalHistory history = createApprovalHistory(
                    application, task, userId, 
                    userService.getById(userId).getName(),
                    "approve", comment
                );
                approvalHistoryRepository.insert(history);
            }

            log.info("审批通过: taskId={}, userId={}", taskId, userId);
            return Result.success("审批通过", true);
        } finally {
            nodeLockService.unlockNode(task.getApplicationId(), task.getNodeId());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Boolean> reject(Long taskId, Long userId, String comment) {
        log.info("开始执行驳回操作: taskId={}, userId={}", taskId, userId);

        ApprovalTask task = approvalTaskRepository.selectById(taskId);
        if (task == null) {
            log.error("任务不存在: taskId={}", taskId);
            return Result.error("任务不存在");
        }
        
        if (!task.getAssigneeId().equals(userId)) {
            log.error("不是您的审批任务: taskId={}, userId={}, assigneeId={}", 
                taskId, userId, task.getAssigneeId());
            return Result.error("不是您的审批任务");
        }
        
        if (task.getStatus() != ApprovalTask.TASK_STATUS_PENDING) {
            log.error("任务状态不正确: taskId={}, status={}", taskId, task.getStatus());
            return Result.error("任务状态不正确，当前状态=" + getTaskStatusText(task.getStatus()));
        }

        if (nodeLockService.isNodeLocked(task.getApplicationId(), task.getNodeId())) {
            log.warn("节点已被锁定，无法驳回: taskId={}", taskId);
            return Result.error("节点正在被其他操作占用，请稍后重试");
        }

        boolean locked = nodeLockService.tryLockForApprove(task);
        if (!locked) {
            log.warn("获取驳回锁失败，可能并发冲突: taskId={}", taskId);
            return Result.error("系统繁忙，请稍后重试");
        }

        try {
            task = approvalTaskRepository.selectById(taskId);
            task.setStatus(ApprovalTask.TASK_STATUS_REJECTED);
            task.setFinishTime(LocalDateTime.now());
            task.setRemark("审批驳回: " + comment);
            approvalTaskRepository.updateById(task);

            Application application = applicationRepository.findById(task.getApplicationId());
            if (application != null) {
                application.setStatus(Application.STATUS_REJECTED);
                application.setCurrentNodeId(null);
                application.setCurrentNodeName(null);
                application.setCurrentAssigneeIds(null);
                application.setCurrentAssigneeNames(null);
                application.setFinishTime(LocalDateTime.now());
                applicationRepository.updateById(application);

                ApprovalHistory history = createApprovalHistory(
                    application, task, userId, 
                    userService.getById(userId).getName(),
                    "reject", comment
                );
                approvalHistoryRepository.insert(history);

                batchInvalidateTasks(application.getId(), "审批被驳回");
                notifyNotificationService(application.getId(), "reject");
            }

            log.info("审批驳回: taskId={}, userId={}", taskId, userId);
            return Result.success("审批驳回", true);
        } finally {
            nodeLockService.unlockNode(task.getApplicationId(), task.getNodeId());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Boolean> transfer(Long taskId, Long fromUserId, Long toUserId, String comment) {
        log.info("开始执行转交操作: taskId={}, from={}, to={}", taskId, fromUserId, toUserId);

        ApprovalTask task = approvalTaskRepository.selectById(taskId);
        if (task == null) {
            log.error("任务不存在: taskId={}", taskId);
            return Result.error("任务不存在");
        }
        
        if (!task.getAssigneeId().equals(fromUserId)) {
            log.error("不是您的审批任务: taskId={}, fromUserId={}, assigneeId={}", 
                taskId, fromUserId, task.getAssigneeId());
            return Result.error("不是您的审批任务");
        }
        
        if (task.getStatus() != ApprovalTask.TASK_STATUS_PENDING) {
            log.error("任务状态不正确: taskId={}, status={}", taskId, task.getStatus());
            return Result.error("任务状态不正确，当前状态=" + getTaskStatusText(task.getStatus()));
        }

        if (nodeLockService.isNodeLocked(task.getApplicationId(), task.getNodeId())) {
            log.warn("节点已被锁定，无法转交: taskId={}", taskId);
            return Result.error("节点正在被其他操作占用，请稍后重试");
        }

        boolean locked = nodeLockService.tryLockForTransfer(task);
        if (!locked) {
            log.warn("获取转交锁失败，可能并发冲突: taskId={}", taskId);
            return Result.error("系统繁忙，请稍后重试");
        }

        try {
            task = approvalTaskRepository.selectById(taskId);
            
            User fromUser = userService.getById(fromUserId);
            User toUser = userService.getById(toUserId);
            
            ApprovalTask newTask = new ApprovalTask();
            newTask.setApplicationId(task.getApplicationId());
            newTask.setApplicationNo(task.getApplicationNo());
            newTask.setNodeId(task.getNodeId());
            newTask.setNodeName(task.getNodeName());
            newTask.setNodeType(task.getNodeType());
            newTask.setAssigneeId(toUserId);
            newTask.setAssigneeName(toUser != null ? toUser.getName() : "");
            newTask.setStatus(ApprovalTask.TASK_STATUS_PENDING);
            newTask.setAssignTime(LocalDateTime.now());
            newTask.setRemark("转交自: " + (fromUser != null ? fromUser.getName() : "") + ", 原因: " + comment);
            newTask.setParentTaskId(task.getId());
            newTask.setNodeStatus(ApprovalTask.NODE_STATUS_NORMAL);
            approvalTaskRepository.insert(newTask);

            task.setStatus(ApprovalTask.TASK_STATUS_TRANSFERRED);
            task.setFinishTime(LocalDateTime.now());
            task.setRemark("已转交给: " + (toUser != null ? toUser.getName() : ""));
            approvalTaskRepository.updateById(task);

            Application application = applicationRepository.findById(task.getApplicationId());
            if (application != null) {
                updateApplicationAssignees(application);
                
                ApprovalHistory history = createApprovalHistory(
                    application, task, fromUserId, 
                    fromUser != null ? fromUser.getName() : "",
                    "transfer", comment
                );
                approvalHistoryRepository.insert(history);
            }

            log.info("转交审批任务成功: taskId={}, from={}, to={}", taskId, fromUserId, toUserId);
            return Result.success("转交成功", true);
        } finally {
            nodeLockService.unlockNode(task.getApplicationId(), task.getNodeId());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Boolean> addSign(Long taskId, Long userId, Long signUserId, String comment) {
        log.info("开始执行加签操作: taskId={}, from={}, signUser={}", taskId, userId, signUserId);

        ApprovalTask task = approvalTaskRepository.selectById(taskId);
        if (task == null) {
            log.error("任务不存在: taskId={}", taskId);
            return Result.error("任务不存在");
        }
        
        if (!task.getAssigneeId().equals(userId)) {
            log.error("不是您的审批任务: taskId={}, userId={}, assigneeId={}", 
                taskId, userId, task.getAssigneeId());
            return Result.error("不是您的审批任务");
        }
        
        if (task.getStatus() != ApprovalTask.TASK_STATUS_PENDING) {
            log.error("任务状态不正确: taskId={}, status={}", taskId, task.getStatus());
            return Result.error("任务状态不正确，当前状态=" + getTaskStatusText(task.getStatus()));
        }

        if (nodeLockService.isNodeLocked(task.getApplicationId(), task.getNodeId())) {
            log.warn("节点已被锁定，无法加签: taskId={}", taskId);
            return Result.error("节点正在被其他操作占用，请稍后重试");
        }

        boolean locked = nodeLockService.tryLockForAddSign(task);
        if (!locked) {
            log.warn("获取加签锁失败，可能并发冲突: taskId={}", taskId);
            return Result.error("系统繁忙，请稍后重试");
        }

        try {
            task = approvalTaskRepository.selectById(taskId);
            
            User currentUser = userService.getById(userId);
            User signUser = userService.getById(signUserId);
            
            ApprovalTask newTask = new ApprovalTask();
            newTask.setApplicationId(task.getApplicationId());
            newTask.setApplicationNo(task.getApplicationNo());
            newTask.setNodeId(task.getNodeId());
            newTask.setNodeName(task.getNodeName());
            newTask.setNodeType("add_sign");
            newTask.setAssigneeId(signUserId);
            newTask.setAssigneeName(signUser != null ? signUser.getName() : "");
            newTask.setStatus(ApprovalTask.TASK_STATUS_PENDING);
            newTask.setAssignTime(LocalDateTime.now());
            newTask.setRemark("加签自: " + (currentUser != null ? currentUser.getName() : "") + ", 原因: " + comment);
            newTask.setParentTaskId(task.getId());
            newTask.setAddSignType("before");
            newTask.setNodeStatus(ApprovalTask.NODE_STATUS_NORMAL);
            approvalTaskRepository.insert(newTask);

            task.setStatus(ApprovalTask.TASK_STATUS_ADD_SIGN_BEFORE);
            task.setRemark("等待加签人处理: " + (signUser != null ? signUser.getName() : ""));
            approvalTaskRepository.updateById(task);

            Application application = applicationRepository.findById(task.getApplicationId());
            if (application != null) {
                updateApplicationAssignees(application);
                
                ApprovalHistory history = createApprovalHistory(
                    application, task, userId, 
                    currentUser != null ? currentUser.getName() : "",
                    "add_sign", comment
                );
                approvalHistoryRepository.insert(history);
            }

            log.info("加签审批任务成功: taskId={}, from={}, signUser={}", taskId, userId, signUserId);
            return Result.success("加签成功", true);
        } finally {
            nodeLockService.unlockNode(task.getApplicationId(), task.getNodeId());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Boolean> cc(Long applicationId, Long userId, List<Long> ccUserIds, String comment) {
        Application application = applicationRepository.findById(applicationId);
        if (application == null) {
            return Result.error("申请单不存在");
        }

        User user = userService.getById(userId);
        
        for (Long ccUserId : ccUserIds) {
            User ccUser = userService.getById(ccUserId);
            
            ApprovalTask task = new ApprovalTask();
            task.setApplicationId(applicationId);
            task.setApplicationNo(application.getApplicationNo());
            task.setNodeId(application.getCurrentNodeId());
            task.setNodeName(application.getCurrentNodeName());
            task.setNodeType("cc");
            task.setAssigneeId(ccUserId);
            task.setAssigneeName(ccUser != null ? ccUser.getName() : "");
            task.setStatus(ApprovalTask.TASK_STATUS_PENDING);
            task.setAssignTime(LocalDateTime.now());
            task.setRemark("抄送人: " + (user != null ? user.getName() : "") + ", 评论: " + comment);
            task.setNodeStatus(ApprovalTask.NODE_STATUS_NORMAL);
            approvalTaskRepository.insert(task);
        }

        log.info("抄送成功: applicationId={}, ccUserIds={}", applicationId, ccUserIds);
        return Result.success("抄送成功", true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Boolean> urge(Long applicationId, Long userId, String comment) {
        Application application = applicationRepository.findById(applicationId);
        if (application == null) {
            return Result.error("申请单不存在");
        }

        if (!application.getApplicantId().equals(userId)) {
            return Result.error("只有发起人可以催办");
        }

        if (application.getStatus() != Application.STATUS_PENDING && application.getStatus() != Application.STATUS_PROCESSING) {
            return Result.error("当前状态不可催办");
        }

        List<ApprovalTask> tasks = approvalTaskRepository.findPendingTasksByApplicationId(applicationId);
        for (ApprovalTask task : tasks) {
            task.setUrgeCount(task.getUrgeCount() != null ? task.getUrgeCount() + 1 : 1);
            task.setLastUrgeTime(LocalDateTime.now());
            approvalTaskRepository.updateById(task);
        }

        User user = userService.getById(userId);
        ApprovalHistory history = new ApprovalHistory();
        history.setApplicationId(applicationId);
        history.setApplicationNo(application.getApplicationNo());
        history.setNodeId(application.getCurrentNodeId());
        history.setNodeName(application.getCurrentNodeName());
        history.setNodeType("urge");
        history.setOperatorId(userId);
        history.setOperatorName(user != null ? user.getName() : "");
        history.setAction("urge");
        history.setComment(comment);
        history.setOperateTime(LocalDateTime.now());
        approvalHistoryRepository.insert(history);

        log.info("催办成功: applicationId={}, userId={}", applicationId, userId);
        return Result.success("催办成功", true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Boolean> withdraw(Long applicationId, Long userId, String comment) {
        log.info("开始执行撤回流程: applicationId={}, userId={}", applicationId, userId);

        Application application = applicationRepository.findById(applicationId);
        if (application == null) {
            log.error("申请单不存在: applicationId={}", applicationId);
            return Result.error("申请单不存在");
        }

        if (!application.getApplicantId().equals(userId)) {
            log.error("不是发起人，无法撤回: applicationId={}, userId={}, applicantId={}", 
                applicationId, userId, application.getApplicantId());
            return Result.error("只有发起人可以撤回");
        }

        if (application.getStatus() != Application.STATUS_PENDING && application.getStatus() != Application.STATUS_PROCESSING) {
            log.error("当前状态不可撤回: applicationId={}, status={}", applicationId, application.getStatus());
            return Result.error("当前状态不可撤回，状态=" + getStatusText(application.getStatus()));
        }

        if (application.getCurrentNodeId() != null) {
            int lockedCount = approvalTaskRepository.countLockedNodes(applicationId, application.getCurrentNodeId());
            if (lockedCount > 0) {
                log.warn("节点已被锁定，无法撤回: applicationId={}", applicationId);
                return Result.error("节点正在被其他操作占用，请稍后重试");
            }
        }

        ApprovalTemplate template = approvalTemplateService.getById(application.getTemplateId());
        if (template != null && StringUtils.hasText(template.getPermissionConfig())) {
            try {
                Map<String, Object> permissionConfig = JSON.parseObject(template.getPermissionConfig());
                Boolean allowWithdraw = (Boolean) permissionConfig.get("allowWithdraw");
                if (allowWithdraw != null && !allowWithdraw) {
                    log.error("模板配置不允许撤回: applicationId={}", applicationId);
                    return Result.error("该审批模板不允许撤回");
                }

                Number withdrawDeadline = (Number) permissionConfig.get("withdrawDeadline");
                if (withdrawDeadline != null && application.getSubmitTime() != null) {
                    LocalDateTime deadline = application.getSubmitTime().plusHours(withdrawDeadline.longValue());
                    if (LocalDateTime.now().isAfter(deadline)) {
                        log.error("超过撤回时限: applicationId={}, deadline={}", applicationId, deadline);
                        return Result.error("已超过撤回时限（" + withdrawDeadline + "小时内可撤回）");
                    }
                }
            } catch (Exception e) {
                log.warn("解析权限配置失败: {}", e.getMessage());
            }
        }

        application.setStatus(Application.STATUS_WITHDRAWN);
        application.setCurrentNodeId(null);
        application.setCurrentNodeName(null);
        application.setCurrentAssigneeIds(null);
        application.setCurrentAssigneeNames(null);
        application.setFinishTime(LocalDateTime.now());
        applicationRepository.updateById(application);
        log.info("更新申请单状态为已撤回: applicationId={}", applicationId);

        int invalidatedCount = batchInvalidateTasks(applicationId, "流程已撤回");
        log.info("批量失效待办任务: applicationId={}, count={}", applicationId, invalidatedCount);

        User user = userService.getById(userId);
        ApprovalHistory history = new ApprovalHistory();
        history.setApplicationId(applicationId);
        history.setApplicationNo(application.getApplicationNo());
        history.setNodeId(application.getCurrentNodeId());
        history.setNodeName(application.getCurrentNodeName());
        history.setNodeType("withdraw");
        history.setOperatorId(userId);
        history.setOperatorName(user != null ? user.getName() : "");
        history.setAction("withdraw");
        history.setComment(comment != null ? comment : "发起人撤回申请");
        history.setOperateTime(LocalDateTime.now());
        approvalHistoryRepository.insert(history);
        log.info("记录撤回历史: applicationId={}", applicationId);

        try {
            notifyNotificationService(applicationId, "withdraw");
            log.info("通知通知服务失效相关通知: applicationId={}", applicationId);
        } catch (Exception e) {
            log.error("通知服务调用失败，但不影响撤回核心逻辑: {}", e.getMessage());
        }

        log.info("撤回流程完成: applicationId={}, userId={}", applicationId, userId);
        return Result.success("撤回成功", true);
    }

    private int batchInvalidateTasks(Long applicationId, String remark) {
        List<ApprovalTask> tasks = approvalTaskRepository.findPendingTasksByApplicationId(applicationId);
        if (CollectionUtils.isEmpty(tasks)) {
            return 0;
        }

        for (ApprovalTask task : tasks) {
            task.setStatus(ApprovalTask.TASK_STATUS_WITHDRAWN);
            task.setFinishTime(LocalDateTime.now());
            task.setRemark(remark);
            approvalTaskRepository.updateById(task);
        }

        return tasks.size();
    }

    private void updateApplicationAssignees(Application application) {
        if (application.getCurrentNodeId() == null) {
            return;
        }

        List<ApprovalTask> activeTasks = approvalTaskRepository.findActiveTasksByNodeId(
            application.getId(), application.getCurrentNodeId()
        );

        if (CollectionUtils.isEmpty(activeTasks)) {
            application.setCurrentAssigneeIds(null);
            application.setCurrentAssigneeNames(null);
        } else {
            String assigneeIds = activeTasks.stream()
                .map(t -> t.getAssigneeId() != null ? t.getAssigneeId().toString() : "")
                .filter(s -> !s.isEmpty())
                .collect(Collectors.joining(","));
            String assigneeNames = activeTasks.stream()
                .map(t -> t.getAssigneeName() != null ? t.getAssigneeName() : "")
                .filter(s -> !s.isEmpty())
                .collect(Collectors.joining(","));
            
            application.setCurrentAssigneeIds(assigneeIds);
            application.setCurrentAssigneeNames(assigneeNames);
        }

        applicationRepository.updateById(application);
        log.info("更新申请单当前处理人: applicationId={}, assigneeIds={}, assigneeNames={}",
            application.getId(), application.getCurrentAssigneeIds(), application.getCurrentAssigneeNames());
    }

    private void notifyNotificationService(Long applicationId, String action) {
        try {
            String url = notificationServiceUrl + "/api/v1/internal/invalidate";
            
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("applicationId", applicationId);
            requestBody.put("action", action);
            requestBody.put("timestamp", System.currentTimeMillis());

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("X-Internal-Key", "internal-service-key-2024");

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);

            try {
                restTemplate.postForObject(url, request, String.class);
                log.info("通知服务调用成功: applicationId={}, action={}", applicationId, action);
            } catch (Exception e) {
                log.warn("通知服务调用失败，可能是服务未启动: {}", e.getMessage());
            }
        } catch (Exception e) {
            log.error("通知服务处理失败: {}", e.getMessage());
        }
    }

    private ApprovalHistory createApprovalHistory(Application application, ApprovalTask task, 
                                                    Long operatorId, String operatorName,
                                                    String action, String comment) {
        ApprovalHistory history = new ApprovalHistory();
        history.setApplicationId(application.getId());
        history.setApplicationNo(application.getApplicationNo());
        history.setNodeId(task.getNodeId());
        history.setNodeName(task.getNodeName());
        history.setNodeType(task.getNodeType());
        history.setOperatorId(operatorId);
        history.setOperatorName(operatorName);
        history.setAction(action);
        history.setComment(comment);
        history.setOperateTime(LocalDateTime.now());
        history.setFormData(application.getFormData());
        return history;
    }

    private String getStatusText(Integer status) {
        if (status == null) return "未知";
        switch (status) {
            case Application.STATUS_DRAFT: return "草稿";
            case Application.STATUS_PENDING: return "待审批";
            case Application.STATUS_PROCESSING: return "审批中";
            case Application.STATUS_APPROVED: return "已通过";
            case Application.STATUS_REJECTED: return "已驳回";
            case Application.STATUS_WITHDRAWN: return "已撤回";
            default: return "未知(" + status + ")";
        }
    }

    private String getTaskStatusText(Integer status) {
        if (status == null) return "未知";
        switch (status) {
            case ApprovalTask.TASK_STATUS_PENDING: return "待处理";
            case ApprovalTask.TASK_STATUS_PROCESSING: return "处理中";
            case ApprovalTask.TASK_STATUS_APPROVED: return "已通过";
            case ApprovalTask.TASK_STATUS_REJECTED: return "已驳回";
            case ApprovalTask.TASK_STATUS_WITHDRAWN: return "已撤回";
            case ApprovalTask.TASK_STATUS_TRANSFERRED: return "已转交";
            case ApprovalTask.TASK_STATUS_ADD_SIGN_BEFORE: return "加签前";
            case ApprovalTask.TASK_STATUS_ADD_SIGN_AFTER: return "加签后";
            default: return "未知(" + status + ")";
        }
    }

    @Override
    public Result<Map<String, Object>> getNodeStatus(Long applicationId, Long nodeId) {
        if (applicationId == null || nodeId == null) {
            return Result.error("参数错误");
        }

        Application application = applicationRepository.findById(applicationId);
        if (application == null) {
            return Result.error("申请单不存在");
        }

        int lockedCount = approvalTaskRepository.countLockedNodes(applicationId, nodeId);
        List<ApprovalTask> activeTasks = approvalTaskRepository.findActiveTasksByNodeId(applicationId, nodeId);

        Map<String, Object> result = new HashMap<>();
        result.put("applicationId", applicationId);
        result.put("nodeId", nodeId);
        result.put("isLocked", lockedCount > 0);
        result.put("lockedCount", lockedCount);
        result.put("lockStatusText", lockedCount > 0 ? nodeLockService.getLockStatusText(null) : "正常");
        result.put("activeTaskCount", activeTasks.size());
        
        List<Map<String, Object>> tasksInfo = new ArrayList<>();
        for (ApprovalTask task : activeTasks) {
            Map<String, Object> taskInfo = new HashMap<>();
            taskInfo.put("taskId", task.getId());
            taskInfo.put("assigneeId", task.getAssigneeId());
            taskInfo.put("assigneeName", task.getAssigneeName());
            taskInfo.put("nodeType", task.getNodeType());
            taskInfo.put("status", task.getStatus());
            taskInfo.put("statusText", getTaskStatusText(task.getStatus()));
            taskInfo.put("nodeStatus", task.getNodeStatus());
            taskInfo.put("nodeStatusText", nodeLockService.getLockStatusText(task.getNodeStatus()));
            tasksInfo.add(taskInfo);
        }
        result.put("activeTasks", tasksInfo);

        result.put("currentAssigneeIds", application.getCurrentAssigneeIds());
        result.put("currentAssigneeNames", application.getCurrentAssigneeNames());

        return Result.success(result);
    }

    @Override
    public Result<List<ApprovalTask>> getActiveTasksByNode(Long applicationId, Long nodeId) {
        if (applicationId == null || nodeId == null) {
            return Result.error("参数错误");
        }

        List<ApprovalTask> tasks = approvalTaskRepository.findActiveTasksByNodeId(applicationId, nodeId);
        return Result.success(tasks);
    }

    @Override
    public Result<Application> getApplicationDetail(Long applicationId) {
        if (applicationId == null) {
            return Result.error("申请单ID不能为空");
        }

        Application application = applicationRepository.findById(applicationId);
        if (application == null) {
            return Result.error("申请单不存在");
        }

        return Result.success(application);
    }
}
