package com.sf.biz.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.biz.model.dto.dict.QueryCustomDictByLabelDTO;
import com.sf.biz.model.dto.dict.QueryCustomDictDTO;
import com.sf.biz.model.dto.dict.SaveCustomDictDTO;
import com.sf.biz.model.entity.DCustomDict;
import com.sf.biz.model.vo.dict.CustomDictVO;

import java.util.Map;


/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wh
 * @since 2025-09-22
 */
public interface IDCustomDictService extends IService<DCustomDict> {

    String getValue(String labelName);

    /**
     * 按字典标签批量查询字典项
     *
     * @param dto 查询参数，包含字典标签集合
     * @return 字典标签与字典项的映射
     */
    Map<String, CustomDictVO> listByLabelList(QueryCustomDictByLabelDTO dto);

    /**
     * 自定义字典分页列表
     *
     * @param dto 查询条件
     * @return 分页字典列表
     */
    Page<CustomDictVO> listPage(QueryCustomDictDTO dto);


    /**
     * 保存自定义字典（id为空新增，否则修改）
     *
     * @param dto 字典参数
     * @return 字典ID
     */
    Long saveCustomDict(SaveCustomDictDTO dto);

    /**
     * 删除自定义字典
     *
     * @param id 字典ID
     * @return 是否删除成功
     */
    Boolean removeCustomDict(Long id);


}
