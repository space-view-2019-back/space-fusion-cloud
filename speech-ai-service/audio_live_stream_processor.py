import io
import queue
import threading
import time
from pathlib import Path
from enum import Enum
from typing import Optional, Union, Callable

import numpy as np
import pyaudio
import soundfile as sf
import yaml
from funasr import AutoModel

with open(Path(__file__).parent.absolute() / "config.yaml", 'r', encoding='utf-8') as f:
    config = yaml.safe_load(f)

# 提取模型配置
asr_model_id = config['models']['asr']['id']
asr_model_revision = config['models']['asr']['revision']
vad_model_id = config['models']['vad']['id']
vad_model_revision = config['models']['vad']['revision']
vad_config = config['models']['vad'].get('config', {})  # 获取VAD特定配置
punc_model_id = config['models']['punc']['id']
punc_model_revision = config['models']['punc']['revision']
common_config = config['models']['common']

# 导入SpeechSegment类和VadAudioCache类
from models import SpeechSegment, VadAudioCache
from models.vad_audio_cache import VadAudioCacheError
# 从utils模块导入函数
from utils import get_hotwords
# 导入AudioUtil
from utils.audio_util import AudioUtil

# 从配置文件获取实时音频流配置
streaming_config = config['streaming']

# 录音配置
RATE = streaming_config['sample_rate']  # 采样率
RECORD_CHUNK_SIZE_MS = streaming_config['record_chunk_size_ms']  # 录音块大小(毫秒)
RECORD_CHUNK = AudioUtil.ms_to_samples(RECORD_CHUNK_SIZE_MS, RATE)  # 自动计算每次读取的音频帧数

VAD_CHUNK_SIZE_MS = RECORD_CHUNK_SIZE_MS  # VAD

# 添加VAD音频缓存配置
VAD_CACHE_DURATION_MS = streaming_config['vad_cache_duration_ms']  # 缓存2分钟的音频
VAD_CACHE_MAX_CHUNKS = VAD_CACHE_DURATION_MS // RECORD_CHUNK_SIZE_MS  # 计算需要缓存的块数

class StreamMode(Enum):
    """音频流模式枚举"""
    MICROPHONE = "microphone"    # 麦克风模式
    FILE = "file"               # 文件模式  
    EXTERNAL = "external"       # 外部流模式


