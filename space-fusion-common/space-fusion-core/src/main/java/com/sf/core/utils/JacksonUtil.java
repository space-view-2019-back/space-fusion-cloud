package com.sf.core.utils;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.ObjectMapperSingleton;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @program: sat_manager
 * @description:
 * @author: JiachengLai
 * @create: 2020-10-22
 **/
@Slf4j
public class JacksonUtil {
    /**
     * 将对象转换为 JSON 字符串。
     *
     * @param o 要序列化的对象
     * @return 对象的 JSON 字符串表示，如果处理失败返回空字符串
     */
    public static String toJsonString(Object o) {
        String json = "";
        try {
            json = ObjectMapperSingleton.getInstance().writeValueAsString(o);
        } catch (JsonProcessingException e) {
            e.printStackTrace();
        }
        return json;
    }

    /**
     * 将对象转换为 JSON 字符串。
     *
     * @param o 要序列化的对象
     * @return 对象的 JSON 字符串表示，如果处理失败则抛出异常
     */
    public static String toJsonStringStrictly(Object o) {
        try {
            return ObjectMapperSingleton.getInstance().writeValueAsString(o);
        } catch (JsonProcessingException e) {
           throw new InvalidParamException(e.getMessage());
        }
    }

    /**
     * 从 JSON 字符串解析为指定类型的对象。
     *
     * @param json  JSON 字符串
     * @param clazz 目标对象的类类型
     * @return 解析后的对象，如果解析失败则返回 null
     */
    public static <T> T parseObject(String json, Class<T> clazz) {
        if (StrUtil.isEmpty(json)) {
            return null;
        }
        try {
            return ObjectMapperSingleton.getInstance().readValue(json, clazz);
        } catch (JsonProcessingException e) {
           log.error(e.getMessage());
        }
        return null;
    }

    /**
     * 从 JSON 字符串解析为指定类型的对象。
     *
     * @param json  JSON 字符串
     * @param clazz 目标对象的类类型
     * @return 解析后的对象，如果解析失败则抛出异常
     */
    public static <T> T parseObjectStrictly(String json, Class<T> clazz) {
        try {
            return ObjectMapperSingleton.getInstance().readValue(json, clazz);
        } catch (Exception e) {
           throw new InvalidParamException(e.getMessage());
        }
    }

    /**
     * 从对象的字符串表示解析为指定类型的对象。
     *
     * @param json  对象的字符串表示
     * @param clazz 目标对象的类类型
     * @return 解析后的对象，如果解析失败则返回 null
     */
    public static <T> T parseObject(Object json, Class<T> clazz) {
        if (ObjectUtil.isNull(json)) {
            return null;
        }
        return parseObject(json.toString(), clazz);
    }

    /**
     * 从 JSON 字符串解析为指定类型的对象，使用 TypeReference 指定复杂类型。
     *
     * @param json         JSON 字符串
     * @param valueTypeRef 类型引用，用于指定复杂类型
     * @return 解析后的对象，如果解析失败则返回 null
     */
    public static <T> T parseObject(String json, TypeReference<T> valueTypeRef) {
        try {
            return ObjectMapperSingleton.getInstance().readValue(json, valueTypeRef);
        } catch (JsonProcessingException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * 将 JSON 对象转换为 List 集合。
     *
     * @param json  JSON 对象
     * @param clazz List 中元素的类型
     * @return 解析后的 List 集合，如果解析失败则返回 null
     */
    public static <T> List<T> jsonToList(Object json, Class<T> clazz) {
        if (ObjectUtil.isNull(json)) {
            return null;
        }
        return jsonToList(json.toString(), clazz);
    }

    /**
     * 将 JSON 字符串转换为 Set 集合。
     *
     * @param json  JSON 字符串
     * @param clazz Set 中元素的类型
     * @return 解析后的 Set 集合，如果解析失败则返回 null
     */
    public static <T> Set<T> jsonToSet(String json, Class<T> clazz) {
        Set<T> set = null;
        ObjectMapper mapper = ObjectMapperSingleton.getInstance();
        try {
            JavaType t = mapper.getTypeFactory().constructParametricType(Set.class, clazz);
            set = mapper.readValue(json, t);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return set;
    }

    /**
     * 将 JSON 字符串转换为 List 集合。
     *
     * @param json  JSON 字符串
     * @param clazz List 中元素的类型
     * @return 解析后的 List 集合，如果解析失败则返回 null
     */
    public static <T> List<T> jsonToList(String json, Class<T> clazz) {
        if(StrUtil.isEmpty(json)){
         return null;
        }
        List<T> list = null;
        ObjectMapper mapper = ObjectMapperSingleton.getInstance();
        try {
            JavaType t = mapper.getTypeFactory().constructParametricType(List.class, clazz);
            list = mapper.readValue(json, t);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    /**
     * 将 JSON 字符串转换为 Map 集合。
     *
     * @param json       JSON 字符串
     * @param keyClazz   Map 键的类型
     * @param valueClazz Map 值的类型
     * @return 解析后的 Map 集合，如果解析失败则返回 null
     */
    public static <K, V> Map<K, V> jsonToMap(String json, Class<K> keyClazz, Class<V> valueClazz) {
        Map<K, V> map = null;
        ObjectMapper mapper = ObjectMapperSingleton.getInstance();
        try {
            JavaType t = mapper.getTypeFactory().constructParametricType(Map.class, keyClazz, valueClazz);
            map = mapper.readValue(json, t);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return map;
    }
}
