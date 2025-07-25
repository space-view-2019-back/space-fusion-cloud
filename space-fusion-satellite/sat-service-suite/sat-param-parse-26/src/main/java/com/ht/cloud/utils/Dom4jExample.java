package com.ht.cloud.utils;

import org.dom4j.Document;
import org.dom4j.DocumentHelper;
import org.dom4j.Element;
import org.dom4j.io.OutputFormat;
import org.dom4j.io.XMLWriter;

import java.io.FileWriter;

public class Dom4jExample {
    public static void main(String[] args) throws Exception {

        // 创建Document对象
        Document document = DocumentHelper.createDocument();

        // 创建根节点
        Element root = document.addElement("root");

        // 添加子元素
        Element child1 = root.addElement("child").addAttribute("name", "child1");
        Element child2 = root.addElement("child").addAttribute("name", "child2");

        // 添加属性
        child1.addAttribute("ZZZZ", "10");
        child2.addAttribute("age", "20");

        // 添加文本内容
        child1.addText("This is child 1");
        child2.addText("This is child 2");

        // 创建输出格式化器
        OutputFormat format = OutputFormat.createPrettyPrint();
        format.setEncoding("UTF-8");

        // 创建XML写入器
        XMLWriter writer = new XMLWriter(new FileWriter("E:\\test_data\\output.xml"), format);

        // 写出XML文档
        writer.write(document);
        writer.close();

        System.out.println("XML文档生成成功！");
    }
}

