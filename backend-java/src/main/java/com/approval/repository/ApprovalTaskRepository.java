package com.approval.repository;

import com.approval.entity.ApprovalTask;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface ApprovalTaskRepository extends BaseMapper<ApprovalTask> {

    @Select("SELECT * FROM approval_task WHERE assignee_id = #{assigneeId} AND status = 1 AND deleted = 0 ORDER BY create_time DESC")
    List<ApprovalTask> findPendingTasksByAssigneeId(@Param("assigneeId") Long assigneeId);

    @Select("SELECT * FROM approval_task WHERE application_id = #{applicationId} AND deleted = 0 ORDER BY create_time DESC")
    List<ApprovalTask> findByApplicationId(@Param("applicationId") Long applicationId);

    @Select("SELECT * FROM approval_task WHERE application_id = #{applicationId} AND status = 1 AND deleted = 0")
    List<ApprovalTask> findPendingTasksByApplicationId(@Param("applicationId") Long applicationId);

    @Select("SELECT * FROM approval_task WHERE assignee_id = #{assigneeId} AND node_type = 'cc' AND deleted = 0 ORDER BY create_time DESC")
    List<ApprovalTask> findCcTasksByAssigneeId(@Param("assigneeId") Long assigneeId);

    @Update("UPDATE approval_task SET status = 5, finish_time = NOW(), remark = CONCAT(IFNULL(remark, ''), '流程已撤回') WHERE application_id = #{applicationId} AND status = 1 AND deleted = 0")
    int batchInvalidateTasksByApplicationId(@Param("applicationId") Long applicationId);

    @Select("SELECT * FROM approval_task WHERE node_id = #{nodeId} AND application_id = #{applicationId} AND status = 1 AND deleted = 0")
    List<ApprovalTask> findPendingTasksByNodeId(@Param("applicationId") Long applicationId, @Param("nodeId") Long nodeId);

    @Select("SELECT node_status FROM approval_task WHERE id = #{taskId} AND deleted = 0")
    Integer getNodeStatusByTaskId(@Param("taskId") Long taskId);

    @Update("UPDATE approval_task SET node_status = #{nodeStatus}, version = version + 1 WHERE id = #{taskId} AND version = #{version} AND deleted = 0")
    int lockNodeStatus(@Param("taskId") Long taskId, @Param("nodeStatus") Integer nodeStatus, @Param("version") Integer version);

    @Update("UPDATE approval_task SET node_status = 0 WHERE node_id = #{nodeId} AND application_id = #{applicationId} AND deleted = 0")
    int unlockAllNodes(@Param("applicationId") Long applicationId, @Param("nodeId") Long nodeId);

    @Select("SELECT COUNT(*) FROM approval_task WHERE application_id = #{applicationId} AND node_id = #{nodeId} AND node_status != 0 AND deleted = 0")
    int countLockedNodes(@Param("applicationId") Long applicationId, @Param("nodeId") Long nodeId);

    @Select("SELECT * FROM approval_task WHERE parent_task_id = #{parentTaskId} AND deleted = 0")
    List<ApprovalTask> findByParentTaskId(@Param("parentTaskId") Long parentTaskId);

    @Select("SELECT * FROM approval_task WHERE application_id = #{applicationId} AND node_id = #{nodeId} AND node_type IN ('approval', 'add_sign') AND status = 1 AND deleted = 0 ORDER BY create_time ASC")
    List<ApprovalTask> findActiveTasksByNodeId(@Param("applicationId") Long applicationId, @Param("nodeId") Long nodeId);
}
