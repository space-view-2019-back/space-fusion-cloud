package com.sat.utils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;


public class RegexUtil {

    /**
     * 根据regex和data获取对应的Matcher
     */
    public static Matcher getMatcher(String regex, String data) {
        Pattern pattern = Pattern.compile(regex);
        return pattern.matcher(data);
    }

    public static String findString(String regex, String data) {
        Matcher matcher = getMatcher(regex, data);
        if (matcher.find()) {
            return matcher.group();
        }
        return null;
    }

}
