package com.approval.service.impl;

import com.alibaba.fastjson2.JSON;
import com.approval.dto.Result;
import com.approval.entity.*;
import com.approval.repository.*;
import com.approval.service.ApprovalProcessService;
import com.approval.service.ApprovalTemplateService;
import com.approval.service.PermissionService;
import com.approval.service.UserService;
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
    private final RestTemplate restTemplate;

    public ApprovalProcessServiceImpl(ApprovalProcessRepository approvalProcessRepository,
                                      ApplicationRepository applicationRepository,
                                      ApprovalTaskRepository approvalTaskRepository,
                                      ApprovalHistoryRepository approvalHistoryRepository,
                                      ApprovalTemplateService approvalTemplateService,
                                      UserService userService,
                                      RestTemplate restTemplate) {
        this.approvalProcessRepository = approvalProcessRepository;
        this.applicationRepository = applicationRepository;
        this.approvalTaskRepository = approvalTaskRepository;
        this.approvalHistoryRepository = approvalHistoryRepository;
        this.approvalTemplateService = approvalTemplateService;
        this.userService = userService;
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
        application.setStatus(1);
        application.setSubmitTime(LocalDateTime.now());
        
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
        ApprovalTask task = approvalTaskRepository.selectById(taskId);
        if (task == null) {
            return Result.error("任务不存在");
        }
        
        if (!task.getAssigneeId().equals(userId)) {
            return Result.error("不是您的审批任务");
        }
        
        if (task.getStatus() != 1) {
            return Result.error("任务状态不正确");
        }

        task.setStatus(3);
        task.setFinishTime(LocalDateTime.now());
        task.setRemark("审批通过");
        approvalTaskRepository.updateById(task);

        Application application = applicationRepository.findById(task.getApplicationId());
        if (application != null) {
            ApprovalHistory history = createApprovalHistory(
                application, task, userId, 
                userService.getById(userId).getName(),
                "approve", comment
            );
            approvalHistoryRepository.insert(history);
        }

        log.info("审批通过: taskId={}, userId={}", taskId, userId);
        return Result.success("审批通过", true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Boolean> reject(Long taskId, Long userId, String comment) {
        ApprovalTask task = approvalTaskRepository.selectById(taskId);
        if (task == null) {
            return Result.error("任务不存在");
        }
        
        if (!task.getAssigneeId().equals(userId)) {
            return Result.error("不是您的审批任务");
        }
        
        if (task.getStatus() != 1) {
            return Result.error("任务状态不正确");
        }

        task.setStatus(4);
        task.setFinishTime(LocalDateTime.now());
        task.setRemark("审批驳回: " + comment);
        approvalTaskRepository.updateById(task);

        Application application = applicationRepository.findById(task.getApplicationId());
        if (application != null) {
            application.setStatus(4);
            application.setCurrentNodeId(null);
            application.setCurrentNodeName(null);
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
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Boolean> transfer(Long taskId, Long fromUserId, Long toUserId, String comment) {
        ApprovalTask task = approvalTaskRepository.selectById(taskId);
        if (task == null) {
            return Result.error("任务不存在");
        }
        
        if (!task.getAssigneeId().equals(fromUserId)) {
            return Result.error("不是您的审批任务");
        }
        
        if (task.getStatus() != 1) {
            return Result.error("任务状态不正确");
        }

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
        newTask.setStatus(1);
        newTask.setAssignTime(LocalDateTime.now());
        newTask.setRemark("转交自: " + (fromUser != null ? fromUser.getName() : "") + ", 原因: " + comment);
        approvalTaskRepository.insert(newTask);

        task.setStatus(6);
        task.setFinishTime(LocalDateTime.now());
        task.setRemark("已转交给: " + (toUser != null ? toUser.getName() : ""));
        approvalTaskRepository.updateById(task);

        Application application = applicationRepository.findById(task.getApplicationId());
        if (application != null) {
            ApprovalHistory history = createApprovalHistory(
                application, task, fromUserId, 
                fromUser != null ? fromUser.getName() : "",
                "transfer", comment
            );
            approvalHistoryRepository.insert(history);
        }

        log.info("转交审批任务: taskId={}, from={}, to={}", taskId, fromUserId, toUserId);
        return Result.success("转交成功", true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Boolean> addSign(Long taskId, Long userId, Long signUserId, String comment) {
        ApprovalTask task = approvalTaskRepository.selectById(taskId);
        if (task == null) {
            return Result.error("任务不存在");
        }
        
        if (!task.getAssigneeId().equals(userId)) {
            return Result.error("不是您的审批任务");
        }
        
        if (task.getStatus() != 1) {
            return Result.error("任务状态不正确");
        }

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
        newTask.setStatus(1);
        newTask.setAssignTime(LocalDateTime.now());
        newTask.setRemark("加签自: " + (currentUser != null ? currentUser.getName() : "") + ", 原因: " + comment);
        approvalTaskRepository.insert(newTask);

        Application application = applicationRepository.findById(task.getApplicationId());
        if (application != null) {
            ApprovalHistory history = createApprovalHistory(
                application, task, userId, 
                currentUser != null ? currentUser.getName() : "",
                "add_sign", comment
            );
            approvalHistoryRepository.insert(history);
        }

        log.info("加签审批任务: taskId={}, from={}, signUser={}", taskId, userId, signUserId);
        return Result.success("加签成功", true);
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
            task.setStatus(1);
            task.setAssignTime(LocalDateTime.now());
            task.setRemark("抄送人: " + (user != null ? user.getName() : "") + ", 评论: " + comment);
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

        if (application.getStatus() != 1 && application.getStatus() != 2) {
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

        if (application.getStatus() != 1 && application.getStatus() != 2) {
            log.error("当前状态不可撤回: applicationId={}, status={}", applicationId, application.getStatus());
            return Result.error("当前状态不可撤回，状态=" + getStatusText(application.getStatus()));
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

        application.setStatus(5);
        application.setCurrentNodeId(null);
        application.setCurrentNodeName(null);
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
            task.setStatus(5);
            task.setFinishTime(LocalDateTime.now());
            task.setRemark(remark);
            approvalTaskRepository.updateById(task);
        }

        return tasks.size();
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
            case 1: return "待审批";
            case 2: return "审批中";
            case 3: return "已通过";
            case 4: return "已驳回";
            case 5: return "已撤回";
            default: return "未知(" + status + ")";
        }
    }
}
