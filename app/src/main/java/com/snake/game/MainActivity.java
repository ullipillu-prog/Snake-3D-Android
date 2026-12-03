package com.snake.game;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebSettings;
import android.webkit.JavascriptInterface;
import android.widget.Toast;
import android.util.Log;
import android.os.Build;
import java.util.Arrays;
import java.util.List;

import com.google.android.libraries.ads.mobile.sdk.MobileAds;
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig;
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest;
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback;
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError;
import com.google.android.libraries.ads.mobile.sdk.common.RequestConfiguration;
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAd;

public class MainActivity extends Activity {

    private WebView webView;
    private RewardedAd rewardedAd;
    private boolean adShowing = false;
    private boolean adsInitialized = false;

    // Google Official Test IDs
    private static final String APP_ID = "ca-app-pub-3940256099942544~3347511713";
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

        // 1. Pehle Test Configuration set karein
        List<String> testDeviceIds = Arrays.asList("33BE2250B43518CCDA7DE426D04EE231"); // Logcat se apni ID yahan daal sakte hain
        RequestConfiguration configuration = new RequestConfiguration.Builder()
                .setTestDeviceIds(testDeviceIds)
                .build();
        MobileAds.setRequestConfiguration(configuration);

        // 2. SDK Initialize karein
        new Thread(() -> {
            MobileAds.initialize(
                this,
                new InitializationConfig.Builder(APP_ID).build(),
                status -> runOnUiThread(() -> {
                    adsInitialized = true;
                    loadRewardedAd();
                })
            );
        }).start();
    }

    private void loadRewardedAd() {
        RewardedAd.load(
            new AdRequest.Builder(AD_UNIT_ID).build(),
            new AdLoadCallback<RewardedAd>() {

                @Override
                public void onAdLoaded(RewardedAd ad) {
                    runOnUiThread(() -> {
                        rewardedAd = ad;
                        Log.d("ADMOB_DEBUG", "Test Ad Successfully Loaded!");
                    });
                }

                @Override
                public void onAdFailedToLoad(LoadAdError error) {
                    runOnUiThread(() -> {
                        rewardedAd = null;
                        String details = "CODE: " + error.getCode() + "\nMESSAGE: " + error.getMessage();
                        Log.e("ADMOB_DEBUG", details);

                        new android.app.AlertDialog.Builder(MainActivity.this)
                            .setTitle("Ad Loading Error")
                            .setMessage(details)
                            .setNeutralButton("Ad Inspector", (dialog, which) -> openAdInspector())
                            .setPositiveButton("OK", null)
                            .show();
                    });
                }
            }
        );
    }

    private void openAdInspector() {
        if (!adsInitialized) {
            Toast.makeText(this, "SDK abhi ready nahi hai", Toast.LENGTH_SHORT).show();
            return;
        }

        MobileAds.openAdInspector(error -> {
            runOnUiThread(() -> {
                if (error != null) {
                    Toast.makeText(
                        MainActivity.this,
                        "Inspector Error: " + error.getMessage(),
                        Toast.LENGTH_LONG
                    ).show();
                }
            });
        });
    }

    private class AdBridge {
        @JavascriptInterface
        public void showRewardedAd() {
            runOnUiThread(() -> {
                if (rewardedAd == null || adShowing) {
                    Toast.makeText(MainActivity.this, "Ad abhi load ho raha hai, 2 second baad dabayein", Toast.LENGTH_SHORT).show();
                    loadRewardedAd();
                    return;
                }

                RewardedAd ad = rewardedAd;
                rewardedAd = null;
                adShowing = true;

                ad.show(MainActivity.this, rewardItem -> {
                    runOnUiThread(() -> {
                        adShowing = false;
                        webView.evaluateJavascript(
                            "window.onNativeRewardEarned && window.onNativeRewardEarned(30);",
                            null
                        );
                        loadRewardedAd();
                    });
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
