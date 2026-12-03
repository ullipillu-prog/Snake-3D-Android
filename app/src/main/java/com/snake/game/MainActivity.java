package com.snake.game;

import android.app.Activity;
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

    // Google Official Test Rewarded Ad ID
    private static final String AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917";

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
                Toast.makeText(MainActivity.this, "Test Ad Ready!", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onAdFailedToLoad(LoadAdError error) {
                isLoadingAd = false;
                rewardedAd = null;
                String details = "CODE: " + error.getCode() + "\nMESSAGE: " + error.getMessage();
                Log.e("ADMOB_DEBUG", details);

                new android.app.AlertDialog.Builder(MainActivity.this)
                    .setTitle("Ad Loading Error")
                    .setMessage(details)
                    .setPositiveButton("OK", null)
                    .show();
            }
        });
    }

    private class AdBridge {
        @JavascriptInterface
        public void showRewardedAd() {
            runOnUiThread(() -> {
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
                    webView.evaluateJavascript(
                        "window.onNativeRewardEarned && window.onNativeRewardEarned(30);",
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
