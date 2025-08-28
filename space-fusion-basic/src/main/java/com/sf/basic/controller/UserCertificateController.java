package com.sf.basic.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.basic.model.dto.user.QueryUserAwardDTO;
import com.sf.basic.model.dto.user.QueryUserCertificateDTO;
import com.sf.basic.model.dto.user.UserCertificateDTO;
import com.sf.basic.model.dto.user.UserCertificateImportDTO;
import com.sf.basic.model.entity.SUser;
import com.sf.basic.model.entity.SUserCertificate;
import com.sf.basic.model.enums.UserCertificateTypeEnum;
import com.sf.basic.model.vo.user.UserAwardPageVo;
import com.sf.basic.model.vo.user.UserCertificatePageVo;
import com.sf.basic.service.IDSysDictService;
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
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.poi.excel.ExcelReader;
import cn.hutool.poi.excel.ExcelUtil;
import org.springframework.web.multipart.MultipartFile;
import java.io.InputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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

    @Autowired
    private IDSysDictService dictService;

    /**
     * 员工证书档案新增编辑
     * @param dto
     * @return
     */
    @SatPermission(apiDesc = "员工证书档案新增编辑", satellite = false)
    @PostMapping("/save")
    public CommonResponse<?> save(@Valid @RequestBody UserCertificateDTO dto) {

        dto.makeData();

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
     * 员工证书档案分页查询
     */
    @SatPermission(apiDesc = "荣誉奖励档案分页查询", satellite = false)
    @PostMapping("/listPage")
    public CommonResponse<Page<UserCertificatePageVo>> listPage(@RequestBody QueryUserCertificateDTO dto) {
        return CommonResponse.success(userCertificateService.listPage(dto));
    }

    /**
     * 批量导入员工证书Excel并保存到数据库
     */
    @SatPermission(apiDesc = "批量导入员工证书Excel", satellite = false)
    @PostMapping("/importExcel")
    public CommonResponse<?> importExcel(@RequestParam("file") MultipartFile file) {
        try (InputStream inputStream = file.getInputStream();
             ExcelReader reader = ExcelUtil.getReader(inputStream)) {

            // 使用ExcelUtils工具读取指定sheet和DTO
            List<UserCertificateImportDTO> dataList = com.sf.basic.utils.ExcelUtils.readerSheetData(
                    reader,
                    "导入证书模板",
                    UserCertificateImportDTO.class
            );

            if (CollectionUtil.isEmpty(dataList)) {
                return CommonResponse.error("导入的Excel数据为空");
            }

            // 根据姓名批量查询用户
            List<String> nickNameList = dataList.stream().map(UserCertificateImportDTO::getNickname).distinct().toList();
            List<SUser> userList = userService.lambdaQuery().in(SUser::getNickname, nickNameList).list();
            if (CollectionUtil.isEmpty(userList)) {
                return CommonResponse.error("导入的Excel数据中用户不存在");
            }

            // 检查是否所有用户都存在
            List<String> existNickNames = userList.stream().map(SUser::getNickname).toList();
            List<String> nickNameErrorList = nickNameList.stream().filter(nickName -> !existNickNames.contains(nickName)).toList();
            if (CollectionUtil.isNotEmpty(nickNameErrorList)) {
                return CommonResponse.error("导入的Excel数据中用户不存在：" + nickNameErrorList + ",请重新导入！");
            }

            // userList转成nickname map
            Map<String, SUser> nicknameMap = userList.stream().collect(Collectors.toMap(SUser::getNickname, v -> v));

            List<SUserCertificate> validList = new ArrayList<>();
            Long loginId = SpaceFusionStpUtil.getLoginId();
            LocalDateTime now = LocalDateTime.now();
            int rowNum = 2; // Excel首行为表头

            for (UserCertificateImportDTO dto : dataList) {
                // 基本校验：姓名、证书名称不能为空
                if (StrUtil.isBlank(dto.getNickname()) || StrUtil.isBlank(dto.getCertificateName())) {
                    return CommonResponse.error("第" + rowNum + "行数据姓名或证书名称不能为空");
                }

                // 证照类型中文转枚举
                UserCertificateTypeEnum typeEnum = null;
                if (StrUtil.isNotBlank(dto.getTypeDesc())) {
                    typeEnum = UserCertificateTypeEnum.getEnumByDesc(dto.getTypeDesc());
                    if (typeEnum == null) {
                        return CommonResponse.error("第" + rowNum + "行证照类型[" + dto.getTypeDesc() + "]不存在，请检查数据");
                    }
                }

                // 日期格式转换
                LocalDate issueDate = null;
                LocalDate expireDate = null;
                
                if (StrUtil.isNotBlank(dto.getIssueDate())) {
                    try {
                        issueDate = LocalDate.parse(dto.getIssueDate(), DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                    } catch (DateTimeParseException e) {
                        return CommonResponse.error("第" + rowNum + "行发证日期格式错误，请使用yyyy-MM-dd格式，如：2023-12-01");
                    }
                }
                
                if (StrUtil.isNotBlank(dto.getExpireDate())) {
                    try {
                        expireDate = LocalDate.parse(dto.getExpireDate(), DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                    } catch (DateTimeParseException e) {
                        return CommonResponse.error("第" + rowNum + "行到期日期格式错误，请使用yyyy-MM-dd格式，如：2023-12-01");
                    }
                }

                // DTO转实体
                SUserCertificate certificate = new SUserCertificate();
                certificate.setUserId(nicknameMap.get(dto.getNickname()).getId());
                certificate.setCertificateName(dto.getCertificateName());
                certificate.setCertificateNo(dto.getCertificateNo());
                certificate.setIssueOrg(dto.getIssueOrg());
                certificate.setIssueDate(issueDate);
                certificate.setExpireDate(expireDate);
                certificate.setDescription(dto.getDescription());
                certificate.setType(typeEnum);

                // 补充审计字段
                certificate.setCreateTime(now);
                certificate.setUpdateTime(now);
                certificate.setCreateUserId(loginId);
                certificate.setUpdateUserId(loginId);
                certificate.setDeleteFlag(false);

                validList.add(certificate);
                rowNum++;
            }

            // 批量保存
            boolean result = userCertificateService.saveBatch(validList);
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
        return CommonResponse.success(dictService.getValue("ROSTER_IMPORT_CERT_TEMPLATE_URL"));
    }
} 