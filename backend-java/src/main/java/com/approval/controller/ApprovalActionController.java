package com.approval.controller;

import com.approval.dto.Result;
import com.approval.service.ApprovalProcessService;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/approval/action")
public class ApprovalActionController {

    private final ApprovalProcessService approvalProcessService;

    public ApprovalActionController(ApprovalProcessService approvalProcessService) {
        this.approvalProcessService = approvalProcessService;
    }

    private Long getCurrentUserId(HttpServletRequest request) {
        Object userId = request.getAttribute("userId");
        if (userId instanceof Number) {
            return ((Number) userId).longValue();
        }
        return null;
    }

    @PostMapping("/approve")
    public Result<Boolean> approve(@RequestBody Map<String, Object> params, HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) {
            return Result.unauthorized();
        }

        Object taskIdObj = params.get("taskId");
        if (taskIdObj == null) {
            return Result.error("任务ID不能为空");
        }

        Long taskId = taskIdObj instanceof Number ? ((Number) taskIdObj).longValue() : Long.parseLong(taskIdObj.toString());
        String comment = params.get("comment") != null ? params.get("comment").toString() : "";

        Object ccUserIdsObj = params.get("ccUserIds");
        if (ccUserIdsObj instanceof List) {
            @SuppressWarnings("unchecked")
            List<Long> ccUserIds = (List<Long>) ccUserIdsObj;
            if (!ccUserIds.isEmpty()) {
                Long applicationId = params.get("applicationId") != null 
                    ? (params.get("applicationId") instanceof Number 
                        ? ((Number) params.get("applicationId")).longValue() 
                        : Long.parseLong(params.get("applicationId").toString()))
                    : null;
                if (applicationId != null) {
                    approvalProcessService.cc(applicationId, userId, ccUserIds, "审批抄送");
                }
            }
        }

