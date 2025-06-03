import time
from pathlib import Path

from audio_file_processor import process_audio_separation
from audio_stream_processor import RealtimeStreamingProcessor
from utils import get_hotwords


# 程序入口函数
def main():
    # 预定义输入文件和输出路径
    output_dir_path = base_path = Path(r"D:\upload\test")
    audio_file_path = base_path / "office-audio-1555462090354814970-1927920104211185664.wav"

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

        # 使用新的RealtimeStreamingProcessor从文件模拟音频流
        RealtimeStreamingProcessor(output_dir_path).start_processing(Path(audio_file_path))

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
        RealtimeStreamingProcessor(output_dir_path).start_processing()
    elif choice == "0":
        print("程序已退出")
        return
    else:
        print("无效选择，请重新运行程序")

    print("\n所有测试已完成!")


if __name__ == '__main__':
    main()
