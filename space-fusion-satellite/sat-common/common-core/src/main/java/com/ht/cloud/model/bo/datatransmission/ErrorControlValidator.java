package com.ht.cloud.model.bo.datatransmission;

import cn.hutool.core.io.checksum.crc16.CRC16CCITTFalse;
import com.ht.cloud.utils.ByteUtil;
import com.sf.core.exception.InvalidParamException;
import lombok.Data;

import java.math.BigInteger;

/**
 * @program: sat-manager-cloud-automatic-service
 * @description: 数传帧差错控制配置
 * @author: JiachengLai
 * @create: 2022-08-12
 **/

@Data
public class ErrorControlValidator {

    /**
     * 数据差错控制域计算数据偏移量
     */
    private Integer calcBitOffset;

    /**
     * 差错控制域计算数据长度
     */
    private Integer calcBitLength;

    /**
     * 数据差错控制域计算数据偏移量
     */
    private Integer calcByteStart;

    /**
     * 差错控制域计算数据长度
     */
    private Integer calcByteEnd;

    /**
     * 数据差错控制域数据偏移量
     */
    private Integer bitOffset;

    /**
     * 差错控制域数据长度
     */
    private Integer bitLength;

    /**
     * 数据差错控制域数据偏移量
     */
    private Integer byteStart;

    /**
     * 差错控制域数据长度
     */
    private Integer byteEnd;

    /**
     * 差错控制域计算方式
     */
    private String method;

    // forbidden
    private ErrorControlValidator() {
    }

    public ErrorControlValidator(Integer calcBitOffset, Integer calcBitLength,
                                 Integer bitOffset, Integer bitLength,
                                 String method) {
        this.calcBitOffset = calcBitOffset;
        this.calcBitLength = calcBitLength;
        this.calcByteStart = this.calcBitOffset >> 3;
        this.calcByteEnd = (this.calcBitOffset + this.calcBitLength) >> 3;
        this.bitOffset = bitOffset;
        this.bitLength = bitLength;
        this.byteStart = this.bitOffset >> 3;
        this.byteEnd = (this.bitOffset + this.bitLength) >> 3;
        this.method = method;
    }

    /**
     * 计算差错控制域并进行校验
     *
     * @param data 待计算数据
     */
    public Boolean validate(byte[] data) {
        /* 获取待计算数据域 */
        byte[] calcData = getCalcData(data);
        /* 获取差错控制域 */
        Long errorControlCode = calcErrorControlCode(this.method, calcData);
        /* 获取数据中差错控制域 */
        byte[] dataErrorControlCode = getErrorControlCode(data);
        /* 差错控制域对比 */
        return new BigInteger(1, dataErrorControlCode).longValue() == errorControlCode;
    }

    /**
     * 获取待计算数据域
     */
    public byte[] getCalcData(byte[] data) {
        return ByteUtil.sub(data, calcByteStart, calcByteEnd);
    }

    /**
     * 获取数据中差错控制域数据
     */
    public byte[] getErrorControlCode(byte[] data) {
        return ByteUtil.sub(data, byteStart, byteEnd);
    }

    /**
     * 根据数据域计算当前数据差错控制域
     */
    public Long calcErrorControlCode(String method, byte[] calcData) {
        switch (method) {
            case "CRC16CCITTFalse":
                CRC16CCITTFalse calculator = new CRC16CCITTFalse();
                calculator.update(calcData);
                return calculator.getValue();
            default:
               throw new InvalidParamException(String.format("不支持的数传帧校验方式:[%s]", method));
        }
    }
}
