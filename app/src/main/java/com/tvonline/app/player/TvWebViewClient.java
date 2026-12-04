package com.tvonline.app.player;

import android.net.Uri;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.annotation.Nullable;

public class TvWebViewClient extends WebViewClient {

    private final AdBlocker adBlocker;
    private final String allowedHost;
    private final Runnable onPageLoaded;

    public TvWebViewClient(AdBlocker adBlocker, String baseOrigin, Runnable onPageLoaded) {
        this.adBlocker = adBlocker;
        Uri baseUri = Uri.parse(baseOrigin != null ? baseOrigin : "");
        this.allowedHost = baseUri.getHost() != null ? baseUri.getHost().toLowerCase() : "";
        this.onPageLoaded = onPageLoaded;
    }

    @Nullable
    @Override
    public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
        if (request != null && adBlocker.isAd(request.getUrl())) {
            return adBlocker.createEmptyResource();
        }
        return super.shouldInterceptRequest(view, request);
    }

    @Override
    public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
        if (request == null || request.getUrl() == null) return true;
        Uri uri = request.getUrl();

        // Bloquear si es dominio publicitario
        if (adBlocker.isAd(uri)) return true;

        // Bloquear redirecciones externas del marco principal
        if (request.isForMainFrame()) {
            String host = uri.getHost() != null ? uri.getHost().toLowerCase() : "";
            if (!allowedHost.isEmpty() && !host.equals(allowedHost) && !host.endsWith("." + allowedHost)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void onPageFinished(WebView view, String url) {
        super.onPageFinished(view, url);
        if (onPageLoaded != null) {
            onPageLoaded.run();
        }
    }
}
