package com.cycads.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 第三方系统接入测试应用。
 *
 * <p>模拟一个业务系统：通过授权码流程接入统一认证中心，同时对外提供基于 JWT 的受保护 API。</p>
 */
@SpringBootApplication
public class DemoApplication {

    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, args);
    }
}
