package com.snake.game;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebSettings;
import android.webkit.JavascriptInterface;
import android.widget.Toast;
import android.util.Log;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.rewarded.RewardedAd;
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback;

public class MainActivity extends Activity {

    private WebView webView;
    private RewardedAd rewardedAd;
    private boolean adShowing = false;
    private boolean isLoadingAd = false;

    // 2 minute ka cooldown time (milliseconds mein)
    private static final long COOLDOWN_TIME_MS = 2 * 60 * 1000L;

    // Bade Bhai ki Asli Rewarded Ad Unit ID
    private static final String AD_UNIT_ID = "ca-app-pub-3240008814171091/1913424760";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);

        webView.addJavascriptInterface(new AdBridge(), "AndroidAds");
        webView.setWebViewClient(new WebViewClient());
        webView.loadUrl("file:///android_asset/index.html");

        MobileAds.initialize(this, initializationStatus -> {
            runOnUiThread(this::loadRewardedAd);
        });
    }

    private long getRemainingCooldownMs() {
        SharedPreferences prefs = getSharedPreferences("SnakeAdPrefs", MODE_PRIVATE);
        long lastAdTime = prefs.getLong("last_ad_watched_time", 0);
        long elapsed = System.currentTimeMillis() - lastAdTime;
        if (elapsed < COOLDOWN_TIME_MS) {
            return COOLDOWN_TIME_MS - elapsed;
        }
        return 0;
    }

    private void saveAdWatchedTime() {
        SharedPreferences prefs = getSharedPreferences("SnakeAdPrefs", MODE_PRIVATE);
        prefs.edit().putLong("last_ad_watched_time", System.currentTimeMillis()).apply();
    }

    private void loadRewardedAd() {
        if (isLoadingAd || rewardedAd != null) {
            return;
        }
        isLoadingAd = true;

        AdRequest adRequest = new AdRequest.Builder().build();
        RewardedAd.load(this, AD_UNIT_ID, adRequest, new RewardedAdLoadCallback() {
            @Override
            public void onAdLoaded(RewardedAd ad) {
                isLoadingAd = false;
                rewardedAd = ad;
            }

            @Override
            public void onAdFailedToLoad(LoadAdError error) {
                isLoadingAd = false;
                rewardedAd = null;
                Log.e("ADMOB_DEBUG", "CODE: " + error.getCode() + " MESSAGE: " + error.getMessage());
            }
        });
    }

    private class AdBridge {
        @JavascriptInterface
        public void showRewardedAd() {
            showAdWithType("lobby");
        }

        @JavascriptInterface
        public void showAdWithType(String type) {
            runOnUiThread(() -> {
                // Cooldown sirf 'lobby' button par lagega; 'revive' aur 'mystery' par turant ad chalega
                if ("lobby".equals(type)) {
                    long remainingMs = getRemainingCooldownMs();
                    if (remainingMs > 0) {
                        long totalSeconds = remainingMs / 1000;
                        long minutes = totalSeconds / 60;
                        long seconds = totalSeconds % 60;
                        String timeLeft = String.format("%02d:%02d", minutes, seconds);

                        Toast.makeText(
                            MainActivity.this,
                            "Agla Ad " + timeLeft + " minute baad milega!",
                            Toast.LENGTH_LONG
                        ).show();
                        return;
                    }
                }

                if (rewardedAd == null || adShowing) {
                    Toast.makeText(MainActivity.this, "Ad abhi load ho raha hai, thoda ruk kar dabayein", Toast.LENGTH_SHORT).show();
                    if (!isLoadingAd) {
                        loadRewardedAd();
                    }
                    return;
                }

                RewardedAd ad = rewardedAd;
                rewardedAd = null;
                adShowing = true;

                ad.show(MainActivity.this, rewardItem -> {
                    adShowing = false;
                    if ("lobby".equals(type)) {
                        saveAdWatchedTime();
                    }

                    webView.evaluateJavascript(
                        "window.onNativeAdReward && window.onNativeAdReward('" + type + "');",
                        null
                    );
                    loadRewardedAd();
                });
            });
        }
    }

    @Override
    public void onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
