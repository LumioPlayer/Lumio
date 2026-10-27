#include <jni.h>
#include <android/log.h>
#include <android/native_window.h>
#include <android/native_window_jni.h>
#include <string>
#include <vector>
#include <mutex>
#include <algorithm>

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

static constexpr int MAX_FRAME_SLOTS = 16;
static JavaVM* gVm = nullptr;

JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM* vm, void* reserved) {
    gVm = vm;
    return JNI_VERSION_1_6;
}

struct DecoderContext {
    AVCodecContext* codecContext = nullptr;
    AVPacket* packet = nullptr;
    AVFrame* tempFrame = nullptr;
    AVFrame* frames[MAX_FRAME_SLOTS] = {nullptr};
    bool frameInUse[MAX_FRAME_SLOTS] = {false};

    struct SwsContext* swsContext = nullptr;
    int swsSrcWidth = 0;
    int swsSrcHeight = 0;
    int swsSrcFormat = -1;

    ANativeWindow* nativeWindow = nullptr;
    jobject surfaceRef = nullptr;
    int windowWidth = 0;
    int windowHeight = 0;

    int renderedFrameCount = 0;
    std::mutex decodeMutex;

    ~DecoderContext() {
        if (surfaceRef && gVm) {
            JNIEnv* env = nullptr;
            if (gVm->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) == JNI_OK && env) {
                env->DeleteGlobalRef(surfaceRef);
            }
            surfaceRef = nullptr;
        }
        if (nativeWindow) {
            ANativeWindow_release(nativeWindow);
            nativeWindow = nullptr;
        }
        if (swsContext) {
            sws_freeContext(swsContext);
            swsContext = nullptr;
        }
        for (int i = 0; i < MAX_FRAME_SLOTS; i++) {
            if (frames[i]) {
                av_frame_free(&frames[i]);
                frames[i] = nullptr;
            }
            frameInUse[i] = false;
        }
        if (tempFrame) {
            av_frame_free(&tempFrame);
            tempFrame = nullptr;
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
        LOGW("Failed to open codec context with extradata for %s, retrying without extradata...", codec->name);
        if (ctx->codecContext->extradata) {
            av_free(ctx->codecContext->extradata);
            ctx->codecContext->extradata = nullptr;
            ctx->codecContext->extradata_size = 0;
        }
        if (avcodec_open2(ctx->codecContext, codec, nullptr) < 0) {
            LOGE("Failed to open codec context for: %s", codec->name);
            delete ctx;
            return 0;
        }
    }

    ctx->packet = av_packet_alloc();
    ctx->tempFrame = av_frame_alloc();
    for (int i = 0; i < MAX_FRAME_SLOTS; i++) {
        ctx->frames[i] = av_frame_alloc();
        ctx->frameInUse[i] = false;
    }

    if (!ctx->packet || !ctx->tempFrame) {
        delete ctx;
        return 0;
    }

