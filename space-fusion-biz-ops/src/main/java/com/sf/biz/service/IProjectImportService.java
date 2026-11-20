package com.sf.biz.service;

import com.sf.biz.model.vo.project.ProjectImportRowVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 项目导入服务
 *
 * @author Wh
 * @since 2026-11-20
 */
public interface IProjectImportService {

    /**
     * 解析项目导入模板，返回逐行数据（不落库）
     *
     * @param file 导入文件
     * @return 按行解析结果
     */
    List<ProjectImportRowVO> parse(MultipartFile file);

}
