package com.ht.cloud.utils.gps;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

/**
 * HEX数据解码器
 * 解析以0x7E开头和结尾的数据包
 */
@Slf4j
public class HexDataDecoder extends ByteToMessageDecoder {
    
    // 协议标识符：0x7E
    private static final byte FRAME_FLAG = 0x7E;
    
    @Override
    protected void decode(ChannelHandlerContext ctx, ByteBuf in, List<Object> out) throws Exception {
        // 标记读取位置
        in.markReaderIndex();
        
        // 可读字节数
        int readableBytes = in.readableBytes();
        
        // 至少需要3个字节（起始标志 + 至少1字节数据 + 结束标志）
        if (readableBytes < 3) {
            return;
        }
        
        // 查找起始标志0x7E
        int startIndex = -1;
        for (int i = in.readerIndex(); i < in.writerIndex(); i++) {
            if (in.getByte(i) == FRAME_FLAG) {
                startIndex = i;
                break;
            }
        }
        
        // 没有找到起始标志
        if (startIndex == -1) {
            // 丢弃所有数据
            in.skipBytes(readableBytes);
            return;
        }
        
        // 跳过起始标志之前的数据
        if (startIndex > in.readerIndex()) {
            in.skipBytes(startIndex - in.readerIndex());
        }
        
        // 查找结束标志0x7E（从起始标志的下一个字节开始查找）
        int endIndex = -1;
        for (int i = in.readerIndex() + 1; i < in.writerIndex(); i++) {
            if (in.getByte(i) == FRAME_FLAG) {
                endIndex = i;
                break;
            }
        }
        
        // 没有找到结束标志，等待更多数据
        if (endIndex == -1) {
            in.resetReaderIndex();
            return;
        }
        
        // 计算完整数据包长度（包括起始和结束标志）
        int frameLength = endIndex - in.readerIndex() + 1;
        
        // 读取完整数据包
        byte[] frame = new byte[frameLength];
        in.readBytes(frame);
        
        // 将数据包传递给下一个处理器
        out.add(frame);
        
        log.debug("解码完成，数据包长度: {} 字节", frameLength);
    }
    
    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        log.error("解码器异常", cause);
        ctx.close();
    }
}

