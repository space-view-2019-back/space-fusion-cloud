package com.ht.cloud.util;


import cn.hutool.core.io.resource.ResourceUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;

/**
 * @program: sat_manager
 * @description: Http请求工具类
 * @author: JiachengLai
 * @create: 2020-05-27
 **/

@Slf4j
public class HttpUtil extends cn.hutool.http.HttpUtil {

    public static final String SYSTEM_ADMIN_KEY = "qxsjAdmin@2022";

    public static String SYSTEM_KEY;

    public static void initSystemKey() {
        /* 生成系统内置秘钥 */
        String rsaPubKey = ResourceUtil.readUtf8Str("pub.key");
        rsaPubKey = RSAUtil.extractPKCS8(rsaPubKey);
        SYSTEM_KEY = RSAUtil.encryptToBin(SYSTEM_ADMIN_KEY, rsaPubKey);
    }

    /**
     * 通过网关请求项目内接口
     *
     * @param url        请求地址，例如：http://127.0.0.1:7000/sat-telemetry/telemetryFrame/playBackObsDat
     * @param paramsJson 入参,from-传Map<String, Object>的JSON json-传对象的JSON
     */
    public static String requestByGateway(String url, Map<String, Object> paramsJson) {
        String response = HttpRequest
                .post(url)
                .header("systemKey", SYSTEM_KEY)
                .form(paramsJson)
                .execute()
                .body();
        log.info("请求参数{} ，返回 {}", paramsJson, response);
        /* 处理void类型响应 */
        if (StrUtil.isEmpty(response)) {
            return null;
        }
        try {
            /* 处理响应是CommonResponse的情况 */
            JSONObject retJson = JSONUtil.parseObj(response);
            if (retJson.getBool("status")) {
                return retJson.getStr("info");
            }
        } catch (Exception e) {
            log.error("返回错误数据 {}", response);
        }
        /* 处理响应是其他对象的情况 */
        return null;
    }
}
