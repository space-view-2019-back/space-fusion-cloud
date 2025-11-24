package com.sf.core.model.vo.wave;

import lombok.Data;

import java.util.List;

@Data
public class SfWaveDictVO {

    /**
     * 标签
     */
    private String label;

    /**
     * 值
     */
    private String value;

    /**
     * 子级
     */
    List<SfWaveDictVO> children;
}
