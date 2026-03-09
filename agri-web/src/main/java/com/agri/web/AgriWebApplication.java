package com.agri.web;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@ComponentScan(basePackages = {"com.agri"})
@MapperScan("com.agri.service.mapper")
public class AgriWebApplication {

    public static void main(String[] args) {
        SpringApplication.run(AgriWebApplication.class, args);
    }

}
