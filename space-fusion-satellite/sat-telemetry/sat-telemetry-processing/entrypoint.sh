#!/bin/bash
# 启动 Java 应用的函数
start_java() {
    echo "[$(date)] Starting Java application..."
    echo "Check libtaos:" && ls -l /usr/lib/libtaos* 2>/dev/null || ls -l /usr/local/lib/libtaos* 2>/dev/null
    # 日志写入文件
    java $JAVA_OPTS org.springframework.boot.loader.launch.JarLauncher >> /sat-telemetry-processing/app.log 2>&1 &
    JAVA_PID=$!
    echo $JAVA_PID > /sat-telemetry-processing/java.pid
    echo "[$(date)] Java application started with PID: $JAVA_PID"
}

# 停止 Java 应用的函数
stop_java() {
    if [ -f /sat-telemetry-processing/java.pid ]; then
        OLD_PID=$(cat /sat-telemetry-processing/java.pid)
        if [ -n "$OLD_PID" ] && kill -0 $OLD_PID 2>/dev/null; then
            echo "[$(date)] Stopping Java application (PID: $OLD_PID)..."
            kill $OLD_PID 2>/dev/null
            wait $OLD_PID 2>/dev/null
            echo "[$(date)] Java application stopped."
        fi
    fi
}

# 捕获退出信号，优雅关闭
trap stop_java SIGTERM SIGINT

# 创建定时任务：每天早上9点35重启
mkdir -p /var/spool/cron/crontabs
echo "35 9 * * * /sat-telemetry-processing/restart.sh >> /sat-telemetry-processing/cron.log 2>&1" > /var/spool/cron/crontabs/root
chmod 600 /var/spool/cron/crontabs/root

# 启动 cron 服务
crond -b -l 8
echo "[$(date)] Cron service started."

# 预创建日志文件，避免 tail -f 因文件不存在而报错
touch /sat-telemetry-processing/app.log /sat-telemetry-processing/cron.log

# 首次启动 Java 应用
start_java

# 用 tail -f 把日志文件输出到 stdout (Docker 控制台)
tail -f /sat-telemetry-processing/app.log /sat-telemetry-processing/cron.log
