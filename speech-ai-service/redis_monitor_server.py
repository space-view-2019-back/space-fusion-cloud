from pathlib import Path
import time
from audio_file_processor import process_audio_separation
from audio_live_stream_processor import RealtimeStreamingProcessor
from models import SpeechSegment
from utils import get_hotwords
import json
import threading
import redis
import base64
import queue
import logging

# redis_client = redis.Redis(host='127.0.0.1', port=6379,password='qxsjcloud', decode_responses=True)
redis_client = redis.Redis(host='10.67.194.2', port=6379,password='sf@2025#$1Redis', decode_responses=True)
#处理需求接受
TOPIC_OFFICE_AUDIO_FILE_HANDLE = "TOPIC_OFFICE_AUDIO_FILE_HANDLE"
#处理结果推送
TOPIC_OFFICE_AUDIO_HANDLE_RESULT = "TOPIC_OFFICE_AUDIO_HANDLE_RESULT"
#处理成功的消息填写
STR_SMC_OA_OFFICE_AUDIO_HANDLE_QUEUE = "SMC:OA:OFFICE_AUDIO_HANDLE_QUEUE:"

#音频流文字接受处理
TOPIC_OFFICE_AUDIO_STREAM_NOTIFY = "TOPIC_OFFICE_AUDIO_STREAM_NOTIFY"

#音频流处理推送
TOPIC_OFFICE_AUDIO_STREAM_HANDLE = "TOPIC_OFFICE_AUDIO_STREAM_HANDLE"


# 初始化热词
get_hotwords()


