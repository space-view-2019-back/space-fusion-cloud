package com.sf.core.utils;

import java.util.ArrayList;
import java.util.List;

/**
 * @program: sat_manager
 * @description:
 * @author: JiachengLai
 * @create: 2020-06-12
 **/

public class StrUtil extends cn.hutool.core.util.StrUtil {

    public static final String LEFT_BRACKET = "[";

    /**
     * 清空字符串中的空白,若str为null,会返回""
     */
    public static String deleteWhitespace(String str) {
        if (isEmpty(str)) {
            return "";
        }
        int sz = str.length();
        char[] chs = new char[sz];
        int count = 0;

        for (int i = 0; i < sz; ++i) {
            if (!Character.isWhitespace(str.charAt(i))) {
                chs[count++] = str.charAt(i);
            }
        }

        if (count == sz) {
            return str;
        } else {
            return new String(chs, 0, count);
        }
    }

    /**
     * 是否含有字符串"["
     */
    public static boolean isLeftBracket(String str) {
        return LEFT_BRACKET.equals(str);
    }

    /**
     * 字符串按固定长度拆分
     */
    public static List<String> splitByFixLength(String data, int splitLen) {
        int dataLen = data.length();
        List<String> splitData = new ArrayList<>();
        for (int i = 0; i < dataLen; i += splitLen) {
            if (i + splitLen > dataLen) {
                splitLen = dataLen - i;
            }
            splitData.add(data.substring(i, i + splitLen));
        }
        return splitData;
    }

    /**
     * 判断一个字符串是否所有字符都等于指定的字符。
     *
     * @param str      要检查的字符串
     * @param expected 指定的字符，用于比较是否与字符串中的所有字符相等
     * @return 如果字符串中的所有字符都等于指定的字符，返回true；否则返回false
     */
    public static boolean isAllCharsEqual(String str, char expected) {
        // 遍历字符串的每个字符
        for (int i = 0; i < str.length(); i++) {
            // 如果当前字符不等于指定字符，则返回false
            if (str.charAt(i) != expected) {
                return false;
            }
        }
        // 如果所有字符都等于指定字符，返回true
        return true;
    }

    public static String queryAllFmt(String query) {
        if (StrUtil.isBlank(query)) {
            return null;
        }
        return "%" + query + "%";
    }

    public static String subByHex(String data, int startByteIdx, int subByteLength) {
        return StrUtil.sub(data, startByteIdx * 2, (startByteIdx + subByteLength) * 2);
    }

    public static String subByLength(String data, int startIdx, int length) {
        return StrUtil.sub(data, startIdx, startIdx + length);
    }

    public static int byteLength(String data) {
        return data.length() / 2;
    }

    public static String permissionKey(String apiUrl, Long satelliteId) {
        return String.format("%s@%s", apiUrl, satelliteId);
    }

    public static String permissionKey(String apiUrl) {
        return permissionKey(apiUrl, null);
    }

}
