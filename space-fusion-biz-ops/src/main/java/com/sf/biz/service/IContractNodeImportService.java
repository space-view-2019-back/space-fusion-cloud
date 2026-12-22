package com.sf.biz.service;

import com.sf.biz.model.dto.contract.ContractNodeBatchSaveDTO;
import com.sf.biz.model.vo.contract.ContractNodeImportRowVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 合同节点导入服务
 * <p>
 * 两段式：先解析 Excel（不落库，逐行匹配库中已有的项目 / 合同 / 合同标的），
 * 前端确认后再批量保存。
 * </p>
 *
 * @author Wh
 * @since 2026-12-21
 */
public interface IContractNodeImportService {

    /**
     * 解析合同节点导入模板，返回逐行数据（不落库）
     *
     * @param file 导入文件
     * @return 按行解析结果，含匹配到的合同标的ID与行错误信息
     */
    List<ContractNodeImportRowVO> parse(MultipartFile file);

    /**
     * 批量保存合同节点（仅新增）
     *
     * @param nodeList      节点列表，字段与合同节点保存一致
     * @param currentUserId 操作人
     * @return 是否全部保存成功
     */
    Boolean batchSave(List<ContractNodeBatchSaveDTO> nodeList, Long currentUserId);

}
