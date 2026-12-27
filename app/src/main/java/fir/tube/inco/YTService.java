package fir.tube.inco;

import android.app.*;
import android.content.*;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.*;
import android.webkit.*;
import android.content.pm.ServiceInfo;
import java.io.ByteArrayInputStream;
import java.util.HashMap;
import java.util.List;

public class YTService extends Service {

    static final String AD_CSS =
            ".ytp-ad-module,.video-ads,.ytp-ad-overlay-container,.ytp-ad-message-container," +
            "ytm-promoted-sparkles-web-renderer,ytm-companion-ad-renderer,ytm-promoted-video-renderer," +
            "ytm-display-ad-renderer,ytm-ad-slot-renderer,ad-slot-renderer,ytm-in-feed-ad-layout-renderer," +
            "ytm-banner-promo-renderer,ytm-statement-banner-renderer,.ad-unit{display:none!important}";

    static boolean isAdRequest(Uri u) {
        String host = u.getHost() == null ? "" : u.getHost().toLowerCase();
        String path = u.getPath() == null ? "" : u.getPath().toLowerCase();
        String query = u.getQuery() == null ? "" : u.getQuery().toLowerCase();

        if (host.endsWith("doubleclick.net")
                || host.endsWith("googlesyndication.com")
                || host.endsWith("googleadservices.com")
                || host.endsWith("moatads.com")
                || host.equals("imasdk.googleapis.com")
                || host.startsWith("pagead")
                || host.startsWith("adservice.")) return true;

        if (path.contains("/pagead/")
                || path.contains("/api/stats/ads")
                || path.contains("/get_midroll")
                || path.contains("/ad_data_204")
                || path.contains("/pcs/activeview")
                || path.contains("/ads/")
                || path.contains("/ptracking")) return true;

        if (host.endsWith("googlevideo.com")
                && (query.contains("adformat=") || query.contains("ctier=a&"))) return true;

        return query.contains("adformat=") && host.contains("youtube");
    }

    static WebResourceResponse emptyResponse() {
        return new WebResourceResponse("text/plain", "UTF-8", 204, "No Content",
                new HashMap<String, String>(), new ByteArrayInputStream(new byte[0]));
    }

    static void injectLogic(WebView v) {
        if (v == null) return;
        v.evaluateJavascript(
            "(function() {" +
            "  if (!window.ytAdHooked) {" +
            "    window.ytAdHooked = true;" +
            "    if (" + ZeroActivity.VideoAdsSkip + ") {" +
            "      var K=['adPlacements','playerAds','adSlots','adBreakHeartbeatParams','adBreakParams'];" +
            "      var strip=function(o){try{if(o&&typeof o==='object'){" +
            "        for(var i=0;i<K.length;i++){var k=K[i];if(k in o)o[k]=Array.isArray(o[k])?[]:undefined;}" +
            "        if(o.playerResponse)strip(o.playerResponse);}}catch(e){}return o;};" +
            "      var jp=JSON.parse;" +
            "      JSON.parse=function(){return strip(jp.apply(this,arguments));};" +
            "      if(window.Response&&Response.prototype.json){" +
            "        var oj=Response.prototype.json;" +
            "        Response.prototype.json=function(){return oj.call(this).then(strip);};}" +
            "      var _v;try{Object.defineProperty(window,'ytInitialPlayerResponse'," +
            "        {configurable:true,get:function(){return _v;},set:function(x){_v=strip(x);}});}catch(e){}" +
            "      if(window.ytInitialPlayerResponse)window.ytInitialPlayerResponse=strip(window.ytInitialPlayerResponse);" +
            "    }" +
            "    if (" + ZeroActivity.bannerBlock + " && !document.getElementById('yt-ad-css')) {" +
            "      var st=document.createElement('style');st.id='yt-ad-css';" +
            "      st.textContent='" + AD_CSS + "';" +
            "      (document.head||document.documentElement).appendChild(st);" +
            "    }" +
            "  }" +

            "  clearInterval(window.ytTimer); window.ytTimer = setInterval(function() {" +
            "    var player=document.querySelector('#movie_player');" +
            "    var video=document.querySelector('#movie_player video')||document.querySelector('video');" +
            "    if(!video)return;" +
            "    var shorts=location.pathname.indexOf('/shorts')===0;" +
            "    var isAd=!!player&&(player.classList.contains('ad-showing')||player.classList.contains('ad-interrupting'));" +
            "    if(!isAd&&!shorts&&" + ZeroActivity.rep + "==true&&isFinite(video.duration)&&video.duration>0" +
            "       &&video.duration-video.currentTime<=1){video.currentTime=0;video.play();}" +
            "    if(isAd&&" + ZeroActivity.VideoAdsSkip + "==true){" +
            "      window.__adMuted=true;" +
            "      video.muted=true; video.playbackRate=16;" +
            "      if(isFinite(video.duration)&&video.duration>0){video.currentTime=video.duration+1;}" +
            "      var btn=document.querySelector('.ytp-ad-skip-button,.ytp-ad-skip-button-modern,.ytp-skip-ad-button');" +
            "      if(btn)btn.click();" +
            "      var ads=document.querySelectorAll('.video-ads,.ytp-ad-module');" +
            "      for(var i=ads.length-1;i>=0;i--)ads[i].remove();" +
            "      if(!window.__adReloaded&&player&&player.loadVideoById){" +
            "        var id=new URLSearchParams(location.search).get('v');" +
            "        if(id){window.__adReloaded=true;player.loadVideoById(id,window.__lastT||0);}}" +
            "      video.play();" +
            "    } else {" +
            "      if(!isAd&&!shorts){window.__adReloaded=false;window.__lastT=video.currentTime;}" +
            "      if(video.playbackRate===16)video.playbackRate=1;" +
            "      if(video.muted&&window.__adMuted){video.muted=false;window.__adMuted=false;}" +
            "    }" +
            "    if(" + ZeroActivity.bannerBlock + "==true){" +
            "      var sel='.ytp-ad-overlay-container,.ytp-ad-message-container,ytm-companion-ad-renderer,'+" +
            "        'ytm-promoted-sparkles-web-renderer,.ad-unit,ytm-promoted-video-renderer,'+" +
            "        'ytm-display-ad-renderer,ytm-ad-slot-renderer,ad-slot-renderer,'+" +
            "        'ytm-in-feed-ad-layout-renderer,ytm-banner-promo-renderer,ytm-statement-banner-renderer';" +
            "      var els=document.querySelectorAll(sel);" +
            "      for(var j=els.length-1;j>=0;j--)els[j].remove();" +
            "    }" +
            "  }, 100);" +
            "})();", null);
    }

