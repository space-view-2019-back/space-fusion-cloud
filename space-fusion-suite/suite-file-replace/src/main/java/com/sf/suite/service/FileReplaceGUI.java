package com.sf.suite.service;

import com.sf.suite.config.ReplaceConfig;
import com.sf.suite.handle.SystemWideReplacer;
import lombok.extern.slf4j.Slf4j;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.*;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

/**
 * 文件替换和恢复的图形界面工具
 */
@Slf4j
public class FileReplaceGUI extends JFrame {

    private JTextArea consoleArea;
    private JButton scanButton;
    private JButton restoreButton;
    private JScrollPane scrollPane;

    public FileReplaceGUI() {
        initComponents();
        redirectSystemOut();
    }

    /**
     * 初始化界面组件
     */
    private void initComponents() {
        setTitle("文件替换与恢复工具");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 520);
        setLocationRelativeTo(null);

        // 主面板
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

        // 顶部按钮面板
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));

        // 按钮1：全盘扫描
        scanButton = new JButton("全盘扫描");
        scanButton.setFont(new Font("Microsoft YaHei", Font.PLAIN, 14));
        scanButton.setPreferredSize(new Dimension(120, 35));
        scanButton.addActionListener(e -> performScan());

        // 按钮2：文件恢复
        restoreButton = new JButton("文件恢复");
        restoreButton.setFont(new Font("Microsoft YaHei", Font.PLAIN, 14));
        restoreButton.setPreferredSize(new Dimension(120, 35));
        restoreButton.addActionListener(e -> performRestore());

        // 清空控制台按钮
        JButton clearButton = new JButton("清空控制台");
        clearButton.setFont(new Font("Microsoft YaHei", Font.PLAIN, 14));
        clearButton.setPreferredSize(new Dimension(120, 35));
        clearButton.addActionListener(e -> consoleArea.setText(""));

        buttonPanel.add(scanButton);
        buttonPanel.add(restoreButton);
        buttonPanel.add(clearButton);

        // 控制台输出区域
        consoleArea = new JTextArea();
        consoleArea.setEditable(false);
        consoleArea.setEnabled(false);
        consoleArea.setFont(new Font("Consolas", Font.PLAIN, 12));
        consoleArea.setLineWrap(true);
        consoleArea.setWrapStyleWord(true);

        scrollPane = new JScrollPane(consoleArea);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);

        // 添加组件到主面板
        mainPanel.add(buttonPanel, BorderLayout.NORTH);
        mainPanel.add(scrollPane, BorderLayout.CENTER);

        setContentPane(mainPanel);
    }

    /**
     * 重定向System.out到GUI控制台
     * 修复中文乱码，强制UTF-8编码
     */
    /**
     * 重定向System.out到GUI控制台
     */
    private void redirectSystemOut() {
        PrintStream printStream = new PrintStream(new OutputStream() {
            @Override
            public void write(int b) throws IOException {
                appendToConsole(String.valueOf((char) b));
            }

            @Override
            public void write(byte[] b, int off, int len) throws IOException {
                appendToConsole(new String(b, off, len));
            }
        });
        System.setOut(printStream);
        System.setErr(printStream);
    }

    /**
     * 追加文本到控制台
     */
    private void appendToConsole(String text) {
        consoleArea.setText(text);
    }
    /**
     * 执行全盘扫描
     */
    private void performScan() {
        // 禁用按钮防止重复点击
        scanButton.setEnabled(false);
        restoreButton.setEnabled(false);

        // 在新线程中执行，避免阻塞UI
        new Thread(() -> {
            try {
                System.out.println("==================== 开始全盘扫描 ====================");
                System.out.println("初始化配置...");

                ReplaceConfig config = new ReplaceConfig(false);
                SystemWideReplacer replacer = new SystemWideReplacer(config);

                System.out.println("开始执行扫描替换...");
                replacer.executeReplace();

                System.out.println("==================== 扫描完成 ====================");
                System.out.println("日志文件: " + config.getLogFile());

                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(
                            this,
                            "全盘扫描完成！\n详细日志已保存到: " + config.getLogFile(),
                            "扫描完成",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                });

            } catch (Exception ex) {
                log.error("扫描过程中发生错误", ex);
                System.err.println("错误: " + ex.getMessage());
                ex.printStackTrace();

                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(
                            this,
                            "扫描过程中发生错误: " + ex.getMessage(),
                            "错误",
                            JOptionPane.ERROR_MESSAGE
                    );
                });
            } finally {
                // 重新启用按钮
                SwingUtilities.invokeLater(() -> {
                    scanButton.setEnabled(true);
                    restoreButton.setEnabled(true);
                });
            }
        }).start();
    }

    /**
     * 执行文件恢复
     */
    private void performRestore() {
        try {
            // 获取当前目录下所有包含replacement_log的txt文件
            List<Path> logFiles = findReplacementLogFiles();

            if (logFiles.isEmpty()) {
                JOptionPane.showMessageDialog(
                        this,
                        "当前目录下未找到包含'replacement_log'的日志文件",
                        "提示",
                        JOptionPane.WARNING_MESSAGE
                );
                return;
            }

            // 显示文件选择对话框
            String[] fileNames = logFiles.stream()
                    .map(path -> path.getFileName().toString())
                    .toArray(String[]::new);

            String selectedFile = (String) JOptionPane.showInputDialog(
                    this,
                    "请选择要恢复的日志文件:",
                    "选择日志文件",
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    fileNames,
                    fileNames[0]
            );

            if (selectedFile == null) {
                return; // 用户取消
            }

            // 找到选中文件的完整路径
            Path selectedPath = logFiles.stream()
                    .filter(path -> path.getFileName().toString().equals(selectedFile))
                    .findFirst()
                    .orElse(null);

            if (selectedPath == null) {
                return;
            }

            // 禁用按钮
            scanButton.setEnabled(false);
            restoreButton.setEnabled(false);


            int version;
            if( selectedFile.contains("_恢复V2")){
                version = 3;
            } else if( selectedFile.contains("_恢复V3")){
                version = 1;
            } else {
                version = 2;
            }


            // 在新线程中执行恢复
            Path finalPath = selectedPath;
            new Thread(() -> {
                try {
                    System.out.println("==================== ExecuteRollback Start ====================");
                    System.out.println("Select File: " + finalPath.toString());

                    ReplaceConfig config = new ReplaceConfig(true,version);
                    SystemWideReplacer replacer = new SystemWideReplacer(config);

                    System.out.println("Call ExecuteRollback Service");
                    replacer.executeRollback(finalPath.toString());


                    SwingUtilities.invokeLater(() -> {
                        JOptionPane.showMessageDialog(
                                this,
                                "文件恢复完成！",
                                "恢复完成",
                                JOptionPane.INFORMATION_MESSAGE
                        );
                    });

                } catch (Exception ex) {
                    log.error("恢复过程中发生错误", ex);
                    System.err.println("错误: " + ex.getMessage());
                    ex.printStackTrace();

                    SwingUtilities.invokeLater(() -> {
                        JOptionPane.showMessageDialog(
                                this,
                                "恢复过程中发生错误: " + ex.getMessage(),
                                "错误",
                                JOptionPane.ERROR_MESSAGE
                        );
                    });
                } finally {
                    // 重新启用按钮
                    SwingUtilities.invokeLater(() -> {
                        scanButton.setEnabled(true);
                        restoreButton.setEnabled(true);
                    });
                }
            }).start();

        } catch (Exception ex) {
            log.error("查找日志文件时发生错误", ex);
            JOptionPane.showMessageDialog(
                    this,
                    "查找日志文件时发生错误: " + ex.getMessage(),
                    "错误",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    /**
     * 查找当前目录下所有包含replacement_log的txt文件
     */
    private List<Path> findReplacementLogFiles() throws IOException {
        Path currentDir = Paths.get(System.getProperty("user.dir"));
        List<Path> logFiles = new ArrayList<>();

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(currentDir, "*.txt")) {
            for (Path entry : stream) {
                String fileName = entry.getFileName().toString().toLowerCase();
                if (fileName.contains("replacement_log")) {
                    logFiles.add(entry);
                    System.out.println("找到日志文件: " + entry.getFileName());
                }
            }
        }

        // 按修改时间排序，最新的在前
        logFiles.sort((p1, p2) -> {
            try {
                return Files.getLastModifiedTime(p2).compareTo(Files.getLastModifiedTime(p1));
            } catch (IOException e) {
                return 0;
            }
        });

        return logFiles;
    }

    /**
     * 主方法 - 启动GUI
     */
    public static void main(String[] args) {
        System.setProperty("file.encoding", "UTF-8");
        // 设置系统外观
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            log.warn("无法设置系统外观", e);
        }

        // 在事件调度线程中创建和显示GUI
        SwingUtilities.invokeLater(() -> {
            FileReplaceGUI gui = new FileReplaceGUI();
            gui.setVisible(true);
        });
    }
}