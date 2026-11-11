package com.sf.biz.model.dto.dict;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.entity.DCustomDict;
import com.sf.biz.model.enums.CustomDictTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 自定义字典分页查询参数
 *
 * @author Wh
 * @since 2026-11-10
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class QueryCustomDictDTO extends Page<DCustomDict> {

    /**
     * 字典名称（模糊查询）
     */
    private String name;

    /**
     * 字典标签（模糊查询）
     */
    private String label;

    /**
     * 字典值（模糊查询）
     */
    private String value;

    /**
     * 字典值类型：1-文本类型 2-下拉列表 3-对象类
     */
    private CustomDictTypeEnum type;

}