    @Override
    public void onCreate() {
        super.onCreate();
    }

    static void setupWebStatic(WebView v) {
        WebSettings s = v.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setDatabaseEnabled(false);
        s.setSaveFormData(false);
        s.setCacheMode(WebSettings.LOAD_NO_CACHE);
        s.setMediaPlaybackRequiresUserGesture(false);
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptThirdPartyCookies(v, false);

        v.setWebViewClient(new WebViewClient() {

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                Uri url = request.getUrl();
                if (url == null) return super.shouldInterceptRequest(view, request);

                if ((ZeroActivity.VideoAdsSkip || ZeroActivity.bannerBlock) && isAdRequest(url)) {
                    return emptyResponse();
                }

                String host = url.getHost();
                if (host != null) {
                    boolean isEssential = (ZeroActivity.BlockUnknownLinksAndProtocols == false) ||
                            host.matches("(^|.*\\.)(youtube|youtube-nocookie|google|googlevideo|gstatic|ytimg|ggpht)\\.[a-z.]+$");

                    if (!isEssential) {
                        return new WebResourceResponse("text/plain", "UTF-8", null);
                    }
                }
                return super.shouldInterceptRequest(view, request);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                if (ZeroActivity.BlockUnknownLinksAndProtocols == false || url.startsWith("http")) {
                    return false;
                }
                return true;
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                super.onPageStarted(view, url, favicon);
                injectLogic(view);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                injectLogic(view);
            }
        });
        v.loadUrl("https://youtube.com");
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startEnforcedService();
        return START_STICKY;
    }

    private void startEnforcedService() {
        Context context = this;
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        String pkg = context.getPackageName();

        List<NotificationChannel> channels = nm.getNotificationChannels();
        String activeId = null;
        boolean needNew = false;

        for (NotificationChannel ch : channels) {
            if (ch.getImportance() == NotificationManager.IMPORTANCE_NONE) {
                nm.deleteNotificationChannel(ch.getId());
                needNew = true;
            } else if (activeId == null) {
                activeId = ch.getId();
            }
        }

        if (needNew || activeId == null) {
            activeId = "fir.tube" + Long.toHexString(new java.security.SecureRandom().nextLong());
            NotificationChannel nch = new NotificationChannel(activeId, "Media Play", NotificationManager.IMPORTANCE_LOW);
            nch.setLockscreenVisibility(Notification.VISIBILITY_SECRET);
            nm.createNotificationChannel(nch);
        }

        Notification notif = new Notification.Builder(context, activeId)
                .setContentTitle("Media")
                .setContentText("Play")
                .setSmallIcon(android.R.drawable.ic_lock_lock)
                .setVisibility(Notification.VISIBILITY_SECRET)
                .setOngoing(true)
                .build();

        if (android.os.Build.VERSION.SDK_INT >= 34) {
            startForeground(1, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(1, notif);
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
