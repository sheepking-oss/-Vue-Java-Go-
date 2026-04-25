package com.approval.repository;

import com.approval.entity.ApprovalHistory;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ApprovalHistoryRepository extends BaseMapper<ApprovalHistory> {

    @Select("SELECT * FROM approval_history WHERE application_id = #{applicationId} AND deleted = 0 ORDER BY create_time ASC")
    List<ApprovalHistory> findByApplicationId(@Param("applicationId") Long applicationId);

    @Select("SELECT * FROM approval_history WHERE application_id = #{applicationId} AND action = #{action} AND deleted = 0 ORDER BY create_time DESC LIMIT 1")
    ApprovalHistory findLatestByApplicationIdAndAction(@Param("applicationId") Long applicationId, @Param("action") String action);
}
