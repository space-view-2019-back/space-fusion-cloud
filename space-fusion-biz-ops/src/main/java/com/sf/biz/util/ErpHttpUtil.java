package com.sf.biz.util;

import cn.hutool.core.util.StrUtil;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

/**
 * ERP 接口调用工具（Cookie 认证）
 *
 * @author Wh
 * @since 2026-11-23
 */
@Slf4j
public final class ErpHttpUtil {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(15);

    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(120);

    private static final String USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";

    /**
     * ERP 服务端使用自签名证书，客户端固定其证书作为信任锚（详见 {@link ErpSslContextFactory}）
     */
    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(CONNECT_TIMEOUT)
            .followRedirects(HttpClient.Redirect.NORMAL)
            .sslContext(ErpSslContextFactory.create())
            .build();

    private ErpHttpUtil() {
    }

    /**
     * 表单方式 POST 请求（ERP 单据列表接口）
     *
     * @param url    请求地址
     * @param form   表单参数
     * @param cookie 登录态 Cookie，可为空
     * @return 响应报文
     */
    public static String postForm(String url, Map<String, String> form, String cookie) throws IOException, InterruptedException {
        HttpRequest request = baseBuilder(url, cookie)
                .header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(encodeForm(form), StandardCharsets.UTF_8))
                .build();
        return send(request);
    }

    /**
     * JSON 方式 POST 请求（ERP 内部服务获取 Cookie）
     *
     * @param url  请求地址
     * @param json 请求体
     * @return 响应报文
     */
    public static String postJson(String url, String json) throws IOException, InterruptedException {
        HttpRequest request = baseBuilder(url, null)
                .header("Content-Type", "application/json; charset=UTF-8")
                .header("X-Inner-Token", "erp-inner-secret-2026")
                .POST(HttpRequest.BodyPublishers.ofString(StrUtil.isBlank(json) ? "" : json, StandardCharsets.UTF_8))
                .build();
        return send(request);
    }

    private static HttpRequest.Builder baseBuilder(String url, String cookie) {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(REQUEST_TIMEOUT)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json, text/plain, */*");
        if (StrUtil.isNotBlank(cookie)) {
            builder.header("Cookie", cookie);
        }
        return builder;
    }

    private static String send(HttpRequest request) throws IOException, InterruptedException {
        HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            String body = StrUtil.maxLength(response.body(), 500);
            throw new IOException("ERP接口请求失败，地址:" + request.uri() + "，状态码:" + response.statusCode() + "，报文:" + body);
        }
        return response.body();
    }

    /**
     * 表单参数编码
     *
     * @param form 表单参数
     * @return url 编码后的报文
     */
    private static String encodeForm(Map<String, String> form) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : form.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null) {
                continue;
            }
            if (!sb.isEmpty()) {
                sb.append('&');
            }
            sb.append(URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8))
                    .append('=')
                    .append(URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8));
        }
        return sb.toString();
    }

}