        return approvalProcessService.approve(taskId, userId, comment);
    }

    @PostMapping("/reject")
    public Result<Boolean> reject(@RequestBody Map<String, Object> params, HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) {
            return Result.unauthorized();
        }

        Object taskIdObj = params.get("taskId");
        if (taskIdObj == null) {
            return Result.error("任务ID不能为空");
        }

        Long taskId = taskIdObj instanceof Number ? ((Number) taskIdObj).longValue() : Long.parseLong(taskIdObj.toString());
        String comment = params.get("comment") != null ? params.get("comment").toString() : "";

        return approvalProcessService.reject(taskId, userId, comment);
    }

    @PostMapping("/transfer")
    public Result<Boolean> transfer(@RequestBody Map<String, Object> params, HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) {
            return Result.unauthorized();
        }

        Object taskIdObj = params.get("taskId");
        if (taskIdObj == null) {
            return Result.error("任务ID不能为空");
        }

        Long taskId = taskIdObj instanceof Number ? ((Number) taskIdObj).longValue() : Long.parseLong(taskIdObj.toString());
        
        Object toUserIdObj = params.get("toUserId");
        if (toUserIdObj == null) {
            return Result.error("转交人ID不能为空");
        }

        Long toUserId = toUserIdObj instanceof Number ? ((Number) toUserIdObj).longValue() : Long.parseLong(toUserIdObj.toString());
        String comment = params.get("comment") != null ? params.get("comment").toString() : "";

        return approvalProcessService.transfer(taskId, userId, toUserId, comment);
    }

    @PostMapping("/addSign")
    public Result<Boolean> addSign(@RequestBody Map<String, Object> params, HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) {
            return Result.unauthorized();
        }

        Object taskIdObj = params.get("taskId");
        if (taskIdObj == null) {
            return Result.error("任务ID不能为空");
        }

        Long taskId = taskIdObj instanceof Number ? ((Number) taskIdObj).longValue() : Long.parseLong(taskIdObj.toString());
        
        Object signUserIdObj = params.get("signUserId");
        if (signUserIdObj == null) {
            signUserIdObj = params.get("signUserIds");
        }
        
        if (signUserIdObj instanceof Number) {
            Long signUserId = ((Number) signUserIdObj).longValue();
            String comment = params.get("comment") != null ? params.get("comment").toString() : "";
            return approvalProcessService.addSign(taskId, userId, signUserId, comment);
        } else if (signUserIdObj instanceof List) {
            @SuppressWarnings("unchecked")
            List<Long> signUserIds = (List<Long>) signUserIdObj;
            if (signUserIds.isEmpty()) {
                return Result.error("加签人ID不能为空");
            }
            String comment = params.get("comment") != null ? params.get("comment").toString() : "";
            for (Long signUserId : signUserIds) {
                Result<Boolean> result = approvalProcessService.addSign(taskId, userId, signUserId, comment);
                if (result.getCode() != 200) {
                    return result;
                }
            }
            return Result.success("加签成功", true);
        }

        return Result.error("加签人ID不能为空");
    }

    @PostMapping("/cc")
    public Result<Boolean> cc(@RequestBody Map<String, Object> params, HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) {
            return Result.unauthorized();
        }

        Object applicationIdObj = params.get("applicationId");
        if (applicationIdObj == null) {
            return Result.error("申请单ID不能为空");
        }

        Long applicationId = applicationIdObj instanceof Number 
            ? ((Number) applicationIdObj).longValue() 
            : Long.parseLong(applicationIdObj.toString());
        
        Object ccUserIdsObj = params.get("ccUserIds");
        if (!(ccUserIdsObj instanceof List)) {
            return Result.error("抄送人列表不能为空");
        }

        @SuppressWarnings("unchecked")
        List<Long> ccUserIds = (List<Long>) ccUserIdsObj;
        String comment = params.get("comment") != null ? params.get("comment").toString() : "";

        return approvalProcessService.cc(applicationId, userId, ccUserIds, comment);
    }

    @PostMapping("/urge")
    public Result<Boolean> urge(@RequestBody Map<String, Object> params, HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) {
            return Result.unauthorized();
        }

        Object applicationIdObj = params.get("applicationId");
        if (applicationIdObj == null) {
            return Result.error("申请单ID不能为空");
        }

        Long applicationId = applicationIdObj instanceof Number 
            ? ((Number) applicationIdObj).longValue() 
            : Long.parseLong(applicationIdObj.toString());
        
        String comment = params.get("comment") != null ? params.get("comment").toString() : "";

        return approvalProcessService.urge(applicationId, userId, comment);
    }

    @PostMapping("/withdraw")
    public Result<Boolean> withdraw(@RequestBody Map<String, Object> params, HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) {
            return Result.unauthorized();
        }

        Object applicationIdObj = params.get("applicationId");
        if (applicationIdObj == null) {
            applicationIdObj = params.get("id");
        }
        
        if (applicationIdObj == null) {
            return Result.error("申请单ID不能为空");
        }

        Long applicationId;
        if (applicationIdObj instanceof Number) {
            applicationId = ((Number) applicationIdObj).longValue();
        } else {
            applicationId = Long.parseLong(applicationIdObj.toString());
        }
        
        String comment = params.get("comment") != null ? params.get("comment").toString() : "";

        return approvalProcessService.withdraw(applicationId, userId, comment);
    }

    @GetMapping("/node/status")
    public Result<Map<String, Object>> getNodeStatus(
            @RequestParam(required = false) Long applicationId,
            @RequestParam(required = false) Long nodeId,
            @RequestParam(required = false) Long taskId) {
        
        if (taskId != null && (applicationId == null || nodeId == null)) {
            return Result.success(Map.of(
                "message", "请同时提供 applicationId 和 nodeId",
                "taskId", taskId
            ));
        }

        return approvalProcessService.getNodeStatus(applicationId, nodeId);
    }

    @GetMapping("/application/detail/{applicationId}")
    public Result<com.approval.entity.Application> getApplicationDetail(@PathVariable Long applicationId) {
        return approvalProcessService.getApplicationDetail(applicationId);
    }
}
