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
}
