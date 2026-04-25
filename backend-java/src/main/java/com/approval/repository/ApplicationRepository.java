package com.approval.repository;

import com.approval.entity.Application;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ApplicationRepository extends BaseMapper<Application> {

    @Select("SELECT * FROM approval_application WHERE applicant_id = #{applicantId} AND deleted = 0 ORDER BY create_time DESC")
    List<Application> findByApplicantId(@Param("applicantId") Long applicantId);

    @Select("SELECT * FROM approval_application WHERE id = #{id} AND deleted = 0 LIMIT 1")
    Application findById(@Param("id") Long id);

    @Select("SELECT * FROM approval_application WHERE application_no = #{applicationNo} AND deleted = 0 LIMIT 1")
    Application findByApplicationNo(@Param("applicationNo") String applicationNo);

    @Select("SELECT * FROM approval_application WHERE status IN (1, 2) AND deleted = 0 ORDER BY create_time DESC")
    List<Application> findPendingApplications();
}
