package com.kaoyan.study;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/** AI 考研学习管理系统 · 后端启动类 */
@EnableScheduling
@MapperScan("com.kaoyan.study.mapper")
@SpringBootApplication
public class KaoyanApplication {
    public static void main(String[] args) {
        SpringApplication.run(KaoyanApplication.class, args);
    }
}
