package com.sf.schedule.model.vo;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * Wave字典VO
 * 用于返回Wave字典数据
 *
 * @author Wh
 * @since 2025-11-24
 */
@Data
@Accessors(chain = true)
public class WaveDictVO {

    /**
     * 主键id
     */
    private Long id;

    /**
     * 系统id
     */
    private Long systemId;

    /**
     * 服务根路径
     */
    private String servicePath;

    /**
     * 请求接口数组（转换后的列表）
     */
    private List<ReqUrlItemVO> reqUrlList;
}

