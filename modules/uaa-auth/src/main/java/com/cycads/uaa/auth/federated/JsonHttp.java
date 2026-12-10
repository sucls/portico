package com.cycads.uaa.auth.federated;

import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.StringJoiner;

/**
 * 访问上游身份源的最小 HTTP 封装（JDK HttpClient，不额外引依赖）。
 *
 * <p>不跟随重定向：协议里的 302 必须由我们自己控制，否则会丢掉 state。</p>
 */
@Component
public class JsonHttp {

    /** 上游响应。 */
    public record Response(int status, String body) {
        public boolean ok() {
            return status >= 200 && status < 300;
        }
    }

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    public Response get(String url, Map<String, String> headers) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(10)).GET();
        headers.forEach(builder::header);
        return send(builder.build());
    }

    public Response postForm(String url, Map<String, String> form, Map<String, String> headers) {
        StringJoiner joiner = new StringJoiner("&");
        form.forEach((k, v) -> joiner.add(encode(k) + "=" + encode(v)));
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(joiner.toString(), StandardCharsets.UTF_8));
        headers.forEach(builder::header);
        return send(builder.build());
    }

    public static String encode(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    private Response send(HttpRequest request) {
        try {
            HttpResponse<String> response = client.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return new Response(response.statusCode(), response.body());
        } catch (Exception e) {
            throw new FederatedLoginException("调用上游身份源失败：" + e.getMessage());
        }
    }
}
