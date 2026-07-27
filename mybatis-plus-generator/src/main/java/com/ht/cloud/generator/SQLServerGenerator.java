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
            .Builder("jdbc:sqlserver://10.67.237.4:5533;databaseName=HT2GLOBAL;encrypt=true;trustServerCertificate=true", "sa", "pass@word1");

//    private static final DataSourceConfig.Builder DATA_SOURCE_CONFIG = new DataSourceConfig
//            .Builder("jdbc:sqlserver://192.168.10.136:1433;databaseName=YW_1_A_T", "sa", "pass@word1");

    /**
     * 模块名
     */
    private final static String OUTPUT_MODULE_NAME = "sat-ait-handle";

    private final static String SYSTEM_MODEL = "space-fusion-satellite";


    /**
     *
     */
    /**
     * 包名
     */
    private final static String PACKAGE_PATH = "com.ht.cloud";
    /**
     * 数据库表名
     */
    private final static String TABLE_NAME = "B_CODEC";

    public static void main(String[] args) {
        /* 设置输出路径 */
        final String projectBasePath = System.getProperty("user.dir");
        final String javaSourcePath = MessageFormat.format("{0}/{1}/{2}/src/main/java", projectBasePath, SYSTEM_MODEL, OUTPUT_MODULE_NAME);
        final String resourcesPath = MessageFormat.format("{0}/{1}/{2}/src/main/resources", projectBasePath, SYSTEM_MODEL, OUTPUT_MODULE_NAME);
        final String entityPath = MessageFormat.format("{0}/{1}/{2}/src/main/java/com/ht/cloud/model/entity", projectBasePath, SYSTEM_MODEL, OUTPUT_MODULE_NAME);
        log.info("生成文件的路径为：{}", javaSourcePath);

        FastAutoGenerator.create(DATA_SOURCE_CONFIG)
                // 设置全局配置
                .globalConfig(builder -> {
                    builder.author("wh") // 设置作者
                            .disableOpenDir() // 关闭打开输出目录
                            .outputDir(javaSourcePath); // 指定输出目录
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
                                put(OutputFile.xml, MessageFormat.format("{0}/mapper", javaSourcePath));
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
