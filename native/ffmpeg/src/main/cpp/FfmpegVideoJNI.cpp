#include <jni.h>
#include <android/log.h>
#include <android/native_window.h>
#include <android/native_window_jni.h>
#include <string>
#include <vector>
#include <mutex>

extern "C" {
#include <libavcodec/avcodec.h>
#include <libavutil/imgutils.h>
#include <libavutil/opt.h>
#include <libswscale/swscale.h>
}

#define TAG "LumioFFmpegVideoJNI"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)
#define LOGW(...) __android_log_print(ANDROID_LOG_WARN, TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

struct DecoderContext {
    AVCodecContext* codecContext = nullptr;
    AVPacket* packet = nullptr;
    AVFrame* frame = nullptr;
    struct SwsContext* swsContext = nullptr;
    int srcWidth = 0;
    int srcHeight = 0;
    int srcFormat = -1;
    std::mutex decodeMutex;

    ~DecoderContext() {
        if (swsContext) {
            sws_freeContext(swsContext);
            swsContext = nullptr;
        }
        if (frame) {
            av_frame_free(&frame);
            frame = nullptr;
        }
        if (packet) {
            av_packet_free(&packet);
            packet = nullptr;
        }
        if (codecContext) {
            avcodec_free_context(&codecContext);
            codecContext = nullptr;
        }
    }
};

