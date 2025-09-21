package com.sat.model.bo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SatelliteConfig {

    /**
     * QXSJ卫星英文名
     */
    private String satEnName;


    /**
     * 移动路径
     */
    private String movePath;

    /**
     * 文件重命名格式
     * 1.HN0102_02300301_SC_20220407_230614_00000_0001.dat
     * 2.XMU_2022_05_26_13_50_00_JH.dat
     * 0.不做任何操作
     */
    private int fileReNameType;


    /**
     * 源文件路径
     */
    private String srcFilePath;

    /**
     * 1.正则表达式提取时间 20\d{2}([ |_]?)[0-1][0-9](.*?)\d{2}(.*?)\d{2}(.*?)\d{2}(.*?)\d{2}(.*?)
     * 2.文件时间
     */
    private int timeType;

    /**
     * 文件名满足的正则表达式
     */
    private String reg;

    /**
     * 最小文件长度 M
     */
    private long minFileLength;


    /**
     * 最小文件长度Byte
     */
    private long minByteLength;


    /**
     * 文件过滤结合，用于过滤不出来的地面站信息或其他
     */
    private List<String> filterFileReg;

    /**
     * 过滤后的处理，如果为空，不做处理
     */
    private String filterMovePath;

    public SatelliteConfig(String satEnName, String movePath, int fileReNameType, String srcFilePath, int timeType,
                           String reg, long minFileLength) {
        super();
        this.satEnName = satEnName;
        this.movePath = movePath;
        this.fileReNameType = fileReNameType;
        this.srcFilePath = srcFilePath;
        this.timeType = timeType;
        this.reg = reg;
        this.minFileLength = minFileLength;
    }

}
