package com.approval.repository;

import com.approval.entity.ApprovalTemplate;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ApprovalTemplateRepository extends BaseMapper<ApprovalTemplate> {

    @Select("SELECT * FROM approval_template WHERE code = #{code} AND deleted = 0")
    ApprovalTemplate findByCode(@Param("code") String code);

    @Select("SELECT * FROM approval_template WHERE status = 1 AND deleted = 0 ORDER BY sort ASC, create_time DESC")
    List<ApprovalTemplate> findAllEnabled();

    @Select("SELECT * FROM approval_template WHERE category = #{category} AND status = 1 AND deleted = 0 ORDER BY sort ASC")
    List<ApprovalTemplate> findByCategory(@Param("category") String category);
}
