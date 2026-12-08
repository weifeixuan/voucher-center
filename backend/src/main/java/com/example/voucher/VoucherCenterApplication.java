package com.example.voucher;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 业务凭证中台启动类。
 *
 * <p>包结构见《业务凭证中台_架构与方案设计》第 2 节：common、config、auth 是全局内容，
 * module 下每个业务模块内部再分 controller、service、domain、infrastructure 四层。
 */
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
public class VoucherCenterApplication {

    public static void main(String[] args) {
        SpringApplication.run(VoucherCenterApplication.class, args);
    }
}
