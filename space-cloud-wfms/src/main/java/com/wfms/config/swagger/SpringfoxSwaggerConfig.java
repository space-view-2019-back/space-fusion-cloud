/*
package com.wfms.config.swagger;

import com.google.common.base.Predicates;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import springfox.documentation.builders.ApiInfoBuilder;
import springfox.documentation.builders.PathSelectors;
import springfox.documentation.service.ApiInfo;
import springfox.documentation.service.Contact;
import springfox.documentation.spi.DocumentationType;
import springfox.documentation.spring.web.plugins.Docket;
import springfox.documentation.swagger2.annotations.EnableSwagger2;

//该类依赖了google的guava组件和springfox.documentation组件
@Configuration
@EnableSwagger2
@Profile("dev")
@ComponentScan(basePackages = "com.wfms.controller")
public class SpringfoxSwaggerConfig {

    @Value("${spring.application.name}")
    private String serverName;

    //组织Docket对象，翻译过来就是摘要的意思，它是生成API文档的核心对象，里面配置一些必要的信息
    @Bean
    public Docket swaggerSpringMvcPlugin() {
        //指定规范，这里是SWAGGER_2
        return new Docket(DocumentationType.SWAGGER_2)
                //设定Api文档头信息，这个信息会展示在文档UI的头部位置
                .apiInfo(swaggerDemoApiInfo())
                .select()
                .paths(Predicates.not(PathSelectors.regex("/error.*")))//错误路径不监控
                .build();
    }

    */
/**
     * 自定义API文档基本信息实体
     *
     * @return
     *//*

    private ApiInfo swaggerDemoApiInfo() {
        //构建联系实体，在UI界面会显示
        Contact contact = new Contact(serverName + " API文档", "qxsj", "qxsj");
        return new ApiInfoBuilder()
                .contact(contact)
                //文档标题
                .title(serverName + " API文档")
                //文档描述
                .description("Wfms  API: " + serverName)
                //文档版本
                .version("1.0.0")
                .build();
    }
}*/
