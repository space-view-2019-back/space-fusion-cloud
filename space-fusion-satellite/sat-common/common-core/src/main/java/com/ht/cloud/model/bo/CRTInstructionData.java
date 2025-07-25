package com.ht.cloud.model.bo;

import com.sf.core.utils.HexUtil;
import com.sf.core.utils.StrUtil;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * @program: sat_manager
 * @description: 驭星用遥测帧加扰方式
 * @author: JiachengLai
 * @create: 2020-08-19
 **/

@Data
public class CRTInstructionData {
    /**
     * 测控帧数据格式
     * 每个偏移量占4个字节
     */
    private String head = "499602D2";        // 0:        信息头：固定值0x49 96 02 D2 为 1234567890
    private String length;                   // 1:        信息长度=4*N，N为整个测控帧数据长度
    private String padCode = "00000000";     // 2:        填充字,为固定值 0x00 00 00 00
    private String requestCode = "00000001"; // 3:        请求码,为固定值 0x00 00 00 01,1-透明转发（即立即发送）
    private String channel = "00000000";     // 4:        测控通道选择，为固定值0x00 00 00 00, 0:通道0、1：通道1....
    private String instructionLength;        // 5：       遥控消息长度（bit为单位），最大支持24736bit，仅包含"6~N-1"的遥控数据区域
    private String instruction;              // 6~N-3：   遥控数据
    private String checkSum;                 // N-2：     累加检查（校验和）
    private String tail = "B669FD2E";        // N-1：     信息尾：固定值0xB6 69 FD 2E 为 -1234567890

    /**
     * 给驭星的数据包装为CRT指令格式（包含间接指令，程控数据块，程控指令块）
     */
    public CRTInstructionData(String frame) {
        /* 拼接测控数据 */
        int ceil = (int) Math.ceil(frame.length() / 8.0);
        String paddedTrebleInstruction = StrUtil.padAfter(frame, ceil << 3, "0");
        this.instruction = paddedTrebleInstruction;

        /* 获取遥控消息长度 */
        this.instructionLength = HexUtil.toFixedLengthHexString((long) (paddedTrebleInstruction.length() << 2), 8);

        /* 获取crt消息长度 */
        this.checkSum = "00000000"; // 先随便给个校验和 用于先求length
        this.length = "00000000"; // 先随便给个长度 否则求出来的长度不包含length长度
        this.length = HexUtil.toFixedLengthHexString((long) (this.toString().length() >> 1), 8);

        /* 计算checkSum */
        this.checkSum = this.calcCheckSum(this);
    }

    /**
     * 计算crt格式测控帧校验和
     */
    public String calcCheckSum(CRTInstructionData crtInstructionData) {
        List<String> line1 = new ArrayList<>();
        List<String> line2 = new ArrayList<>();
        List<String> line3 = new ArrayList<>();
        List<String> line4 = new ArrayList<>();
        String[] result = {"0", "0", "0", "0"};

        /* 将除了checkSum的crt信息每个偏移量（4字节）分为4列（一列一字节） */
        crtInstructionData.setCheckSum("");// 去除累加和
        String crtInstructionDataStr = crtInstructionData.toString();
        for (int i = 0, len = crtInstructionDataStr.length(); i < len; i += 2) {
            String substring = crtInstructionDataStr.substring(i, i + 2);
            switch (i % 8) {
                case 0:
                    line1.add(substring);
                    break;
                case 2:
                    line2.add(substring);
                    break;
                case 4:
                    line3.add(substring);
                    break;
                case 6:
                    line4.add(substring);
                    break;
                default:
            }
        }
        for (int i = 0, size = line1.size(); i < size; i++) {
            result[0] = HexUtil.addHex(result[0], line1.get(i));
            result[1] = HexUtil.addHex(result[1], line2.get(i));
            result[2] = HexUtil.addHex(result[2], line3.get(i));
            result[3] = HexUtil.addHex(result[3], line4.get(i));
        }

        /* 按照16进制进位 */
        int length3 = result[3].length();
        if (length3 > 2) {
            String temp = result[3].substring(0, length3 - 2);
            result[3] = result[3].substring(length3 - 2);
            result[2] = Integer.toHexString(Integer.parseInt(result[2], 16) + Integer.parseInt(temp, 16));
        }
        int length2 = result[2].length();
        if (length2 > 2) {
            String temp = result[2].substring(0, length2 - 2);
            result[2] = result[2].substring(length2 - 2);
            result[1] = Integer.toHexString(Integer.parseInt(result[1], 16) + Integer.parseInt(temp, 16));
        }
        int length1 = result[1].length();
        if (length1 > 2) {
            String temp = result[1].substring(0, length1 - 2);
            result[1] = result[1].substring(length2 - 2);
            result[0] = Integer.toHexString(Integer.parseInt(result[0], 16) + Integer.parseInt(temp, 16));
        }
        int length0 = result[0].length();
        if (length0 > 2) {
            result[0] = result[0].substring(length3 - 2);
        }

        /* 拼接处理后的累加结果 */
        String checkSum = StrUtil.concat(false, result);
        /* 按位取反后加1 */
        String checkSumBin = HexUtil.toFixedLengthBinString(Long.parseLong(checkSum, 16), checkSum.length() << 2);
        String invertedBinaryString = HexUtil.invertBinaryString(checkSumBin);
        long longCheckSum = Long.parseLong(invertedBinaryString, 2) + 1;// 按位取反后加1
        /* 转16进制并返回 */
        return HexUtil.toFixedLengthHexString(longCheckSum, 8);
    }

    @Override
    public String toString() {
        return StrUtil.concat(true, head, length, padCode, requestCode
                , channel, instructionLength, instruction, checkSum, tail);
    }
}