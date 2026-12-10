package com.cycads.uaa.admin.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * OpenAPI 文档配置。
 *
 * <p>管理接口统一挂在 {@code /admin/api} 下，均要求 {@code ROLE_ADMIN}。
 * 文档端点本身走会话认证：浏览器先登录控制台，Swagger UI 的请求会自动携带会话 Cookie；
 * 用 curl 等工具调用时，需先取得会话 Cookie 再附带。生产环境可通过
 * {@code springdoc.api-docs.enabled=false} 整体关闭。</p>
 */
@Configuration
public class OpenApiConfiguration {

    /**
     * 文档元信息：标题、版本、鉴权说明与责任声明。
     */
    @Bean
    public OpenAPI uaaOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Portico 统一认证中心 · 管理 API")
                        .version("1.0.0")
                        .description("""
                                覆盖应用（客户端）、用户、组织、角色、权限、Scope、会话、密钥与审计的管理接口。

                                **鉴权方式**
                                1. 浏览器访问前先登录 `/login`，会话 Cookie 会自动随请求发送；
                                2. 脚本调用需先通过 `POST /login` 获取会话，再携带 Cookie；
                                3. 所有 `/admin/api/**` 接口要求 `ROLE_ADMIN`。

                                **接入方须知**
                                应用注册、密钥重置、回调地址变更都通过本 API 完成，修改后立即生效，无需重启认证中心。
                                """)
                        .contact(new Contact().name("平台研发组"))
                        .license(new License().name("内部使用")))
                .servers(List.of(new Server().url("/").description("当前实例")));
    }
}
