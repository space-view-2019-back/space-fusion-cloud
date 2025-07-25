package com.ht.cloud.util;

import com.ht.cloud.tcp.client.NettyMessage;
import com.ht.cloud.udp.UdpServer;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.atomic.AtomicLong;


@Slf4j
public class TcpDataUtil {

    public static AtomicLong dfhPackageAtomic = new AtomicLong(0);
    public static AtomicLong csPackageAtomic = new AtomicLong(0);
    public static UdpServer udpServer;
    private static String DFH_FRAME_DATA_FMT = null;
    private static String CS_FRAME_DATA_FMT = null;

    private static void initDfhFrameFmt() {
        StringBuffer stringBuffer = new StringBuffer();
        // 卫星标识
        stringBuffer.append("%s");
        // 信源地址
        stringBuffer.append("91 00 00 92");
        // 目标地址
        stringBuffer.append("81 00 00 82");
        // 信息类别
        stringBuffer.append("00 10 06 03");
        //======信息类别子选项=====
        // 包序号
        stringBuffer.append("61 00 00 62");
        // 日期
        stringBuffer.append("55 55");
        // 时间
        stringBuffer.append("41 00 00 42");
        // eg： 数据域长度(168 + 5) = 173 字节
        // stringBuffer.append("00 AD");
        stringBuffer.append("%s");

        // 状态码"
        stringBuffer.append("00");
        // 时标"
        stringBuffer.append("71 00 00 72");
        stringBuffer.append("%s");
        DFH_FRAME_DATA_FMT = stringBuffer.toString().replaceAll(" ", "");
        log.info("初始化【东方红】格式推送配置");
    }

    private static void initCsFrameFmt() {
        StringBuffer stringBuffer = new StringBuffer();
        // 版本号
        stringBuffer.append("80");
        // 卫星标识
        stringBuffer.append("%s");
        // 信源地址
        stringBuffer.append("%s");
        // 信宿地址
        stringBuffer.append("00 00 00 00");
        // 信息类别
        stringBuffer.append("01 10 10 00");
        // 包序号
        stringBuffer.append("%s");
        // 保留
        stringBuffer.append("00");
        // 保留
        stringBuffer.append("00 00 00 00");
        // 发送日期
        stringBuffer.append("00 00");
        // 发送时标
        stringBuffer.append("00 00 00 00");
        // 数据域长度
        stringBuffer.append("05 04");
        // 遥测类型
        stringBuffer.append("03");
        // 数据收到时刻
        stringBuffer.append("00 00 00 00");
        stringBuffer.append("%s");
        CS_FRAME_DATA_FMT = stringBuffer.toString().replaceAll(" ", "");
        log.info("初始化【组网B】格式推送配置");
    }

    public static void initFrameFmt() {
        initDfhFrameFmt();
        initCsFrameFmt();
    }

    public static String generateDfhTcpData(String satCode, String frameData) {
        // eg： 数据域长度(168 + 5) = 173 字节
        String lengthHex = HexUtil.toFixedLengthHexString(frameData.length() / 2 + 5, 4);
        return String.format(DFH_FRAME_DATA_FMT, satCode, lengthHex, frameData);
    }

    public static String generateCsUdpData(NettyMessage msg) {
        String packageSeq = HexUtil.reverseHex(HexUtil.toFixedLengthHexString(csPackageAtomic.incrementAndGet(), 8));
        return String.format(CS_FRAME_DATA_FMT, msg.getConfigDetail().getCatalogNumber()
                , HexUtil.reverseHex(msg.getSendSrc())
                , packageSeq
                , msg.getTelemetryData());
    }


}
