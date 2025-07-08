package com.ht.cloud.service.impl;

import com.ht.cloud.service.LibreOfficeConversionService;
import lombok.extern.slf4j.Slf4j;
import org.jodconverter.core.DocumentConverter;
import org.jodconverter.core.office.OfficeException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
public class LibreOfficeConversionServiceImpl implements LibreOfficeConversionService {

    @Autowired
    private DocumentConverter converter;

    @Override
    public void convertPdfFile(File source, File target){
        try {

            log.info("{} 【开始】文件转换 {}",source.getAbsolutePath(),target.getAbsolutePath());

            // 2. 创建一个 Map 来存储转换属性
            final Map<String, Object> properties = new HashMap<>();

            // 3. 告诉 JODConverter 我们要使用 PDF 导出过滤器
            properties.put("FilterName", "writer_pdf_Export");

            // 4. 创建一个子 Map 来设置详细的过滤器数据
            final Map<String, Object> filterData = new HashMap<>();

            // 5. 这是关键！禁用索引（包括目录）的更新
            // The key step! Disable the update of indexes (including TOC).
            filterData.put("UpdateIndexes", false);

            // 您也可以选择性地禁用其他更新，例如链接更新
            // You can also optionally disable other updates, e.g., link updates.
            filterData.put("UpdateLinks", false);

            // 6. 将过滤器数据 Map 添加到主属性 Map 中
            properties.put("FilterData", filterData);

            // 7. 执行转换，并通过 storeProperties 应用我们设置的属性
            //    !!!!!!!!!! 关键改动在这里 !!!!!!!!!!!
            converter.convert(source)
                    .to(target)
                    .execute();
        } catch (OfficeException e) {
            throw new RuntimeException(e);
        }
        log.info("{} 文件转换 【完毕】{}",source.getAbsolutePath(),target.getAbsolutePath());
    }
}
