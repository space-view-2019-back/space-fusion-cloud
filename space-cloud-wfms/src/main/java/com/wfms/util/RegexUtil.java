package com.wfms.util;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2019-12-31
 **/

public class RegexUtil {

    public static final String MOBILE_REG = "^1[0-9]{10}$";

    public static final String USER_ACCOUNT_REG = "^[a-zA-Z0-9_-]{4,16}$";

    public static boolean isMobile(String mobile) {
        return mobile.matches(MOBILE_REG);
    }

    /**
     * 根据regex和data获取对应的Matcher
     */
    public static Matcher getMatcher(String regex, String data) {
        Pattern pattern = Pattern.compile(regex);
        return pattern.matcher(data);
    }

    /**
     * 获取所有符合给定正则的匹配结果
     */
    public static List<String> getAll(String regex, String data) {
        Matcher matcher = getMatcher(regex, data);
        List<String> all = new ArrayList<>();
        while (matcher.find()) {
            all.add(matcher.group());
        }
        return all;
    }

    public static void main(String[] args) {
        List<String> all = getAll("param\\(.*?\\)", "param(xs012)+param(xs013)*+param(xs014)");
        System.out.println(isMobile("18649808621"));
    }

    /**
     * 判断是否全是中文字符
     */
    public static boolean isAllChineseCharacters(String data) {
        String regex = "^([\\u4e00-\\u9fa5])+$";
        Matcher matcher = RegexUtil.getMatcher(regex, data);
        return matcher.matches();
    }

    /**
     * 获取一段字符串中的字母和数字
     * "123ABC测试456"->["123ABC","456"]
     */
    public static String[] getNumAndLetter(String data) {
        List<String> list = new ArrayList<>();
        String regex = "[A-Za-z0-9.]+";
        Matcher matcher = RegexUtil.getMatcher(regex, data);
        while (matcher.find()) {
            list.add(matcher.group());
        }
        return list.toArray(new String[0]);
    }

    /**
     * 获取遥测参数id
     */
    public static List<String> getSnowflakeIds(String data) {
        String regex = "\\d{19}";
        Matcher matcher = getMatcher(regex, data);
        List<String> idList = new ArrayList<>();
        while (matcher.find()) {
            idList.add(matcher.group());
        }
        return idList;
    }

    public static List<Integer> getPosList(String regex, String data) {
        Matcher matcher = getMatcher(regex, data);
        List<Integer> posList = new ArrayList<>();
        while (matcher.find()) {
            posList.add(matcher.start());
        }
        return posList;
    }

    /**
     * 测试数据是否符合规则
     *
     * @param data  待测试数据
     * @param regex 正则表达式
     */
    public static Boolean test(String data, String regex) {
        return getMatcher(regex, data).find();
    }
}
