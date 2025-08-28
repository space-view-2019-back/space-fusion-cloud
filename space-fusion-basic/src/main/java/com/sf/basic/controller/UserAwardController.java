package com.sf.basic.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.basic.model.dto.user.QueryUserAwardDTO;
import com.sf.basic.model.dto.user.UserAwardDTO;
import com.sf.basic.model.dto.user.UserAwardImportDTO;
import com.sf.basic.model.entity.SUser;
import com.sf.basic.model.entity.SUserAward;
import com.sf.basic.model.vo.user.UserAwardPageVo;
import com.sf.basic.service.IDSysDictService;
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

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.poi.excel.ExcelReader;
import cn.hutool.poi.excel.ExcelUtil;
import org.springframework.web.multipart.MultipartFile;
import java.io.InputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import java.util.Map;
import java.util.stream.Collectors;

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

    @Autowired
    private IDSysDictService dictService;

    /**
     * 荣誉奖励档案新增编辑
     * @param dto
     * @return
     */
    @SatPermission(apiDesc = "荣誉奖励档案新增编辑", satellite = false)
    @PostMapping("/save")
    public CommonResponse<?> save(@Valid @RequestBody UserAwardDTO dto) {

        dto.makeData();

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
     * 荣誉奖励档案分页查询
     */
    @SatPermission(apiDesc = "荣誉奖励档案分页查询", satellite = false)
    @PostMapping("/listPage")
    public CommonResponse<Page<UserAwardPageVo>> listPage(@RequestBody QueryUserAwardDTO dto) {
        return CommonResponse.success(userAwardService.listPage(dto));
    }

    /**
     * 批量导入荣誉奖励Excel并保存到数据库
     */
    @SatPermission(apiDesc = "批量导入荣誉奖励Excel", satellite = false)
    @PostMapping("/importExcel")
    public CommonResponse<?> importExcel(@RequestParam("file") MultipartFile file) {
        try (InputStream inputStream = file.getInputStream();
             ExcelReader reader = ExcelUtil.getReader(inputStream)) {

            // 使用ExcelUtils工具读取指定sheet和DTO
            List<UserAwardImportDTO> dataList = com.sf.basic.utils.ExcelUtils.readerSheetData(
                    reader,
                    "导入奖励模板",
                    UserAwardImportDTO.class
            );

            if (CollectionUtil.isEmpty(dataList)) {
                return CommonResponse.error("导入的Excel数据为空");
            }
            List<String> nickNameList = dataList.stream().map(UserAwardImportDTO::getNickname).distinct().toList();
            List<SUser> userList = userService.lambdaQuery().in(SUser::getNickname, nickNameList).list();
            if (CollectionUtil.isEmpty(userList)) {
                return CommonResponse.error("导入的Excel数据中用户不存在");
            }
            // 看看是否前后不一致，如果数据不一致，则拿出不一致的人名
            List<String> nickNameErrorList = userList.stream().map(SUser::getNickname).filter(nickName -> !nickNameList.contains(nickName)).toList();
            if (CollectionUtil.isNotEmpty(nickNameErrorList)) {
                return CommonResponse.error("导入的Excel数据中用户不存在：" + nickNameErrorList + ",请重新导入！");
            }
            // userList转成nickname map
            Map<String, SUser> nicknameMap = userList.stream().collect(Collectors.toMap(SUser::getNickname, v -> v));

            List<SUserAward> validList = new ArrayList<>();
            Long loginId = SpaceFusionStpUtil.getLoginId();
            LocalDateTime now = LocalDateTime.now();
            int rowNum = 2; // Excel首行为表头
            for (UserAwardImportDTO dto : dataList) {
                // 基本校验：姓名、奖励名称不能为空
                if (StrUtil.isBlank(dto.getNickname()) || StrUtil.isBlank(dto.getAwardName())) {
                    return CommonResponse.error("第" + rowNum + "行数据用户名称或奖励名称不能为空");
                }

                // 日期格式转换
                LocalDate awardDate = null;
                if (StrUtil.isNotBlank(dto.getAwardDate())) {
                    try {
                        awardDate = LocalDate.parse(dto.getAwardDate(), DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                    } catch (DateTimeParseException e) {
                        return CommonResponse.error("第" + rowNum + "行获奖日期格式错误，请使用yyyy-MM-dd格式，如：2023-12-01");
                    }
                }

                // DTO转实体
                SUserAward award = new SUserAward();
                award.setUserId(nicknameMap.get(dto.getNickname()).getId());
                award.setAwardName(dto.getAwardName());
                award.setAwardType(dto.getAwardType());
                award.setAwardDate(awardDate);
                award.setIssueOrg(dto.getIssueOrg());
                award.setDescription(dto.getDescription());
                // 补充审计字段
                award.setCreateTime(now);
                award.setUpdateTime(now);
                award.setCreateUserId(loginId);
                award.setUpdateUserId(loginId);
                award.setDeleteFlag(false);
                validList.add(award);
                rowNum++;
            }
            // 批量保存
            boolean result = userAwardService.saveBatch(validList);
            return result ? CommonResponse.success() : CommonResponse.error("批量保存失败");
        } catch (IOException e) {
            log.error("文件读取失败", e);
            return CommonResponse.error("文件读取失败：" + e.getMessage());
        } catch (Exception e) {
            log.error("数据处理异常", e);
            return CommonResponse.error("数据处理失败：" + e.getMessage());
        }
    }

    /**
     * 导入模板下载
     */
    @SatPermission(apiDesc = "导入模板下载", satellite = false)
    @PostMapping("/templateDownload")
    public CommonResponse<String> templateDownload() {
        return CommonResponse.success(dictService.getValue("ROSTER_IMPORT_AWARD_TEMPLATE_URL"));
    }
} 