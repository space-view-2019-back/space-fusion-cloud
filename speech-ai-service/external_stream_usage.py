from pathlib import Path
import numpy as np
import time
import threading
from audio_live_stream_processor import RealtimeStreamingProcessor


# 示例1: 基本的外部流使用
def basic_external_stream_example():
    """基本外部流使用示例"""
    # 初始化处理器
    processor = RealtimeStreamingProcessor(output_dir=Path("./output"))

    # 定义识别结果回调函数
    def on_recognition_result(text: str):
        print(f"识别到: {text}")

    # 启动外部流处理
    processor.start_processing_external_stream(result_callback=on_recognition_result)

    try:
        # 模拟推送音频数据
        for i in range(100):  # 模拟100个音频块
            # 生成模拟音频数据（实际使用中替换为真实音频）
            audio_chunk = np.random.random(1600).astype(np.float32)  # 100ms @ 16kHz

            # 推送音频数据
            success = processor.feed_audio_data(audio_chunk, sample_rate=16000)
            if not success:
                break

            time.sleep(0.1)  # 模拟实时流的间隔

    except KeyboardInterrupt:
        print("用户中断")
    finally:
        # 结束处理并获取最终结果
        result = processor.finish_external_stream()
        print(f"最终结果: {result['text']}")


# 示例2: 从网络流接收音频
def network_stream_example():
    """网络流音频处理示例"""
    import socket

    processor = RealtimeStreamingProcessor(output_dir=Path("./output"))

    def on_result(text: str):
        print(f"网络流识别: {text}")

    processor.start_processing_external_stream(result_callback=on_result)

    # 模拟网络音频接收
    def receive_network_audio():
        # 这里是模拟代码，实际使用中替换为真实的网络接收逻辑
        for i in range(50):
            # 模拟从网络接收音频数据
            network_data = b'\x00' * 3200  # 模拟音频字节数据
            processor.feed_audio_data(network_data)
            time.sleep(0.1)

    # 在单独线程中接收网络音频
    audio_thread = threading.Thread(target=receive_network_audio, daemon=True)
    audio_thread.start()

    # 等待处理完成
    audio_thread.join()
    result = processor.finish_external_stream()
    print(f"网络流最终结果: {result['text']}")


# 示例3: 从文件流式读取（分块处理大文件）
def file_stream_example():
    """文件流式处理示例"""
    import soundfile as sf

    processor = RealtimeStreamingProcessor(output_dir=Path("./output"))

    results = []

    def collect_results(text: str):
        results.append(text)
        print(f"文件流识别: {text}")

    processor.start_processing_external_stream(result_callback=collect_results)

    # 从音频文件流式读取
    audio_file = "path/to/your/audio.wav"  # 替换为实际文件路径
    chunk_size = 1600  # 每次读取的样本数 (100ms @ 16kHz)

    try:
        with sf.SoundFile(audio_file) as f:
            while True:
                chunk = f.read(chunk_size, dtype=np.float32)
                if len(chunk) == 0:
                    break

                # 推送音频块
                processor.feed_audio_data(chunk, sample_rate=f.samplerate)

                # 模拟实时处理的延迟
                time.sleep(0.1)

    except FileNotFoundError:
        print(f"文件不存在: {audio_file}")
    finally:
        result = processor.finish_external_stream()
        print(f"文件流最终结果: {result['text']}")


# 示例4: WebSocket实时音频流
# def websocket_stream_example():
#     """WebSocket音频流处理示例"""
#     # 需要安装: pip install websockets
#     import asyncio
#     import websockets
#     import json
#
#     async def websocket_audio_handler():
#         processor = RealtimeStreamingProcessor(output_dir=Path("./output"))
#
#         def on_ws_result(text: str):
#             print(f"WebSocket识别: {text}")
#             # 这里可以通过WebSocket发送结果给客户端
#
#         processor.start_processing_external_stream(result_callback=on_ws_result)
#
#         # WebSocket服务器
#         async def handle_client(websocket, path):
#             print("客户端已连接")
#             try:
#                 async for message in websocket:
#                     if isinstance(message, bytes):
#                         # 接收音频数据
#                         processor.feed_audio_data(message)
#                     else:
#                         # 接收控制消息
#                         data = json.loads(message)
#                         if data.get('action') == 'stop':
#                             result = processor.finish_external_stream()
#                             await websocket.send(json.dumps({
#                                 'type': 'final_result',
#                                 'text': result['text']
#                             }))
#                             break
#             except websockets.exceptions.ConnectionClosed:
#                 print("客户端连接关闭")
#             finally:
#                 processor.finish_external_stream()
#
#         # 启动WebSocket服务器
#         start_server = websockets.serve(handle_client, "localhost", 8765)
#         print("WebSocket服务器启动在 ws://localhost:8765")
#         await start_server
#         await asyncio.Future()  # 运行直到手动停止


if __name__ == "__main__":
    print("选择示例:")
    print("1. 基本外部流使用")
    print("2. 网络流示例")
    print("3. 文件流式处理")
    print("4. WebSocket流处理")

    choice = input("请输入选择 (1-4): ")

    if choice == "1":
        basic_external_stream_example()
    elif choice == "2":
        network_stream_example()
    elif choice == "3":
        file_stream_example()
    elif choice == "4":
        asyncio.run(websocket_stream_example())
    else:
        print("无效选择")