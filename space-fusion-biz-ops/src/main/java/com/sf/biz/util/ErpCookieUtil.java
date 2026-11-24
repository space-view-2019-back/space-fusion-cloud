package com.sf.biz.util;

import cn.hutool.core.util.StrUtil;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * <p>
 * ERP Cookie 归一化工具
 * </p>
 * <p>
 * 内部服务返回的 Cookie 报文是「变更序列」而非最终 Cookie：
 * 形如 {@code stored_company=deleted; stored_iworker=deleted; stored_company=97306; stored_iworker=%7B...%7D}，
 * 其中 {@code 名称=deleted} 表示该 Cookie 已被删除。
 * 直接透传给 ERP 会被解析为同名 Cookie 的首个取值，导致取到 {@code deleted} 而判定未登录。
 * </p>
 * <p>
 * 此处按 Cookie 罐（cookie jar）语义按序应用：{@code deleted} 表示移除该 Cookie，其余表示写入该 Cookie，
 * 最终输出每个名称唯一取值的 Cookie 报文。
 * </p>
 *
 * @author Wh
 * @since 2026-11-23
 */
public final class ErpCookieUtil {

    /**
     * Cookie 删除标记取值
     */
    private static final String DELETED_MARK = "deleted";

    private ErpCookieUtil() {
    }

    /**
     * 按 Cookie 罐语义归一化 Cookie 报文
     *
     * @param rawCookie 原始 Cookie 报文，可为空
     * @return 归一化后的 Cookie 报文，每个名称唯一取值
     */
    public static String normalize(String rawCookie) {
        if (StrUtil.isBlank(rawCookie)) {
            return StrUtil.nullToEmpty(rawCookie);
        }
        Map<String, String> jar = new LinkedHashMap<>();
        for (String part : rawCookie.split(";")) {
            String item = part.trim();
            if (item.isEmpty()) {
                continue;
            }
            int index = item.indexOf('=');
            if (index <= 0) {
                continue;
            }
            String name = item.substring(0, index).trim();
            String value = item.substring(index + 1).trim();
            if (name.isEmpty()) {
                continue;
            }
            if (DELETED_MARK.equals(value)) {
                jar.remove(name);
            } else {
                jar.put(name, value);
            }
        }
        if (jar.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : jar.entrySet()) {
            if (!sb.isEmpty()) {
                sb.append("; ");
            }
            sb.append(entry.getKey()).append('=').append(entry.getValue());
        }
        return sb.toString();
    }

}
