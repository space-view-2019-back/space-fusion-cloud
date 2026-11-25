package com.sf.biz.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.contract.ContractFavoriteDTO;
import com.sf.biz.model.dto.contract.ContractFavoritePageQueryDTO;
import com.sf.biz.model.vo.contract.ContractFavoriteVO;
import com.sf.biz.service.IRContractFavoriteService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 合同收藏相关接口
 */
@Tag(name = "contractFavoriteController", description = "合同收藏相关接口，包括收藏合同、取消收藏、我的收藏分页查询")
@Slf4j
@RestController
@RequestMapping("/contract/favorite")
@SatPermission(apiDesc = "合同收藏相关接口")
@RequiredArgsConstructor
@Validated
public class ContractFavoriteController {

    @Autowired
    private IRContractFavoriteService contractFavoriteService;

    /**
     * 收藏合同
     *
     * @param contractFavoriteDTO 合同收藏DTO
     * @return 是否收藏成功
     */
    @SatPermission(apiDesc = "收藏合同")
    @Operation(summary = "收藏合同", description = "当前登录用户收藏指定合同，重复收藏返回成功")
    @PostMapping("/collect")
    public CommonResponse<Boolean> collect(@Valid @RequestBody ContractFavoriteDTO contractFavoriteDTO) {
        log.info("收藏合同，合同ID：{}", contractFavoriteDTO.getContractId());
        Long currentUserId = SpaceFusionStpUtil.getLoginId();
        contractFavoriteService.collect(contractFavoriteDTO.getContractId(), currentUserId);
        return CommonResponse.success();
    }

    /**
     * 取消收藏
     *
     * @param contractFavoriteDTO 合同收藏DTO
     * @return 是否取消成功
     */
    @SatPermission(apiDesc = "取消收藏合同")
    @Operation(summary = "取消收藏合同", description = "当前登录用户取消收藏指定合同，未收藏时同样返回成功")
    @PostMapping("/cancel")
    public CommonResponse<Boolean> cancel(@Valid @RequestBody ContractFavoriteDTO contractFavoriteDTO) {
        log.info("取消收藏合同，合同ID：{}", contractFavoriteDTO.getContractId());
        Long currentUserId = SpaceFusionStpUtil.getLoginId();
        contractFavoriteService.cancel(contractFavoriteDTO.getContractId(), currentUserId);
        return CommonResponse.success();
    }

    /**
     * 分页查询我的合同收藏列表
     *
     * @param pageQueryDTO 分页查询DTO
     * @return 合同收藏分页列表（合同已删除的记录不返回）
     */
    @SatPermission(apiDesc = "分页查询我的合同收藏列表")
    @Operation(summary = "分页查询我的合同收藏列表",
            description = "分页查询当前登录用户的合同收藏，仅返回未删除的合同；按收藏时间倒序")
    @PostMapping("/page")
    public CommonResponse<Page<ContractFavoriteVO>> page(@Valid @RequestBody ContractFavoritePageQueryDTO pageQueryDTO) {
        Long currentUserId = SpaceFusionStpUtil.getLoginId();
        return CommonResponse.success(contractFavoriteService.listMyPage(pageQueryDTO, currentUserId));
    }
}
