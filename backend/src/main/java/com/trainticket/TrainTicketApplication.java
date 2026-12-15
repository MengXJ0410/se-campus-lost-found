package com.trainticket;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 车票预订系统后端启动类。
 */
@SpringBootApplication
@MapperScan("com.trainticket.mapper")
@EnableScheduling
public class TrainTicketApplication {

    public static void main(String[] args) {
        SpringApplication.run(TrainTicketApplication.class, args);
    }
}
