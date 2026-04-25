package com.approval.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_permission")
public class Permission extends BaseEntity {

    private static final long serialVersionUID = 1L;

    private String name;

    private String code;

    private String type;

    private Long parentId;

    private String path;

    private String component;

    private String icon;

    private Integer sort;

    private Integer status;

    private String permission;

    private String remark;
}
