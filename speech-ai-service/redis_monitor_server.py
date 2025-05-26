from pathlib import Path
import time
from audio_file_processor import process_audio_separation
from utils import get_hotwords
import json
import threading
import redis

redis_client = redis.Redis(host='127.0.0.1', port=6379,password='qxsjcloud', decode_responses=True)
TOPIC_OFFICE_AUDIO_HANDLE = "OFFICE_AUDIO_HANDLE"
TOPIC_OFFICE_AUDIO_HANDLE_RESULT = "TOPIC_OFFICE_AUDIO_HANDLE_RESULT"
STR_SMC_OA_OFFICE_AUDIO_HANDLE_QUEUE = "SMC:OA:OFFICE_AUDIO_HANDLE_QUEUE:"

# 初始化热词
get_hotwords()

# Redis 订阅处理器
def handle_file_message(message):
    path_message = message.strip('"')  # 去除前后的双引号
    print(f"[处理消息] 收到订阅消息：{path_message}")

    file_path = Path(path_message)
    # 设置输出目录（使用文件所在目录）
    output_dir_path = file_path.parent
    # 记录开始时间
    start_time = time.time()

    # 执行音频处理
    process_audio_separation(file_path, output_dir_path)
    # 计算处理时间
    end_time = time.time()
    print(f"[处理完成] 耗时：{end_time - start_time} S")

    stem_name = str( file_path.stem )

    #把解析路径放如redis
    handle_path = str( '"[\\"'+stem_name+'_transcript.txt\\",\\"'+stem_name+'_ai_optimized.txt\\"]"')

    print(f"推送解析后的文件：{handle_path} ")
    redis_client.set(STR_SMC_OA_OFFICE_AUDIO_HANDLE_QUEUE+path_message,handle_path)
    # 发布消息
    redis_client.publish(TOPIC_OFFICE_AUDIO_HANDLE_RESULT, path_message)

    # jsonify({
    #     'code': 200,
    #     'message': '处理成功',
    #     'data': {
    #         'file_path': str(file_path),
    #         'output_dir': str(output_dir_path),
    #         'processing_time': f"{seconds}秒{milliseconds}毫秒"
    #     }
    # })
    # 可在这里执行数据库操作、调用接口等
    # if "ping" in message:
    #     redis_client.hset(HASH_KEY, "last_ping", message)

# Redis 订阅线程
def redis_file_handle_subscriber():
    pubsub = redis_client.pubsub()
    pubsub.subscribe(TOPIC_OFFICE_AUDIO_HANDLE)
    print(f"[订阅] 正在监听频道: {TOPIC_OFFICE_AUDIO_HANDLE}")

    for msg in pubsub.listen():
        if msg['type'] == 'message':
            handle_file_message(msg['data'])

def handle_steam_message(message):
    # 转json
    data = json.loads(message)
    print(f"[<UNK>] <UNK>{data}")


def redis_steam_handle_subscriber():
    pubsub = redis_client.pubsub()
    pubsub.subscribe(TOPIC_OFFICE_AUDIO_HANDLE)
    print(f"[订阅] 正在监听频道: {TOPIC_OFFICE_AUDIO_HANDLE}")

    for msg in pubsub.listen():
        if msg['type'] == 'message':
            handle_steam_message(msg['data'])


if __name__ == '__main__':
    threading.Thread(target=redis_file_handle_subscriber).start()
    threading.Thread(target=redis_steam_handle_subscriber).start()
