package com.approval;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.approval.repository")
public class ApprovalPlatformApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApprovalPlatformApplication.class, args);
    }
}
