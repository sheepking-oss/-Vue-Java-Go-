package com.approval.repository;

import com.approval.entity.ApprovalNode;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ApprovalNodeRepository extends BaseMapper<ApprovalNode> {

    @Select("SELECT * FROM approval_node WHERE process_id = #{processId} AND deleted = 0 ORDER BY sort ASC")
    List<ApprovalNode> findByProcessId(@Param("processId") Long processId);

    @Select("SELECT * FROM approval_node WHERE process_id = #{processId} AND parent_id = #{parentId} AND deleted = 0 ORDER BY sort ASC")
    List<ApprovalNode> findByProcessIdAndParentId(@Param("processId") Long processId, @Param("parentId") Long parentId);

    @Select("SELECT * FROM approval_node WHERE process_id = #{processId} AND type = #{type} AND deleted = 0 ORDER BY sort ASC")
    List<ApprovalNode> findByProcessIdAndType(@Param("processId") Long processId, @Param("type") String type);

    @Select("SELECT * FROM approval_node WHERE process_id = #{processId} AND code = #{code} AND deleted = 0 LIMIT 1")
    ApprovalNode findByProcessIdAndCode(@Param("processId") Long processId, @Param("code") String code);
}
