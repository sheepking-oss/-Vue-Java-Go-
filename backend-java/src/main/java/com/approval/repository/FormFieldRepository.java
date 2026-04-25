package com.approval.repository;

import com.approval.entity.FormField;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface FormFieldRepository extends BaseMapper<FormField> {

    @Select("SELECT * FROM approval_form_field WHERE template_id = #{templateId} AND deleted = 0 ORDER BY sort ASC")
    List<FormField> findByTemplateId(@Param("templateId") Long templateId);

    @Select("SELECT * FROM approval_form_field WHERE template_id = #{templateId} AND field = #{field} AND deleted = 0 LIMIT 1")
    FormField findByTemplateIdAndField(@Param("templateId") Long templateId, @Param("field") String field);
}