    LOGI("FFmpeg video decoder initialized successfully for %s", codec->name);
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
    jlongArray outputMetadata
) {
    if (!handle) return -1;
    auto* ctx = reinterpret_cast<DecoderContext*>(handle);
    std::lock_guard<std::mutex> lock(ctx->decodeMutex);

    uint8_t* bufferPtr = nullptr;
    if (inputBuffer && inputSize > 0) {
        bufferPtr = (uint8_t*)env->GetDirectBufferAddress(inputBuffer);
    }

    // First, check if there's an already decoded frame ready from previous packets
    int ret = avcodec_receive_frame(ctx->codecContext, ctx->tempFrame);
    if (ret != 0) {
        av_packet_unref(ctx->packet);
        if (bufferPtr && inputSize > 0) {
            ctx->packet->data = bufferPtr;
            ctx->packet->size = inputSize;
            ctx->packet->pts = timeUs;
        } else {
            ctx->packet->data = nullptr;
            ctx->packet->size = 0;
        }

        ret = avcodec_send_packet(ctx->codecContext, ctx->packet);
        if (ret < 0 && ret != AVERROR(EAGAIN) && ret != AVERROR_EOF) {
            if (ret == AVERROR_INVALIDDATA) {
                LOGW("avcodec_send_packet: non-keyframe or partial packet (AVERROR_INVALIDDATA), skipping");
                return 1;
            }
            LOGE("avcodec_send_packet error: %d", ret);
            return ret;
        }

        ret = avcodec_receive_frame(ctx->codecContext, ctx->tempFrame);
    }

    if (ret == 0) {
        // Find an available slot
        int slot = -1;
        for (int i = 0; i < MAX_FRAME_SLOTS; i++) {
            if (!ctx->frameInUse[i]) {
                slot = i;
                break;
            }
        }
        if (slot == -1) {
            return 1;
        }

        av_frame_move_ref(ctx->frames[slot], ctx->tempFrame);
        ctx->frameInUse[slot] = true;

        if (outputMetadata) {
            jlong meta[4];
            meta[0] = ctx->frames[slot]->width;
            meta[1] = ctx->frames[slot]->height;
            meta[2] = slot;
            meta[3] = (ctx->frames[slot]->pts != AV_NOPTS_VALUE) ? ctx->frames[slot]->pts : timeUs;
            env->SetLongArrayRegion(outputMetadata, 0, 4, meta);
        }
        return 0;
    } else if (ret == AVERROR(EAGAIN)) {
        return 1;
    } else if (ret == AVERROR_EOF) {
        return 2;
    } else if (ret == AVERROR_INVALIDDATA) {
        LOGW("avcodec_receive_frame: AVERROR_INVALIDDATA, skipping");
        return 1;
    }

    LOGE("avcodec_receive_frame error: %d", ret);
    return ret;
}

JNIEXPORT jint JNICALL
Java_org_lumio_native_ffmpeg_FfmpegVideoDecoder_nativeRenderToSurface(
    JNIEnv* env,
    jobject thiz,
    jlong handle,
    jobject surface,
    jint slot
) {
    if (!handle || !surface) return -1;
    auto* ctx = reinterpret_cast<DecoderContext*>(handle);
    std::lock_guard<std::mutex> lock(ctx->decodeMutex);

    if (slot < 0 || slot >= MAX_FRAME_SLOTS || !ctx->frameInUse[slot] || !ctx->frames[slot]) {
        LOGW("nativeRenderToSurface: Invalid frame slot %d", slot);
        return -2;
    }

    AVFrame* frame = ctx->frames[slot];
    if (!frame->data[0] || frame->width <= 0 || frame->height <= 0) {
        LOGW("nativeRenderToSurface: Empty frame data in slot %d", slot);
        return -2;
    }

    // Acquire or reuse ANativeWindow
    if (!ctx->surfaceRef || !env->IsSameObject(ctx->surfaceRef, surface)) {
        if (ctx->nativeWindow) {
            ANativeWindow_release(ctx->nativeWindow);
            ctx->nativeWindow = nullptr;
        }
        if (ctx->surfaceRef) {
            env->DeleteGlobalRef(ctx->surfaceRef);
            ctx->surfaceRef = nullptr;
        }
        ctx->nativeWindow = ANativeWindow_fromSurface(env, surface);
        if (!ctx->nativeWindow) {
            LOGE("ANativeWindow_fromSurface failed");
            return -3;
        }
        ctx->surfaceRef = env->NewGlobalRef(surface);
        ctx->windowWidth = 0;
        ctx->windowHeight = 0;
    }

    int width = frame->width;
    int height = frame->height;

    if (ctx->windowWidth != width || ctx->windowHeight != height) {
        if (ANativeWindow_setBuffersGeometry(ctx->nativeWindow, width, height, WINDOW_FORMAT_RGBA_8888) < 0) {
            LOGE("ANativeWindow_setBuffersGeometry failed for %dx%d", width, height);
            return -3;
        }
        ctx->windowWidth = width;
        ctx->windowHeight = height;
    }

    ANativeWindow_Buffer buffer;
    if (ANativeWindow_lock(ctx->nativeWindow, &buffer, nullptr) < 0 || buffer.bits == nullptr) {
        LOGW("ANativeWindow_lock failed");
        if (ctx->nativeWindow) {
            ANativeWindow_release(ctx->nativeWindow);
            ctx->nativeWindow = nullptr;
        }
        if (ctx->surfaceRef) {
            env->DeleteGlobalRef(ctx->surfaceRef);
            ctx->surfaceRef = nullptr;
        }
        return -4;
    }

    if (!ctx->swsContext || ctx->swsSrcWidth != width || ctx->swsSrcHeight != height || ctx->swsSrcFormat != frame->format) {
        if (ctx->swsContext) {
            sws_freeContext(ctx->swsContext);
        }
        ctx->swsSrcWidth = width;
        ctx->swsSrcHeight = height;
        ctx->swsSrcFormat = frame->format;
        ctx->swsContext = sws_getContext(
            width, height, (AVPixelFormat)frame->format,
            width, height, AV_PIX_FMT_RGBA,
            SWS_FAST_BILINEAR, nullptr, nullptr, nullptr
        );
    }

    if (ctx->swsContext) {
        uint8_t* dstData[4] = { (uint8_t*)buffer.bits, nullptr, nullptr, nullptr };
        int dstLinesize[4] = { buffer.stride * 4, 0, 0, 0 };
        sws_scale(ctx->swsContext, frame->data, frame->linesize, 0, height, dstData, dstLinesize);
    }

    ANativeWindow_unlockAndPost(ctx->nativeWindow);

    ctx->renderedFrameCount++;
    if (ctx->renderedFrameCount == 1) {
        LOGI("Successfully rendered first FFmpeg SW video frame to surface: %dx%d (pix_fmt=%d, stride=%d)",
             width, height, frame->format, buffer.stride);
    }

    return 0;
}

