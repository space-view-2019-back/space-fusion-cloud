package com.sf.basic.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.basic.model.dto.user.UserAwardDTO;
import com.sf.basic.model.entity.SUser;
import com.sf.basic.model.entity.SUserAward;
import com.sf.basic.service.ISUserAwardService;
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
 * 荣誉奖励档案控制器
 * @author Wh
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "荣誉奖励档案控制器", satellite = false)
@RequestMapping("/userAward")
public class UserAwardController {

    @Autowired
    private ISUserService userService;

    @Autowired
    private ISUserAwardService userAwardService;

    /**
     * 荣誉奖励档案新增编辑
     * @param dto
     * @return
     */
    @SatPermission(apiDesc = "荣誉奖励档案新增编辑", satellite = false)
    @PostMapping("/save")
    public CommonResponse<?> save(@Valid @RequestBody UserAwardDTO dto) {

        // 查询用户
        SUser sUser = userService.getById(dto.getUserId());
        if (sUser == null) {
            return CommonResponse.error("用户不存在");
        }
        SUserAward userAward = new SUserAward();
        BeanUtils.copyProperties(dto, userAward);
        
        // 设置审计字段
        LocalDateTime now = LocalDateTime.now();
        if (userAward.getId() == null) {
            userAward.setCreateTime(now);
            userAward.setDeleteFlag(false);
            userAward.setCreateUserId(SpaceFusionStpUtil.getLoginId());
        }
        userAward.setUpdateTime(now);
        userAward.setUpdateUserId(SpaceFusionStpUtil.getLoginId());
        
        boolean result = userAwardService.saveOrUpdate(userAward);
        return result ? CommonResponse.success() : CommonResponse.error("保存失败");
    }

    /**
     * 荣誉奖励档案删除（逻辑删除）
     * @param id
     * @return
     */
    @SatPermission(apiDesc = "荣誉奖励档案删除", satellite = false)
    @PostMapping("/delete")
    public CommonResponse<?> delete(@RequestParam("id") Long id) {
        // 查询记录
        SUserAward award = userAwardService.lambdaQuery().eq(SUserAward::getId, id).eq(SUserAward::getDeleteFlag, false).one();
        if (award == null) {
            return CommonResponse.error("记录不存在");
        }
        // 执行逻辑删除
        award.setDeleteFlag(true);
        award.setUpdateTime(LocalDateTime.now());
        boolean result = userAwardService.updateById(award);
        return result ? CommonResponse.success() : CommonResponse.error("删除失败");
    }

    /**
     * 荣誉奖励档案查询
     * @param userId
     * @return
     */
    @SatPermission(apiDesc = "荣誉奖励档案查询", satellite = false)
    @PostMapping("/list")
    public CommonResponse<Page<SUserAward>> list(@RequestParam("userId") Long userId, 
                                              @RequestParam(value = "current", defaultValue = "1") Long current,
                                              @RequestParam(value = "size", defaultValue = "10") Long size) {
        Page<SUserAward> page = new Page<>(current, size);
        Page<SUserAward> result = userAwardService.lambdaQuery()
                .eq(SUserAward::getUserId, userId)
                .eq(SUserAward::getDeleteFlag, false)
                .page(page);
        return CommonResponse.success(result);
    }
} 