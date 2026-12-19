package com.yanzihao.hrms;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.yanzihao.hrms.mapper")
public class HrmsLiteApplication {

    public static void main(String[] args) {
        SpringApplication.run(HrmsLiteApplication.class, args);
    }
}
