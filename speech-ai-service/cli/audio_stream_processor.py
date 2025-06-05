import queue
import threading
import time
from pathlib import Path

import numpy as np
import yaml

with open(Path(__file__).parent.parent.absolute() / "config.yaml", 'r', encoding='utf-8') as f:
    config = yaml.safe_load(f)

from models import SpeechSegment
from utils import get_hotwords
from utils.audio_util import AudioUtil
from object_factory import get_model_pool_manager

# VAD配置
VAD_CHUNK_SIZE_MS = RECORD_CHUNK_SIZE_MS = config['streaming']['record_chunk_size_ms']  # 录音块大小(毫秒)
SAMPLE_RATE = config['streaming']['sample_rate']  # 采样率
MAX_CACHE_DURATION_MS = 5 * 60 * 1000  # 最大缓存时长：5分钟
STREAMING_ASR_INTERVAL_MS = 600  # 每600ms进行一次流式ASR


class RealtimeAudioStreamingCache:
    """实时音频流缓存类，使用环形缓冲区高效管理音频数据"""

    def __init__(self, sample_rate: int, max_duration_ms: int = MAX_CACHE_DURATION_MS):
        """
        初始化实时音频缓存
        
        参数:
            sample_rate: 采样率
            max_duration_ms: 最大缓存时长(毫秒)
        """
        self.sample_rate = sample_rate
        self.max_duration_ms = max_duration_ms

        # 计算缓冲区大小
        self.buffer_size = int(sample_rate * max_duration_ms / 1000)

        # 环形缓冲区
        self.audio_buffer = np.zeros(self.buffer_size, dtype=np.float32)

        # 缓存管理
        self.write_pos = 0  # 当前写入位置
        self.total_samples_written = 0  # 总共写入的样本数
        self.cache_start_time_ms = 0  # 缓存开始时间

        self.lock = threading.Lock()

        print(f"音频缓存初始化完成，缓存容量: {max_duration_ms / 1000:.1f}秒 ({self.buffer_size} 样本)")

    def add_audio_chunk(self, audio_chunk: np.ndarray):
        """
        添加音频块到缓存
        
        参数:
            audio_chunk: 音频数据
        """
        if len(audio_chunk) == 0:
            return

        with self.lock:
            chunk_len = len(audio_chunk)

            # 如果音频块太大，只取末尾部分
            if chunk_len > self.buffer_size:
                audio_chunk = audio_chunk[-self.buffer_size:]
                chunk_len = self.buffer_size

            # 写入环形缓冲区
            end_pos = self.write_pos + chunk_len

            if end_pos <= self.buffer_size:
                # 数据不会跨越缓冲区边界
                self.audio_buffer[self.write_pos:end_pos] = audio_chunk
            else:
                # 数据跨越缓冲区边界，需要分两段写入
                first_part = self.buffer_size - self.write_pos
                self.audio_buffer[self.write_pos:] = audio_chunk[:first_part]
                self.audio_buffer[:chunk_len - first_part] = audio_chunk[first_part:]

            # 更新位置
            self.write_pos = end_pos % self.buffer_size
            self.total_samples_written += chunk_len

            # 更新缓存开始时间
            if self.total_samples_written > self.buffer_size:
                # 计算被覆盖的样本数
                overwritten_samples = self.total_samples_written - self.buffer_size
                self.cache_start_time_ms = int(overwritten_samples * 1000 / self.sample_rate)

    def get_audio_range(self, start_ms: int, end_ms: int = None) -> np.ndarray:
        """
        获取指定时间范围的音频数据
        
        参数:
            start_ms: 开始时间戳(毫秒)
            end_ms: 结束时间戳(毫秒)，如果为None则到当前最新时间
            
        返回:
            指定时间范围的音频数据
        """
        with self.lock:
            current_time_ms = int(self.total_samples_written * 1000 / self.sample_rate)

            if end_ms is None:
                end_ms = current_time_ms

            # 检查缓存是否为空
            if self.total_samples_written == 0:
                print(f"[缓存警告] 缓存为空，无法获取音频数据 [{start_ms}-{end_ms}]ms")
                return np.array([], dtype=np.float32)

            # 检查时间范围是否在缓存范围内
            if start_ms < self.cache_start_time_ms or end_ms > current_time_ms:
                print(
                    f"[缓存警告] 请求时间范围 [{start_ms}-{end_ms}]ms 超出缓存范围 [{self.cache_start_time_ms}-{current_time_ms}]ms")
                return np.array([], dtype=np.float32)

            # 转换时间为样本索引（相对于缓存开始）
            start_sample = int((start_ms - self.cache_start_time_ms) * self.sample_rate / 1000)
            end_sample = int((end_ms - self.cache_start_time_ms) * self.sample_rate / 1000)

            # 计算在环形缓冲区中的实际位置
            if self.total_samples_written <= self.buffer_size:
                # 缓冲区还未满，数据从0开始
                return self.audio_buffer[start_sample:end_sample].copy()
            else:
                # 缓冲区已满，需要计算环形位置
                buffer_start_pos = self.write_pos  # 最旧数据的位置
                actual_start = (buffer_start_pos + start_sample) % self.buffer_size
                actual_end = (buffer_start_pos + end_sample) % self.buffer_size

                if actual_start < actual_end:
                    # 数据连续
                    return self.audio_buffer[actual_start:actual_end].copy()
                else:
                    # 数据跨越边界
                    part1 = self.audio_buffer[actual_start:]
                    part2 = self.audio_buffer[:actual_end]
                    return np.concatenate([part1, part2])

    def get_latest_time_ms(self) -> int:
        """获取缓存中最新的时间戳"""
        with self.lock:
            return int(self.total_samples_written * 1000 / self.sample_rate)

    def get_cache_start_time_ms(self) -> int:
        """获取缓存中最早的时间戳"""
        with self.lock:
            return self.cache_start_time_ms


