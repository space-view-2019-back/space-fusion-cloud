package com.ht.cloud.template;

import com.baomidou.mybatisplus.generator.engine.FreemarkerTemplateEngine;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.util.Map;

/**
 * @program: sat-manager-cloud
 * @description: 基于FreemarkerTemplateEngine进行增强
 * @author: JiachengLai
 * @create: 2023-10-08
 **/
@Slf4j
public class EnhanceFreemarkerTemplateEngine extends FreemarkerTemplateEngine {
    @Override
    public void writer(Map<String, Object> objectMap, String templatePath, File outputFile) throws Exception {
        super.writer(objectMap, templatePath, outputFile);
        // 打印文件生成日志
        log.info("基于模板:[{}]生成文件[{}]", templatePath, outputFile);
    }
}
