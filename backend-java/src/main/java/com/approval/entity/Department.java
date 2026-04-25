package com.approval.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_department")
public class Department extends BaseEntity {

    private static final long serialVersionUID = 1L;

    private String name;

    private Long parentId;

    private String ancestors;

    private Integer sort;

    private Long leaderId;

    private String phone;

    private String email;

    private Integer status;
}
