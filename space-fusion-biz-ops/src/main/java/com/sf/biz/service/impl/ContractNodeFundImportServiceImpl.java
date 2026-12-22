package com.sf.biz.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.sf.biz.model.dto.contract.AppropriationRequestSaveDTO;
import com.sf.biz.model.dto.contract.ReceiptNoticeSaveDTO;
import com.sf.biz.model.entity.BAppropriationRequest;
import com.sf.biz.model.entity.BContractNodeReceipt;
import com.sf.biz.model.entity.BContracts;
import com.sf.biz.model.entity.BProjects;
import com.sf.biz.model.entity.RContractsSubject;
import com.sf.biz.model.entity.RContractsSubjectNodes;
import com.sf.biz.model.enums.ContractNatureEnum;
import com.sf.biz.model.enums.NodePaymentConfirmStatusEnum;
import com.sf.biz.model.enums.NodePaymentSourceEnum;
import com.sf.biz.model.enums.NodeReceiptSourceEnum;
import com.sf.biz.model.enums.ProjectStatusEnum;
import com.sf.biz.model.vo.contract.ContractNodeFundImportResultVO;
import com.sf.biz.model.vo.contract.ContractNodeFundImportRowVO;
import com.sf.biz.service.IBProjectsService;
import com.sf.biz.service.IContractNodeFundImportService;
import com.sf.biz.service.IContractNodePaymentService;
import com.sf.biz.service.IContractNodeReceiptService;
import com.sf.biz.service.IRContractsSubjectNodesService;
import com.sf.biz.util.ContractNodeFundExcelParser;
import com.sf.biz.util.ContractSubjectMatcher;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 合同节点收付款实绩导入服务实现
 * <p>
 * 解析阶段：只做 Excel 解析与格式转换，并按「项目 + 合同 + 合同标的 + 节点名称」在库中反查，
 * 逐行给出匹配结果与错误信息，不写库。
 * 保存阶段：逐行校验，校验通过的行按类型分别落库：
 * 收款行落「节点收款单」（市场部直接登记来源，登记即已确认），
 * 付款行落「节点付款单」（登记即已确认来源），
 * 并由既有收 / 付款逻辑回写节点（累计已收/已付款金额、收/支时间、实际完成时间、确认人、节点状态）。
 * 校验不通过的行跳过并计入失败明细，不阻断其余行落库。
 * </p>
 *
 * @author Wh
 * @since 2026-12-21
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContractNodeFundImportServiceImpl implements IContractNodeFundImportService {

    private static final List<String> ACCESS_IMPORT_SUFFIX = List.of("xls", "xlsx");

    /**
     * 类型取值：收款
     */
    private static final String TYPE_RECEIPT = "收款";

    /**
     * 类型取值：付款
     */
    private static final String TYPE_PAYMENT = "付款";

    /**
     * 金额下限（与收款单保存DTO一致）
     */
    private static final BigDecimal MIN_AMOUNT = new BigDecimal("0.000001");

    /**
     * 付款单位最大长度
     */
    private static final int MAX_PAYER_UNIT_LENGTH = 200;

    /**
     * 收 / 付款描述最大长度
     */
    private static final int MAX_DESCRIPTION_LENGTH = 1000;

    private final ContractNodeFundExcelParser contractNodeFundExcelParser;

    private final ContractSubjectMatcher subjectMatcher;

    private final IRContractsSubjectNodesService contractsSubjectNodesService;

    private final IContractNodeReceiptService contractNodeReceiptService;

    private final IContractNodePaymentService contractNodePaymentService;

    private final IBProjectsService projectsService;

    @Override
    public List<ContractNodeFundImportRowVO> parse(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidParamException("请上传导入文件");
        }
        String suffix = FileUtil.getSuffix(file.getOriginalFilename());
        if (suffix == null || !ACCESS_IMPORT_SUFFIX.contains(suffix.toLowerCase(Locale.ROOT))) {
            throw new InvalidParamException("仅支持 xls、xlsx 格式的导入文件");
        }
        try (InputStream inputStream = file.getInputStream()) {
            List<ContractNodeFundImportRowVO> rows = contractNodeFundExcelParser.parse(inputStream);
            if (CollectionUtil.isEmpty(rows)) {
                throw new InvalidParamException("未读取到有效数据，请确认模板与填写内容");
            }
            // 逐行匹配库中已有的项目 / 合同 / 合同标的 / 合同节点
            Map<ContractSubjectMatcher.SubjectKey, ContractSubjectMatcher.SubjectMatch> matchMap = subjectMatcher.match(
                    rows.stream().map(row -> new ContractSubjectMatcher.SubjectKey(
                            row.getProjectName(), row.getContractName(), row.getSubjectContent())).toList());
            Map<Long, List<RContractsSubjectNodes>> nodeMap = loadNodes(matchMap.values());
            List<RowMatch> rowMatches = new ArrayList<>();
            // 同节点本批次内已通过校验的金额累计，用于额度校验（避免多行同节点时各自只与库中累计比较而漏判超额）
            Map<Long, BigDecimal> batchAccumulated = new HashMap<>();
            for (ContractNodeFundImportRowVO row : rows) {
                rowMatches.add(resolveRow(row, matchMap, nodeMap, batchAccumulated));
            }
            // 重复入账预校验：库中已存在同一笔收 / 付款时，解析阶段即标红，避免重复导入
            Set<String> existingReceiptKeys = loadExistingReceiptKeys(rowMatches);
            Set<String> existingPaymentKeys = loadExistingPaymentKeys(rowMatches);
            Set<String> batchReceiptKeys = new HashSet<>();
            Set<String> batchPaymentKeys = new HashSet<>();
            for (int index = 0; index < rows.size(); index++) {
                ContractNodeFundImportRowVO row = rows.get(index);
                RowMatch rowMatch = rowMatches.get(index);
                String error = rowMatch.error();
                if (ObjectUtil.isNull(error)) {
                    boolean payment = isPayment(row);
                    Set<String> existingKeys = payment ? existingPaymentKeys : existingReceiptKeys;
                    Set<String> batchKeys = payment ? batchPaymentKeys : batchReceiptKeys;
                    String duplicateKey = buildDuplicateKey(rowMatch.node().getId(), row.getFundDate(), row.getAmount(),
                            row.getPayerUnit(), row.getFundDescription());
                    if (existingKeys.contains(duplicateKey) || !batchKeys.add(duplicateKey)) {
                        error = buildDuplicateMessage(rowMatch.node(), row);
                    }
                }
                row.setErrorMsg(error);
            }
            log.info("收付款实绩导入解析完成，文件：{}，有效行数：{}", file.getOriginalFilename(), rows.size());
            return rows;
        } catch (InvalidParamException e) {
            throw e;
        } catch (Exception e) {
            log.error("收付款实绩导入解析失败，文件：{}", file.getOriginalFilename(), e);
            throw new InvalidParamException("Excel 解析失败：" + e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ContractNodeFundImportResultVO batchSave(List<ContractNodeFundImportRowVO> rows, Long currentUserId) {
        if (CollectionUtil.isEmpty(rows)) {
            throw new InvalidParamException("待导入的收付款实绩不能为空");
        }
        // 导入即已确认，等同于确认收 / 付款，故仅管理人员可操作
        if (SpaceFusionStpUtil.isCommonUser()) {
            throw new InvalidParamException("仅管理人员可导入收付款实绩");
        }

        Map<ContractSubjectMatcher.SubjectKey, ContractSubjectMatcher.SubjectMatch> matchMap = subjectMatcher.match(
                rows.stream().map(row -> new ContractSubjectMatcher.SubjectKey(
                        row.getProjectName(), row.getContractName(), row.getSubjectContent())).toList());
        Map<Long, List<RContractsSubjectNodes>> nodeMap = loadNodes(matchMap.values());

        // 第一阶段：逐行校验与匹配（不落库）
        List<RowMatch> rowMatches = new ArrayList<>();
        // 同节点本批次内已通过校验的金额累计，用于额度校验（避免多行同节点时各自只与库中累计比较而漏判超额）
        Map<Long, BigDecimal> batchAccumulated = new HashMap<>();
        for (ContractNodeFundImportRowVO row : rows) {
            rowMatches.add(resolveRow(row, matchMap, nodeMap, batchAccumulated));
        }

        // 第二阶段：加载库中已有的「登记即已确认」收 / 付款单，作为重复入账的校验基线
        Set<String> existingReceiptKeys = loadExistingReceiptKeys(rowMatches);
        Set<String> existingPaymentKeys = loadExistingPaymentKeys(rowMatches);

        // 第三阶段：逐行落库，重复行跳过并计入失败明细
        List<ContractNodeFundImportResultVO.FailedRow> failedRows = new ArrayList<>();
        Set<String> batchReceiptKeys = new HashSet<>();
        Set<String> batchPaymentKeys = new HashSet<>();
        int successCount = 0;
        for (int index = 0; index < rows.size(); index++) {
            ContractNodeFundImportRowVO row = rows.get(index);
            RowMatch rowMatch = rowMatches.get(index);
            if (ObjectUtil.isNotNull(rowMatch.error())) {
                failedRows.add(new ContractNodeFundImportResultVO.FailedRow(resolveRowNum(row, index), rowMatch.error()));
                continue;
            }
            boolean payment = isPayment(row);
            Set<String> existingKeys = payment ? existingPaymentKeys : existingReceiptKeys;
            Set<String> batchKeys = payment ? batchPaymentKeys : batchReceiptKeys;
            // 幂等校验：同一节点 + 同一收/付款日期 + 同一金额 + 同一单位 + 同一描述视为同一笔，禁止重复入账
            String duplicateKey = buildDuplicateKey(rowMatch.node().getId(), row.getFundDate(), row.getAmount(),
                    row.getPayerUnit(), row.getFundDescription());
            if (existingKeys.contains(duplicateKey) || !batchKeys.add(duplicateKey)) {
                failedRows.add(new ContractNodeFundImportResultVO.FailedRow(resolveRowNum(row, index),
                        buildDuplicateMessage(rowMatch.node(), row)));
                continue;
            }
            if (payment) {
                // 落库：登记即已确认来源，登记后节点随即回写
                AppropriationRequestSaveDTO saveDTO = new AppropriationRequestSaveDTO();
                saveDTO.setContractId(rowMatch.contract().getId());
                saveDTO.setContractNodeId(rowMatch.node().getId());
                saveDTO.setAppropriationAmount(row.getAmount());
                saveDTO.setPaymentDate(row.getFundDate());
                saveDTO.setPayeeUnit(row.getPayerUnit());
                saveDTO.setInvoiceType(row.getInvoiceType());
                saveDTO.setTaxRate(row.getTaxRate());
                saveDTO.setAppropriationDescription(row.getFundDescription());
                contractNodePaymentService.saveRegisteredPayment(saveDTO, currentUserId);
            } else {
                // 落库：市场部直接登记来源，登记即已确认，节点随即回写
                ReceiptNoticeSaveDTO saveDTO = new ReceiptNoticeSaveDTO();
                saveDTO.setContractId(rowMatch.contract().getId());
                saveDTO.setContractNodeId(rowMatch.node().getId());
                saveDTO.setReceiptAmount(row.getAmount());
                saveDTO.setReceiptDate(row.getFundDate());
                saveDTO.setPayerUnit(row.getPayerUnit());
                saveDTO.setReceiptDescription(row.getFundDescription());
                contractNodeReceiptService.saveMarketReceipt(saveDTO, currentUserId);
            }
            successCount++;
        }

        log.info("收付款实绩导入完成，提交行数：{}，成功：{}，失败：{}", rows.size(), successCount, failedRows.size());
        return new ContractNodeFundImportResultVO(rows.size(), successCount, failedRows.size(), failedRows);
    }

    /**
     * 加载库中已有的「市场部登记」收款单，作为重复入账校验基线
     * <p>
     * 重复判定键：节点 + 收款日期 + 金额 + 付款单位 + 收款描述；
     * 仅比对「市场部登记」来源（导入生成的单据与市场部手录单据同源），负责人请款来源不参与比对，避免误伤。
     * </p>
     *
     * @param rowMatches 逐行匹配结果
     * @return 已存在收款单的重复判定键集合
     */
    private Set<String> loadExistingReceiptKeys(List<RowMatch> rowMatches) {
        Set<Long> nodeIds = rowMatches.stream()
                .filter(item -> ObjectUtil.isNull(item.error()))
                .map(item -> item.node().getId())
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (nodeIds.isEmpty()) {
            return new HashSet<>();
        }
        List<BContractNodeReceipt> receiptList = contractNodeReceiptService.lambdaQuery()
                .in(BContractNodeReceipt::getContractNodeId, nodeIds)
                .eq(BContractNodeReceipt::getSourceType, NodeReceiptSourceEnum.MARKET)
                .eq(BContractNodeReceipt::getDelFlag, DeleteFlagEnum.NORMAL)
                .list();
        return receiptList.stream()
                .map(item -> buildDuplicateKey(item.getContractNodeId(), item.getReceiptDate(), item.getReceiptAmount(),
                        item.getPayerUnit(), item.getReceiptDescription()))
                .collect(Collectors.toCollection(HashSet::new));
    }

    /**
     * 加载库中已有的「登记即已确认」付款单，作为重复入账的校验基线
     * <p>
     * 重复判定键：节点 + 付款日期 + 金额 + 收款单位 + 付款描述；
     * 仅比对「登记即已确认」来源（导入生成的单据与人工登记单据同源），负责人发起来源不参与比对，避免误伤。
     * </p>
     *
     * @param rowMatches 逐行匹配结果
     * @return 已存在付款单的重复判定键集合
     */
    private Set<String> loadExistingPaymentKeys(List<RowMatch> rowMatches) {
        Set<Long> nodeIds = rowMatches.stream()
                .filter(item -> ObjectUtil.isNull(item.error()))
                .map(item -> item.node().getId())
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (nodeIds.isEmpty()) {
            return new HashSet<>();
        }
        List<BAppropriationRequest> paymentList = contractNodePaymentService.lambdaQuery()
                .in(BAppropriationRequest::getContractNodeId, nodeIds)
                .eq(BAppropriationRequest::getSourceType, NodePaymentSourceEnum.MARKET)
                .eq(BAppropriationRequest::getConfirmStatus, NodePaymentConfirmStatusEnum.CONFIRMED)
                .eq(BAppropriationRequest::getDelFlag, DeleteFlagEnum.NORMAL)
                .list();
        return paymentList.stream()
                .map(item -> buildDuplicateKey(item.getContractNodeId(), item.getPaymentDate(), item.getAppropriationAmount(),
                        item.getPayeeUnit(), item.getAppropriationDescription()))
                .collect(Collectors.toCollection(HashSet::new));
    }

    /**
     * 构造重复入账判定键
     *
     * @param nodeId           合同节点ID
     * @param fundDate         收款日期
     * @param amount           收款金额
     * @param payerUnit        付款单位
     * @param fundDescription  收款描述
     * @return 判定键
     */
    private String buildDuplicateKey(Long nodeId, LocalDate fundDate, BigDecimal amount,
                                     String payerUnit, String fundDescription) {
        return nodeId
                + "|" + (ObjectUtil.isNull(fundDate) ? "" : fundDate)
                + "|" + (ObjectUtil.isNull(amount) ? "" : amount.stripTrailingZeros().toPlainString())
                + "|" + StrUtil.trimToEmpty(payerUnit)
                + "|" + StrUtil.trimToEmpty(fundDescription);
    }

    /**
     * 重复入账提示信息
     */
    private String buildDuplicateMessage(RContractsSubjectNodes node, ContractNodeFundImportRowVO row) {
        return "该笔" + (isPayment(row) ? "付款" : "收款") + "已存在（节点【" + node.getNodeName() + "】/" + row.getFundDate() + "/"
                + row.getAmount().stripTrailingZeros().toPlainString() + "万元），未重复入账";
    }

    /**
     * 失败行号：优先取前端回传的 Excel 行号，缺失时回退为提交序号
     *
     * @param row   导入行
     * @param index 提交序号（从 0 开始）
     * @return 行号
     */
    private Integer resolveRowNum(ContractNodeFundImportRowVO row, int index) {
        return ObjectUtil.isNotNull(row.getRowNum()) ? row.getRowNum() : index + 1;
    }

    /**
     * 单行校验与匹配
     *
     * @param row              导入行
     * @param matchMap         合同标的匹配结果
     * @param nodeMap          合同标的ID -> 节点列表
     * @param batchAccumulated 同节点本批次内已通过校验的金额累计（节点ID -> 金额），随校验通过逐行累加
     * @return 行匹配结果（error 为 null 表示校验通过）
     */
    private RowMatch resolveRow(ContractNodeFundImportRowVO row,
                                 Map<ContractSubjectMatcher.SubjectKey, ContractSubjectMatcher.SubjectMatch> matchMap,
                                 Map<Long, List<RContractsSubjectNodes>> nodeMap,
                                 Map<Long, BigDecimal> batchAccumulated) {
        String error = validateBasic(row);
        if (ObjectUtil.isNotNull(error)) {
            return RowMatch.fail(error);
        }
        ContractSubjectMatcher.SubjectMatch match = matchMap.get(
                new ContractSubjectMatcher.SubjectKey(row.getProjectName(), row.getContractName(), row.getSubjectContent()));
        if (ObjectUtil.isNull(match) || ObjectUtil.isNull(match.subject())) {
            return RowMatch.fail(ObjectUtil.isNull(match) ? "项目 / 合同 / 合同标的未匹配到" : match.error());
        }
        RContractsSubject subject = match.subject();
        BContracts contract = match.contract();
        row.setContractSubjectId(subject.getId());

        // 合同性质须与行类型匹配：收款行对应「项目收款合同」，付款行对应「项目付款合同」
        boolean payment = isPayment(row);
        ContractNatureEnum expected = payment ? ContractNatureEnum.EXPENDITURE : ContractNatureEnum.RECEIVABLE;
        if (ObjectUtil.isNull(contract) || !expected.equals(contract.getContractNature())) {
            return RowMatch.fail("类型=" + row.getFundType() + "时合同须为「"
                    + (payment ? "项目付款合同" : "项目收款合同") + "」，当前合同类型为："
                    + (ObjectUtil.isNull(contract) ? "未知" : contract.getContractNature()));
        }

        // 节点定位：同一标的下节点名称唯一
        List<RContractsSubjectNodes> nodes = nodeMap.getOrDefault(subject.getId(), List.of());
        List<RContractsSubjectNodes> matchedNodes = nodes.stream()
                .filter(node -> StrUtil.trim(node.getNodeName()).equals(StrUtil.trim(row.getNodeName())))
                .collect(Collectors.toList());
        if (matchedNodes.isEmpty()) {
            return RowMatch.fail("合同标的【" + row.getSubjectContent() + "】下不存在节点【" + row.getNodeName() + "】");
        }
        if (matchedNodes.size() > 1) {
            return RowMatch.fail("节点【" + row.getNodeName() + "】在合同标的【" + row.getSubjectContent()
                    + "】下匹配到多条，请先在系统中确认节点名称");
        }
        RContractsSubjectNodes node = matchedNodes.get(0);
        row.setContractNodeId(node.getId());

        // 项目已关闭时不允许登记收款实绩
        String projectError = checkProjectClosed(subject);
        if (ObjectUtil.isNotNull(projectError)) {
            return RowMatch.fail(projectError);
        }

        // 额度校验：累计收 / 付款（库中已有 + 本批次已通过校验的同节点行）不得超过节点含税金额
        BigDecimal nodeAmount = ObjectUtil.defaultIfNull(node.getTaxNodeAmount(), BigDecimal.ZERO);
        BigDecimal accumulated = payment
                ? contractNodePaymentService.sumNodePaymentAmount(node.getId())
                : contractNodeReceiptService.sumNodeReceiptAmount(node.getId());
        // 叠加本批次中同一节点此前已通过校验的行金额：
        // 若不加，批次内多行同节点时每行都只与「库中累计」比较，会各自通过校验，
        // 落库阶段后行触发额度异常将导致整批事务回滚（而非按行记失败）。
        accumulated = accumulated.add(batchAccumulated.getOrDefault(node.getId(), BigDecimal.ZERO));
        if (nodeAmount.compareTo(BigDecimal.ZERO) > 0
                && accumulated.add(row.getAmount()).compareTo(nodeAmount) > 0) {
            return RowMatch.fail("本次" + (payment ? "付款" : "收款") + "金额超出节点未"
                    + (payment ? "付款" : "收款") + "金额，当前节点剩余可"
                    + (payment ? "付款" : "收款") + "金额为："
                    + nodeAmount.subtract(accumulated).stripTrailingZeros().toPlainString() + " 万元");
        }
        // 校验通过：计入本批次同节点累计，供后续行额度校验使用
        batchAccumulated.merge(node.getId(), row.getAmount(), BigDecimal::add);
        return RowMatch.success(subject, contract, node);
    }

    /**
     * 行内格式与必填校验（不查库）
     */
    private String validateBasic(ContractNodeFundImportRowVO row) {
        if (StrUtil.isBlank(row.getFundType())) {
            return "类型不能为空";
        }
        if (!TYPE_RECEIPT.equals(row.getFundType()) && !TYPE_PAYMENT.equals(row.getFundType())) {
            return "类型只能为「" + TYPE_RECEIPT + "」或「" + TYPE_PAYMENT + "」";
        }
        if (StrUtil.isBlank(row.getProjectName())) {
            return "项目名称不能为空";
        }
        if (StrUtil.isBlank(row.getContractName())) {
            return "所属合同不能为空";
        }
        if (StrUtil.isBlank(row.getSubjectContent())) {
            return "合同标的不能为空";
        }
        if (StrUtil.isBlank(row.getNodeName())) {
            return "节点名称不能为空";
        }
        if (row.getAmount() == null) {
            return "金额（万元）不能为空或格式错误";
        }
        if (row.getAmount().compareTo(MIN_AMOUNT) < 0) {
            return "金额（万元）必须大于" + MIN_AMOUNT.toPlainString();
        }
        if (row.getFundDate() == null) {
            return "收/付款日期不能为空或格式无法识别";
        }
        if (StrUtil.isBlank(row.getPayerUnit())) {
            return isPayment(row) ? "收款单位不能为空" : "付款单位不能为空";
        }
        if (row.getPayerUnit().length() > MAX_PAYER_UNIT_LENGTH) {
            return "付款单位长度不能超过" + MAX_PAYER_UNIT_LENGTH + "字符";
        }
        if (ObjectUtil.isNotNull(row.getFundDescription())
                && row.getFundDescription().length() > MAX_DESCRIPTION_LENGTH) {
            return "收/付款描述长度不能超过" + MAX_DESCRIPTION_LENGTH + "字符";
        }
        // 付款行需发票类型（数据库非空约束）
        if (isPayment(row) && StrUtil.isBlank(row.getInvoiceType())) {
            return "发票类型不能为空";
        }
        return null;
    }

    /**
     * 是否付款行
     *
     * @param row 导入行
     * @return true-付款行
     */
    private boolean isPayment(ContractNodeFundImportRowVO row) {
        return TYPE_PAYMENT.equals(row.getFundType());
    }

    /**
     * 校验所属项目是否已关闭
     */
    private String checkProjectClosed(RContractsSubject subject) {
        if (ObjectUtil.isNull(subject) || ObjectUtil.isNull(subject.getProjectId())) {
            return null;
        }
        BProjects project = projectsService.getById(subject.getProjectId());
        if (ObjectUtil.isNull(project)) {
            return "所属项目不存在";
        }
        if (ProjectStatusEnum.CLOSED.equals(project.getProjectStatus())) {
            return "所属项目已关闭，不支持登记收付款实绩";
        }
        return null;
    }

    /**
     * 加载匹配到的合同标的下的节点（按合同标的ID分组）
     */
    private Map<Long, List<RContractsSubjectNodes>> loadNodes(
            Collection<ContractSubjectMatcher.SubjectMatch> matches) {
        Map<Long, List<RContractsSubjectNodes>> nodeMap = new HashMap<>();
        Set<Long> subjectIds = matches.stream()
                .map(ContractSubjectMatcher.SubjectMatch::subject)
                .filter(Objects::nonNull)
                .map(RContractsSubject::getId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (subjectIds.isEmpty()) {
            return nodeMap;
        }
        List<RContractsSubjectNodes> nodes = contractsSubjectNodesService.lambdaQuery()
                .eq(RContractsSubjectNodes::getDelFlag, DeleteFlagEnum.NORMAL)
                .in(RContractsSubjectNodes::getContractSubjectId, subjectIds)
                .list();
        for (RContractsSubjectNodes node : nodes) {
            nodeMap.computeIfAbsent(node.getContractSubjectId(), k -> new ArrayList<>()).add(node);
        }
        return nodeMap;
    }

    /**
     * 行匹配结果
     *
     * @param subject 匹配到的合同标的
     * @param contract 匹配到的合同
     * @param node    匹配到的合同节点
     * @param error   错误信息（校验通过为 null）
     */
    private record RowMatch(RContractsSubject subject, BContracts contract, RContractsSubjectNodes node, String error) {

        static RowMatch success(RContractsSubject subject, BContracts contract, RContractsSubjectNodes node) {
            return new RowMatch(subject, contract, node, null);
        }

        static RowMatch fail(String error) {
            return new RowMatch(null, null, null, error);
        }
    }

}
