package com.cycads.uaa.auth.web;

import com.cycads.uaa.auth.config.UaaProperties;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;

/**
 * Web 层配置：控制台静态资源与单页应用路由回退。
 */
@Controller
public class WebConfiguration implements WebMvcConfigurer {

    private final UaaProperties properties;

    public WebConfiguration(UaaProperties properties) {
        this.properties = properties;
    }

    @GetMapping("/")
    public String home() {
        return "redirect:" + properties.getConsolePath();
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/admin", "/admin/", "/admin/**")
                .addResourceLocations("classpath:/static/admin/")
                .resourceChain(true)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String resourcePath, Resource location) throws IOException {
                        if (resourcePath == null || resourcePath.isBlank() || resourcePath.endsWith("/")) {
                            return new ClassPathResource("/static/admin/index.html");
                        }
                        Resource requested = location.createRelative(resourcePath);
                        if (requested.exists() && requested.isReadable() && !requested.getFilename().isEmpty()) {
                            return requested;
                        }
                        return new ClassPathResource("/static/admin/index.html");
                    }
                });
    }
}
