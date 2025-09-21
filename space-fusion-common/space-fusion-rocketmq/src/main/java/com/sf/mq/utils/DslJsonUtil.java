package com.sf.mq.utils;

import cn.hutool.core.util.ArrayUtil;
import com.dslplatform.json.DslJson;
import com.dslplatform.json.JsonWriter;
import com.dslplatform.json.runtime.Generics;
import com.dslplatform.json.runtime.Settings;

import java.io.IOException;
import java.lang.reflect.ParameterizedType;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;


/**
 * 一个基于 dsl-json 的高性能JSON序列化工具类。
 * <p>
 * 此工具类使用静态初始化的 DslJson 实例，该实例配置为使用编译时数据绑定以获得最佳性能。
 * 所有需要序列化/反序列化的模型都必须使用 @CompiledJson 注解。
 */
public final class DslJsonUtil {

    /**
     * 核心 DslJson 实例。
     * 它被配置为使用在编译时 (@CompiledJson) 生成的格式化器。
     * 这个静态实例是线程安全的，应当在全局复用。
     */
    private static final DslJson<Object> dslJson = new DslJson<>(Settings.basicSetup());

    /**
     * 使用 ThreadLocal 为每个线程缓存一个 JsonWriter，以避免为每个调用创建新缓冲区，
     * 从而减少对象创建和GC压力。
     */
    private static final ThreadLocal<JsonWriter> writer = ThreadLocal.withInitial(dslJson::newWriter);

    /**
     * 私有构造函数，防止该工具类被实例化。
     */
    private DslJsonUtil() {
    }

    /**
     * 将任意对象序列化为JSON字符串。
     *
     * @param object 要序列化的对象 (可以是简单对象, List, Map等)。
     * @return 对象的JSON字符串表示；如果对象为null，则返回 "null"。
     */
    public static String serialize(Object object) {
        if (object == null) {
            return "null";
        }
        JsonWriter localWriter = writer.get();
        localWriter.reset();
        try {
            // dslJson 实例知道如何序列化所有 @CompiledJson 注解的对象
            dslJson.serialize(localWriter, object);
            return localWriter.toString();
        } catch (IOException e) {
            // 对于基于字符串的写入器，这几乎不可能发生
            throw new RuntimeException("序列化对象到JSON时失败", e);
        }
    }

    /**
     * 将JSON字符串反序列化为指定类型的简单对象。
     *
     * @param json  JSON字符串。
     * @param clazz 目标对象的Class。
     * @param <T>   目标对象的类型。
     * @return 目标类的实例；如果json为null或为空，则返回null。
     */
    public static <T> T deserialize(String json, Class<T> clazz) {
        if (json == null || json.isEmpty()) {
            return null;
        }
        try {
            byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
            return dslJson.deserialize(clazz, bytes, bytes.length);
        } catch (IOException e) {
            throw new RuntimeException("反序列化JSON到对象失败, 目标类型: " + clazz.getSimpleName(), e);
        }
    }

    /**
     * 将JSON字符串反序列化为指定类型的简单对象。
     *
     * @param bytes  字节。
     * @param clazz 目标对象的Class。
     * @param <T>   目标对象的类型。
     * @return 目标类的实例；如果json为null或为空，则返回null。
     */
    public static <T> T deserialize(byte[] bytes, Class<T> clazz) {
        if (ArrayUtil.isNotEmpty(bytes)) {
            try {
                return dslJson.deserialize(clazz, bytes, bytes.length);
            } catch (IOException e) {
                throw new RuntimeException("反序列化JSON到对象失败, 目标类型: " + clazz.getSimpleName(), e);
            }
        }
        return null;
    }

    /**
     * 将JSON数组字符串反序列化为指定元素类型的List。
     *
     * @param json         JSON数组字符串。
     * @param elementClass List中元素的Class类型。
     * @param <T>          List中元素的类型。
     * @return 包含指定类型元素的List实例；如果json为null或为空，则返回null。
     */
    public static <T> List<T> deserializeList(String json, Class<T> elementClass) {
        if (json == null || json.isEmpty()) {
            return null;
        }
        try {
            byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
            // [修正] 使用 dsl-json 专门为List提供的 deserializeList 方法
            return dslJson.deserializeList(elementClass, bytes, bytes.length);
        } catch (IOException e) {
            throw new RuntimeException("反序列化JSON到List失败, 元素类型: " + elementClass.getSimpleName(), e);
        }
    }

    /**
     * 将JSON对象字符串反序列化为指定键值类型的Map。
     *
     * @param json       JSON对象字符串。
     * @param keyClass   Map中键(Key)的Class类型。
     * @param valueClass Map中值(Value)的Class类型。
     * @param <K>        Map中键的类型。
     * @param <V>        Map中值的类型。
     * @return 包含指定键值类型元素的Map实例；如果json为null或为空，则返回null。
     */
    public static <K, V> Map<K, V> deserializeMap(String json, Class<K> keyClass, Class<V> valueClass) {
        if (json == null || json.isEmpty()) {
            return null;
        }
        try {
            byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
            // [修正] 关键步骤: 使用 dsl-json 的 Generics 工具类来手动构建 Map 的完整泛型类型。
            ParameterizedType mapType = Generics.makeParameterizedType(Map.class, keyClass, valueClass);
            // 调用通用的 deserialize 方法，并传入我们构建的完整泛型 Type。
            return (Map<K, V>) dslJson.deserialize(mapType, bytes, bytes.length);
        } catch (IOException e) {
            throw new RuntimeException("反序列化JSON到Map失败, 键类型: " + keyClass.getSimpleName() + ", 值类型: " + valueClass.getSimpleName(), e);
        }
    }

}
