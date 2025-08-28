package com.ht.cloud.utils;

import cn.hutool.core.io.checksum.crc16.CRC16CCITTFalse;
import cn.hutool.core.util.StrUtil;
import com.sf.core.utils.HexUtil;

public class CrcCalcUtil {


    public static byte[] byteValue(int byteLength, byte[] insDataByte) {
        CRC16CCITTFalse crc16CCITTFalse = new CRC16CCITTFalse();
        crc16CCITTFalse.update(insDataByte);
        String crcValue = StrUtil.padPre(crc16CCITTFalse.getHexValue().toUpperCase(), byteLength * 2, '0');
        return HexUtil.hexToBytes(crcValue);
    }
}
