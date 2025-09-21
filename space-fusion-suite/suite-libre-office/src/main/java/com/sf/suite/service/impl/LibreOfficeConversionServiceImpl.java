package com.sf.suite.service.impl;

import com.sf.core.utils.FileUtil;
import com.sf.suite.service.LibreOfficeConversionService;
import lombok.extern.slf4j.Slf4j;
import org.jodconverter.core.DocumentConverter;
import org.jodconverter.core.office.OfficeException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;

@Slf4j
@Service
public class LibreOfficeConversionServiceImpl implements LibreOfficeConversionService {

    @Autowired
    private DocumentConverter converter;

    @Override
    public File convertPdfFile(File source) {
        String pdf = "pdf";
        try {
            String suffix = FileUtil.getSuffix(source);
            if (suffix.equals(pdf)) {
                return source;
            }
            File target = new File(source.getParent(), FileUtil.getPrefix(source) + "." + pdf);
            log.info("{} 【开始】文件转换 {}", source.getAbsolutePath(), target.getAbsolutePath());
            converter.convert(source)
                    .to(target)
                    .execute();
            log.info("{} 文件转换 【完毕】{}", source.getAbsolutePath(), target.getAbsolutePath());
            return target;
        } catch (OfficeException e) {
            log.error("转换异常", e);
        }
        return null;
    }
}
