package com.sf.biz.service;

import com.sf.biz.model.vo.contract.ContractImportRowVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 合同导入服务
 *
 * @author Wh
 * @since 2026-11-20
 */
public interface IContractImportService {

    /**
     * 解析合同导入模板，返回逐行数据（不落库）
     *
     * @param file 导入文件
     * @return 按行解析结果
     */
    List<ContractImportRowVO> parse(MultipartFile file);

}
