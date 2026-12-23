package com.cooking.websrv;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 应用启动入口：扫描 com.cooking 全部组件，Mapper 接口扫描 com.cooking.dao.mapper。
 */
@SpringBootApplication(scanBasePackages = "com.cooking")
@MapperScan("com.cooking.dao.mapper")
public class CookingWebsrvApplication {
    /**
     * 启动 Spring Boot 应用。
     *
     * @param args 命令行参数
     */
    public static void main(String[] args) {
        SpringApplication.run(CookingWebsrvApplication.class, args);
    }
}