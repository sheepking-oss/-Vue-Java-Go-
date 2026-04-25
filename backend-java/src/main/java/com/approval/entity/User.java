package com.approval.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user")
public class User extends BaseEntity {

    private static final long serialVersionUID = 1L;

    private String username;

    private String password;

    private String name;

    private String avatar;

    private String email;

    private String phone;

    private Long departmentId;

    private Long positionId;

    private Integer status;

    private LocalDate lastLoginTime;
}
