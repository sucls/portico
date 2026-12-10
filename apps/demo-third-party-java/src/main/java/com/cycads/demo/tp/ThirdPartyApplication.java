package com.cycads.demo.tp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * Spring Boot 版接入示例：有 Spring Boot（MVC + 内嵌 Tomcat + Thymeleaf），
 * 但**没有** {@code spring-boot-starter-oauth2-client}，也没有本工程的 SDK。
 * 协议交互全部在 {@link OAuthClient} 里，用 JDK 的 HttpClient / Signature 手写。
 *
 * <p>运行：{@code java -jar apps/demo-third-party-java/target/demo-third-party-java.jar}</p>
 */
@SpringBootApplication
@EnableConfigurationProperties(OAuthProperties.class)
public class ThirdPartyApplication {

    public static void main(String[] args) {
        SpringApplication.run(ThirdPartyApplication.class, args);
    }
}
