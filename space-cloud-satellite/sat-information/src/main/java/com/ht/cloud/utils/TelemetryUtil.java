package com.ht.cloud.utils;

import com.sf.core.utils.RegexUtil;
import com.sf.core.utils.StrUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;

public class TelemetryUtil {

    /**
     * 从航天驭星推过来的TCP包中获取遥测帧
     */
    public static List<String> getFrameListByTcpData(String regex, String tcpData) {
        Matcher matcher = RegexUtil.getMatcher(regex, StrUtil.deleteWhitespace(tcpData.toUpperCase()));
        List<String> telemetryFrameList = new ArrayList<>();
        while (matcher.find()) {
            telemetryFrameList.add(matcher.group());
        }
        return telemetryFrameList;
    }

    public static boolean isSuccessFrame(String frame, String signCode) {
        Matcher matcher = RegexUtil.getMatcher("1ACFFC1D(" + signCode + ").{1012}", frame);
        return matcher.find();
    }

    public static boolean isSuccessBinFrame(String frame, String reg) {
        return RegexUtil.test(frame, reg);
    }

}
