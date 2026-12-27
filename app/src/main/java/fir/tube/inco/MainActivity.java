package fir.tube.inco;

import android.app.ActivityManager;
import java.util.List;
import android.app.Activity;
import java.util.UUID;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.*;
import android.widget.FrameLayout;
import android.webkit.WebView;

public class MainActivity extends Activity {
    static WebView sharedWeb;
    private FrameLayout root;
    private android.widget.ProgressBar pageProgress;

    static View fsView;
    static android.webkit.WebChromeClient.CustomViewCallback fsCallback;
    static int fsPrevOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED;

    @Override
    protected void onDestroy() {
    super.onDestroy();
    android.os.Process.killProcess(android.os.Process.myPid());
    }

    private void initControlPanel() {
    try {
        if (root == null) {
            root = new android.widget.FrameLayout(this);
        }

        android.widget.LinearLayout mainLayout = new android.widget.LinearLayout(this);
        mainLayout.setOrientation(android.widget.LinearLayout.VERTICAL);
        mainLayout.setLayoutParams(new android.view.ViewGroup.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT));

        android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
        float density = dm.density;

        int safeMarginPx = (int) (44 * density); 
        int cornerRadius = 0;

        if (android.os.Build.VERSION.SDK_INT >= 31) {
            android.view.RoundedCorner topCorner = getWindowManager().getDefaultDisplay().getRoundedCorner(android.view.RoundedCorner.POSITION_TOP_RIGHT);
            if (topCorner != null) {
                cornerRadius = topCorner.getRadius();
            }
        }

        int finalXY = Math.max(cornerRadius, safeMarginPx);

        android.widget.RelativeLayout topPanel = new android.widget.RelativeLayout(this);
        topPanel.setBackgroundColor(android.graphics.Color.parseColor("#1A1A1A"));
        topPanel.setLayoutParams(new android.widget.LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, finalXY));

        android.widget.TextView menuButton = new android.widget.TextView(this);
        menuButton.setText("⋮"); 
        menuButton.setTextColor(android.graphics.Color.WHITE);
        menuButton.setTextSize(22);
        menuButton.setIncludeFontPadding(false);
        menuButton.setGravity(android.view.Gravity.CENTER);

        android.widget.RelativeLayout.LayoutParams btnParams = new android.widget.RelativeLayout.LayoutParams(finalXY, finalXY);
        btnParams.addRule(android.widget.RelativeLayout.ALIGN_PARENT_RIGHT);
        btnParams.addRule(android.widget.RelativeLayout.ALIGN_PARENT_TOP);
        menuButton.setLayoutParams(btnParams);
        
        menuButton.setOnClickListener(v -> {
            android.widget.PopupMenu popup = new android.widget.PopupMenu(this, v);
            popup.getMenu().add(0, 1, 0, "Settings");
            popup.getMenu().add(0, 2, 0, "Copy link");
            popup.getMenu().add(0, 3, 0, "Back");
            popup.getMenu().add(0, 4, 0, "Restart");            

            popup.setOnMenuItemClickListener(item -> {
                int id = item.getItemId();
                if (id == 1) {
                    Intent i = new Intent(this, ZeroActivity.class);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_DOCUMENT | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
                    startActivity(i);
                    moveTaskToBack(true);
                } else if (id == 2) {
                    if (sharedWeb != null && sharedWeb.getUrl() != null) {
                        android.content.ClipboardManager clipboard = (android.content.ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);     
                        android.content.ClipData clip = android.content.ClipData.newPlainText("Link", sharedWeb.getUrl());                                             
                        if (clipboard != null) {            
                            clipboard.setPrimaryClip(clip);
                        }
                    }
                } else if (id == 3) {
                    if (sharedWeb != null && sharedWeb.canGoBack()) sharedWeb.goBack();
                } else if (id == 4) {
                    if (sharedWeb != null) sharedWeb.reload();
                } 
                return true;
            });
            popup.show();
        });

        android.view.ViewParent parent = root.getParent();
        if (parent instanceof android.view.ViewGroup) {
            ((android.view.ViewGroup) parent).removeView(root);
        }
        
