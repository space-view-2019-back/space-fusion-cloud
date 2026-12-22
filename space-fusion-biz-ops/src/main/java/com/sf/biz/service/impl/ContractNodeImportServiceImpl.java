package com.sf.biz.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.sf.biz.model.dto.contract.ContractCreateDTO;
import com.sf.biz.model.dto.contract.ContractNodeBatchSaveDTO;
import com.sf.biz.model.vo.contract.ContractNodeImportRowVO;
import com.sf.biz.service.IBContractsService;
import com.sf.biz.service.IContractNodeImportService;
import com.sf.biz.util.ContractNodeExcelParser;
import com.sf.biz.util.ContractSubjectMatcher;
import com.sf.core.exception.InvalidParamException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 合同节点导入服务实现
 * <p>
 * 解析阶段：只做 Excel 解析与格式转换，并按「项目名称 + 所属合同 + 合同标的」
 * 在库中反查合同标的，逐行给出匹配结果与错误信息，不写库。
 * 保存阶段：逐行反查合同标的后，复用合同节点保存逻辑新增节点（仅新增）。
 * </p>
 *
 * @author Wh
 * @since 2026-12-21
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContractNodeImportServiceImpl implements IContractNodeImportService {

    private static final List<String> ACCESS_IMPORT_SUFFIX = List.of("xls", "xlsx");

    /**
     * 节点金额下限（与合同节点保存DTO一致）
     */
    private static final BigDecimal MIN_NODE_AMOUNT = new BigDecimal("0.000001");

    private final ContractNodeExcelParser contractNodeExcelParser;

    private final ContractSubjectMatcher subjectMatcher;

    private final IBContractsService contractsService;

    @Override
    public List<ContractNodeImportRowVO> parse(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidParamException("请上传导入文件");
        }
        String suffix = FileUtil.getSuffix(file.getOriginalFilename());
        if (suffix == null || !ACCESS_IMPORT_SUFFIX.contains(suffix.toLowerCase(Locale.ROOT))) {
            throw new InvalidParamException("仅支持 xls、xlsx 格式的导入文件");
        }
        try (InputStream inputStream = file.getInputStream()) {
            List<ContractNodeImportRowVO> rows = contractNodeExcelParser.parse(inputStream);
            if (CollectionUtil.isEmpty(rows)) {
                throw new InvalidParamException("未读取到有效数据，请确认模板与填写内容");
            }
            // 逐行匹配库中已有的项目 / 合同 / 合同标的
            Map<ContractSubjectMatcher.SubjectKey, ContractSubjectMatcher.SubjectMatch> matchMap = subjectMatcher.match(
                    rows.stream().map(row -> new ContractSubjectMatcher.SubjectKey(row.getProjectName(), row.getContractName(), row.getSubjectContent())).toList());
            for (ContractNodeImportRowVO row : rows) {
                String errorMsg = validateNode(row.getNodeName(), row.getPlannedDate(), row.getTaxNodeAmount());
                if (errorMsg == null) {
                    ContractSubjectMatcher.SubjectMatch match = matchMap.get(
                            new ContractSubjectMatcher.SubjectKey(row.getProjectName(), row.getContractName(), row.getSubjectContent()));
                    if (match == null || match.subject() == null) {
                        errorMsg = match == null ? "项目 / 合同 / 合同标的未匹配到" : match.error();
                    } else {
                        row.setContractSubjectId(match.subject().getId());
                    }
                }
                row.setErrorMsg(errorMsg);
            }
            log.info("合同节点导入解析完成，文件：{}，有效行数：{}", file.getOriginalFilename(), rows.size());
            return rows;
        } catch (InvalidParamException e) {
            throw e;
        } catch (Exception e) {
            log.error("合同节点导入解析失败，文件：{}", file.getOriginalFilename(), e);
            throw new InvalidParamException("Excel 解析失败：" + e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean batchSave(List<ContractNodeBatchSaveDTO> nodeList, Long currentUserId) {
        if (CollectionUtil.isEmpty(nodeList)) {
            throw new InvalidParamException("待保存的合同节点不能为空");
        }
        // 先整体反查合同标的，任一行匹配失败则整体不落库
        Map<ContractSubjectMatcher.SubjectKey, ContractSubjectMatcher.SubjectMatch> matchMap = subjectMatcher.match(
                nodeList.stream().map(item -> new ContractSubjectMatcher.SubjectKey(item.getProjectName(), item.getContractName(), item.getSubjectContent())).toList());
        for (int index = 0; index < nodeList.size(); index++) {
            ContractNodeBatchSaveDTO item = nodeList.get(index);
            int rowNum = index + 1;
            String errorMsg = validateNode(item.getNodeName(), item.getPlannedDate(), item.getTaxNodeAmount());
            if (errorMsg == null) {
                ContractSubjectMatcher.SubjectMatch match = matchMap.get(
                        new ContractSubjectMatcher.SubjectKey(item.getProjectName(), item.getContractName(), item.getSubjectContent()));
                if (match == null || match.subject() == null) {
                    errorMsg = match == null ? "项目 / 合同 / 合同标的未匹配到" : match.error();
                }
            }
            if (errorMsg != null) {
                throw new InvalidParamException("第" + rowNum + "行：" + errorMsg);
            }
        }

        for (ContractNodeBatchSaveDTO item : nodeList) {
            ContractSubjectMatcher.SubjectMatch match = matchMap.get(
                    new ContractSubjectMatcher.SubjectKey(item.getProjectName(), item.getContractName(), item.getSubjectContent()));
            ContractCreateDTO.ContractSubjectNodeDTO nodeDTO = new ContractCreateDTO.ContractSubjectNodeDTO();
            nodeDTO.setContractSubjectId(match.subject().getId());
            nodeDTO.setNodeName(item.getNodeName());
            nodeDTO.setPlannedDate(item.getPlannedDate());
            nodeDTO.setTaxNodeAmount(item.getTaxNodeAmount());
            nodeDTO.setAttachments(item.getAttachments());
            contractsService.saveContractNode(nodeDTO, currentUserId);
        }
        log.info("合同节点批量保存完成，共保存：{} 条", nodeList.size());
        return Boolean.TRUE;
    }

    /**
     * 节点字段校验
     *
     * @param nodeName     节点名称
     * @param plannedDate  计划完成时间
     * @param taxNodeAmount 节点金额
     * @return 错误信息，正常返回 null
     */
    private String validateNode(String nodeName, LocalDate plannedDate, BigDecimal taxNodeAmount) {
        if (StrUtil.isBlank(nodeName)) {
            return "节点名称不能为空";
        }
        if (plannedDate == null) {
            return "计划完成时间不能为空或格式无法识别";
        }
        if (taxNodeAmount == null) {
            return "合同节点金额(含税)不能为空或格式错误";
        }
        if (taxNodeAmount.compareTo(MIN_NODE_AMOUNT) < 0) {
            return "合同节点金额(含税)必须大于" + MIN_NODE_AMOUNT.toPlainString();
        }
        return null;
    }

}
