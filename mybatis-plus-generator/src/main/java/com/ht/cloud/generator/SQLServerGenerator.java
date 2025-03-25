package com.ht.cloud.generator;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.generator.FastAutoGenerator;
import com.baomidou.mybatisplus.generator.config.DataSourceConfig;
import com.baomidou.mybatisplus.generator.config.OutputFile;
import com.baomidou.mybatisplus.generator.config.TemplateType;
import com.baomidou.mybatisplus.generator.config.rules.NamingStrategy;
import com.ht.cloud.template.EnhanceFreemarkerTemplateEngine;
import lombok.extern.slf4j.Slf4j;

import java.text.MessageFormat;
import java.util.HashMap;

/**
 * @program: sat-manager-cloud
 * @description: SQLServer 代码生成
 * @author: JiachengLai
 * @create: 2023-10-07
 **/
@Slf4j
public class SQLServerGenerator {
    /**
     * 数据源配置
     */
    private static final DataSourceConfig.Builder DATA_SOURCE_CONFIG = new DataSourceConfig
            .Builder("jdbc:sqlserver://192.168.10.136:1433;databaseName=YW_1_A_T", "sa", "pass@word1");
    /**
     * 模块名
     */
    private final static String OUTPUT_MODULE_NAME = "sat-telemetry";
    /**
     * 包名
     */
    private final static String PACKAGE_PATH = "com.ht.cloud";
    /**
     * 数据库表名
     */
    private final static String TABLE_NAME = "b_data_transmission_task";

    public static void main(String[] args) {
        /* 设置输出路径 */
        final String projectPath = System.getProperty("user.dir");
        final String srcJavaPath = MessageFormat.format("{0}/{1}/src/main/java", projectPath, OUTPUT_MODULE_NAME);
        final String srcResourcesPath = MessageFormat.format("{0}/{1}/src/main/resources", projectPath, OUTPUT_MODULE_NAME);
        log.info("生成文件的路径为：{}", srcJavaPath);

        FastAutoGenerator.create(DATA_SOURCE_CONFIG)
                // 设置全局配置
                .globalConfig(builder -> {
                    builder.author("JiaChengLai") // 设置作者
                            .disableOpenDir() // 关闭打开输出目录
                            .outputDir(srcJavaPath); // 指定输出目录
                })
                // 数据库配置
                .dataSourceConfig(builder -> builder.typeConvertHandler((globalConfig, typeRegistry, metaInfo) -> {
                    // 这里可以做自定义类型转换
                    return typeRegistry.getColumnType(metaInfo);
                }))
                // 包配置
                .packageConfig(builder -> {
                    builder.parent(PACKAGE_PATH) // 设置父包名
                            .entity("model.entity") // 设置entity包名
                            .mapper("dao.mapper") // 设置mapper包名
                            .pathInfo(new HashMap<>() {{
                                put(OutputFile.xml, MessageFormat.format("{0}/mapper", srcResourcesPath));
                            }}); // 设置mapperXml生成路径
                })
                // 策略配置
                .strategyConfig(builder -> {
                    builder.addInclude(TABLE_NAME) // 设置需要生成的表名
                            .entityBuilder() // 开始进行Entity策略配置
                            .idType(IdType.ASSIGN_ID) // ID默认使用雪花算法
                            .enableLombok() // 开启lombok模型
                            .naming(NamingStrategy.underline_to_camel) // 数据表下划线转驼峰命名
                            .columnNaming(NamingStrategy.underline_to_camel) // 数据表字段下划线转驼峰命名
                            .build();
                })
                // 模板配置
                .templateConfig(config -> {
                    config.disable(TemplateType.CONTROLLER); // 禁止生成controller
                })
                .templateEngine(new EnhanceFreemarkerTemplateEngine()) // 使用Freemarker引擎模板，默认的是Velocity引擎模板
                .execute();
    }
}
