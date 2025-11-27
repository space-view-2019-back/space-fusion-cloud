package com.sf.schedule.utils;

import cn.hutool.core.util.ObjectUtil;
import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;


@Slf4j
public class JsonUtil {

    public static String getChangeJson(String beforeJson, String afterJson) {
        return getChangeJson(beforeJson, afterJson, new ArrayList<>());
    }

    public static String getChangeJson(String beforeJson, String afterJson, List<String> ignoreFiled) {
        JSONObject jsonObject = new JSONObject(), afterJsonObject = JSONObject.parseObject(afterJson), beforeJsonObject = JSONObject.parseObject(beforeJson);
        afterJsonObject.keySet().stream().filter(jsonKey -> !ignoreFiled.contains(jsonKey)).forEach(jsonKey -> {
            Object afterObj = afterJsonObject.get(jsonKey);
            if (ObjectUtil.isNotNull(afterObj) && !afterObj.equals(beforeJsonObject.get(jsonKey))) {
                jsonObject.put(jsonKey, afterObj);
            }
        });
        return jsonObject.toJSONString();
    }

    public static String getBackJson(String beforeJson, String afterJson) {
        JSONObject jsonObject = new JSONObject(), afterJsonObject = JSONObject.parseObject(afterJson), beforeJsonObject = JSONObject.parseObject(beforeJson);
        afterJsonObject.keySet().forEach(jsonKey -> {
            Object afterObj = afterJsonObject.get(jsonKey), beforeObj = beforeJsonObject.get(jsonKey);
            if (ObjectUtil.isNotNull(afterObj) && !afterObj.equals(beforeObj)) {
                jsonObject.put(jsonKey, beforeObj);
            }
        });
        return jsonObject.toJSONString();
    }

}