extern "C" {

JNIEXPORT jboolean JNICALL
Java_org_lumio_native_ffmpeg_FfmpegVideoDecoder_nativeIsCodecSupported(
    JNIEnv* env,
    jclass clazz,
    jstring codecName
) {
    if (!codecName) return JNI_FALSE;
    const char* cName = env->GetStringUTFChars(codecName, nullptr);
    const AVCodec* codec = avcodec_find_decoder_by_name(cName);
    env->ReleaseStringUTFChars(codecName, cName);
    return codec != nullptr ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jlong JNICALL
Java_org_lumio_native_ffmpeg_FfmpegVideoDecoder_nativeInit(
    JNIEnv* env,
    jobject thiz,
    jstring codecName,
    jbyteArray extraData
) {
    if (!codecName) return 0;
    const char* cName = env->GetStringUTFChars(codecName, nullptr);
    const AVCodec* codec = avcodec_find_decoder_by_name(cName);
    if (!codec) {
        LOGE("Decoder not found for: %s", cName);
        env->ReleaseStringUTFChars(codecName, cName);
        return 0;
    }
    LOGI("Found native FFmpeg decoder: %s (%s)", codec->name, codec->long_name);
    env->ReleaseStringUTFChars(codecName, cName);

    auto* ctx = new DecoderContext();
    ctx->codecContext = avcodec_alloc_context3(codec);
    if (!ctx->codecContext) {
        delete ctx;
        return 0;
    }

    // Configure multi-threaded frame/slice decoding (0 = auto-detect cores)
    ctx->codecContext->thread_count = 0;
    ctx->codecContext->thread_type = FF_THREAD_FRAME | FF_THREAD_SLICE;

    // Handle extra data (e.g. SPS/PPS / VPS) if provided
    if (extraData) {
        jsize extraSize = env->GetArrayLength(extraData);
        if (extraSize > 0) {
            ctx->codecContext->extradata_size = extraSize;
            ctx->codecContext->extradata = (uint8_t*)av_mallocz(extraSize + AV_INPUT_BUFFER_PADDING_SIZE);
            if (ctx->codecContext->extradata) {
                jbyte* bytes = env->GetByteArrayElements(extraData, nullptr);
                memcpy(ctx->codecContext->extradata, bytes, extraSize);
                env->ReleaseByteArrayElements(extraData, bytes, JNI_ABORT);
            }
        }
    }

    if (avcodec_open2(ctx->codecContext, codec, nullptr) < 0) {
        LOGE("Failed to open codec context for: %s", codec->name);
        delete ctx;
        return 0;
    }

    ctx->packet = av_packet_alloc();
    ctx->frame = av_frame_alloc();
    if (!ctx->packet || !ctx->frame) {
        delete ctx;
        return 0;
    }

    return reinterpret_cast<jlong>(ctx);
}

JNIEXPORT jint JNICALL
Java_org_lumio_native_ffmpeg_FfmpegVideoDecoder_nativeDecode(
    JNIEnv* env,
    jobject thiz,
    jlong handle,
    jobject inputBuffer,
    jint inputSize,
    jlong timeUs,
    jintArray outputMetadata
) {
    if (!handle) return -1;
    auto* ctx = reinterpret_cast<DecoderContext*>(handle);
    std::lock_guard<std::mutex> lock(ctx->decodeMutex);

    uint8_t* bufferPtr = nullptr;
    if (inputBuffer && inputSize > 0) {
        bufferPtr = (uint8_t*)env->GetDirectBufferAddress(inputBuffer);
    }

    av_packet_unref(ctx->packet);
    if (bufferPtr && inputSize > 0) {
        ctx->packet->data = bufferPtr;
        ctx->packet->size = inputSize;
        ctx->packet->pts = timeUs;
    } else {
        ctx->packet->data = nullptr;
        ctx->packet->size = 0;
    }

    int ret = avcodec_send_packet(ctx->codecContext, ctx->packet);
    if (ret < 0 && ret != AVERROR(EAGAIN) && ret != AVERROR_EOF) {
        return ret;
    }

    ret = avcodec_receive_frame(ctx->codecContext, ctx->frame);
    if (ret == 0) {
        if (outputMetadata) {
            jint meta[3];
            meta[0] = ctx->frame->width;
            meta[1] = ctx->frame->height;
            meta[2] = ctx->frame->format;
            env->SetIntArrayRegion(outputMetadata, 0, 3, meta);
        }
        return 0;
    } else if (ret == AVERROR(EAGAIN)) {
        return 1;
    } else if (ret == AVERROR_EOF) {
        return 2;
    }

    return ret;
}

JNIEXPORT jint JNICALL
Java_org_lumio_native_ffmpeg_FfmpegVideoDecoder_nativeRenderToSurface(
    JNIEnv* env,
    jobject thiz,
    jlong handle,
    jobject surface
) {
    if (!handle || !surface) return -1;
    auto* ctx = reinterpret_cast<DecoderContext*>(handle);
    std::lock_guard<std::mutex> lock(ctx->decodeMutex);

    if (!ctx->frame || !ctx->frame->data[0] || ctx->frame->width <= 0 || ctx->frame->height <= 0) {
        return -2;
    }

    ANativeWindow* window = ANativeWindow_fromSurface(env, surface);
    if (!window) {
        return -3;
    }

    int width = ctx->frame->width;
    int height = ctx->frame->height;

    ANativeWindow_setBuffersGeometry(window, width, height, WINDOW_FORMAT_RGBA_8888);

    ANativeWindow_Buffer buffer;
    if (ANativeWindow_lock(window, &buffer, nullptr) < 0) {
        ANativeWindow_release(window);
        return -4;
    }

    if (!ctx->swsContext || ctx->srcWidth != width || ctx->srcHeight != height || ctx->srcFormat != ctx->frame->format) {
        if (ctx->swsContext) {
            sws_freeContext(ctx->swsContext);
        }
        ctx->srcWidth = width;
        ctx->srcHeight = height;
        ctx->srcFormat = ctx->frame->format;
        ctx->swsContext = sws_getContext(
            width, height, (AVPixelFormat)ctx->frame->format,
            width, height, AV_PIX_FMT_RGBA,
            SWS_FAST_BILINEAR, nullptr, nullptr, nullptr
        );
    }

    if (ctx->swsContext) {
        uint8_t* dstData[4] = { (uint8_t*)buffer.bits, nullptr, nullptr, nullptr };
        int dstLinesize[4] = { buffer.stride * 4, 0, 0, 0 };
        sws_scale(ctx->swsContext, ctx->frame->data, ctx->frame->linesize, 0, height, dstData, dstLinesize);
    }

    ANativeWindow_unlockAndPost(window);
    ANativeWindow_release(window);
    return 0;
}

JNIEXPORT void JNICALL
Java_org_lumio_native_ffmpeg_FfmpegVideoDecoder_nativeFlush(
    JNIEnv* env,
    jobject thiz,
    jlong handle
) {
    if (!handle) return;
    auto* ctx = reinterpret_cast<DecoderContext*>(handle);
    std::lock_guard<std::mutex> lock(ctx->decodeMutex);
    if (ctx->codecContext) {
        avcodec_flush_buffers(ctx->codecContext);
    }
}

JNIEXPORT void JNICALL
Java_org_lumio_native_ffmpeg_FfmpegVideoDecoder_nativeRelease(
    JNIEnv* env,
    jobject thiz,
    jlong handle
) {
    if (!handle) return;
    auto* ctx = reinterpret_cast<DecoderContext*>(handle);
    delete ctx;
}

} // extern "C"
