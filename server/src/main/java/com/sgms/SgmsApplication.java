package com.sgms;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.sgms.mapper")
public class SgmsApplication {
    public static void main(String[] args) {
        SpringApplication.run(SgmsApplication.class, args);
    }
}
