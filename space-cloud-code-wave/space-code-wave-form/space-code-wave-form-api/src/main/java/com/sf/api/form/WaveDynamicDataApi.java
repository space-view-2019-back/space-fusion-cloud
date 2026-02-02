package com.sf.api.form;

import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.form.model.dto.DynamicDataInsertDTO;
import com.sf.form.model.vo.DynamicInsertDataVo;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(value = "code-wave-form", contextId = "waveDynamicDataApi", path = "/dynamic-data")
public interface WaveDynamicDataApi {


    /**
     * 插入动态表单数据(内部)
     * 向指定表单插入主表和子表数据
     *
     * 支持审批流程集成：
     * - 设置 enableApproval=true 可启动审批流程
     * - 支持设置审批理由、紧急程度、抄送人员等参数
     * - 支持草稿模式，仅保存数据不启动流程
     */
    @PostMapping("/insertDataSysApi")
    public CommonResponse<DynamicInsertDataVo> insertDataSysApi(
            @RequestParam Long formId,
            @RequestBody @Validated DynamicDataInsertDTO insertDTO);


    /**
     * 删除动态表单数据 systemApi
     * 逻辑删除指定表单的主表和子表数据
     */
    @PostMapping("/deleteDataSysApi")
    public CommonResponse<Boolean> deleteDataSysApi(
            @RequestParam Long formId,
            @RequestParam Long dataId);
}
