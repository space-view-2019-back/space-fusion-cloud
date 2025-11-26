package com.sf.suite;

import com.sf.suite.service.FileReplaceGUI;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.JdbcTemplateAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.XADataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.jms.JndiConnectionFactoryAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.scheduling.annotation.EnableScheduling;

import javax.swing.*;


@EnableScheduling
@SpringBootApplication(
        exclude = {
                DataSourceAutoConfiguration.class,
                DataSourceTransactionManagerAutoConfiguration.class,
                HibernateJpaAutoConfiguration.class,
                JdbcTemplateAutoConfiguration.class,
                JndiConnectionFactoryAutoConfiguration.class,
                XADataSourceAutoConfiguration.class,
                // 添加这个关键的排除
                DataSourceTransactionManagerAutoConfiguration.class
        }
)
public class SuiteFileReplaceApplication implements CommandLineRunner {
    public static void main(String[] args) {
        // 创建 SpringApplication 实例
        SpringApplication app = new SpringApplication(SuiteFileReplaceApplication.class);
        // 禁用 headless 模式，允许创建图形界面
        app.setHeadless(false);
        // 运行应用
        app.run(args);
    }


    @Override
    public void run(String... args) throws Exception {
        // 设置系统外观
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // 忽略外观设置失败
        }
        // 在 Swing 事件调度线程中启动 GUI
        SwingUtilities.invokeLater(() -> {
            FileReplaceGUI gui = new FileReplaceGUI();
            gui.setVisible(true);
        });
    }
}


