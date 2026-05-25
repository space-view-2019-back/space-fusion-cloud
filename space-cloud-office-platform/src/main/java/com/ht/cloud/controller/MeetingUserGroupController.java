package com.ht.cloud.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.meeting.QueryMeetingUserGroupDTO;
import com.ht.cloud.model.dto.meeting.SaveMeetingUserGroupDTO;
import com.ht.cloud.model.vo.meeting.MeetingUserGroupDetailVo;
import com.ht.cloud.model.vo.meeting.MeetingUserGroupVo;
import com.ht.cloud.service.IBMeetingUserGroupService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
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
 * 会议用户群组管理控制器
 * 处理会议用户群组的增删改查
 *
 * @author Claude
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "会议用户群组管理")
@RequestMapping("/meetingUserGroup")
public class MeetingUserGroupController {

    @Autowired
    private IBMeetingUserGroupService meetingUserGroupService;

    /**
     * 新增会议用户群组
     *
     * @param dto 新增DTO
     * @return 处理结果
     */
    @SatPermission(apiDesc = "新增会议用户群组")
    @PostMapping("/add")
    public CommonResponse<?> add(@RequestBody @Valid SaveMeetingUserGroupDTO dto) {

        dto.makeParam();

        // 获取当前登录用户ID
        Long loginUserId = SpaceFusionStpUtil.getLoginId();
        
        // 调用Service处理业务逻辑
        return meetingUserGroupService.addGroup(dto, loginUserId);
    }

    /**
     * 编辑会议用户群组
     *
     * @param dto 编辑DTO
     * @return 处理结果
     */
    @SatPermission(apiDesc = "编辑会议用户群组")
    @PostMapping("/edit")
    public CommonResponse<?> edit(@RequestBody @Valid SaveMeetingUserGroupDTO dto) {

        dto.makeParam();

        // 获取当前登录用户ID
        Long loginUserId = SpaceFusionStpUtil.getLoginId();
        
        // 调用Service处理业务逻辑
        return meetingUserGroupService.editGroup(dto, loginUserId);
    }

    /**
     * 批量删除会议用户群组
     *
     * @param ids 群组ID列表
     * @return 处理结果
     */
    @SatPermission(apiDesc = "批量删除会议用户群组")
    @PostMapping("/delete")
    public CommonResponse<?> delete(@RequestBody List<Long> ids) {
        // 获取当前登录用户ID
        Long loginUserId = SpaceFusionStpUtil.getLoginId();

        // 调用Service处理业务逻辑
        return meetingUserGroupService.deleteGroup(ids, loginUserId);
    }

    /**
     * 查询详情
     *
     * @param id 群组ID
     * @return 详情信息
     */
    @SatPermission(apiDesc = "查询会议用户群组详情")
    @PostMapping("/detail")
    public CommonResponse<MeetingUserGroupDetailVo> detail(@RequestParam("id") Long id) {
        // 调用Service处理业务逻辑
        return meetingUserGroupService.getGroupDetail(id);
    }

    /**
     * 分页查询会议用户群组列表
     *
     * @param queryDto 查询条件
     * @return 分页结果
     */
    @SatPermission(apiDesc = "分页查询会议用户群组列表")
    @PostMapping("/listPageData")
    public CommonResponse<Page<MeetingUserGroupVo>> listPageData(@RequestBody QueryMeetingUserGroupDTO queryDto) {
        // 获取当前登录用户ID，查询所有可见群组（公开的 + 自己的私有群组）
        Long loginUserId = SpaceFusionStpUtil.getLoginId();
        queryDto.setUserId(loginUserId);

        // 调用Service的分页查询方法
        Page<MeetingUserGroupVo> resultPage = meetingUserGroupService.listPageData(queryDto);

        return CommonResponse.success(resultPage);
    }
}
