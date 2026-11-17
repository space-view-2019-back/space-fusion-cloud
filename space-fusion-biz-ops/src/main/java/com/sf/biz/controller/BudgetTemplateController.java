package com.sf.biz.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.budget.QueryBudgetTemplateDTO;
import com.sf.biz.model.dto.budget.SaveBudgetTemplateDTO;
import com.sf.biz.model.vo.budget.BudgetTemplateVO;
import com.sf.biz.service.IBBudgetTemplateService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 项目预算模板管理
 * <p>预算科目树（b_budget_config）按模板归属，模板名称由系统管理员自由维护。</p>
 *
 * @author Wh
 * @since 2026-11-16
 */
@Tag(name = "budgetTemplateController", description = "项目预算模板管理接口，包括分页查询、保存、删除及下拉选项")
@Slf4j
@RestController
@RequestMapping("/budget-template")
@SatPermission(apiDesc = "项目预算模板")
public class BudgetTemplateController {

    @Autowired
    private IBBudgetTemplateService budgetTemplateService;

    /**
     * 模板分页列表
     *
     * @param dto 查询条件
     * @return 分页模板列表
     */
    @Operation(summary = "模板分页列表", description = "分页查询项目预算模板，支持按模板名称模糊检索")
    @PostMapping("/listPage")
    @SatPermission(apiDesc = "模板列表")
    public CommonResponse<Page<BudgetTemplateVO>> listPage(@RequestBody @Valid QueryBudgetTemplateDTO dto) {
        return CommonResponse.success(budgetTemplateService.listPage(dto));
    }

    /**
     * 保存模板（id为空新增，否则修改）
     *
     * @param dto 模板参数
     * @return 模板ID
     */
    @Operation(summary = "保存模板", description = "新增或修改项目预算模板，模板名称必填且唯一；id为空表示新增")
    @PostMapping("/save")
    @SatPermission(apiDesc = "保存模板")
    public CommonResponse<Long> save(@RequestBody @Valid SaveBudgetTemplateDTO dto) {
        return CommonResponse.success(budgetTemplateService.saveTemplate(dto, SpaceFusionStpUtil.getLoginId()));
    }

    /**
     * 删除模板
     *
     * @param id 模板ID
     * @return 是否删除成功
     */
    @Operation(summary = "删除模板", description = "删除项目预算模板；模板下已配置科目或已被预算引用时不可删除")
    @PostMapping("/remove")
    @SatPermission(apiDesc = "删除模板")
    public CommonResponse<Boolean> remove(
            @Parameter(description = "模板ID", required = true) @RequestParam("id") Long id) {
        budgetTemplateService.removeTemplate(id);
        return CommonResponse.success(true);
    }

    /**
     * 模板下拉选项
     *
     * @return 模板下拉列表
     */
    @Operation(summary = "模板下拉选项", description = "供预算科目配置、预算编制选择模板使用")
    @PostMapping("/options")
    @SatPermission(apiDesc = "模板下拉选项")
    public CommonResponse<List<VueSelectVO>> options() {
        return CommonResponse.success(budgetTemplateService.options());
    }

}
