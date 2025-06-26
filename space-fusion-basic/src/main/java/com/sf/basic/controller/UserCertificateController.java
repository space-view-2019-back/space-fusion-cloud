package com.sf.basic.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.basic.model.dto.user.UserCertificateDTO;
import com.sf.basic.model.entity.SUser;
import com.sf.basic.model.entity.SUserCertificate;
import com.sf.basic.service.ISUserCertificateService;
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
 * 员工证书档案控制器
 * @author Wh
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "员工证书档案控制器", satellite = false)
@RequestMapping("/userCertificate")
public class UserCertificateController {

    @Autowired
    private ISUserService userService;

    @Autowired
    private ISUserCertificateService userCertificateService;

    /**
     * 员工证书档案新增编辑
     * @param dto
     * @return
     */
    @SatPermission(apiDesc = "员工证书档案新增编辑", satellite = false)
    @PostMapping("/save")
    public CommonResponse<?> save(@Valid @RequestBody UserCertificateDTO dto) {
        // 查询用户
        SUser sUser = userService.getById(dto.getUserId());
        if (sUser == null) {
            return CommonResponse.error("用户不存在");
        }

        SUserCertificate userCertificate = new SUserCertificate();
        BeanUtils.copyProperties(dto, userCertificate);
        
        // 设置审计字段
        LocalDateTime now = LocalDateTime.now();
        if (userCertificate.getId() == null) {
            userCertificate.setCreateTime(now);
            userCertificate.setDeleteFlag(false);
            userCertificate.setCreateUserId(SpaceFusionStpUtil.getLoginId());
        }
        userCertificate.setUpdateTime(now);
        userCertificate.setUpdateUserId(SpaceFusionStpUtil.getLoginId());
        
        boolean result = userCertificateService.saveOrUpdate(userCertificate);
        return result ? CommonResponse.success() : CommonResponse.error("保存失败");
    }

    /**
     * 员工证书档案删除（逻辑删除）
     * @param id
     * @return
     */
    @SatPermission(apiDesc = "员工证书档案删除", satellite = false)
    @PostMapping("/delete")
    public CommonResponse<?> delete(@RequestParam("id") Long id) {
        // 查询记录
        SUserCertificate certificate =  userCertificateService.lambdaQuery().eq(SUserCertificate::getId, id).eq(SUserCertificate::getDeleteFlag, false).one();
        if (certificate == null) {
            return CommonResponse.error("记录不存在");
        }
        
        // 执行逻辑删除
        certificate.setDeleteFlag(true);
        certificate.setUpdateTime(LocalDateTime.now());
        boolean result = userCertificateService.updateById(certificate);
        
        return result ? CommonResponse.success() : CommonResponse.error("删除失败");
    }

    /**
     * 员工证书档案查询
     * @param userId
     * @return
     */
    @SatPermission(apiDesc = "员工证书档案查询", satellite = false)
    @PostMapping("/list")
    public CommonResponse<Page<SUserCertificate>> list(@RequestParam("userId") Long userId, 
                                                    @RequestParam(value = "current", defaultValue = "1") Long current,
                                                    @RequestParam(value = "size", defaultValue = "10") Long size) {
        Page<SUserCertificate> page = new Page<>(current, size);
        Page<SUserCertificate> result = userCertificateService.lambdaQuery()
                .eq(SUserCertificate::getUserId, userId)
                .eq(SUserCertificate::getDeleteFlag, false)
                .page(page);
        return CommonResponse.success(result);
    }
} 