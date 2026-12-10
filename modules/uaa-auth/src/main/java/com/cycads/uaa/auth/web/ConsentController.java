package com.cycads.uaa.auth.web;

import com.cycads.uaa.auth.config.UaaProperties;
import com.cycads.uaa.identity.entity.Scope;
import com.cycads.uaa.identity.service.ScopeService;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.endpoint.OAuth2ParameterNames;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationConsent;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationConsentService;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 授权同意页。表单提交回授权端点，由授权服务器完成同意记录持久化。
 */
@Controller
public class ConsentController {

    private final RegisteredClientRepository registeredClientRepository;
    private final OAuth2AuthorizationConsentService consentService;
    private final ScopeService scopeService;
    private final UaaProperties properties;

    public ConsentController(RegisteredClientRepository registeredClientRepository,
                             OAuth2AuthorizationConsentService consentService,
                             ScopeService scopeService,
                             UaaProperties properties) {
        this.registeredClientRepository = registeredClientRepository;
        this.consentService = consentService;
        this.scopeService = scopeService;
        this.properties = properties;
    }

    @GetMapping("/oauth2/consent")
    public String consent(@RequestParam(OAuth2ParameterNames.SCOPE) String scope,
                          @RequestParam(OAuth2ParameterNames.CLIENT_ID) String clientId,
                          @RequestParam(OAuth2ParameterNames.STATE) String state,
                          @RequestParam(name = OAuth2ParameterNames.USER_CODE, required = false) String userCode,
                          Authentication authentication, Model model) {

        RegisteredClient registeredClient = registeredClientRepository.findByClientId(clientId);
        if (registeredClient == null) {
            return "redirect:/access-denied?reason=unknown_client";
        }

        Set<String> approved = Optional.ofNullable(
                        consentService.findById(registeredClient.getId(), authentication.getName()))
                .map(OAuth2AuthorizationConsent::getScopes)
                .orElseGet(Set::of);

        Map<String, Scope> catalogue = scopeService.list().stream()
                .collect(Collectors.toMap(Scope::getCode, Function.identity(), (a, b) -> a));

        List<ScopeView> pending = new ArrayList<>();
        List<ScopeView> granted = new ArrayList<>();
        for (String code : new LinkedHashSet<>(List.of(scope.split(" ")))) {
            if (code.isBlank()) {
                continue;
            }
            Scope definition = catalogue.get(code);
            ScopeView view = new ScopeView(code,
                    definition == null ? code : definition.getName(),
                    definition == null ? null : definition.getDescription());
            if (approved.contains(code)) {
                granted.add(view);
            } else {
                pending.add(view);
            }
        }

        model.addAttribute("title", properties.getTitle());
        model.addAttribute("clientId", clientId);
        model.addAttribute("clientName", registeredClient.getClientName());
        model.addAttribute("state", state);
        model.addAttribute("userCode", userCode);
        model.addAttribute("principalName", authentication.getName());
        model.addAttribute("scopes", pending);
        model.addAttribute("previouslyApprovedScopes", granted);
        return "consent";
    }

    public record ScopeView(String code, String name, String description) {
    }
}
