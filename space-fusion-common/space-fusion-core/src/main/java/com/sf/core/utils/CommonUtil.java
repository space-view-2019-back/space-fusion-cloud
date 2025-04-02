package com.sf.core.utils;

import cn.hutool.core.net.NetUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

public class CommonUtil {

    public static <T> Page<T> copyPage(Page<?> srcPage, List<T> dataList) {
        Page<T> retPage = Page.of(srcPage.getCurrent(), srcPage.getSize(), srcPage.getTotal());
        retPage.setRecords(dataList);
        return retPage;
    }

    public static String getClientIP(HttpServletRequest request, String... otherHeaderNames) {
        String[] headers = new String[]{"X-Forwarded-For", "X-Real-IP", "Proxy-Client-IP", "WL-Proxy-Client-IP", "HTTP_CLIENT_IP", "HTTP_X_FORWARDED_FOR"};
        if (cn.hutool.core.util.ArrayUtil.isNotEmpty(otherHeaderNames)) {
            headers = ArrayUtil.addAll(headers, otherHeaderNames);
        }

        return getClientIPByHeader(request, headers);
    }

    public static String getClientIPByHeader(HttpServletRequest request, String... headerNames) {
        String[] var3 = headerNames;
        int var4 = headerNames.length;

        String ip;
        for (int var5 = 0; var5 < var4; ++var5) {
            String header = var3[var5];
            ip = request.getHeader(header);
            if (!NetUtil.isUnknown(ip)) {
                return NetUtil.getMultistageReverseProxyIp(ip);
            }
        }

        ip = request.getRemoteAddr();
        return NetUtil.getMultistageReverseProxyIp(ip);
    }

    public static String getSatelliteReg(Long satelliteId) {
        return String.format("\"%s\"", satelliteId);
    }

    public static String handleEmpty(String data) {
        return StrUtil.isBlank(data) ? StrUtil.EMPTY : data;
    }

    public static Long handleId(Long id) {
        return ObjectUtil.isNull(id) ? IdUtil.getSnowflakeNextId() : id;
    }

}