class RealtimeStreamingProcessor:
    """实时流式音频处理器，支持多种音频输入方式"""

    def __init__(self, output_dir: Path | None = None):
        """
        初始化流式音频处理器
        
        参数:
            output_dir (Path, 可选): 输出目录
        """
        if not output_dir:
            raise ValueError("输出路径不能为空！")
        self.output_dir: Path = output_dir
        self.stop_event = threading.Event()

        # 队列设置
        self.audio_chunks_queue = queue.Queue()  # 存放原始音频块
        self.asr_segments_queue = queue.Queue()  # 存放VAD检测到的语音段

        # 线程状态
        self.recording_thread = None
        self.vad_thread = None
        self.asr_thread = None
        
        # 外部流模式状态
        self.stream_mode = None
        self.external_stream_active = False

        # 创建VAD音频缓存
        self.vad_audio_cache = VadAudioCache(
            max_chunks=VAD_CACHE_MAX_CHUNKS,
            chunk_size_ms=RECORD_CHUNK_SIZE_MS,
            sample_rate=RATE
        )

        # 初始化模型
        print("初始化VAD模型...")
        self.vad_model = AutoModel(model=vad_model_id, model_revision=vad_model_revision,
                                   **{**common_config, **vad_config})

        print("初始化语音识别模型...")
        self.model = AutoModel(model=asr_model_id, model_revision=asr_model_revision, **common_config)

        print("初始化标点符号模型...")
        self.punc_model = AutoModel(model=punc_model_id, model_revision=punc_model_revision, **common_config)

        # 累积结果 - 改用列表存储，提高拼接性能
        self.accumulated_text_segments = []
        self.result_lock = threading.Lock()  # 用于同步访问结果

        print("流式音频处理器初始化完成")

    def start_processing_external_stream(self, result_callback: Optional[Callable[[str], None]] = None):
        """
        启动外部音频流处理模式
        
        参数:
            result_callback (Callable, 可选): 识别结果回调函数，接收识别到的文本
            
        注意: 此模式下需要外部调用 feed_audio_data() 方法推送音频数据
        """
        print("启动外部音频流处理模式...")
        
        self.stream_mode = StreamMode.EXTERNAL
        self.result_callback = result_callback
        
        # 重置状态
        self.reset_text()
        self.stop_event.clear()
        self.audio_chunks_queue = queue.Queue()
        self.asr_segments_queue = queue.Queue()
        self.vad_audio_cache.clear()
        
        # 启动处理线程（不启动录音线程）
        self.vad_thread = threading.Thread(
            target=self._vad_processing_thread,
            daemon=True
        )
        self.asr_thread = threading.Thread(
            target=self._asr_processing_thread_with_callback,
            daemon=True
        )
        
        self.vad_thread.start()
        self.asr_thread.start()
        self.external_stream_active = True
        
        print("外部音频流处理模式已启动，等待音频数据...")
        print("请调用 feed_audio_data() 方法推送音频数据")

    def feed_audio_data(self, audio_data: Union[np.ndarray, bytes], sample_rate: int = None):
        """
        向处理器推送外部音频数据
        
        参数:
            audio_data: 音频数据，可以是numpy数组或字节数据
            sample_rate: 采样率，如果提供的话会进行重采样
            
        返回:
            bool: 是否成功推送数据
        """
        if not self.external_stream_active:
            print("错误: 外部流模式未激活，请先调用 start_processing_external_stream()")
            return False
            
        if self.stop_event.is_set():
            return False
            
        try:
            # 处理不同类型的音频数据
            if isinstance(audio_data, bytes):
                # 字节数据转换为numpy数组（假设16位整数）
                audio_chunk = np.frombuffer(audio_data, dtype=np.int16).astype(np.float32) / 32768.0
            elif isinstance(audio_data, np.ndarray):
                audio_chunk = audio_data.astype(np.float32)
                # 如果是整数类型，进行归一化
                if audio_chunk.dtype == np.int16:
                    audio_chunk = audio_chunk / 32768.0
                elif audio_chunk.dtype == np.int32:
                    audio_chunk = audio_chunk / 2147483648.0
            else:
                print(f"错误: 不支持的音频数据类型: {type(audio_data)}")
                return False
            
            # 重采样（如果需要）
            if sample_rate and sample_rate != RATE:
                # 这里可以添加重采样逻辑，目前简单处理
                print(f"警告: 提供的采样率 {sample_rate} 与配置的采样率 {RATE} 不匹配")
            
            # 确保是单声道
            if len(audio_chunk.shape) > 1:
                audio_chunk = audio_chunk.mean(axis=1)  # 多声道转单声道
                
            # 推送到处理队列
            self.audio_chunks_queue.put(audio_chunk)
            return True
            
        except Exception as e:
            print(f"推送音频数据时发生错误: {e}")
            return False

    def finish_external_stream(self):
        """
        结束外部音频流，等待处理完成并返回最终结果
        
        返回:
            dict: 处理结果
        """
        if not self.external_stream_active:
            print("警告: 外部流模式未激活")
            return {"text": ""}
            
        print("结束外部音频流，等待处理完成...")
        
        # 发送结束信号
        self.audio_chunks_queue.put(None)
        self.external_stream_active = False
        
        # 等待处理线程结束
        if self.vad_thread and self.vad_thread.is_alive():
            self.vad_thread.join(timeout=5)
        if self.asr_thread and self.asr_thread.is_alive():
            self.asr_thread.join(timeout=5)
            
        # 获取最终结果
        with self.result_lock:
            final_text = " ".join(self.accumulated_text_segments).strip()
            
        print(f"外部音频流处理完成，最终结果: {final_text}")
        return {"text": final_text}

    def start_processing(self, audio_file: Path = None):
        """
        启动音频处理流程（兼容原有接口）
        
        参数:
            audio_file (Path, 可选): 音频文件路径，用于模拟音频流。如果为None，则从麦克风录音
            
        返回:
            dict: 处理结果
        """
        print("启动流式音频处理流程...")

        # 始终重置历史记录
        self.reset_text()

        # 重置 stop_event 和缓冲区以便复用
        self.stop_event.clear()
        self.audio_chunks_queue = queue.Queue()
        self.asr_segments_queue = queue.Queue()

        # 清空VAD音频缓存
        self.vad_audio_cache.clear()

        # 根据是否提供音频文件，决定启动录音线程还是模拟线程
        if audio_file is None:
            print("从麦克风录音模式...")
            # 创建并启动录音线程
            self.recording_thread = threading.Thread(
                target=self._record_audio_thread,
                daemon=True
            )
        else:
            print(f"从文件模拟音频流模式: {audio_file}")
            # 创建并启动模拟音频流线程
            self.recording_thread = threading.Thread(
                target=self._simulate_audio_stream,
                args=(audio_file,),
                daemon=True
            )

        # 创建并启动VAD处理线程
        self.vad_thread = threading.Thread(
            target=self._vad_processing_thread,
            daemon=True
        )

        # 创建并启动ASR处理线程
        self.asr_thread = threading.Thread(
            target=self._asr_processing_thread,
            daemon=True
        )

        # 启动所有线程
        self.recording_thread.start()
        self.vad_thread.start()
        self.asr_thread.start()

        print("所有处理线程已启动")
        print("=" * 50)
        print("实时转写已开始，按Ctrl+C终止...")
        print("-" * 50)

        try:
            # 主线程等待用户中断
            while not self.stop_event.is_set():
                time.sleep(0.1)

        except KeyboardInterrupt:
            print("\n检测到用户中断，正在停止...")
            self.stop()

        # 等待所有线程结束
        if self.recording_thread.is_alive():
            self.recording_thread.join(timeout=2)
        if self.vad_thread.is_alive():
            self.vad_thread.join(timeout=2)
        if self.asr_thread.is_alive():
            self.asr_thread.join(timeout=2)

        # 显示最终结果
        with self.result_lock:
            final_text = " ".join(self.accumulated_text_segments).strip()

        print("\n" + "=" * 50)
        print("实时转写结束")
        print("=" * 50)
        if final_text:
            print(f"\n最终转写结果:\n{final_text}")
        else:
            print("\n未检测到有效语音内容")

        # 返回处理结果
        return {
            "text": final_text
        }

    def stop(self):
        """停止所有处理线程"""
        self.stop_event.set()

    def _record_audio_thread(self):
        """录音线程，从麦克风捕获音频并放入队列"""
        print("录音线程启动")
        p = pyaudio.PyAudio()
        stream = None  # 初始化为 None

        try:
            stream = p.open(
                format=pyaudio.paInt16,  # 采样位数
                channels=1,  # 单声道
                rate=RATE,
                input=True,
                frames_per_buffer=RECORD_CHUNK
            )

            print("开始录音...")

            while not self.stop_event.is_set():
                # 读取音频块
                audio_data = stream.read(RECORD_CHUNK, exception_on_overflow=False)

                # 将原始音频字节数据转换为归一化的 float32 类型音频数据
                audio_chunk = np.frombuffer(audio_data, dtype=np.int16).astype(np.float32) / 32768.0

                # 放入队列
                self.audio_chunks_queue.put(audio_chunk)

        except Exception as e:
            print(f"\n录音线程异常: {e}")
        finally:
            if stream:  # 检查流是否成功打开
                stream.stop_stream()
                stream.close()
            p.terminate()

            # 放入结束标记
            self.audio_chunks_queue.put(None)  # 哨兵值

            print("\n录音线程结束")

    def _simulate_audio_stream(self, audio_file: Path):
        """
        模拟音频流线程，从文件中读取音频数据并放入队列
        
        参数:
            audio_file (Path): 音频文件路径
        """
        print("模拟音频流线程启动")

        try:
            # 获取音频数据，应用音频增强处理
            audio_bytes = AudioUtil.convert_to_wav(str(audio_file), apply_filters=True)

            # 使用io.BytesIO避免创建中间临时文件
            with io.BytesIO(audio_bytes) as audio_buffer:
                # 直接从内存缓冲区读取音频数据
                speech, sample_rate = sf.read(audio_buffer)

            # 计算每个音频块的样本数
            chunk_samples = RECORD_CHUNK
            total_samples = len(speech)
            num_chunks = total_samples // chunk_samples

            print(f"开始模拟音频流... 总样本数: {total_samples}, 块大小: {chunk_samples}, 块数: {num_chunks}")
            print(f"已应用音频增强处理：降噪(afftdn)、动态归一化(dynaudnorm)、去静音(silenceremove)")

            # 模拟实时流式处理，按块读取音频数据
            for i in range(num_chunks):
                if self.stop_event.is_set():
                    break

                # 切分当前音频块
                start_idx = i * chunk_samples
                end_idx = start_idx + chunk_samples
                audio_chunk = speech[start_idx:end_idx]

                # 放入队列
                self.audio_chunks_queue.put(audio_chunk)

                # 模拟实时处理的速度，等待一小段时间
                # 通常音频块的处理速度应该与其实际播放时长相匹配
                # chunk_samples / sample_rate 是音频块的实际时长（秒）
                chunk_duration = chunk_samples / sample_rate
                # 这里可以调整等待时间来控制模拟速度，比如可以加快（乘以0.5）或者减慢（乘以1.5）
                # time.sleep(chunk_duration * 0.1)  # 加速处理，仅等待实际时长的10%
                time.sleep(chunk_duration * 0.0)  # 加速处理，仅等待实际时长的10%

                # 定期打印进度
                if i % 50 == 0:
                    progress = (i / num_chunks) * 100
                    print(f"\r模拟进度: {progress:.1f}% (块 {i}/{num_chunks})", end="", flush=True)

            # 处理可能的剩余样本
            if total_samples % chunk_samples > 0 and not self.stop_event.is_set():
                start_idx = num_chunks * chunk_samples
                audio_chunk = speech[start_idx:]

                # 放入队列
                self.audio_chunks_queue.put(audio_chunk)

            print("\n模拟音频流完成")

        except Exception as e:
            print(f"\n模拟音频流线程异常: {e}")
            import traceback
            traceback.print_exc()
        finally:
            # 放入结束标记
            self.audio_chunks_queue.put(None)  # 哨兵值
            print("\n模拟音频流线程结束")

    def _vad_processing_thread(self):
        """VAD处理线程，检测语音段并放入队列"""
        print("VAD处理线程启动")
        vad_cache = {}  # 为当前会话初始化VAD缓存
        queue_timeout = RECORD_CHUNK_SIZE_MS / 1000  # 预先计算队列超时时间

        # 添加一个变量跟踪未完成的语音段起始点
        pending_start_ms = None

        try:
            while not self.stop_event.is_set():
                # 从队列获取音频块
                try:
                    audio_chunk = self.audio_chunks_queue.get(timeout=queue_timeout)

                    # 结束标记
                    if audio_chunk is None:  # 来自录音线程的哨兵值
                        # 处理可能尚未完成的语音段
                        if pending_start_ms is not None:
                            start_time_srt = AudioUtil.milliseconds_to_timecode(pending_start_ms)
                            print(f"\r[VAD Log] 处理过程结束，未配对的起始点 {start_time_srt} 将被丢弃", flush=True)
                        # 指示VAD模型处理其缓存中所有剩余的音频
                        self._process_vad_input(np.array([], dtype=np.float32), vad_cache, is_final=True,
                                                pending_start_ms=pending_start_ms)
                        break  # 退出VAD线程循环

                    # 将音频块添加到缓存中（确保总是添加到缓存）
                    self.vad_audio_cache.add_chunk(audio_chunk)

                    # 处理音频块，传递并更新pending_start_ms
                    pending_start_ms = self._process_vad_input(
                        audio_chunk,
                        vad_cache,
                        is_final=False,
                        pending_start_ms=pending_start_ms
                    )

                except queue.Empty:
                    continue  # 没有新的音频块，等待

        except Exception as e:
            print(f"\nVAD处理线程异常: {e}")
        finally:
            # 放入结束标记给后续处理线程
            self.asr_segments_queue.put(None)
            print("\nVAD处理线程结束")

    def _process_vad_input(self, audio_input: np.ndarray, vad_cache: dict, is_final: bool, pending_start_ms=None):
        """
        使用VAD处理给定的audio_input，检测语音段并发送到ASR队列
        
        注意：此方法调用前，audio_input已经被添加到了vad_audio_cache中
        
        参数:
            audio_input: 输入音频数据
            vad_cache: VAD模型缓存
            is_final: 是否为最后一块音频
            pending_start_ms: 待处理的语音段起始点
            
        返回:
            int或None: 如果有未配对的起始点，返回其时间戳；否则返回None
        """
        try:
            # 调用VAD模型进行语音检测
            vad_result = self.vad_model.generate(
                input=audio_input,
                cache=vad_cache,
                is_final=is_final,
                chunk_size=VAD_CHUNK_SIZE_MS
            )
        except Exception as e:
            print(f"\rVAD 模型生成错误: {e}", flush=True)
            return pending_start_ms  # 保持原有的pending_start_ms状态

        # 检查结果有效性
        if not vad_result or not isinstance(vad_result, list) or not vad_result:
            return pending_start_ms  # 保持原有的pending_start_ms状态

        result_dict = vad_result[0]
        if not isinstance(result_dict, dict) or 'value' not in result_dict:
            return pending_start_ms  # 保持原有的pending_start_ms状态

        # 获取语音段时间戳列表 [start_ms, end_ms]
        segments_ms = result_dict['value']
        if not segments_ms:  # 空列表表示没有检测到语音
            return pending_start_ms  # 保持原有的pending_start_ms状态

        # 处理每个检测到的语音段
        new_pending_start_ms = pending_start_ms  # 默认保持原有状态

        for seg_ms in segments_ms:
            abs_start_ms, abs_end_ms = seg_ms

            # 处理四种VAD输出情况
            if abs_start_ms >= 0 and abs_end_ms >= 0:
                # 1. 完整语音段：提取并处理
                self._extract_and_queue_segment(abs_start_ms, abs_end_ms)

            elif abs_start_ms >= 0 and abs_end_ms == -1:
                # 2. 只有起始点：记录起始点，等待结束点
                start_time_srt = AudioUtil.milliseconds_to_timecode(abs_start_ms)
                print(f"\r[VAD Proc] 检测到语音起始点: {start_time_srt}，等待结束点", flush=True)
                new_pending_start_ms = abs_start_ms

            elif abs_start_ms == -1 and abs_end_ms >= 0:
                # 3. 只有结束点：与之前的起始点配对
                if pending_start_ms is not None:
                    start_time_srt = AudioUtil.milliseconds_to_timecode(pending_start_ms)
                    end_time_srt = AudioUtil.milliseconds_to_timecode(abs_end_ms)
                    print(f"\r[VAD Proc] 检测到语音结束点: {end_time_srt}，配对之前的起始点: {start_time_srt}",
                          flush=True)
                    self._extract_and_queue_segment(pending_start_ms, abs_end_ms)
                    new_pending_start_ms = None  # 清除已处理的起始点
                else:
                    end_time_srt = AudioUtil.milliseconds_to_timecode(abs_end_ms)
                    print(f"\r[VAD Proc] 检测到孤立的结束点: {end_time_srt}，没有配对的起始点", flush=True)

            # 情况4：abs_start_ms == -1 and abs_end_ms == -1 不存在或为无效数据

        return new_pending_start_ms  # 返回可能更新的pending_start_ms

    def _extract_and_queue_segment(self, start_ms, end_ms):
        """
        从缓存中提取音频片段并加入处理队列
        
        参数:
            start_ms: 起始时间(毫秒)
            end_ms: 结束时间(毫秒)
        """
        try:
            # 使用vad_audio_cache根据时间戳获取音频片段
            speech_audio = self.vad_audio_cache.get_audio_by_time(start_ms, end_ms)

            # 检查提取的音频是否有效
            if len(speech_audio) == 0:
                start_time_srt = AudioUtil.milliseconds_to_timecode(start_ms)
                end_time_srt = AudioUtil.milliseconds_to_timecode(end_ms)
                print(f"\r[VAD Proc] 提取的音频片段为空: {start_time_srt} --> {end_time_srt}", flush=True)
                return

            # 创建语音段对象并加入ASR处理队列
            speech_segment = SpeechSegment.from_vad_result(
                audio_data=speech_audio,
                start_ms=start_ms,
                end_ms=end_ms,
            )

            # 将语音段放入ASR处理队列
            self.asr_segments_queue.put(speech_segment)
            print(f"\r[VAD Proc] 已插入VAD片段到ASR队列：{speech_segment} ", flush=True)
        except VadAudioCacheError as e:
            # 处理时间戳不在缓存范围内的情况
            print(f"\r[VAD Proc] 片段提取错误: {e}", flush=True)
        except queue.Full:
            print(f"\r语音段队列已满，丢弃片段", flush=True)

    def _asr_processing_thread_with_callback(self):
        """ASR处理线程（带回调功能），处理语音段并输出识别结果"""
        print("ASR处理线程启动（回调模式）")

        try:
            while not self.stop_event.is_set():
                # 从队列获取语音段
                try:
                    segment = self.asr_segments_queue.get(timeout=0.5)

                    # 结束标记
                    if segment is None:
                        break

                    # ASR识别
                    try:
                        res = self.model.generate(
                            input=segment.audio,
                            is_final=True,
                            hotword=get_hotwords(),
                            cache={},
                        )

                        # 处理识别结果
                        if res and len(res) > 0:
                            segment_text = res[0].get('text', '')
                            if segment_text:
                                # 更新SpeechSegment对象的识别结果
                                segment.asr_text = segment_text

                                # 添加标点符号
                                segment.punc_text = self.punc_model.generate(input=segment_text)[0]['text']

                                # 更新累积文本 (使用锁保护)
                                with self.result_lock:
                                    self.accumulated_text_segments.append(segment.punc_text)

                                # 调用回调函数（如果提供）
                                if hasattr(self, 'result_callback') and self.result_callback:
                                    try:
                                        self.result_callback(segment.punc_text)
                                    except Exception as callback_error:
                                        print(f"回调函数执行错误: {callback_error}")

                                # 显示当前识别结果
                                print(f"实时识别: {str(segment)}", flush=True)

                    except Exception as e:
                        print(f"ASR段处理异常: {e}", flush=True)

                except queue.Empty:
                    continue

        except Exception as e:
            print(f"ASR处理线程异常: {e}")
        finally:
            print("ASR处理线程结束（回调模式）")

    # 添加获取当前识别结果的方法
    def get_current_text(self):
        """获取当前累积的识别结果"""
        with self.result_lock:
            return " ".join(self.accumulated_text_segments).strip()

    # 添加重置识别结果的方法
    def reset_text(self):
        """重置累积的识别结果"""
        with self.result_lock:
            self.accumulated_text_segments = []
        # 清空VAD音频缓存
        self.vad_audio_cache.clear()
        return True
