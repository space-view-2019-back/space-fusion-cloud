package com.sf.suite.config;

import com.fasterxml.jackson.annotation.JsonIgnore;

import com.sf.suite.util.AESUtil;
import com.sf.suite.util.JacksonUtil;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.nio.file.Path;
import java.util.concurrent.ConcurrentHashMap;

@Data
@NoArgsConstructor
public  class ReplaceData {
    /**
     * 文件路径
     */
    private String curFilePath;

    /**
     * 是否内容异常
     */
    private boolean contentError;


    /**
     * 旧值喝新值的映射
     * KEY(新值)
     * value(旧值)
     */
    private ConcurrentHashMap<String, String> replaceHistory = new ConcurrentHashMap<>();


    public static ReplaceData contentError(String curFilePath) {
        return new ReplaceData(curFilePath, true);
    }

    public static ReplaceData nameError(String curFilePath) {
        return new ReplaceData(curFilePath, false);
    }


    private Path dst;

    public ReplaceData(String curFilePath, boolean textError) {
        this.curFilePath = curFilePath;
        this.contentError = textError;
    }

    public void putData(String key, String value) {
        replaceHistory.put(key, value);
    }

    public String toAesJson() {
            return AESUtil.encrypt(JacksonUtil.toJsonString(this));
//        return JacksonUtil.toJsonString(this);
    }

    public boolean hasData() {
        return !replaceHistory.isEmpty();
    }

    public static ReplaceData getAesJson(String json) {
            return JacksonUtil.parseObject(AESUtil.decrypt(json),ReplaceData.class);
//        return JacksonUtil.parseObject(json, ReplaceData.class);
    }
}