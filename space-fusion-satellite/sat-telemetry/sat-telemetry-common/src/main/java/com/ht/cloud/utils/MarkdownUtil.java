package com.ht.cloud.utils;

import cn.hutool.core.util.StrUtil;

/**
 * @program: SatManager
 * @description:
 * @author: JiachengLai
 * @create: 2020-01-13
 **/

public class MarkdownUtil {
    public static final String LINE_BREAK = "\n\n";

    /**
     * 加粗字体
     */
    public static String boldContent(String content) {
        return String.format("**%s**", content);
    }

    /**
     * 生成链接
     */
    public static String getLink(String description, String url) {
        return String.format("[%s](%s)", description, url);
    }

    /**
     * 根据level生成对应等级的标题
     */
    public static String getTitle(Integer level, String content) {
        return String.format("%s %s", StrUtil.repeat('#', level), content);
    }
}
