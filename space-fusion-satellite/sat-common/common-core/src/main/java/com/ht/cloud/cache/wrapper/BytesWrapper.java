package com.ht.cloud.cache.wrapper;

import java.util.Arrays;

/**
 * @program: sat-manager-cloud
 * @description: 自定义byte[]包装类，重写hashCode和equals方法
 * @author: JiachengLai
 * @create: 2023-10-20
 **/
public class BytesWrapper {
    private final byte[] bytes;

    public BytesWrapper(byte[] bytes) {
        this.bytes = bytes;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BytesWrapper that = (BytesWrapper) o;
        return Arrays.equals(bytes, that.bytes);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(bytes);
    }
}
