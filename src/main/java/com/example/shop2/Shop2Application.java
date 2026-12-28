package com.example.shop2;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.example.shop2.mapper")
public class Shop2Application {

    public static void main(String[] args) {
        SpringApplication.run(Shop2Application.class, args);
    }

}
