package com.ht.cloud.utils;

import cn.hutool.core.util.StrUtil;

public class RagFileNameUtil {
    public static String removeFirstBracketPair(String input) {
        if (StrUtil.isBlank(input)) {
            return input;
        }

        int startIndex = input.indexOf('[');
        if (startIndex == -1) {
            return input; // 没有左括号，直接返回
        }

        int endIndex = input.indexOf(']', startIndex + 1);
        if (endIndex == -1) {
            return input; // 没有配对的右括号，直接返回
        }

        // 拼接第一部分（左括号前的内容）和第二部分（右括号后的内容）
        return StrUtil.subPre(input, startIndex) + StrUtil.subSuf(input, endIndex + 1);
    }

    // 测试示例
    public static void main(String[] args) {
        String input = "[知识库1]安全知识[aaa].doc";
        String output = removeFirstBracketPair(input);
        System.out.println(output); // 输出: 安全知识[aaa].doc
    }
}
