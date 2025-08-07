package com.ht.mq.utils;

import com.esotericsoftware.kryo.Kryo;
import com.esotericsoftware.kryo.io.Input;
import com.esotericsoftware.kryo.io.Output;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Kryo 序列化工具类（线程安全）
 */
public class KryoUtils {

    // 使用 ThreadLocal 保证 Kryo 实例的线程安全
    private static final ThreadLocal<Kryo> kryoThreadLocal = ThreadLocal.withInitial(() -> {
        Kryo kryo = new Kryo();
        // 配置项（根据需求调整）
        kryo.setRegistrationRequired(false); // 关闭类注册（允许序列化任意类）
        kryo.setReferences(true);            // 支持循环引用
        return kryo;
    });

    private static final ConcurrentHashMap<String, String> classCacheMap = new ConcurrentHashMap<>();

    /**
     * 序列化对象为字节数组
     *
     * @param obj 要序列化的对象
     * @return 序列化后的字节数组（如果 obj 为 null，返回空数组）
     */
    public static byte[] serialize(Object obj) {
        if (obj == null) return new byte[0];
        registerClass(obj.getClass());
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             Output output = new Output(baos)) {

            Kryo kryo = kryoThreadLocal.get();
            kryo.writeClassAndObject(output, obj); // 写入类和对象
            output.flush();
            return baos.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Kryo serialization failed", e);
        }
    }

    /**
     * 反序列化字节数组为对象
     *
     * @param bytes 序列化后的字节数组
     * @return 反序列化的对象（如果 bytes 为 null 或空，返回 null）
     */
    @SuppressWarnings("unchecked")
    public static <T> T deserialize(byte[] bytes) {
        if (bytes == null || bytes.length == 0) return null;

        try (ByteArrayInputStream bais = new ByteArrayInputStream(bytes);
             Input input = new Input(bais)) {

            Kryo kryo = kryoThreadLocal.get();
            return (T) kryo.readClassAndObject(input); // 读取类和对象

        } catch (Exception e) {
            throw new RuntimeException("Kryo deserialization failed", e);
        }
    }

    /**
     * 反序列化字节数组为对象
     *
     * @param bytes 序列化后的字节数组
     * @return 反序列化的对象（如果 bytes 为 null 或空，返回 null）
     */
    @SuppressWarnings("unchecked")
    public static <T> T deserialize(byte[] bytes,Class<?> clazz) {
        registerClass(clazz);
         return   deserialize(bytes);
    }

    /**
     * 注册类（可选 - 提高已知类的序列化性能）
     *
     * @param clazz 要注册的类
     */
    public static void registerClass(Class<?> clazz) {
        if (classCacheMap.contains(clazz.getName())) return;

        register(clazz);
    }

    public static void registerClass(Class<?> ...  clazzs) {
        for (Class<?> clazz : clazzs) {
            if (classCacheMap.contains(clazz.getName())) continue;
            register(clazz);
        }

    }

    private static void register(Class<?> clazz) {
        Kryo kryo = kryoThreadLocal.get();
        kryo.register(clazz);
        classCacheMap.put(clazz.getName(), clazz.getName());
    }
}
