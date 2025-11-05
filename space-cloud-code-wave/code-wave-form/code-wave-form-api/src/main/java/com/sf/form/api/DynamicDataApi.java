package com.sf.form.api;

import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.form.model.dto.DynamicDataInsertDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient("code-wave-form")
@RequestMapping("/dynamic-data")
public interface DynamicDataApi {

    /**
     * 插入动态表单数据
     * 向指定表单插入主表和子表数据
     *
     * 支持审批流程集成：
     * - 设置 enableApproval=true 可启动审批流程
     * - 支持设置审批理由、紧急程度、抄送人员等参数
     * - 支持草稿模式，仅保存数据不启动流程
     */
    @PostMapping("/insertData")
    public CommonResponse<Long> insertData(
            @RequestParam Long formId,
            @RequestBody @Validated DynamicDataInsertDTO insertDTO);

}
