package com.cooking.websrv;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.cooking")
@MapperScan("com.cooking.dao.mapper")
public class CookingWebsrvApplication {
    public static void main(String[] args) {
        SpringApplication.run(CookingWebsrvApplication.class, args);
    }
}
