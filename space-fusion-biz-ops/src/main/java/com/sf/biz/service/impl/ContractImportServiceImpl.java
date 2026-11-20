package com.sf.biz.service.impl;

import cn.hutool.core.io.FileUtil;
import com.sf.biz.model.vo.contract.ContractImportRowVO;
import com.sf.biz.service.IContractImportService;
import com.sf.biz.util.ContractExcelParser;
import com.sf.core.exception.InvalidParamException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.List;
import java.util.Locale;

/**
 * 合同导入服务实现
 * <p>只做 Excel 解析与格式转换，不写库、不做必填校验；
 * 数据返回前端填充合同草稿后走创建接口。</p>
 *
 * @author Wh
 * @since 2026-11-20
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContractImportServiceImpl implements IContractImportService {

    private static final List<String> ACCESS_IMPORT_SUFFIX = List.of("xls", "xlsx");

    private final ContractExcelParser contractExcelParser;

    @Override
    public List<ContractImportRowVO> parse(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidParamException("请上传导入文件");
        }
        String suffix = FileUtil.getSuffix(file.getOriginalFilename());
        if (suffix == null || !ACCESS_IMPORT_SUFFIX.contains(suffix.toLowerCase(Locale.ROOT))) {
            throw new InvalidParamException("仅支持 xls、xlsx 格式的导入文件");
        }
        try (InputStream inputStream = file.getInputStream()) {
            List<ContractImportRowVO> rows = contractExcelParser.parse(inputStream);
            if (rows.isEmpty()) {
                throw new InvalidParamException("未读取到有效数据，请确认模板与填写内容");
            }
            log.info("合同导入解析完成，文件：{}，有效行数：{}", file.getOriginalFilename(), rows.size());
            return rows;
        } catch (InvalidParamException e) {
            throw e;
        } catch (Exception e) {
            log.error("合同导入解析失败，文件：{}", file.getOriginalFilename(), e);
            throw new InvalidParamException("Excel 解析失败：" + e.getMessage());
        }
    }

}