class RealtimeStreamingProcessor:
    """实时流式音频处理器，专注于VAD处理和语音段管理，ASR处理在SpeechSegment中进行"""

    def __init__(self):
        """
        初始化流式音频处理器
        """
        self.stop_event = threading.Event()

        # 队列设置
        self.audio_chunks_queue = queue.Queue()  # 存放原始音频块

        # 线程状态
        self.vad_thread = None

        # 获取对象池管理器
        self.pool_manager = get_model_pool_manager()

        # 获取热词
        self.hotwords = get_hotwords()

        # 模型实例（在start_processing时获取，结束时归还）
        self.vad_pooled_object = None
        self.asr_pooled_object = None
        self.asr_streaming_pooled_object = None
        self.punc_pooled_object = None
        self.vad_model = None
        self.asr_model = None
        self.asr_streaming_model = None
        self.punc_model = None

        # 音频缓存
        self.audio_cache = RealtimeAudioStreamingCache(
            sample_rate=SAMPLE_RATE,
            max_duration_ms=MAX_CACHE_DURATION_MS
        )

        # 当前语音段管理
        self.current_speech_segment = None
        self.completed_segments = []  # 完成的语音段列表
        self.segment_lock = threading.Lock()  # 用于同步访问语音段

        # 音频处理状态
        self.asr_streaming_cache = {}  # ASR流式缓存

        print("流式音频处理器初始化完成")

    def start_processing(self):
        """
        启动音频处理流程，创建并启动VAD处理线程
        音频数据需要通过add_audio_chunk方法从外部提供
        ASR处理在SpeechSegment中自动进行
            
        返回:
            dict: 处理结果
        """
        print("启动流式音频处理流程...")

        # 始终重置历史记录
        self.reset_text()

        # 重置 stop_event 和缓冲区以便复用
        self.stop_event.clear()
        self.audio_chunks_queue = queue.Queue()

        # 重置状态
        self.asr_streaming_cache = {}

        # 从对象池获取所有需要的模型
        try:
            print("从对象池获取模型...")
            self.vad_pooled_object = self.pool_manager.get_vad_model()
            self.vad_model = self.vad_pooled_object.use()

            self.asr_pooled_object = self.pool_manager.get_asr_model()
            self.asr_model = self.asr_pooled_object.use()

            self.asr_streaming_pooled_object = self.pool_manager.get_asr_streaming_model()
            self.asr_streaming_model = self.asr_streaming_pooled_object.use()

            self.punc_pooled_object = self.pool_manager.get_punc_model()
            self.punc_model = self.punc_pooled_object.use()

            print("所有模型获取成功")
        except Exception as e:
            print(f"获取模型失败: {e}")
            self._return_all_models()
            raise

        # 创建并启动VAD处理线程
        self.vad_thread = threading.Thread(
            target=self._vad_processing_thread,
            daemon=True
        )

        # 启动VAD线程
        self.vad_thread.start()

        print("VAD处理线程已启动")
        print("=" * 50)
        print("实时转写已开始，等待音频数据输入...")
        print("-" * 50)

        return True

    def add_audio_chunk(self, audio_chunk: np.ndarray):
        """
        添加音频块到处理队列和缓存，供VAD线程消费
        
        参数:
            audio_chunk (np.ndarray): 音频块数据，float32类型，归一化到[-1, 1]范围
        """
        if not self.stop_event.is_set():
            # 同时添加到队列和缓存
            self.audio_chunks_queue.put(audio_chunk)
            self.audio_cache.add_audio_chunk(audio_chunk)

    def finish_audio_input(self):
        """
        标记音频输入结束，通知处理线程停止等待新的音频数据
        """
        self.audio_chunks_queue.put(None)  # 哨兵值

    def wait_for_completion(self):
        """
        等待所有处理完成并返回最终结果
        
        返回:
            dict: 处理结果
        """
        try:
            # 主线程等待用户中断或处理完成
            while not self.stop_event.is_set():
                time.sleep(0.1)

        except KeyboardInterrupt:
            print("\n检测到用户中断，正在停止...")
            self.stop()

        # 等待VAD线程结束
        if self.vad_thread and self.vad_thread.is_alive():
            self.vad_thread.join(timeout=2)

        # 显示最终结果
        with self.segment_lock:
            final_text = " ".join([seg.punc_text or seg.asr_text for seg in self.completed_segments]).strip()

        print("\n" + "=" * 50)
        print("实时转写结束")
        print("=" * 50)
        if final_text:
            print(f"\n最终转写结果:\n{final_text}")
        else:
            print("\n未检测到有效语音内容")

        # 归还所有模型到对象池
        self._return_all_models()

        # 返回处理结果
        return {
            "text": final_text,
            "segments": self.completed_segments
        }

    def stop(self):
        """停止所有处理线程"""
        self.stop_event.set()
        # 发送结束标记
        self.finish_audio_input()

    def _return_all_models(self):
        """归还所有模型到对象池"""
        try:
            if self.vad_pooled_object is not None:
                self.pool_manager.return_vad_model(self.vad_pooled_object)
                self.vad_pooled_object = None
                self.vad_model = None

            if self.asr_pooled_object is not None:
                self.pool_manager.return_asr_model(self.asr_pooled_object)
                self.asr_pooled_object = None
                self.asr_model = None

            if self.asr_streaming_pooled_object is not None:
                self.pool_manager.return_asr_streaming_model(self.asr_streaming_pooled_object)
                self.asr_streaming_pooled_object = None
                self.asr_streaming_model = None

            if self.punc_pooled_object is not None:
                self.pool_manager.return_punc_model(self.punc_pooled_object)
                self.punc_pooled_object = None
                self.punc_model = None

            print("所有模型已归还到对象池")
        except Exception as e:
            print(f"归还模型异常: {e}")

    def _vad_processing_thread(self):
        """VAD处理线程，检测语音段并创建/管理SpeechSegment对象"""
        print("VAD处理线程启动")
        vad_cache = {}  # 为当前会话初始化VAD缓存
        queue_timeout = RECORD_CHUNK_SIZE_MS / 1000  # 预先计算队列超时时间

        while not self.stop_event.is_set():
            # 从队列获取音频块
            try:
                audio_chunk = self.audio_chunks_queue.get(timeout=queue_timeout)

                # 结束标记
                if audio_chunk is None:  # 来自录音线程的哨兵值
                    # 处理可能尚未完成的语音段
                    self._finalize_current_speech_segment()

                    # 指示VAD模型处理其缓存中所有剩余的音频
                    self._process_vad_input(
                        np.array([], dtype=np.float32),
                        vad_cache,
                        is_final=True
                    )
                    break  # 退出VAD线程循环

                # 处理音频块
                self._process_vad_input(
                    audio_chunk,
                    vad_cache,
                    is_final=False
                )
            except queue.Empty:
                continue  # 没有新的音频块，等待
            except Exception as e:
                print(f"\nVAD处理线程异常: {e}")
                continue

        print("\nVAD处理线程结束")

    def _process_vad_input(self, audio_input: np.ndarray, vad_cache: dict, is_final: bool):
        """
        使用VAD处理给定的audio_input，检测语音段并管理SpeechSegment
        
        参数:
            audio_input: 输入音频数据
            vad_cache: VAD模型缓存
            is_final: 是否为最后一块音频
        """
        # 如果没有音频数据，直接返回
        if len(audio_input) == 0:
            return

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
            return

        # 检查VAD结果并处理
        vad_events_detected = False
        if vad_result and isinstance(vad_result, list):
            result_dict = vad_result[0]
            if isinstance(result_dict, dict) and 'value' in result_dict:
                segments_ms = result_dict['value']
                if segments_ms:
                    vad_events_detected = True
                    # 处理每个检测到的语音段
                    for seg_ms in segments_ms:
                        abs_start_ms, abs_end_ms = seg_ms

                        # 处理四种VAD输出情况
                        if abs_start_ms >= 0 and abs_end_ms >= 0:
                            # 1. 完整语音段：开始->结束
                            duration_ms = abs_end_ms - abs_start_ms
                            start_time_srt = AudioUtil.ms_to_timecode(abs_start_ms)
                            end_time_srt = AudioUtil.ms_to_timecode(abs_end_ms)
                            print(
                                f"\r[VAD] 检测到完整语音段: {start_time_srt} - {end_time_srt} (时长: {duration_ms}ms)",
                                flush=True)

                            self._handle_speech_start(abs_start_ms)
                            self._handle_speech_end(abs_end_ms)

                        elif abs_start_ms >= 0 and abs_end_ms == -1:
                            # 2. 只有起始点：开始语音
                            self._handle_speech_start(abs_start_ms)
                            start_time_srt = AudioUtil.ms_to_timecode(abs_start_ms)
                            print(f"\r[VAD] 语音开始: {start_time_srt}", flush=True)

                        elif abs_start_ms == -1 and abs_end_ms >= 0:
                            # 3. 只有结束点：结束语音
                            self._handle_speech_end(abs_end_ms)
                            end_time_srt = AudioUtil.ms_to_timecode(abs_end_ms)
                            print(f"\r[VAD] 语音结束: {end_time_srt}", flush=True)

        # 如果没有VAD事件但有活跃语音段，持续拉取新音频
        if not vad_events_detected and self.current_speech_segment is not None:
            with self.segment_lock:
                self._update_current_speech_segment_audio()

    def _handle_speech_start(self, start_ms):
        """处理语音开始事件"""
        with self.segment_lock:
            # 如果之前有未完成的语音段，先完成它
            if self.current_speech_segment is not None:
                self._finalize_current_speech_segment()

            # 创建新的语音段
            self.current_speech_segment = SpeechSegment()
            self.current_speech_segment.set_start_time(start_ms)

            # 重置ASR流式缓存
            self.asr_streaming_cache = {}

            # 主动从缓存拉取从开始时间到当前的所有音频数据
            historical_audio = self.audio_cache.get_audio_range(start_ms)
            if len(historical_audio) > 0:
                print(f"[语音段] 从缓存拉取历史音频数据: {len(historical_audio)} 样本")
                self.current_speech_segment.append_audio(
                    historical_audio,
                    asr_streaming_model=self.asr_streaming_model,
                    punc_model=self.punc_model,
                    asr_streaming_cache=self.asr_streaming_cache
                )

    def _handle_speech_end(self, end_ms):
        """处理语音结束事件"""
        with self.segment_lock:
            if self.current_speech_segment is not None:
                self.current_speech_segment.set_end_time(end_ms)

                # 拉取从当前音频时间到VAD结束时间的剩余音频数据
                current_audio_end_time = self.current_speech_segment.get_current_audio_end_time()

                if current_audio_end_time < end_ms:
                    remaining_audio = self.audio_cache.get_audio_range(current_audio_end_time, end_ms)
                    if len(remaining_audio) > 0:
                        print(f"[语音段] 拉取剩余音频数据: {len(remaining_audio)} 样本")
                        self.current_speech_segment.append_audio(
                            remaining_audio,
                            asr_streaming_model=self.asr_streaming_model,
                            punc_model=self.punc_model,
                            asr_streaming_cache=self.asr_streaming_cache
                        )

                # 触发最终ASR处理
                if len(self.current_speech_segment.audio) > 0:
                    self.current_speech_segment.finalize_transcription(
                        asr_streaming_model=self.asr_streaming_model,
                        punc_model=self.punc_model,
                        asr_streaming_cache=self.asr_streaming_cache,
                        asr_model=self.asr_model
                    )
                    print(f"[语音段] 语音结束，总音频长度: {len(self.current_speech_segment.audio)} 样本")
                else:
                    print(f"[语音段] 语音结束，但没有收集到音频数据")

                # 完成语音段
                self._finalize_current_speech_segment()
            else:
                print(f"[VAD警告] 收到语音结束信号，但没有活跃的语音段")

    def _update_current_speech_segment_audio(self):
        """更新当前语音段的音频数据，拉取新的音频"""
        if self.current_speech_segment is None:
            return

        # 获取当前语音段的音频结束时间
        current_audio_end_time = self.current_speech_segment.get_current_audio_end_time()

        # 获取缓存中的最新时间
        latest_time = self.audio_cache.get_latest_time_ms()

        # 如果有新音频可拉取
        if current_audio_end_time < latest_time:
            new_audio = self.audio_cache.get_audio_range(current_audio_end_time, latest_time)
            if len(new_audio) > 0:
                self.current_speech_segment.append_audio(
                    new_audio,
                    asr_streaming_model=self.asr_streaming_model,
                    punc_model=self.punc_model,
                    asr_streaming_cache=self.asr_streaming_cache
                )

    def _finalize_current_speech_segment(self):
        """完成当前语音段并添加到完成列表"""
        if self.current_speech_segment is not None:
            # 获取识别结果
            start_time_srt = AudioUtil.ms_to_timecode(self.current_speech_segment.start_ms)
            end_time_srt = AudioUtil.ms_to_timecode(self.current_speech_segment.end_ms)
            final_text = self.current_speech_segment.punc_text or self.current_speech_segment.asr_text

            if final_text and final_text.strip():
                print(f"\n[语音段完成] 时间: {start_time_srt} - {end_time_srt}")
                print(f"[语音段完成] 最终文本: {final_text}")
                print("=" * 80)

                # 添加到完成列表
                self.completed_segments.append(self.current_speech_segment)

            # 清空当前语音段
            self.current_speech_segment = None

    # 添加重置识别结果的方法
    def reset_text(self):
        """重置累积的识别结果"""
        with self.segment_lock:
            self.completed_segments = []
            self.current_speech_segment = None
        self.asr_streaming_cache = {}
        return True
