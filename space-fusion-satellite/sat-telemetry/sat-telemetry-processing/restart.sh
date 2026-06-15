#!/bin/bash
# 显式设置环境变量 (cron 环境不会继承容器 ENV)
export JAVA_OPTS="-Djava.security.egd=file:/dev/./urandom -Dfile.encoding=utf-8 -XX:+UseZGC -XX:+ExitOnOutOfMemoryError -Dspring.profiles.active=prod"
export LD_LIBRARY_PATH=/usr/lib:/usr/local/lib:$LD_LIBRARY_PATH

PID_FILE=/sat-telemetry-processing/java.pid

echo "[$(date)] Cron triggered: Restarting Java application..."

# 通过 PID 文件杀掉当前 Java 进程
if [ -f "$PID_FILE" ]; then
    OLD_PID=$(cat "$PID_FILE")
    if [ -n "$OLD_PID" ] && kill -0 $OLD_PID 2>/dev/null; then
        echo "[$(date)] Found Java process PID: $OLD_PID, killing..."
        kill $OLD_PID 2>/dev/null
        sleep 3
        kill -9 $OLD_PID 2>/dev/null || true
    fi
fi

# 重新启动 Java 应用，日志写入文件（由 entrypoint.sh 的 tail -f 输出到控制台）
cd /sat-telemetry-processing
nohup java $JAVA_OPTS org.springframework.boot.loader.launch.JarLauncher >> /sat-telemetry-processing/app.log 2>&1 &
NEW_PID=$!
echo $NEW_PID > "$PID_FILE"
echo "[$(date)] Java application restarted with PID: $NEW_PID"