JNIEXPORT void JNICALL
Java_org_lumio_native_ffmpeg_FfmpegVideoDecoder_nativeReleaseFrame(
    JNIEnv* env,
    jobject thiz,
    jlong handle,
    jint slot
) {
    if (!handle) return;
    auto* ctx = reinterpret_cast<DecoderContext*>(handle);
    std::lock_guard<std::mutex> lock(ctx->decodeMutex);

    if (slot >= 0 && slot < MAX_FRAME_SLOTS && ctx->frameInUse[slot]) {
        if (ctx->frames[slot]) {
            av_frame_unref(ctx->frames[slot]);
        }
        ctx->frameInUse[slot] = false;
    }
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
    for (int i = 0; i < MAX_FRAME_SLOTS; i++) {
        if (ctx->frameInUse[i]) {
            if (ctx->frames[i]) {
                av_frame_unref(ctx->frames[i]);
            }
            ctx->frameInUse[i] = false;
        }
    }
    if (ctx->tempFrame) {
        av_frame_unref(ctx->tempFrame);
    }
    if (ctx->packet) {
        av_packet_unref(ctx->packet);
    }
}

JNIEXPORT void JNICALL
Java_org_lumio_native_ffmpeg_FfmpegVideoDecoder_nativeClearSurface(
    JNIEnv* env,
    jobject thiz,
    jlong handle
) {
    if (!handle) return;
    auto* ctx = reinterpret_cast<DecoderContext*>(handle);
    std::lock_guard<std::mutex> lock(ctx->decodeMutex);
    if (ctx->nativeWindow) {
        ANativeWindow_release(ctx->nativeWindow);
        ctx->nativeWindow = nullptr;
    }
    if (ctx->surfaceRef) {
        env->DeleteGlobalRef(ctx->surfaceRef);
        ctx->surfaceRef = nullptr;
    }
    ctx->windowWidth = 0;
    ctx->windowHeight = 0;
}

JNIEXPORT void JNICALL
Java_org_lumio_native_ffmpeg_FfmpegVideoDecoder_nativeRelease(
    JNIEnv* env,
    jobject thiz,
    jlong handle
) {
    if (!handle) return;
    auto* ctx = reinterpret_cast<DecoderContext*>(handle);
    {
        std::lock_guard<std::mutex> lock(ctx->decodeMutex);
        if (ctx->nativeWindow) {
            ANativeWindow_release(ctx->nativeWindow);
            ctx->nativeWindow = nullptr;
        }
        if (ctx->surfaceRef) {
            env->DeleteGlobalRef(ctx->surfaceRef);
            ctx->surfaceRef = nullptr;
        }
    }
    delete ctx;
    LOGI("FFmpeg video decoder native resources released");
}

} // extern "C"
