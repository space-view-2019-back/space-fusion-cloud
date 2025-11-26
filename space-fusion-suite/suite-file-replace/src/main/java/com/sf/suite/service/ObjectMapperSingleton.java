package com.sf.suite.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sf.suite.config.json.BaseJacksonConfig;

/**
 * @program: sat_manager
 * @description: fastjson objectmapper 单例
 * @author: JiachengLai
 * @create: 2020-10-22
 **/

public class ObjectMapperSingleton {
    private ObjectMapperSingleton() {
    }

    // 主要是使用了 嵌套类可以访问外部类的静态属性和静态方法 的特性
    private static class Holder {
        private static ObjectMapper instance = BaseJacksonConfig.createObjectMapper();
    }

    public static ObjectMapper getInstance() {
        return Holder.instance;
    }
}
