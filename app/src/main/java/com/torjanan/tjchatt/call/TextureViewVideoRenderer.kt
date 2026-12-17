package com.torjanan.tjchatt.call

import android.content.Context
import android.graphics.Point
import android.graphics.SurfaceTexture
import android.os.Looper
import android.util.AttributeSet
import android.view.TextureView
import org.webrtc.EglBase
import org.webrtc.EglRenderer
import org.webrtc.GlRectDrawer
import org.webrtc.RendererCommon
import org.webrtc.ThreadUtils
import org.webrtc.VideoFrame
import org.webrtc.VideoSink
import java.util.concurrent.CountDownLatch

/**
 * Hardware-accelerated WebRTC [VideoSink] backed by [TextureView] instead of [android.view.SurfaceView].
 *
 * Unlike `SurfaceView`, `TextureView` participates in the standard Android/Compose view hierarchy,
 * so it is never occluded by sibling `Scaffold`/`NavHost` backgrounds or Compose gradients/clips
 * when overlaid inside full-screen call sheets or rounded Picture-in-Picture previews.
 */
class TextureViewVideoRenderer @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : TextureView(context, attrs), TextureView.SurfaceTextureListener, VideoSink {

    private val eglRenderer = EglRenderer("TjTextureRenderer")
    private val videoLayoutMeasure = RendererCommon.VideoLayoutMeasure()
    private val layoutLock = Any()

    private var rendererEvents: RendererCommon.RendererEvents? = null
    private var isInitialized = false
    private var isFirstFrameRendered = false
    private var rotatedFrameWidth = 0
    private var rotatedFrameHeight = 0
    private var frameRotation = 0

    init {
        isOpaque = false
        surfaceTextureListener = this
    }

    fun init(
        sharedContext: EglBase.Context,
        rendererEvents: RendererCommon.RendererEvents?
    ) {
        ThreadUtils.checkIsOnMainThread()
        if (isInitialized) return
        this.rendererEvents = rendererEvents
        synchronized(layoutLock) {
            isFirstFrameRendered = false
            rotatedFrameWidth = 0
            rotatedFrameHeight = 0
            frameRotation = 0
        }
        eglRenderer.init(sharedContext, EglBase.CONFIG_PLAIN, GlRectDrawer())
        eglRenderer.clearImage()
        isInitialized = true
        val existingSurface = surfaceTexture
        if (isAvailable && existingSurface != null) {
            eglRenderer.createEglSurface(existingSurface)
        }
    }

    fun release() {
        ThreadUtils.checkIsOnMainThread()
        if (!isInitialized) return
        isInitialized = false
        rendererEvents = null
        val completionLatch = CountDownLatch(1)
        eglRenderer.releaseEglSurface { completionLatch.countDown() }
        ThreadUtils.awaitUninterruptibly(completionLatch, SURFACE_RELEASE_TIMEOUT_MS)
        eglRenderer.release()
    }

    fun setMirror(mirror: Boolean) {
        eglRenderer.setMirror(mirror)
    }

    fun setScalingType(scalingType: RendererCommon.ScalingType) {
        ThreadUtils.checkIsOnMainThread()
        videoLayoutMeasure.setScalingType(scalingType)
        requestLayout()
    }

    fun setScalingType(
        scalingTypeMatchOrientation: RendererCommon.ScalingType,
        scalingTypeMismatchOrientation: RendererCommon.ScalingType
    ) {
        ThreadUtils.checkIsOnMainThread()
        videoLayoutMeasure.setScalingType(scalingTypeMatchOrientation, scalingTypeMismatchOrientation)
        requestLayout()
    }

    fun clearImage() {
        synchronized(layoutLock) {
            isFirstFrameRendered = false
        }
        eglRenderer.clearImage()
    }

    override fun onFrame(frame: VideoFrame) {
        updateFrameDimensionsAndReportEvents(frame)
        eglRenderer.onFrame(frame)
    }

    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        ThreadUtils.checkIsOnMainThread()
        val size: Point = synchronized(layoutLock) {
            if (rotatedFrameWidth == 0 || rotatedFrameHeight == 0) {
                super.onMeasure(widthSpec, heightSpec)
                return
            }
            videoLayoutMeasure.measure(widthSpec, heightSpec, rotatedFrameWidth, rotatedFrameHeight)
        }
        setMeasuredDimension(size.x, size.y)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        ThreadUtils.checkIsOnMainThread()
        val width = right - left
        val height = bottom - top
        if (width > 0 && height > 0) {
            eglRenderer.setLayoutAspectRatio(width.toFloat() / height.toFloat())
        }
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        ThreadUtils.checkIsOnMainThread()
        if (isInitialized) {
            eglRenderer.createEglSurface(surface)
        }
        if (width > 0 && height > 0) {
            eglRenderer.setLayoutAspectRatio(width.toFloat() / height.toFloat())
        }
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        ThreadUtils.checkIsOnMainThread()
        if (width > 0 && height > 0) {
            eglRenderer.setLayoutAspectRatio(width.toFloat() / height.toFloat())
        }
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        ThreadUtils.checkIsOnMainThread()
        if (isInitialized) {
            val completionLatch = CountDownLatch(1)
            eglRenderer.releaseEglSurface { completionLatch.countDown() }
            ThreadUtils.awaitUninterruptibly(completionLatch, SURFACE_RELEASE_TIMEOUT_MS)
        }
        return true
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {
        // Rendered frames arrive continuously via EglRenderer; no extra polling needed.
    }

    private fun updateFrameDimensionsAndReportEvents(frame: VideoFrame) {
        val frameWidth = frame.rotatedWidth
        val frameHeight = frame.rotatedHeight
        val rotation = frame.rotation
        var notifyFirstFrame = false
        var notifyResolutionChanged = false

        synchronized(layoutLock) {
            if (!isFirstFrameRendered) {
                isFirstFrameRendered = true
                notifyFirstFrame = true
            }
            if (rotatedFrameWidth != frameWidth ||
                rotatedFrameHeight != frameHeight ||
                frameRotation != rotation
            ) {
                rotatedFrameWidth = frameWidth
                rotatedFrameHeight = frameHeight
                frameRotation = rotation
                notifyResolutionChanged = true
            }
        }

        if (notifyFirstFrame || notifyResolutionChanged) {
            postOrRunOnMain {
                if (notifyFirstFrame) {
                    rendererEvents?.onFirstFrameRendered()
                }
                if (notifyResolutionChanged) {
                    rendererEvents?.onFrameResolutionChanged(frameWidth, frameHeight, rotation)
                    requestLayout()
                }
            }
        }
    }

    private fun postOrRunOnMain(action: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action()
        } else {
            post(action)
        }
    }

    private companion object {
        const val SURFACE_RELEASE_TIMEOUT_MS = 500L
    }
}
