import io
import threading
import time
from pathlib import Path

import numpy as np
import pyaudio
import soundfile as sf
import yaml

# 加载配置
with open(Path(__file__).parent.parent.absolute() / "config.yaml", 'r', encoding='utf-8') as f:
    config = yaml.safe_load(f)

from audio_file_processor import process_audio_separation
from audio_stream_processor import RealtimeStreamingProcessor
from utils import get_hotwords
from utils.audio_util import AudioUtil

# 录音配置
streaming_config = config['streaming']
RATE = streaming_config['sample_rate']  # 采样率
RECORD_CHUNK_SIZE_MS = streaming_config['record_chunk_size_ms']  # 录音块大小(毫秒)
RECORD_CHUNK = AudioUtil.ms_to_samples(RECORD_CHUNK_SIZE_MS, RATE)  # 自动计算每次读取的音频帧数


def record_audio_from_microphone(processor: RealtimeStreamingProcessor):
    """
    从麦克风录音并将音频数据发送给处理器
    
    参数:
        processor: 音频处理器实例
    """
    print("录音线程启动")
    p = pyaudio.PyAudio()
    stream = None

    try:
        stream = p.open(
            format=pyaudio.paInt16,  # 采样位数
            channels=1,  # 单声道
            rate=RATE,
            input=True,
            frames_per_buffer=RECORD_CHUNK
        )

        print("开始录音...")

        while True:
            # 读取音频块
            audio_data = stream.read(RECORD_CHUNK, exception_on_overflow=False)

            # 将原始音频字节数据转换为归一化的 float32 类型音频数据
            audio_chunk = np.frombuffer(audio_data, dtype=np.int16).astype(np.float32) / 32768.0

            # 发送给处理器
            processor.add_audio_chunk(audio_chunk)

            # 检查是否需要停止
            if processor.stop_event.is_set():
                break

    except Exception as e:
        print(f"\n录音线程异常: {e}")
    finally:
        if stream:
            stream.stop_stream()
            stream.close()
        p.terminate()

        # 标记音频输入结束
        processor.stop()
        print("\n录音线程结束")


def simulate_audio_stream_from_file(audio_file: Path, processor: RealtimeStreamingProcessor):
    """
    从文件模拟音频流并将音频数据发送给处理器
    
    参数:
        audio_file: 音频文件路径
        processor: 音频处理器实例
    """
    print("模拟音频流线程启动")

    try:
        # 获取音频数据，应用音频增强处理
        audio_bytes = AudioUtil.convert_to_wav(str(audio_file))

        # 使用io.BytesIO避免创建中间临时文件
        with io.BytesIO(audio_bytes) as audio_buffer:
            # 直接从内存缓冲区读取音频数据
            speech, sample_rate = sf.read(audio_buffer)

        # 计算每个音频块的样本数
        chunk_samples = RECORD_CHUNK
        total_samples = len(speech)
        num_chunks = total_samples // chunk_samples

        print(f"开始模拟音频流... 总样本数: {total_samples}, 块大小: {chunk_samples}, 块数: {num_chunks}")

        # 模拟实时流式处理，按块读取音频数据
        for i in range(num_chunks):
            if processor.stop_event.is_set():
                break

            # 切分当前音频块
            start_idx = i * chunk_samples
            end_idx = start_idx + chunk_samples
            audio_chunk = speech[start_idx:end_idx]

            # 发送给处理器
            processor.add_audio_chunk(audio_chunk)

            # 模拟实时处理的速度
            chunk_duration = chunk_samples / sample_rate
            time.sleep(chunk_duration * 0.01)  # 1/n代表加速倍速

            # 定期打印进度
            if i % 10 == 0:
                progress = (i / num_chunks) * 100
                print(f"\r模拟进度: {progress:.1f}% (块 {i}/{num_chunks})", end="", flush=True)

        # 处理可能的剩余样本
        if total_samples % chunk_samples > 0 and not processor.stop_event.is_set():
            start_idx = num_chunks * chunk_samples
            audio_chunk = speech[start_idx:]
            processor.add_audio_chunk(audio_chunk)

        print("\n模拟音频流完成")

    except Exception as e:
        print(f"\n模拟音频流线程异常: {e}")
        import traceback
        traceback.print_exc()
    finally:
        print("\n模拟音频流线程结束")


# 程序入口函数
def main():
    # 预定义输入文件和输出路径
    output_dir_path = base_path = Path(r"E:\语音分离测试")
    audio_file_path = base_path / "新闻联播测试.mp3"

    # 获取热词
    get_hotwords()

    # 测试选择菜单
    print("=" * 50)
    print("语音识别测试程序")
    print("=" * 50)
    print("1. 直接处理媒体文件")
    print("2. 模拟流式转写媒体文件")
    print("3. 实时录音并转写")
    print("0. 退出")

    choice = input("请选择功能 (0-3): ")

    if choice == "1":
        print("=" * 50)
        print("测试1: 直接处理媒体文件")
        print("=" * 50)
        # 记录开始时间
        start_time = time.time()

        # 执行直接转写和说话人分离
        print(f"开始测试直接处理: {audio_file_path}")
        process_audio_separation(audio_file_path, output_dir_path)

        # 计算并显示程序执行时间
        end_time = time.time()
        execution_time = end_time - start_time
        seconds = int(execution_time)
        milliseconds = int((execution_time - seconds) * 1000)
        print(f"直接处理测试耗时: {seconds}秒{milliseconds}毫秒")

    elif choice == "2":
        print("\n" + "=" * 50)
        print("测试2: 模拟流式转写媒体文件")
        print("=" * 50)

        # 记录开始时间
        start_time = time.time()

        # 创建流式处理器
        processor = RealtimeStreamingProcessor()

        # 启动处理器
        processor.start_processing()

        # 创建并启动模拟音频流线程
        audio_thread = threading.Thread(
            target=simulate_audio_stream_from_file,
            args=(audio_file_path, processor),
            daemon=True
        )
        audio_thread.start()

        print("模拟流式转写已开始，按Ctrl+C终止...")

        try:
            # 等待处理完成
            result = processor.wait_for_completion()
        except KeyboardInterrupt:
            print("\n用户中断，正在停止...")
        finally:
            # 标记音频输入结束
            processor.stop()

            # 等待音频线程结束
            if audio_thread.is_alive():
                audio_thread.join(timeout=2)

            # 计算并显示程序执行时间
            end_time = time.time()
            execution_time = end_time - start_time
            seconds = int(execution_time)
            milliseconds = int((execution_time - seconds) * 1000)
            print(f"流式转写测试耗时: {seconds}秒{milliseconds}毫秒")

    elif choice == "3":
        print("\n" + "=" * 50)
        print("测试3: 实时录音并转写")
        print("=" * 50)

        # 创建流式处理器
        processor = RealtimeStreamingProcessor()

        # 启动处理器
        processor.start_processing()

        # 创建并启动录音线程
        recording_thread = threading.Thread(
            target=record_audio_from_microphone,
            args=(processor,),
            daemon=True
        )
        recording_thread.start()

        print("实时转写已开始，按Ctrl+C终止...")

        # 等待处理完成
        result = processor.wait_for_completion()

        # 等待录音线程结束
        if recording_thread.is_alive():
            recording_thread.join(timeout=2)

    elif choice == "0":
        print("程序已退出")
        return
    else:
        print("无效选择，请重新运行程序")

    print("\n所有测试已完成!")


if __name__ == '__main__':
    main()
