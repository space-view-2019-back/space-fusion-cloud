package com.sf.biz.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.dict.QueryCustomDictDTO;
import com.sf.biz.model.dto.dict.RemoveCustomDictDTO;
import com.sf.biz.model.dto.dict.SaveCustomDictDTO;
import com.sf.biz.model.vo.dict.CustomDictVO;
import com.sf.biz.service.IDCustomDictService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;


/**
 * 自定义字典管理
 *
 * @author Wh
 * @since 2026-11-10
 */
@Slf4j
@RestController
@RequestMapping("/customDict")
@SatPermission(apiDesc = "自定义字典")
public class CustomDictController {

    @Autowired
    private IDCustomDictService customDictService;

    /**
     * 自定义字典分页列表
     * 支持按字典名称、标签、值及类型检索
     *
     * @param dto 查询条件
     * @return 分页字典列表
     */
    @PostMapping("/listPage")
    @SatPermission(apiDesc = "字典列表")
    public CommonResponse<Page<CustomDictVO>> listPage(@RequestBody @Valid QueryCustomDictDTO dto) {
        return CommonResponse.success(customDictService.listPage(dto));
    }


    /**
     * 保存自定义字典
     * 字典ID为空表示新增，否则为修改
     *
     * @param dto 字典参数
     * @return 字典ID
     */
    @PostMapping("/save")
    @SatPermission(apiDesc = "保存字典")
    public CommonResponse<Long> save(@RequestBody @Valid SaveCustomDictDTO dto) {
        return CommonResponse.success(customDictService.saveCustomDict(dto));
    }

    /**
     * 删除自定义字典
     *
     * @param dto 删除参数，包含字典ID
     * @return 是否删除成功
     */
    @PostMapping("/delete")
    @SatPermission(apiDesc = "删除字典")
    public CommonResponse<Boolean> delete(@RequestBody @Valid RemoveCustomDictDTO dto) {
        return CommonResponse.success(customDictService.removeCustomDict(dto.getDataId()));
    }

    /**
     * 按字典标签查询字典项
     * 字典标签全局唯一，最多返回一条
     *
     * @param label 字典标签
     * @return 字典项，不存在返回 null
     */
    @PostMapping("/listByLabel")
    @SatPermission(apiDesc = "按标签查询字典")
    public CommonResponse<String> listByLabel(@RequestParam("label") String label) {
        return CommonResponse.success(customDictService.getValue(label));
    }

}
