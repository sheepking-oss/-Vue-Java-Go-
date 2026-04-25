package com.approval.service.impl;

import com.alibaba.fastjson2.JSON;
import com.approval.dto.ProcessNodeDTO;
import com.approval.dto.Result;
import com.approval.entity.ApprovalCondition;
import com.approval.entity.ApprovalNode;
import com.approval.repository.ApprovalNodeRepository;
import com.approval.service.ApprovalNodeService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ApprovalNodeServiceImpl extends ServiceImpl<ApprovalNodeRepository, ApprovalNode> implements ApprovalNodeService {

    private static final Set<String> NODE_TYPES = new HashSet<>(Arrays.asList(
            "start", "approval", "condition", "cc", "parallel", "end"
    ));

    private static final Set<String> APPROVER_TYPES = new HashSet<>(Arrays.asList(
            "user", "role", "department_leader", "initiator_department_leader",
            "or_approval", "and_approval"
    ));

    private static final Set<String> OPERATORS = new HashSet<>(Arrays.asList(
            "eq", "ne", "gt", "lt", "gte", "lte", "contains", "not_contains",
            "in", "not_in", "between", "not_between"
    ));

    @Override
    public Result<List<ProcessNodeDTO>> getNodesByProcessId(Long processId) {
        List<ApprovalNode> nodes = baseMapper.findByProcessId(processId);
        List<ProcessNodeDTO> nodeDTOs = nodes.stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
        return Result.success(nodeDTOs);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<ProcessNodeDTO> createNode(ProcessNodeDTO nodeDTO) {
        if (!NODE_TYPES.contains(nodeDTO.getType())) {
            return Result.error("不支持的节点类型");
        }

        ApprovalNode existNode = baseMapper.findByProcessIdAndCode(nodeDTO.getProcessId(), nodeDTO.getCode());
        if (existNode != null) {
            return Result.error("节点编码已存在");
        }

        ApprovalNode node = convertToEntity(nodeDTO);
        if (node.getSort() == null) {
            long count = count(new LambdaQueryWrapper<ApprovalNode>()
                    .eq(ApprovalNode::getProcessId, node.getProcessId()));
            node.setSort((int) count);
        }
        if (node.getStatus() == null) {
            node.setStatus(1);
        }

        save(node);
        log.info("创建流程节点成功: id={}, name={}", node.getId(), node.getName());
        return Result.success("创建成功", convertToDTO(node));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<ProcessNodeDTO> updateNode(ProcessNodeDTO nodeDTO) {
        ApprovalNode existNode = getById(nodeDTO.getId());
        if (existNode == null) {
            return Result.error("节点不存在");
        }

        if (nodeDTO.getType() != null && !NODE_TYPES.contains(nodeDTO.getType())) {
            return Result.error("不支持的节点类型");
        }

        ApprovalNode node = convertToEntity(nodeDTO);
        updateById(node);
        log.info("更新流程节点成功: id={}", node.getId());
        return Result.success("更新成功", convertToDTO(node));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Boolean> deleteNode(Long id) {
        ApprovalNode node = getById(id);
        if (node == null) {
            return Result.error("节点不存在");
        }

        removeById(id);
        log.info("删除流程节点成功: id={}", id);
        return Result.success("删除成功", true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Boolean> batchSaveNodes(Long processId, List<ProcessNodeDTO> nodes) {
        if (CollectionUtils.isEmpty(nodes)) {
            return Result.error("节点列表为空");
        }

        remove(new LambdaQueryWrapper<ApprovalNode>().eq(ApprovalNode::getProcessId, processId));

        for (int i = 0; i < nodes.size(); i++) {
            ProcessNodeDTO nodeDTO = nodes.get(i);
            nodeDTO.setProcessId(processId);
            nodeDTO.setId(null);
            if (nodeDTO.getSort() == null) {
                nodeDTO.setSort(i);
            }
            if (nodeDTO.getStatus() == null) {
                nodeDTO.setStatus(1);
            }

            ApprovalNode node = convertToEntity(nodeDTO);
            save(node);
        }

        log.info("批量保存流程节点成功: processId={}, count={}", processId, nodes.size());
        return Result.success("保存成功", true);
    }

    @Override
    public Result<Long> getNextNodeId(Long processId, Long currentNodeId, Map<String, Object> formData) {
        List<ApprovalNode> nodes = baseMapper.findByProcessId(processId);
        if (CollectionUtils.isEmpty(nodes)) {
            return Result.error("流程节点为空");
        }

        Map<Long, ApprovalNode> nodeMap = nodes.stream()
                .collect(Collectors.toMap(ApprovalNode::getId, n -> n));

        ApprovalNode currentNode = nodeMap.get(currentNodeId);
        if (currentNode == null) {
            return Result.error("当前节点不存在");
        }

        List<ApprovalNode> sortedNodes = nodes.stream()
                .sorted(Comparator.comparing(ApprovalNode::getSort))
                .collect(Collectors.toList());

        int currentIndex = -1;
        for (int i = 0; i < sortedNodes.size(); i++) {
            if (sortedNodes.get(i).getId().equals(currentNodeId)) {
                currentIndex = i;
                break;
            }
        }

        if (currentIndex == -1) {
            return Result.error("当前节点不在流程中");
        }

        for (int i = currentIndex + 1; i < sortedNodes.size(); i++) {
            ApprovalNode nextNode = sortedNodes.get(i);
            
            if ("condition".equals(nextNode.getType())) {
                boolean match = evaluateConditionInternal(nextNode, formData);
                if (match) {
                    return Result.success(nextNode.getId());
                }
            } else {
                return Result.success(nextNode.getId());
            }
        }

        return Result.success(null);
    }

    @Override
    public Result<Boolean> evaluateCondition(Long nodeId, Map<String, Object> formData) {
        ApprovalNode node = getById(nodeId);
        if (node == null) {
            return Result.error("节点不存在");
        }

        if (!"condition".equals(node.getType())) {
            return Result.error("不是条件节点");
        }

        boolean result = evaluateConditionInternal(node, formData);
        return Result.success(result);
    }

    private boolean evaluateConditionInternal(ApprovalNode node, Map<String, Object> formData) {
        if (!StringUtils.hasText(node.getConditionExpr())) {
            return true;
        }

        if (StringUtils.hasText(node.getConditionConfig())) {
            try {
                List<Map<String, Object>> conditions = JSON.parseArray(node.getConditionConfig(), Map.class);
                if (!CollectionUtils.isEmpty(conditions)) {
                    return evaluateConditions(conditions, formData);
                }
            } catch (Exception e) {
                log.warn("解析条件配置失败: {}", node.getConditionConfig());
            }
        }

        return true;
    }

    private boolean evaluateConditions(List<Map<String, Object>> conditions, Map<String, Object> formData) {
        if (CollectionUtils.isEmpty(conditions)) {
            return true;
        }

        Map<Long, List<Map<String, Object>>> groupMap = new LinkedHashMap<>();
        for (Map<String, Object> condition : conditions) {
            Long groupId = condition.get("groupId") != null 
                ? ((Number) condition.get("groupId")).longValue() 
                : 0L;
            groupMap.computeIfAbsent(groupId, k -> new ArrayList<>()).add(condition);
        }

        List<Boolean> groupResults = new ArrayList<>();
        for (List<Map<String, Object>> group : groupMap.values()) {
            if (!CollectionUtils.isEmpty(group)) {
                String logicOp = (String) group.get(0).getOrDefault("logicOp", "AND");
                boolean groupResult = evaluateGroup(group, formData, logicOp);
                groupResults.add(groupResult);
            }
        }

        if (groupResults.isEmpty()) {
            return true;
        }

        return groupResults.stream().allMatch(r -> r);
    }

    private boolean evaluateGroup(List<Map<String, Object>> conditions, 
                                   Map<String, Object> formData, 
                                   String logicOp) {
        if (CollectionUtils.isEmpty(conditions)) {
            return true;
        }

        boolean andLogic = "AND".equalsIgnoreCase(logicOp);
        
        for (Map<String, Object> condition : conditions) {
            boolean result = evaluateSingleCondition(condition, formData);
            
            if (andLogic && !result) {
                return false;
            }
            if (!andLogic && result) {
                return true;
            }
        }

        return andLogic;
    }

    private boolean evaluateSingleCondition(Map<String, Object> condition, Map<String, Object> formData) {
        String field = (String) condition.get("field");
        String operator = (String) condition.get("operator");
        String value = (String) condition.get("value");
        String valueType = (String) condition.getOrDefault("valueType", "string");

        Object fieldValue = formData.get(field);

        if (fieldValue == null) {
            return "eq".equals(operator) && (value == null || "".equals(value) || "null".equalsIgnoreCase(value));
        }

        switch (operator) {
            case "eq":
                return Objects.equals(convertValue(fieldValue.toString(), valueType), convertValue(value, valueType));
            case "ne":
                return !Objects.equals(convertValue(fieldValue.toString(), valueType), convertValue(value, valueType));
            case "gt":
                return compareValues(fieldValue, value, valueType) > 0;
            case "lt":
                return compareValues(fieldValue, value, valueType) < 0;
            case "gte":
                return compareValues(fieldValue, value, valueType) >= 0;
            case "lte":
                return compareValues(fieldValue, value, valueType) <= 0;
            case "contains":
                return fieldValue.toString().contains(value);
            case "not_contains":
                return !fieldValue.toString().contains(value);
            case "in":
                List<String> inValues = Arrays.asList(value.split(","));
                return inValues.contains(fieldValue.toString());
            case "not_in":
                List<String> notInValues = Arrays.asList(value.split(","));
                return !notInValues.contains(fieldValue.toString());
            case "between":
                String[] betweenValues = value.split(",");
                if (betweenValues.length >= 2) {
                    return compareValues(fieldValue, betweenValues[0], valueType) >= 0 
                        && compareValues(fieldValue, betweenValues[1], valueType) <= 0;
                }
                return false;
            case "not_between":
                String[] notBetweenValues = value.split(",");
                if (notBetweenValues.length >= 2) {
                    return compareValues(fieldValue, notBetweenValues[0], valueType) < 0 
                        || compareValues(fieldValue, notBetweenValues[1], valueType) > 0;
                }
                return true;
            default:
                return true;
        }
    }

    private Object convertValue(String value, String valueType) {
        if (value == null) return null;
        
        switch (valueType) {
            case "number":
            case "money":
                try {
                    return new BigDecimal(value);
                } catch (Exception e) {
                    return BigDecimal.ZERO;
                }
            case "date":
                try {
                    return LocalDate.parse(value, DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                } catch (Exception e) {
                    return LocalDate.now();
                }
            case "datetime":
                try {
                    return LocalDateTime.parse(value, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                } catch (Exception e) {
                    return LocalDateTime.now();
                }
            default:
                return value;
        }
    }

    private int compareValues(Object fieldValue, String targetValue, String valueType) {
        Object target = convertValue(targetValue, valueType);
        Object field = convertValue(fieldValue.toString(), valueType);

        if (field instanceof Comparable && target instanceof Comparable) {
            return ((Comparable) field).compareTo(target);
        }

        return field.toString().compareTo(target.toString());
    }

    @Override
    public Result<Map<String, Object>> getProcessTree(Long processId) {
        List<ApprovalNode> nodes = baseMapper.findByProcessId(processId);
        if (CollectionUtils.isEmpty(nodes)) {
            return Result.success(new HashMap<>());
        }

        Map<Long, List<ApprovalNode>> childrenMap = nodes.stream()
                .collect(Collectors.groupingBy(n -> n.getParentId() == null ? 0L : n.getParentId()));

        List<ApprovalNode> rootNodes = childrenMap.getOrDefault(0L, new ArrayList<>());
        rootNodes.sort(Comparator.comparing(ApprovalNode::getSort));

        List<ProcessNodeDTO> tree = buildTree(rootNodes, childrenMap);

        Map<String, Object> result = new HashMap<>();
        result.put("tree", tree);
        result.put("nodes", nodes.stream().map(this::convertToDTO).collect(Collectors.toList()));

        return Result.success(result);
    }

    private List<ProcessNodeDTO> buildTree(List<ApprovalNode> parentNodes, 
                                            Map<Long, List<ApprovalNode>> childrenMap) {
        if (CollectionUtils.isEmpty(parentNodes)) {
            return new ArrayList<>();
        }

        List<ProcessNodeDTO> tree = new ArrayList<>();
        for (ApprovalNode node : parentNodes) {
            ProcessNodeDTO dto = convertToDTO(node);
            
            List<ApprovalNode> children = childrenMap.getOrDefault(node.getId(), new ArrayList<>());
            children.sort(Comparator.comparing(ApprovalNode::getSort));
            dto.setChildren(buildTree(children, childrenMap));
            
            tree.add(dto);
        }

        return tree;
    }

    @Override
    public Result<List<Long>> getApproverIds(Long nodeId, Long applicantId) {
        ApprovalNode node = getById(nodeId);
        if (node == null) {
            return Result.error("节点不存在");
        }

        if (!"approval".equals(node.getType())) {
            return Result.success(new ArrayList<>());
        }

        List<Long> approverIds = new ArrayList<>();
        
        if (StringUtils.hasText(node.getApprovers())) {
            try {
                approverIds = JSON.parseArray(node.getApprovers(), Long.class);
            } catch (Exception e) {
                log.warn("解析审批人失败: {}", node.getApprovers());
            }
        }

        return Result.success(approverIds);
    }

    @Override
    public Result<List<Long>> getCcUserIds(Long nodeId, Long applicantId) {
        ApprovalNode node = getById(nodeId);
        if (node == null) {
            return Result.error("节点不存在");
        }

        if (!"cc".equals(node.getType())) {
            return Result.success(new ArrayList<>());
        }

        List<Long> ccUserIds = new ArrayList<>();
        
        if (StringUtils.hasText(node.getCcUsers())) {
            try {
                ccUserIds = JSON.parseArray(node.getCcUsers(), Long.class);
            } catch (Exception e) {
                log.warn("解析抄送人失败: {}", node.getCcUsers());
            }
        }

        return Result.success(ccUserIds);
    }

    private ProcessNodeDTO convertToDTO(ApprovalNode node) {
        ProcessNodeDTO dto = new ProcessNodeDTO();
        dto.setId(node.getId());
        dto.setProcessId(node.getProcessId());
        dto.setName(node.getName());
        dto.setType(node.getType());
        dto.setCode(node.getCode());
        dto.setSort(node.getSort());
        dto.setParentId(node.getParentId());
        dto.setApproverType(node.getApproverType());
        dto.setConditionExpr(node.getConditionExpr());
        dto.setCcType(node.getCcType());
        dto.setStatus(node.getStatus());

        if (StringUtils.hasText(node.getApprovers())) {
            try {
                dto.setApproverIds(JSON.parseArray(node.getApprovers(), Long.class));
            } catch (Exception e) {
                dto.setApproverIds(new ArrayList<>());
            }
        }

        if (StringUtils.hasText(node.getCcUsers())) {
            try {
                dto.setCcUserIds(JSON.parseArray(node.getCcUsers(), Long.class));
            } catch (Exception e) {
                dto.setCcUserIds(new ArrayList<>());
            }
        }

        if (StringUtils.hasText(node.getNodeConfig())) {
            try {
                dto.setNodeConfig(JSON.parseObject(node.getNodeConfig(), Map.class));
            } catch (Exception e) {
                dto.setNodeConfig(new HashMap<>());
            }
        }

        return dto;
    }

    private ApprovalNode convertToEntity(ProcessNodeDTO dto) {
        ApprovalNode node = new ApprovalNode();
        node.setId(dto.getId());
        node.setProcessId(dto.getProcessId());
        node.setName(dto.getName());
        node.setType(dto.getType());
        node.setCode(dto.getCode());
        node.setSort(dto.getSort());
        node.setParentId(dto.getParentId());
        node.setApproverType(dto.getApproverType());
        node.setConditionExpr(dto.getConditionExpr());
        node.setCcType(dto.getCcType());
        node.setStatus(dto.getStatus());

        if (!CollectionUtils.isEmpty(dto.getApproverIds())) {
            node.setApprovers(JSON.toJSONString(dto.getApproverIds()));
        }

        if (!CollectionUtils.isEmpty(dto.getCcUserIds())) {
            node.setCcUsers(JSON.toJSONString(dto.getCcUserIds()));
        }

        if (dto.getNodeConfig() != null && !dto.getNodeConfig().isEmpty()) {
            node.setNodeConfig(JSON.toJSONString(dto.getNodeConfig()));
        }

        return node;
    }
}
