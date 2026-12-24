package com.sf.biz.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.contract.*;
import com.sf.biz.model.vo.contract.ContractImportRowVO;
import com.sf.biz.model.vo.contract.ContractVO;
import com.sf.biz.service.IBContractsService;
import com.sf.biz.service.IContractImportService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;


/**
 * 合同相关接口
 */
@Tag(name = "contractController", description = "合同相关接口，包括合同保存、详情、分页查询、删除及合同导入；合同节点相关操作见 {@link ContractNodeController}")
@Slf4j
@RestController
@RequestMapping("/contract")
@SatPermission(apiDesc = "合同相关接口")
@RequiredArgsConstructor
@Validated
public class ContractController {

    @Autowired
    private IBContractsService contractsService;

    @Autowired
    private IContractImportService contractImportService;

    /**
     * 保存合同
     *
     * @param contractCreateDTO 合同创建DTO
     * @return 合同ID
     */
    @SatPermission(apiDesc = "保存合同")
    @Operation(summary = "保存合同", description = "保存合同及其标的、节点信息，返回合同ID")
    @PostMapping("/save")
    public CommonResponse<Long> createContract(@Valid @RequestBody ContractCreateDTO contractCreateDTO) {
        log.info("开始保存合同，合同名称：{}", contractCreateDTO.getContractName());
        // 设置创建人
        Long currentUserId = SpaceFusionStpUtil.getLoginId();
        return contractsService.saveContract(contractCreateDTO, currentUserId);
    }

    /**
     * 保存合同标的
     * <p>
     * 单独保存某个已存在合同下的合同标的及其节点，不改动合同主表、不影响其它标的。
     * </p>
     *
     * @param contractSubjectSaveDTO 合同标的新增/编辑DTO
     * @return 合同标的ID
     */
    @SatPermission(apiDesc = "保存合同标的")
    @Operation(summary = "保存合同标的",
            description = "新增或编辑合同标的及其节点；标的ID为空视为新增，有值视为编辑（须属于所传合同）；"
                    + "节点ID为空视为新增节点，有值视为编辑节点（须属于当前标的，编辑节点附件必填并留痕）；返回合同标的ID")
    @PostMapping("/subject/save")
    public CommonResponse<Long> saveContractSubject(@Valid @RequestBody ContractSubjectSaveDTO contractSubjectSaveDTO) {
        log.info("开始保存合同标的，标的ID：{}，合同ID：{}", contractSubjectSaveDTO.getId(),
                contractSubjectSaveDTO.getContractId());
        Long currentUserId = SpaceFusionStpUtil.getLoginId();
        return contractsService.saveContractSubject(contractSubjectSaveDTO, currentUserId);
    }

    /**
     * 合同导入解析（不落库）
     *
     * @param file 合同导入模板
     * @return 逐行解析数据，字段为驼峰，前端用于填充合同草稿
     */
    @SatPermission(apiDesc = "合同导入")
    @Operation(summary = "合同导入解析",
            description = "解析合同导入模板，按行返回驼峰字段数据，前端用于填充合同草稿；不落库。"
                    + "合同标的、合同标的节点不参与导入；合同经办人返回 Excel 填写的人名")
    @PostMapping("/import")
    public CommonResponse<List<ContractImportRowVO>> importContracts(
            @Parameter(description = "合同导入模板", required = true) @RequestParam("file") MultipartFile file) {
        log.info("开始解析合同导入文件：{}", file.getOriginalFilename());
        return CommonResponse.success(contractImportService.parse(file));
    }

    /**
     * 获取合同详情
     *
     * @param contractDetailQueryDTO 合同详情查询DTO
     * @return 合同详情
     */
    @SatPermission(apiDesc = "获取合同详情")
    @Operation(summary = "获取合同详情", description = "根据合同ID查询合同详情")
    @PostMapping("/detail")
    public CommonResponse<ContractVO> getContractDetail(@Valid @RequestBody ContractDetailQueryDTO contractDetailQueryDTO) {
        log.info("获取合同详情，合同ID：{}", contractDetailQueryDTO.getContractId());
        return CommonResponse.success(contractsService.getContractDetail(contractDetailQueryDTO.getContractId()));
    }

    /**
     * 分页查询合同列表
     *
     * @param contractPageQueryDTO 合同分页查询DTO
     * @return 分页列表
     */
    @SatPermission(apiDesc = "分页查询合同列表")
    @Operation(summary = "分页查询合同列表", description = "按查询条件分页查询合同列表")
    @PostMapping("/page")
    public CommonResponse<Page<ContractVO>> getContractPage(@Valid @RequestBody ContractPageQueryDTO contractPageQueryDTO) {
        Page<ContractVO> result = contractsService.listPage(contractPageQueryDTO);
        return CommonResponse.success(result);
    }


    /**
     * 删除合同
     *
     * @param contractDeleteDTO 合同删除DTO
     * @return 是否删除成功
     */
    @SatPermission(apiDesc = "删除合同")
    @Operation(summary = "删除合同", description = "根据合同ID删除合同")
    @PostMapping("/delete")
    public CommonResponse<Boolean> deleteContract(@Valid @RequestBody ContractDeleteDTO contractDeleteDTO) {
        log.info("删除合同，合同ID：{}", contractDeleteDTO.getContractId());
        contractsService.deleteContract(contractDeleteDTO.getContractId());
        return CommonResponse.success();
    }

    /**
     * 更新收入合同节点
     *
     * @param contractNodeUpdateDTO 更新收入合同节点
     * @return 是否更新成功
     * @deprecated 前端已不再使用，节点更新统一走 {@code /contract/node/save}（含变更留痕）；
     * 本接口为历史遗留，保留原路径以兼容既有调用，后续可随旧版一并下线
     */
    @Deprecated
    @SatPermission(apiDesc = "更新收入合同节点")
    @Operation(summary = "更新收入合同节点", description = "已废弃，节点更新统一走 /contract/node/save")
    @PostMapping("/receivableNode/update")
    public CommonResponse<Boolean> updateReceivableContractNode(@Valid @RequestBody ReceivableContractNodeUpdateDTO contractNodeUpdateDTO) {
        log.info("更新收入合同节点，节点ID：{}", contractNodeUpdateDTO.getId());
        // 设置更新人
        Long currentUserId = SpaceFusionStpUtil.getLoginId();

        Boolean result = contractsService.updateReceivableContractNode(contractNodeUpdateDTO, currentUserId);
        return CommonResponse.success(result);
    }

    /**
     * 更新支出合同节点
     *
     * @param contractNodeUpdateDTO 更新支出合同节点
     * @return 是否更新成功
     * @deprecated 前端已不再使用，节点更新统一走 {@code /contract/node/save}（含变更留痕）；
     * 本接口为历史遗留，保留原路径以兼容既有调用，后续可随旧版一并下线
     */
    @Deprecated
    @SatPermission(apiDesc = "更新支出合同节点")
    @Operation(summary = "更新支出合同节点", description = "已废弃，节点更新统一走 /contract/node/save")
    @PostMapping("/expenditureNode/update")
    public CommonResponse<Boolean> updateExpenditureContractNode(@Valid @RequestBody ExpenditureContractNodeUpdateDTO contractNodeUpdateDTO) {
        log.info("更新支出合同节点，节点ID：{}", contractNodeUpdateDTO.getId());
        // 设置更新人
        Long currentUserId = SpaceFusionStpUtil.getLoginId();

        Boolean result = contractsService.updateExpenditurebleContractNode(contractNodeUpdateDTO, currentUserId);
        return CommonResponse.success(result);
    }

}
