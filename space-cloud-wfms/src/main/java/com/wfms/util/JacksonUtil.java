package com.wfms.util;

import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wfms.factory.ObjectMapperSingleton;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;


public class JacksonUtil {
    public static String toJsonString(Object o) {
        String json = "";
        try {
            json = ObjectMapperSingleton.getInstance().writeValueAsString(o);
        } catch (JsonProcessingException e) {
            e.printStackTrace();
        }
        return json;
    }

    public static <T> T parseObject(String json, Class<T> clazz) {
        if (StrUtil.isNotBlank(json)) {
            try {
                return ObjectMapperSingleton.getInstance().readValue(json, clazz);
            } catch (JsonProcessingException e) {
                e.printStackTrace();
            }
        }
        return null;
    }

    public static <T> T parseObject(String json, TypeReference<T> valueTypeRef) {
        try {
            return ObjectMapperSingleton.getInstance().readValue(json, valueTypeRef);
        } catch (JsonProcessingException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * json 转 List<T>
     */
    public static <T> List<T> jsonToList(String json, Class<T> clazz) {
        if (StrUtil.isNotBlank(json)) {
            ObjectMapper mapper = ObjectMapperSingleton.getInstance();
            try {
                JavaType t = mapper.getTypeFactory().constructParametricType(List.class, clazz);
                return mapper.readValue(json, t);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>();
    }

    public static <T> Set<T> jsonToSet(String json, Class<T> clazz) {
        if (StrUtil.isNotBlank(json)) {
            ObjectMapper mapper = ObjectMapperSingleton.getInstance();
            try {
                JavaType t = mapper.getTypeFactory().constructParametricType(Set.class, clazz);
                return mapper.readValue(json, t);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new HashSet<>();
    }
}
