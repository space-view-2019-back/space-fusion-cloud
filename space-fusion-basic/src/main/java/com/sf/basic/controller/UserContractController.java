package com.sf.basic.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.basic.model.dto.user.QueryUserContractDTO;
import com.sf.basic.model.dto.user.UserContractDTO;
import com.sf.basic.model.dto.user.UserContractImportDTO;
import com.sf.basic.model.entity.SUser;
import com.sf.basic.model.entity.SUserContract;
import com.sf.basic.model.enums.UserExtContractTypeEnum;
import com.sf.basic.model.vo.dict.SelectOptionVO;
import com.sf.basic.model.vo.user.UserContractPageVo;
import com.sf.basic.service.IDSysDictService;
import com.sf.basic.service.ISUserContractService;
import com.sf.basic.service.ISUserService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.JacksonUtil;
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
import java.util.Objects;
import java.util.stream.Collectors;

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

    @Autowired
    private IDSysDictService dictService;

    /**
     * 合同管理档案新增编辑
     * @param dto
     * @return
     */
    @SatPermission(apiDesc = "合同管理档案新增编辑", satellite = false)
    @PostMapping("/save")
    public CommonResponse<?> save(@Valid @RequestBody UserContractDTO dto) {
        return userContractService.saveData(dto);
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
     * 合同管理档案分页查询
     */
    @SatPermission(apiDesc = "合同管理档案分页查询", satellite = false)
    @PostMapping("/listPage")
    public CommonResponse<Page<UserContractPageVo>> listPage(@RequestBody QueryUserContractDTO dto) {
        Page<UserContractPageVo> page = userContractService.listPage(dto);
        Boolean whetherQueryWillExpire = dto.getWhetherQueryWillExpire();
        if(Objects.nonNull(whetherQueryWillExpire) && whetherQueryWillExpire){
            List<UserContractPageVo> records = page.getRecords();
            if(CollectionUtil.isNotEmpty(records)){
                // 按照结束时间增序
                records.sort((o1, o2) -> o1.getEndDate().compareTo(o2.getEndDate()));
            }
        }
        return CommonResponse.success(page);
    }

    /**
     * 批量导入合同档案Excel并保存到数据库
     */
    @SatPermission(apiDesc = "批量导入合同档案Excel", satellite = false)
    @PostMapping("/importExcel")
    public CommonResponse<?> importExcel(@RequestParam("file") MultipartFile file) {
        try (InputStream inputStream = file.getInputStream();
             ExcelReader reader = ExcelUtil.getReader(inputStream)) {

            // 使用ExcelUtils工具读取指定sheet和DTO
            List<UserContractImportDTO> dataList = com.sf.basic.utils.ExcelUtils.readerSheetData(
                    reader,
                    "导入合同模板",
                    UserContractImportDTO.class
            );

            if (CollectionUtil.isEmpty(dataList)) {
                return CommonResponse.error("导入的Excel数据为空");
            }

            // 根据姓名批量查询用户
            List<String> nickNameList = dataList.stream().map(UserContractImportDTO::getNickname).distinct().toList();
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

            List<SUserContract> validList = new ArrayList<>();
            Long loginId = SpaceFusionStpUtil.getLoginId();
            LocalDateTime now = LocalDateTime.now();
            int rowNum = 2; // Excel首行为表头

            for (UserContractImportDTO dto : dataList) {
                // 基本校验：姓名、合同公司不能为空
                if (StrUtil.isBlank(dto.getNickname()) || StrUtil.isBlank(dto.getCompanyName())) {
                    return CommonResponse.error("第" + rowNum + "行数据姓名或合同公司不能为空");
                }

                // 合同类型中文转枚举
                UserExtContractTypeEnum contractTypeEnum = null;
                if (StrUtil.isNotBlank(dto.getContractTypeDesc())) {
                    contractTypeEnum = UserExtContractTypeEnum.getEnumByDesc(dto.getContractTypeDesc());
                    if (contractTypeEnum == null) {
                        return CommonResponse.error("第" + rowNum + "行合同类型[" + dto.getContractTypeDesc() + "]不存在，请检查数据");
                    }
                }

                // 日期格式转换
                LocalDate startDate = null;
                LocalDate endDate = null;
                LocalDate signDate = null;
                LocalDate terminationDate = null;
                
                if (StrUtil.isNotBlank(dto.getStartDate())) {
                    try {
                        startDate = LocalDate.parse(dto.getStartDate(), DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                    } catch (DateTimeParseException e) {
                        return CommonResponse.error("第" + rowNum + "行合同开始日期格式错误，请使用yyyy-MM-dd格式，如：2023-12-01");
                    }
                }
                
                if (StrUtil.isNotBlank(dto.getEndDate())) {
                    try {
                        endDate = LocalDate.parse(dto.getEndDate(), DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                    } catch (DateTimeParseException e) {
                        return CommonResponse.error("第" + rowNum + "行合同结束日期格式错误，请使用yyyy-MM-dd格式，如：2023-12-01");
                    }
                }
                
                if (StrUtil.isNotBlank(dto.getSignDate())) {
                    try {
                        signDate = LocalDate.parse(dto.getSignDate(), DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                    } catch (DateTimeParseException e) {
                        return CommonResponse.error("第" + rowNum + "行合同签订日期格式错误，请使用yyyy-MM-dd格式，如：2023-12-01");
                    }
                }
                
                if (StrUtil.isNotBlank(dto.getTerminationDate())) {
                    try {
                        terminationDate = LocalDate.parse(dto.getTerminationDate(), DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                    } catch (DateTimeParseException e) {
                        return CommonResponse.error("第" + rowNum + "行合同终止日期格式错误，请使用yyyy-MM-dd格式，如：2023-12-01");
                    }
                }

                // DTO转实体
                SUserContract contract = new SUserContract();
                contract.setUserId(nicknameMap.get(dto.getNickname()).getId());
                contract.setCompanyName(dto.getCompanyName());
                contract.setContractType(contractTypeEnum);
                contract.setStartDate(startDate);
                contract.setEndDate(endDate);
                contract.setSignDate(signDate);
                contract.setTerminationDate(terminationDate);

                // 补充审计字段
                contract.setCreateTime(now);
                contract.setUpdateTime(now);
                contract.setCreateUserId(loginId);
                contract.setUpdateUserId(loginId);
                contract.setDeleteFlag(false);

                validList.add(contract);
                rowNum++;
            }

            // 批量保存
            boolean result = userContractService.saveBatch(validList);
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
        return CommonResponse.success(dictService.getValue("ROSTER_IMPORT_CONTRACT_TEMPLATE_URL"));
    }

    /**
     * 获取合同公司下拉列表
     */
    @SatPermission(apiDesc = "获取合同公司下拉列表", satellite = false)
    @PostMapping("/getCompanySelectList")
    public CommonResponse<List<SelectOptionVO>> getCompanySelectList() {
        String contractCompanys = dictService.getValue("CONTRACT_COMPANY_LIST");
        // 反序列化
        List<SelectOptionVO> selectOptionVOList = JacksonUtil.jsonToList(contractCompanys, SelectOptionVO.class);
        return CommonResponse.success(selectOptionVOList);
    }
} 