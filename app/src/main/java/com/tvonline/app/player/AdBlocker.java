package com.tvonline.app.player;

import android.net.Uri;
import android.webkit.WebResourceResponse;

import java.io.ByteArrayInputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class AdBlocker {
    private final Set<String> blockedDomains = new HashSet<>();

    public AdBlocker(List<String> domains) {
        if (domains != null) {
            for (String d : domains) {
                if (d != null && !d.trim().isEmpty()) {
                    blockedDomains.add(d.trim().toLowerCase(Locale.ROOT));
                }
            }
        }
    }

    public boolean isAd(Uri uri) {
        if (uri == null || uri.getHost() == null) return false;
        String host = uri.getHost().toLowerCase(Locale.ROOT);
        for (String domain : blockedDomains) {
            if (host.equals(domain) || host.endsWith("." + domain)) {
                return true;
            }
        }
        return false;
    }

    public WebResourceResponse createEmptyResource() {
        return new WebResourceResponse(
                "text/plain",
                "utf-8",
                new ByteArrayInputStream(new byte[0])
        );
    }
}
