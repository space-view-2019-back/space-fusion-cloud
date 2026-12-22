package com.sf.biz.service;

import com.sf.biz.model.vo.contract.ContractNodeFundImportResultVO;
import com.sf.biz.model.vo.contract.ContractNodeFundImportRowVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 合同节点收付款实绩导入服务
 *
 * @author Wh
 * @since 2026-12-21
 */
public interface IContractNodeFundImportService {

    /**
     * 解析收付款实绩导入模板，返回逐行数据（不落库）
     *
     * @param file 收付款实绩导入模板
     * @return 逐行解析结果（含匹配到的合同标的ID、合同节点ID与行错误信息）
     */
    List<ContractNodeFundImportRowVO> parse(MultipartFile file);

    /**
     * 批量保存收付款实绩（仅收款）
     * <p>
     * 逐行校验，校验不通过的行跳过并计入失败明细，不阻断其余行落库；
     * 收款行落「节点收款单」（市场部直接登记来源，登记即已确认），并自动回写节点。
     * </p>
     *
     * @param rows          导入行数组（结构与解析返回的元素一致）
     * @param currentUserId 当前操作人
     * @return 导入结果（成功数、失败数与失败明细）
     */
    ContractNodeFundImportResultVO batchSave(List<ContractNodeFundImportRowVO> rows, Long currentUserId);

}