# 修改后的音频流处理器管理类 - 使用共享池
class StreamProcessorManager:
    """音频流处理器管理器 - 使用共享池模式"""

    def __init__(self, pool_size=5):
        self.pool_size = pool_size
        self.available_processors = queue.Queue()  # 可用处理器队列
        self.active_processors = {}  # 正在使用的处理器 stream_id -> processor_info
        self.lock = threading.Lock()
        
        # 初始化处理器池
        self._initialize_pool()

    def _initialize_pool(self):
        """初始化处理器池"""
        for i in range(self.pool_size):
            processor = self._create_new_processor()
            self.available_processors.put(processor)
        print(f"[处理器池] 初始化完成，池大小: {self.pool_size}")

    def _create_new_processor(self):
        """创建新的处理器实例"""
        # 创建临时输出目录
        output_dir = Path("./stream_output/temp")
        output_dir.mkdir(parents=True, exist_ok=True)
        return RealtimeStreamingProcessor(output_dir=output_dir)

    def create_processor(self, stream_id: str) -> bool:
        """为stream_id分配一个处理器"""
        try:
            with self.lock:
                if stream_id in self.active_processors:
                    print(f"[处理器池] 处理器ID {stream_id} 已存在，将先释放旧的处理器")
                    self._release_processor_internal(stream_id)

                # 从池中获取处理器
                try:
                    processor = self.available_processors.get_nowait()
                except queue.Empty:
                    print(f"[处理器池] 池已满，无可用处理器。当前活跃: {len(self.active_processors)}")
                    return False

                # 为这个stream创建专用输出目录
                output_dir = Path("./stream_output") / stream_id
                output_dir.mkdir(parents=True, exist_ok=True)
                
                # 更新处理器的输出目录
                processor.output_dir = output_dir

                # 定义识别结果回调函数
                def result_callback(segment: SpeechSegment):
                    try:
                        # 从segment对象中获取文本内容
                        text = segment.punc_text if segment.punc_text else segment.asr_text
                        
                        # 实时推送识别结果到Redis
                        result_data = {
                            "id": stream_id,
                            "text": text,
                            "time": segment.start_timecode
                        }
                        # 推送到Redis（可选择推送完整的结果数据）
                        redis_client.publish(TOPIC_OFFICE_AUDIO_STREAM_NOTIFY, json.dumps(result_data))
                        print(f"[流处理器-{stream_id}]  时间段: {segment.start_timecode} --> {segment.end_timecode} 实时识别: {text}")
                    except Exception as e:
                        print(f"[流处理器-{stream_id}] 结果回调错误: {e}")

                # 启动外部流处理模式
                processor.start_processing_external_stream(result_callback=result_callback)

                # 记录活跃处理器信息
                self.active_processors[stream_id] = {
                    'processor': processor,
                    'created_time': time.time(),
                    'last_activity': time.time()
                }

                print(f"[处理器池] 成功分配处理器给 {stream_id}，剩余可用: {self.available_processors.qsize()}")
                return True

        except Exception as e:
            print(f"[处理器池] 分配处理器失败 {stream_id}: {e}")
            return False

    def feed_data(self, stream_id: str, audio_data: bytes) -> bool:
        """向指定处理器推送音频数据"""
        try:
            with self.lock:
                if stream_id not in self.active_processors:
                    print(f"[处理器池] 处理器 {stream_id} 不存在")
                    return False

                processor_info = self.active_processors[stream_id]
                processor = processor_info['processor']

                # 更新最后活动时间
                processor_info['last_activity'] = time.time()

                # 推送音频数据
                success = processor.feed_audio_data(audio_data)
                return success

        except Exception as e:
            print(f"[处理器池] 推送数据失败 {stream_id}: {e}")
            return False

    def close_processor(self, stream_id: str) -> dict:
        """关闭并释放指定的处理器"""
        try:
            with self.lock:
                if stream_id not in self.active_processors:
                    print(f"[处理器池] 处理器 {stream_id} 不存在")
                    return {"text": "", "error": "处理器不存在"}

                processor_info = self.active_processors[stream_id]
                processor = processor_info['processor']

                # 结束处理并获取最终结果
                final_result = processor.finish_external_stream()

                # 释放处理器回池中
                self._release_processor_internal(stream_id)

                print(f"[处理器池] 成功释放处理器: {stream_id}, 最终结果: {final_result.get('text', '')}")
                return final_result

        except Exception as e:
            print(f"[处理器池] 关闭处理器失败 {stream_id}: {e}")
            return {"text": "", "error": str(e)}

    def _release_processor_internal(self, stream_id: str):
        """内部方法：释放处理器回池中（不加锁）"""
        if stream_id in self.active_processors:
            try:
                processor_info = self.active_processors[stream_id]
                processor = processor_info['processor']
                
                # 结束当前处理（如果还在处理中）
                try:
                    processor.finish_external_stream()
                except:
                    pass
                
                # 从活跃列表中移除
                del self.active_processors[stream_id]
                
                # 移除旧的处理器，创建新的处理器实例替换
                new_processor = self._create_new_processor()
                self.available_processors.put(new_processor)
                
                print(f"[处理器池] 释放处理器 {stream_id} 并添加新实例到池中，当前可用: {self.available_processors.qsize()}")
            except Exception as e:
                print(f"[处理器池] 释放处理器出错 {stream_id}: {e}")

    def get_active_processors(self) -> list:
        """获取当前活跃的处理器列表"""
        with self.lock:
            return list(self.active_processors.keys())

    def cleanup_inactive_processors(self, max_idle_seconds: int = 3600):
        """清理长时间未活动的处理器"""
        current_time = time.time()
        to_cleanup = []

        with self.lock:
            for stream_id, info in self.active_processors.items():
                idle_time = current_time - info['last_activity']
                if idle_time > max_idle_seconds:
                    to_cleanup.append(stream_id)

        # 清理非活跃处理器
        for stream_id in to_cleanup:
            print(f"[处理器池] 清理长时间未活动的处理器: {stream_id}")
            self.close_processor(stream_id)

    def get_pool_status(self):
        """获取池状态信息"""
        with self.lock:
            available_count = self.available_processors.qsize()
            active_count = len(self.active_processors)
            return {
                "pool_size": self.pool_size,
                "available": available_count,
                "active": active_count,
                "total": available_count + active_count
            }

    def _cleanup_processor(self, stream_id: str):
        """兼容旧接口的方法"""
        self._release_processor_internal(stream_id)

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
    pubsub.subscribe(TOPIC_OFFICE_AUDIO_FILE_HANDLE)
    print(f"[订阅] 正在监听频道: {TOPIC_OFFICE_AUDIO_FILE_HANDLE}")

    for msg in pubsub.listen():
        if msg['type'] == 'message':
            handle_file_message(msg['data'])

# 创建全局流处理器管理器
stream_manager = StreamProcessorManager()

