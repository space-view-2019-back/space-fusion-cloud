package com.sf.basic.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.basic.model.dto.user.UserContractDTO;
import com.sf.basic.model.entity.SUser;
import com.sf.basic.model.entity.SUserContract;
import com.sf.basic.service.ISUserContractService;
import com.sf.basic.service.ISUserService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

/**
 * 合同管理档案控制器
 * @author Wh
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "合同管理档案控制器", satellite = false)
@RequestMapping("/userContract")
public class UserContractController {

    @Autowired
    private ISUserService userService;

    @Autowired
    private ISUserContractService userContractService;

    /**
     * 合同管理档案新增编辑
     * @param dto
     * @return
     */
    @SatPermission(apiDesc = "合同管理档案新增编辑", satellite = false)
    @PostMapping("/save")
    public CommonResponse<?> save(@Valid @RequestBody UserContractDTO dto) {

        // 查询用户
        SUser sUser = userService.getById(dto.getUserId());
        if (sUser == null) {
            return CommonResponse.error("用户不存在");
        }

        SUserContract userContract = new SUserContract();
        BeanUtils.copyProperties(dto, userContract);
        
        // 设置审计字段
        LocalDateTime now = LocalDateTime.now();
        if (userContract.getId() == null) {
            userContract.setCreateTime(now);
            userContract.setDeleteFlag(false);
            userContract.setCreateUserId(SpaceFusionStpUtil.getLoginId());
        }
        userContract.setUpdateTime(now);
        userContract.setUpdateUserId(SpaceFusionStpUtil.getLoginId());
        
        boolean result = userContractService.saveOrUpdate(userContract);
        return result ? CommonResponse.success() : CommonResponse.error("保存失败");
    }

    /**
     * 合同管理档案删除（逻辑删除）
     * @param id
     * @return
     */
    @SatPermission(apiDesc = "合同管理档案删除", satellite = false)
    @PostMapping("/delete")
    public CommonResponse<?> delete(@RequestParam("id") Long id) {
        // 查询记录
        SUserContract contract = userContractService.lambdaQuery().eq(SUserContract::getId, id).eq(SUserContract::getDeleteFlag, false).one();
        if (contract == null) {
            return CommonResponse.error("记录不存在");
        }
        
        // 执行逻辑删除
        contract.setDeleteFlag(true);
        contract.setUpdateTime(LocalDateTime.now());
        boolean result = userContractService.updateById(contract);
        
        return result ? CommonResponse.success() : CommonResponse.error("删除失败");
    }

    /**
     * 合同管理档案查询
     * @param userId
     * @return
     */
    @SatPermission(apiDesc = "合同管理档案查询", satellite = false)
    @PostMapping("/list")
    public CommonResponse<Page<SUserContract>> list(@RequestParam("userId") Long userId, 
                                                 @RequestParam(value = "current", defaultValue = "1") Long current,
                                                 @RequestParam(value = "size", defaultValue = "10") Long size) {
        Page<SUserContract> page = new Page<>(current, size);
        Page<SUserContract> result = userContractService.lambdaQuery()
                .eq(SUserContract::getUserId, userId)
                .eq(SUserContract::getDeleteFlag, false)
                .page(page);
        return CommonResponse.success(result);
    }
} 