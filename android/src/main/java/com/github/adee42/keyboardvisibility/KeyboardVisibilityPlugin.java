package com.github.adee42.keyboardvisibility;

import android.app.Activity;
import android.app.Application;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import io.flutter.embedding.engine.plugins.FlutterPlugin;
import io.flutter.embedding.engine.plugins.activity.ActivityAware;
import io.flutter.embedding.engine.plugins.activity.ActivityPluginBinding;
import io.flutter.plugin.common.EventChannel;
import io.flutter.plugin.common.EventChannel.EventSink;
import io.flutter.plugin.common.EventChannel.StreamHandler;

/**
 * KeyboardVisibilityPlugin - 兼容新旧版Flutter
 */
public class KeyboardVisibilityPlugin implements FlutterPlugin, ActivityAware, StreamHandler,
        Application.ActivityLifecycleCallbacks, ViewTreeObserver.OnGlobalLayoutListener {

    private static final String STREAM_CHANNEL_NAME = "github.com/adee42/flutter_keyboard_visibility";

    @Nullable
    private View mainView;

    @Nullable
    private EventSink eventsSink;

    @Nullable
    private Activity activity;

    @Nullable
    private Application application;

    private boolean isVisible;

    // ============= FlutterPlugin 接口实现 =============

    @Override
    public void onAttachedToEngine(@NonNull FlutterPluginBinding binding) {
        // 创建事件通道
        final EventChannel eventChannel = new EventChannel(binding.getBinaryMessenger(), STREAM_CHANNEL_NAME);
        eventChannel.setStreamHandler(this);
    }

    @Override
    public void onDetachedFromEngine(@NonNull FlutterPluginBinding binding) {
        // 清理事件通道
        eventsSink = null;
    }

    // ============= ActivityAware 接口实现 =============

    @Override
    public void onAttachedToActivity(@NonNull ActivityPluginBinding binding) {
        this.activity = binding.getActivity();
        this.application = this.activity.getApplication();

        // 注册Activity生命周期回调
        if (application != null) {
            application.registerActivityLifecycleCallbacks(this);
        }

        // 初始化键盘监听
        setupKeyboardListener();
    }

    @Override
    public void onDetachedFromActivityForConfigChanges() {
        // 配置变更时先清理
        onDetachedFromActivity();
    }

    @Override
    public void onReattachedToActivityForConfigChanges(@NonNull ActivityPluginBinding binding) {
        // 配置变更后重新附加
        onAttachedToActivity(binding);
    }

    @Override
    public void onDetachedFromActivity() {
        // 取消监听
        unregisterListener();

        // 取消生命周期回调
        if (application != null && activity != null) {
            application.unregisterActivityLifecycleCallbacks(this);
        }

        this.activity = null;
        this.application = null;
    }

    // ============= StreamHandler 接口实现 =============

    @Override
    public void onListen(Object arguments, EventSink eventsSink) {
        this.eventsSink = eventsSink;

        // 如果键盘已经可见，立即通知
        if (isVisible && eventsSink != null) {
            eventsSink.success(1);
        }
    }

    @Override
    public void onCancel(Object arguments) {
        this.eventsSink = null;
    }

    // ============= ViewTreeObserver.OnGlobalLayoutListener 实现 =============

    @Override
    public void onGlobalLayout() {
        if (mainView == null || eventsSink == null) {
            return;
        }

        Rect r = new Rect();
        mainView.getWindowVisibleDisplayFrame(r);

        // 检查屏幕可见部分是否小于85%
        int screenHeight = mainView.getRootView().getHeight();
        if (screenHeight > 0) {
            boolean newState = ((double) r.height() / (double) screenHeight) < 0.85;

            if (newState != isVisible) {
                isVisible = newState;
                if (eventsSink != null) {
                    eventsSink.success(isVisible ? 1 : 0);
                }
            }
        }
    }

    // ============= Application.ActivityLifecycleCallbacks 实现 =============

    @Override
    public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
        // 不需要处理
    }

    @Override
    public void onActivityStarted(Activity activity) {
        // 当当前Activity启动时，设置键盘监听
        if (activity == this.activity) {
            setupKeyboardListener();
        }
    }

    @Override
    public void onActivityResumed(Activity activity) {
        // 不需要处理
    }

    @Override
    public void onActivityPaused(Activity activity) {
        // 不需要处理
    }

    @Override
    public void onActivityStopped(Activity activity) {
        // 当当前Activity停止时，取消监听
        if (activity == this.activity) {
            unregisterListener();
        }
    }

    @Override
    public void onActivitySaveInstanceState(Activity activity, Bundle outState) {
        // 不需要处理
    }

    @Override
    public void onActivityDestroyed(Activity activity) {
        if (activity == this.activity) {
            unregisterListener();
        }
    }

    // ============= 私有辅助方法 =============

    private void setupKeyboardListener() {
        if (activity == null) {
            return;
        }

        try {
            View contentView = activity.findViewById(android.R.id.content);
            if (contentView instanceof ViewGroup) {
                mainView = ((ViewGroup) contentView).getChildAt(0);
                if (mainView != null) {
                    mainView.getViewTreeObserver().addOnGlobalLayoutListener(this);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void unregisterListener() {
        if (mainView != null) {
            mainView.getViewTreeObserver().removeOnGlobalLayoutListener(this);
            mainView = null;
        }
    }

}