package com.sf.basic.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.sf.basic.model.entity.SReleaseLog;
import com.sf.basic.service.ISReleaseLogService;
import com.sf.core.model.bo.CommonResponse;
import com.sf.basic.model.dto.release.QueryReleaseLogDTO;
import com.sf.basic.model.dto.release.ReleaseLogDTO;

import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

/**
 * 两行数相关Controller
 */
@Slf4j
@RestController
@RequestMapping("releaseLog")
public class ReleaseLogController {

    @Autowired
    private ISReleaseLogService releaseLogService;

    @RequestMapping(value = "/saveOrUpdate")
    @SaCheckPermission(value = "editionPublish:manage")
    public CommonResponse<?> saveOrUpdate(@Valid @RequestBody ReleaseLogDTO dto) {
        SReleaseLog log = new SReleaseLog();
        if (ObjectUtil.isNotEmpty(dto.getId())) {
            log = releaseLogService.getById(dto.getId());
            if (ObjectUtil.isEmpty(log) || ObjectUtil.isNotEmpty(log.getReleaseUserId())) {
                return CommonResponse.error("ID错误");
            }
        } else {
            log.setInsertTime(LocalDateTime.now());
            log.setInsertUserId(StpUtil.getLoginIdAsLong());
        }
        log.setUpdateTime(LocalDateTime.now());
        log.setContent(dto.getContent());
        log.setReleaseTime(dto.getReleaseTime());
        log.setTitle(dto.getTitle());
        releaseLogService.saveOrUpdate(log);
        return CommonResponse.success();
    }


    @RequestMapping(value = "/listPage")
    @SaCheckPermission(value = "editionPublish:display")
    public CommonResponse<?> listPage(@RequestBody QueryReleaseLogDTO dto) {
        dto.setContent(StrUtil.isBlank(dto.getContent()) ? null : dto.getContent());
        dto.setTitle(StrUtil.isBlank(dto.getTitle()) ? null : dto.getTitle());
        return CommonResponse.success(releaseLogService.listPage(dto));
    }

    @RequestMapping(value = "/remove")
    @SaCheckPermission(value = "editionPublish:manage")
    public CommonResponse<?> remove(@RequestParam("id") Long id) {
        releaseLogService.removeById(id);
        return CommonResponse.success();
    }

    @RequestMapping(value = "/push")
    @SaCheckPermission(value = "editionPublish:manage")
    public CommonResponse<?> push(@RequestParam("id") Long id) {
        SReleaseLog log = releaseLogService.getById(id);
        if (ObjectUtil.isEmpty(log)) {
            return CommonResponse.error("ID不存在");
        }
        log.setUpdateTime(LocalDateTime.now());
        log.setReleaseUserId(StpUtil.getLoginIdAsLong());
        releaseLogService.updateById(log);
        asyncPushMessage(log);
        return CommonResponse.success("用户信息推送中");
    }

    private void asyncPushMessage(SReleaseLog log) {

    }

}