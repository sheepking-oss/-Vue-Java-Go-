package com.approval.repository;

import com.approval.entity.ApprovalProcess;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ApprovalProcessRepository extends BaseMapper<ApprovalProcess> {

    @Select("SELECT * FROM approval_process WHERE code = #{code} AND deleted = 0 LIMIT 1")
    ApprovalProcess findByCode(@Param("code") String code);

    @Select("SELECT * FROM approval_process WHERE status = 1 AND deleted = 0 ORDER BY create_time DESC")
    List<ApprovalProcess> findAllEnabled();
}
