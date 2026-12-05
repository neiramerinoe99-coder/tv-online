package com.tvonline.app;

import android.annotation.SuppressLint;
import android.content.pm.ActivityInfo;
import android.os.Bundle;
import android.os.Message;
import android.view.View;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.tvonline.app.data.ChannelRepository;
import com.tvonline.app.data.PrefsManager;
import com.tvonline.app.model.Channel;
import com.tvonline.app.player.AdBlocker;
import com.tvonline.app.player.TvWebViewClient;
import com.tvonline.app.ui.ChannelAdapter;

import java.util.ArrayList;

public class PlayerActivity extends AppCompatActivity {

    private static final String CHROME_UA =
            "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36";

    private WebView webView;
    private ProgressBar progressBar;
    private LinearLayout normalContainer;
    private FrameLayout fullscreenContainer;
    private ChipGroup chipGroupServers;
    private TextView tvChannelTitle;

    private PrefsManager prefs;
    private Channel channel;
    private String scriptUrl;
    private String baseOrigin;
    private String currentEmbedId;

    private View customView;
    private WebChromeClient.CustomViewCallback customViewCallback;

    @SuppressWarnings("deprecation")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(R.layout.activity_player);

        prefs = new PrefsManager(this);
        channel = (Channel) getIntent().getSerializableExtra("channel");
        scriptUrl = getIntent().getStringExtra("script_url");
        baseOrigin = getIntent().getStringExtra("base_origin");
        ArrayList<String> blockedDomains = getIntent().getStringArrayListExtra("blocked_domains");

        if (channel == null || channel.servers.isEmpty()) {
            finish();
            return;
        }

        webView = findViewById(R.id.webView);
        progressBar = findViewById(R.id.progressBar);
        normalContainer = findViewById(R.id.normalContainer);
        fullscreenContainer = findViewById(R.id.fullscreenContainer);
        chipGroupServers = findViewById(R.id.chipGroupServers);
        tvChannelTitle = findViewById(R.id.tvChannelTitle);
        ImageButton btnBack = findViewById(R.id.btnBack);
        ImageButton btnReload = findViewById(R.id.btnReload);

        tvChannelTitle.setText(channel.name);
        btnBack.setOnClickListener(v -> finish());
        btnReload.setOnClickListener(v -> {
            if (currentEmbedId != null) loadChannelStream(currentEmbedId);
        });

        setupWebView(blockedDomains);
        buildServerChips();
        setupQuickChannelsList();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (customView != null) {
                    exitFullscreen();
                } else {
                    finish();
                }
            }
        });

        loadChannelStream(channel.servers.get(0).embedId);
    }

    private void setupQuickChannelsList() {
        RecyclerView rvQuickChannels = findViewById(R.id.rvQuickChannels);
        rvQuickChannels.setLayoutManager(new GridLayoutManager(this, 2));

        ChannelAdapter quickAdapter = new ChannelAdapter(prefs, new ChannelAdapter.OnChannelActionListener() {
            @Override
            public void onChannelClick(Channel selected) {
                switchChannel(selected);
            }

            @Override
            public void onFavoriteToggle(Channel selected) {
                // Guardado automáticamente por ChannelAdapter
            }
        });
        rvQuickChannels.setAdapter(quickAdapter);

        ChannelRepository repository = new ChannelRepository(this, prefs);
        repository.loadConfig((config, fromRemote) -> {
            if (config != null && config.channels != null) {
                quickAdapter.setItems(config.channels);
            }
        });
    }

    private void switchChannel(Channel newChannel) {
        if (newChannel == null || newChannel.servers.isEmpty()) return;
        this.channel = newChannel;
        prefs.setLastChannelId(newChannel.id);
        tvChannelTitle.setText(newChannel.name);
        buildServerChips();
        loadChannelStream(newChannel.servers.get(0).embedId);
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void setupWebView(ArrayList<String> blockedDomains) {
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setUserAgentString(CHROME_UA);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setSupportMultipleWindows(true);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);

        CookieManager cookieManager = CookieManager.getInstance();
        cookieManager.setAcceptCookie(true);
        cookieManager.setAcceptThirdPartyCookies(webView, true);

        AdBlocker adBlocker = new AdBlocker(blockedDomains);
        webView.setWebViewClient(new TvWebViewClient(
                adBlocker,
                baseOrigin,
                () -> progressBar.setVisibility(View.GONE)
        ));

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onCreateWindow(WebView view, boolean isDialog, boolean isUserGesture, Message resultMsg) {
                return false;
            }

            @Override
            public void onShowCustomView(View view, CustomViewCallback callback) {
                if (customView != null) {
                    callback.onCustomViewHidden();
                    return;
                }
                customView = view;
                customViewCallback = callback;
                normalContainer.setVisibility(View.GONE);
                fullscreenContainer.setVisibility(View.VISIBLE);
                fullscreenContainer.addView(customView, new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                ));
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
                hideSystemBars();
            }

            @Override
            public void onHideCustomView() {
                exitFullscreen();
            }
        });
    }

    private void buildServerChips() {
        chipGroupServers.removeAllViews();
        for (int i = 0; i < channel.servers.size(); i++) {
            Channel.ServerOption option = channel.servers.get(i);
            Chip chip = new Chip(this);
            chip.setText(option.label);
            chip.setCheckable(true);
            chip.setChecked(i == 0);
            chip.setOnClickListener(v -> loadChannelStream(option.embedId));
            chipGroupServers.addView(chip);
        }
    }

    private void loadChannelStream(String embedId) {
        currentEmbedId = embedId;
        progressBar.setVisibility(View.VISIBLE);

        String safeId = embedId.replace("'", "");
        String html = "<!DOCTYPE html><html><head>"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no\">"
                + "<style>"
                + "html, body { margin: 0; padding: 0; width: 100%; height: 100%; background: #000; overflow: hidden; }"
                + "iframe:first-of-type { position: fixed !important; inset: 0 !important; width: 100% !important; height: 100% !important; border: none !important; z-index: 9999 !important; }"
                + "iframe:not(:first-of-type), div, a, ins, aside { display: none !important; visibility: hidden !important; }"
                + "</style></head><body>"
                + "<script type=\"text/javascript\">width='100%'; height='100%'; id='" + safeId + "';</script>"
                + "<script type=\"text/javascript\" src=\"" + scriptUrl + "\"></script>"
                + "</body></html>";

        webView.loadDataWithBaseURL(baseOrigin, html, "text/html", "UTF-8", null);
    }

    private void exitFullscreen() {
        if (customView == null) return;
        fullscreenContainer.removeView(customView);
        fullscreenContainer.setVisibility(View.GONE);
        normalContainer.setVisibility(View.VISIBLE);
        customView = null;
        if (customViewCallback != null) {
            customViewCallback.onCustomViewHidden();
            customViewCallback = null;
        }
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
        showSystemBars();
    }

    private void hideSystemBars() {
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        if (controller != null) {
            controller.hide(WindowInsetsCompat.Type.systemBars());
            controller.setSystemBarsBehavior(
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            );
        }
    }

    private void showSystemBars() {
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        if (controller != null) {
            controller.show(WindowInsetsCompat.Type.systemBars());
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        webView.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        webView.onResume();
    }

    @Override
    protected void onDestroy() {
        webView.loadUrl("about:blank");
        webView.destroy();
        super.onDestroy();
    }
}
