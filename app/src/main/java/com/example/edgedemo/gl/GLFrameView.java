package com.example.edgedemo.gl;

import android.content.Context;
import android.opengl.GLSurfaceView;
import android.util.AttributeSet;

public class GLFrameView extends GLSurfaceView {
    private final GLFrameRenderer renderer;

    public GLFrameView(Context context) {
        super(context);
        setEGLContextClientVersion(2);
        renderer = new GLFrameRenderer();
        setRenderer(renderer);
        setRenderMode(GLSurfaceView.RENDERMODE_WHEN_DIRTY);
    }

    public GLFrameView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setEGLContextClientVersion(2);
        renderer = new GLFrameRenderer();
        setRenderer(renderer);
        setRenderMode(GLSurfaceView.RENDERMODE_WHEN_DIRTY);
    }

    public void updateFrame(byte[] rgba, int width, int height) {
        renderer.updateFrame(rgba, width, height);
        requestRender();
    }
}