def handle_stream_message(message):

    # print(f"[handle_stream_message {time.time_ns() // 1_000_000}")
    """处理音频流消息"""
    try:
        # 解析JSON消息
        data = json.loads(json.loads(message))
        # 验证必需字段
        required_fields = ['id', 'data', 'mark']
        if not all(field in data for field in required_fields):
            print(f"[音频流] 消息格式错误，缺少必需字段: {data}")
            return
        # print(f"[json.loads {time.time_ns() // 1_000_000}")

        stream_id = data['id']
        audio_data = data['data']
        mark = data['mark']

        # print(
        #     f"[音频流] 收到消息 - ID: {stream_id}, Mark: {mark}, 数据长度: {len(audio_data) if isinstance(audio_data, (str, bytes)) else 'N/A'}")

        if mark == 0:
            # 启动新的音频流处理器
            print(f"[音频流] 启动新处理器: {stream_id}")
            success = stream_manager.create_processor(stream_id)
            if not success:
                print(f"[音频流] 启动处理器失败: {stream_id}")

        elif mark == 1:
            # 推送音频数据
            try:
                # 假设音频数据是base64编码的字节数据
                if isinstance(audio_data, str):
                    # 如果是base64编码的字符串，先解码
                    try:
                        decoded_data = base64.b64decode(audio_data)
                        # print(f"[decoded_data {time.time_ns() // 1_000_000}")
                    except Exception:
                        # 如果不是base64，假设是直接的字节字符串
                        decoded_data = audio_data.encode('utf-8')
                else:
                    decoded_data = audio_data

                success = stream_manager.feed_data(stream_id, decoded_data)
                if not success:
                    print(f"[音频流] 数据推送失败: {stream_id}")

            except Exception as e:
                print(f"[音频流] 音频数据处理错误 {stream_id}: {e}")

        elif mark == -1:
            # 结束音频流处理
            print(f"[音频流] 结束处理器: {stream_id}")
            final_result = stream_manager.close_processor(stream_id)
            print(f"[音频流] 处理器 {stream_id} 最终结果: {final_result.get('text', '')}")

        else:
            print(f"[音频流] 未知的mark值: {mark}, stream_id: {stream_id}")

    except json.JSONDecodeError as e:
        print(f"[音频流] JSON解析错误: {e}, 原始消息: {message}")
    except Exception as e:
        print(f"[音频流] 处理音频流消息时发生错误: {e}")

def redis_stream_handle_subscriber():
    pubsub = redis_client.pubsub()
    pubsub.subscribe(TOPIC_OFFICE_AUDIO_STREAM_HANDLE)
    print(f"[订阅] 正在监听频道: {TOPIC_OFFICE_AUDIO_STREAM_HANDLE}")

    for msg in pubsub.listen():
        if msg['type'] == 'message':
            handle_stream_message(msg['data'])


def cleanup_worker():
    """定期清理任务"""
    valid_time = 180
    while True:
        try:
            time.sleep(valid_time)  # 每小时检查一次
            stream_manager.cleanup_inactive_processors(valid_time)
            active_count = len(stream_manager.get_active_processors())
            print(f"[清理任务] 当前活跃处理器数量: {active_count}")
        except Exception as e:
            print(f"[清理任务] 执行清理时发生错误: {e}")

if __name__ == '__main__':


    print("启动Redis音频处理服务器..."+time.strftime("%Y-%m-%d %H:%M:%S", time.localtime()))
    # 打印一条日志
    logging.info("这是一条调试日志")
    print(f"文件处理频道: {TOPIC_OFFICE_AUDIO_FILE_HANDLE}")
    print(f"音频流结果频道: {TOPIC_OFFICE_AUDIO_HANDLE_RESULT}")
    print(f"语音转文字推送KEY: {TOPIC_OFFICE_AUDIO_HANDLE_RESULT}")

    # 启动文件处理订阅线程
    threading.Thread(target=redis_file_handle_subscriber, daemon=True).start()

    # 启动音频流处理订阅线程
    threading.Thread(target=redis_stream_handle_subscriber, daemon=True).start()

    # 启动清理任务线程
    threading.Thread(target=cleanup_worker, daemon=True).start()

    print("所有服务已启动，等待消息...")

    try:
        # 主线程保持运行
        while True:
            time.sleep(1)
    except KeyboardInterrupt:
        print("\n收到中断信号，正在关闭服务器...")
        # 清理所有活跃的处理器
        active_processors = stream_manager.get_active_processors()
        for stream_id in active_processors:
            stream_manager.close_processor(stream_id)
        print("服务器已关闭")

