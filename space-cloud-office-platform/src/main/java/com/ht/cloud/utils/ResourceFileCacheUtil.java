package com.ht.cloud.utils;

import com.sf.core.exception.InvalidParamException;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class ResourceFileCacheUtil {

    // 缓存：key 为资源路径，value 为缓存的内容（文本或字节数组）
    private static final Map<String, String> cacheMap = new ConcurrentHashMap<>();

    /**
     * 读取文本资源（UTF-8），JAR 包兼容
     * @param resourcePath classpath 相对路径，如 "config/example.txt"
     */
    public static String getText(String resourcePath) {
        return cacheMap.computeIfAbsent(resourcePath, path -> {
            try (InputStream is = getResourceAsStream(path);
                 BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                return reader.lines().collect(Collectors.joining("\n"));
            } catch (Exception e) {
               throw new InvalidParamException("读取资源失败：" + path, e);
            }
        });
    }

    /**
     * 读取资源输入流，兼容 JAR
     */
    private static InputStream getResourceAsStream(String path) {
        InputStream is = Thread.currentThread().getContextClassLoader().getResourceAsStream(path);
        if (is == null) {
            throw new IllegalArgumentException("资源文件未找到: " + path);
        }
        return is;
    }

}
