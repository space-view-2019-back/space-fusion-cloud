package com.ht.cloud.util;

import com.ht.cloud.dataHandler.datatransmission.DataTransmissionFrame;
import com.ht.cloud.utils.ParamValidateUtil;

/**
 * @program: sat-manager-cloud-automatic-service
 * @description: 数传帧工具类
 * @author: JiachengLai
 * @create: 2022-10-20
 **/

public class DataTransmissionFrameUtil {
    /**
     * 判断两数传帧是否连续
     *
     * @param frameCount1 数传帧计数1
     * @param frameCount2 数传帧计数2
     * @param carryVal    帧计数进位值
     */
    public static Boolean isContinuous(Long frameCount1, Long frameCount2, Long carryVal) {
        return ParamValidateUtil.validateModularAddition(frameCount1, frameCount2, 1L, carryVal);
    }

    /**
     * 判断两数传帧是否连续
     *
     * @param frame1   数传帧1
     * @param frame2   数传帧2
     * @param carryVal 帧计数进位值
     */
    public static Boolean isContinuous(DataTransmissionFrame frame1, DataTransmissionFrame frame2, Long carryVal) {
        return isContinuous(frame1.getChannelCount(), frame2.getChannelCount(), carryVal);
    }

    /**
     * 严格获取两帧虚拟信道计数差值（仅限有帧地址的数传帧使用）
     */
    public static Long getDifferentValueStrictly(DataTransmissionFrame preFrame,
                                                 DataTransmissionFrame currentFrame,
                                                 Long carryVal,
                                                 Integer addressFrameNum) {
        Long preChannelCount = preFrame.getChannelCount();
        Long currentChannelCount = currentFrame.getChannelCount();

        /* 后帧计数>=前帧计数，直接返回 */
        if (currentChannelCount >= preChannelCount) {
            return currentChannelCount - preChannelCount;
        }

        /* 前帧计数>后帧计数，考虑是进位还是归零 */
        String preFrameAddress = preFrame.getAddress();
        String currentFrameAddress = currentFrame.getAddress();
        Long addressMaxFrameNum = getAddressMaxFrameNum(preFrameAddress, currentFrameAddress, addressFrameNum);
        // 先按进位计算，判断合理性
        long diffVal = currentChannelCount + carryVal - preChannelCount;
        if (diffVal <= addressMaxFrameNum) {
            // 属于进位计算情况
            return diffVal;
        }
        // 按归0计算
        return currentChannelCount + 1;
    }

    /**
     * 获取两帧虚拟信道帧计数的差值
     *
     * @param preFrame     前一数传帧
     * @param currentFrame 当前数传帧
     * @param carryVal     帧计数进位值
     */
    public static Long getDifferentValue(DataTransmissionFrame preFrame, DataTransmissionFrame currentFrame, Long carryVal) {
        Long preChannelCount = preFrame.getChannelCount();
        Long currentChannelCount = currentFrame.getChannelCount();
        return getDifferentValue(preChannelCount, currentChannelCount, carryVal);
    }

    /**
     * 获取两帧虚拟信道帧计数的差值
     *
     * @param preChannelCount     前一数传帧计数
     * @param currentChannelCount 当前数传帧计数
     * @param carryVal            帧计数进位值
     */
    public static Long getDifferentValue(Long preChannelCount, Long currentChannelCount, Long carryVal) {
        /* 后帧计数>=前帧计数，直接返回 */
        if (currentChannelCount >= preChannelCount) {
            return currentChannelCount - preChannelCount;
        }

        /* 前帧计数>后帧计数，考虑是进位还是归零 */
        // 当preChannelCount>carryVal*3/5时考虑进位的概率大
        if (preChannelCount > (carryVal * 0.6)) {
            // 视为进位情况
            return currentChannelCount + carryVal - preChannelCount;
        }
        // 按归0计算
        return currentChannelCount + 1;
    }

    /**
     * 获取数传帧地址中最大能存储的数传帧数量
     */
    public static Long getAddressMaxFrameNum(String startAddress, String endAddress, Integer addressFrameNum) {
        return (Long.parseLong(endAddress, 16) - Long.parseLong(startAddress, 16) + 1) * addressFrameNum;
    }
}
