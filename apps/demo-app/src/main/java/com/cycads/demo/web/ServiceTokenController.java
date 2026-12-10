package com.cycads.demo.web;

import com.cycads.uaa.client.UaaClientProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;

/**
 * 服务间调用演示：用客户端凭据直接换取令牌，不涉及用户登录。
 *
 * <p>对应接入方式 B。授权码客户端通常不允许此模式，因此单独支持一组 SERVICE 客户端配置。</p>
 */
@Controller
public class ServiceTokenController {

    private final UaaClientProperties properties;
    private final String serviceClientId;
    private final String serviceClientSecret;
    private final RestClient restClient = RestClient.create();

    public ServiceTokenController(UaaClientProperties properties,
                                  @Value("${uaa.demo.service-client-id:}") String serviceClientId,
                                  @Value("${uaa.demo.service-client-secret:}") String serviceClientSecret) {
        this.properties = properties;
        this.serviceClientId = serviceClientId;
        this.serviceClientSecret = serviceClientSecret;
    }

    @GetMapping("/demo/service-token")
    public String serviceToken(Model model) {
        String clientId = serviceClientId == null || serviceClientId.isBlank()
                ? properties.getClientId() : serviceClientId;
        String secret = serviceClientSecret == null || serviceClientSecret.isBlank()
                ? properties.getClientSecret() : serviceClientSecret;

        model.addAttribute("issuer", properties.getIssuer());
        model.addAttribute("clientId", clientId);

        if (secret == null || secret.isBlank()) {
            model.addAttribute("error", "未配置 SERVICE 客户端密钥，无法演示客户端凭据模式。");
            return "service-token";
        }

        long startedAt = System.currentTimeMillis();
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = restClient.post()
                    .uri(properties.getIssuer() + "/oauth2/token")
                    .headers(headers -> headers.setBasicAuth(clientId, secret))
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .accept(MediaType.APPLICATION_JSON)
                    .body("grant_type=client_credentials&scope=openid")
                    .retrieve()
                    .body(Map.class);

            long elapsed = System.currentTimeMillis() - startedAt;
            String token = response == null ? null : String.valueOf(response.get("access_token"));
            model.addAttribute("elapsed", elapsed);
            model.addAttribute("tokenType", response == null ? null : response.get("token_type"));
            model.addAttribute("expiresIn", response == null ? null : response.get("expires_in"));
            model.addAttribute("scope", response == null ? null : response.get("scope"));
            model.addAttribute("tokenPreview", token == null ? null
                    : token.substring(0, Math.min(48, token.length())) + "…");
            model.addAttribute("tokenLength", token == null ? 0 : token.length());
        } catch (RestClientResponseException e) {
            model.addAttribute("error", "认证中心返回 " + e.getStatusCode().value() + "：" + e.getResponseBodyAsString());
        } catch (Exception e) {
            model.addAttribute("error", "调用失败：" + e.getMessage());
        }
        return "service-token";
    }
}