        android.widget.LinearLayout.LayoutParams webParams = new android.widget.LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, 0, 1.0f);
        root.setLayoutParams(webParams);

        topPanel.addView(menuButton);
        mainLayout.addView(topPanel);

        pageProgress = new android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        pageProgress.setMax(100);
        pageProgress.setProgress(0);
        pageProgress.setProgressTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.GREEN));
        pageProgress.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.DKGRAY));
        android.widget.LinearLayout.LayoutParams progressParams = new android.widget.LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, (int)(2 * density));
        mainLayout.addView(pageProgress, progressParams);

        mainLayout.addView(root);

        setContentView(mainLayout);
        
    } catch (Exception e) {
        
    }}
    
    static class MyWebView extends WebView {
        MyWebView(Context context) {
            super(context);
        }

        @Override
        protected void onWindowVisibilityChanged(int visibility) {
            if (ZeroActivity.back) {            
                super.onWindowVisibilityChanged(View.VISIBLE); 
            }
            else {
                super.onWindowVisibilityChanged(visibility);
            }
        }

        @Override
        public void onWindowFocusChanged(boolean hasWindowFocus) {
            if (ZeroActivity.back) {           
                super.onWindowFocusChanged(true); 
            }
            else {
                super.onWindowFocusChanged(hasWindowFocus);
            }
        }
    }

    @Override
    protected void onCreate(Bundle b) {        
        WebView.setDataDirectorySuffix("inco" + UUID.randomUUID().toString());
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        super.onCreate(b);
        root = new FrameLayout(this);
        initControlPanel(); 
        
        if (sharedWeb == null) {
            sharedWeb = new MyWebView(getApplicationContext());
            YTService.setupWebStatic(sharedWeb);
        }
        sharedWeb.setWebChromeClient(chrome);
        attachToUI();
        if (fsView != null) showFullscreenView();
        startForegroundService(new Intent(this, YTService.class));
    }

    private void attachToUI() {
        if (sharedWeb.getParent() != null) {
            ((ViewGroup) sharedWeb.getParent()).removeView(sharedWeb);
        }
        root.addView(sharedWeb);
    }

    @Override
    protected void onPause() {
        super.onPause();
        sharedWeb.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        android.os.SystemClock.sleep(750);
    }

    @Override
    protected void onResume() {
        super.onResume();
        sharedWeb.setLayerType(View.LAYER_TYPE_HARDWARE, null);         
        if (sharedWeb != null) {
            attachToUI();
            sharedWeb.onResume();
            sharedWeb.resumeTimers();
        }

        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE | 
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | 
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | 
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | 
            View.SYSTEM_UI_FLAG_FULLSCREEN | 
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        );
    }

    private final android.webkit.WebChromeClient chrome = new android.webkit.WebChromeClient() {

    @Override
    public void onProgressChanged(WebView view, int progress) {
        if (pageProgress == null) return;
        pageProgress.setProgress(progress);
        pageProgress.setVisibility(progress >= 100 ? View.GONE : View.VISIBLE);
    }

    @Override
    public void onShowCustomView(View view, CustomViewCallback callback) {
        if (fsView != null) {
            callback.onCustomViewHidden();
            return;
        }
        fsView = view;
        fsCallback = callback;
        fsPrevOrientation = getRequestedOrientation();
        showFullscreenView();
    }

    @Override
    public void onHideCustomView() {
        hideFullscreenView(false);
    }

    @Override
    public android.graphics.Bitmap getDefaultVideoPoster() {
        return android.graphics.Bitmap.createBitmap(1, 1, android.graphics.Bitmap.Config.ARGB_8888);
    } };

    private void showFullscreenView() {
    if (fsView == null) return;
    ViewGroup decor = (ViewGroup) getWindow().getDecorView();

    ViewParent p = fsView.getParent();
    if (p instanceof ViewGroup) {
        ((ViewGroup) p).removeView(fsView);
    }

    fsView.setBackgroundColor(android.graphics.Color.BLACK);
    decor.addView(fsView, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

    setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);    
    }

    private void hideFullscreenView(boolean notifyPage) {
    if (fsView == null) return;
    View v = fsView;
    android.webkit.WebChromeClient.CustomViewCallback cb = fsCallback;
    fsView = null;
    fsCallback = null;

    ViewParent p = v.getParent();
    if (p instanceof ViewGroup) {
        ((ViewGroup) p).removeView(v);
    }

    setRequestedOrientation(fsPrevOrientation);
    if (notifyPage && cb != null) cb.onCustomViewHidden();
    }
    
}
