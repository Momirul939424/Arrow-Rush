package com.arrowrush.game.util

import android.app.Activity
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

object AdManager {
    // TEST ID: release-এর আগে আসল ID বসাতে হবে
    private const val BANNER_ID = "ca-app-pub-8911625302420846/8396506829"
    private const val INTERSTITIAL_ID = "ca-app-pub-8911625302420846/2908376420"
    private const val REWARDED_ID = "ca-app-pub-8911625302420846/5885893556"
    private const val LEVELS_PER_AD = 3
    private const val ADS_ENABLED = false

    private var banner: AdView? = null
    private var interstitial: InterstitialAd? = null
    private var rewarded: RewardedAd? = null
    private var counter = 0

    fun init(activity: Activity) {
        if (!ADS_ENABLED) return
        MobileAds.initialize(activity) {}
        loadInterstitial(activity)
        loadRewarded(activity)
    }

    fun attachBanner(activity: Activity, root: FrameLayout) {
        if (!ADS_ENABLED) return
        val ad = AdView(activity)
        ad.setAdSize(AdSize.BANNER)
        ad.adUnitId = BANNER_ID
        root.addView(ad, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL))
        ad.visibility = View.GONE
        ad.loadAd(AdRequest.Builder().build())
        banner = ad
    }

    fun updateBanner(visible: Boolean) {
        val b = banner ?: return
        b.visibility = if (visible) View.VISIBLE else View.GONE
        if (visible) b.bringToFront()
    }

    fun onLevelCompleted(activity: Activity, next: () -> Unit) {
        counter++
        val ad = interstitial
        if (counter >= LEVELS_PER_AD && ad != null) {
            counter = 0
            interstitial = null
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    loadInterstitial(activity)
                    next()
                }
                override fun onAdFailedToShowFullScreenContent(e: AdError) {
                    loadInterstitial(activity)
                    next()
                }
            }
            ad.show(activity)
        } else {
            next()
        }
    }

    fun isRewardedReady(): Boolean = !ADS_ENABLED || rewarded != null

    fun showRewarded(activity: Activity, onReward: () -> Unit, onUnavailable: () -> Unit) {
        if (!ADS_ENABLED) { onReward(); return }
        val ad = rewarded
        if (ad == null) {
            loadRewarded(activity)
            onUnavailable()
            return
        }
        rewarded = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                loadRewarded(activity)
            }
            override fun onAdFailedToShowFullScreenContent(e: AdError) {
                loadRewarded(activity)
                onUnavailable()
            }
        }
        ad.show(activity) { onReward() }
    }

    private fun loadInterstitial(activity: Activity) {
        InterstitialAd.load(activity, INTERSTITIAL_ID, AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) { interstitial = ad }
                override fun onAdFailedToLoad(e: LoadAdError) { interstitial = null }
            })
    }

    private fun loadRewarded(activity: Activity) {
        RewardedAd.load(activity, REWARDED_ID, AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) { rewarded = ad }
                override fun onAdFailedToLoad(e: LoadAdError) { rewarded = null }
            })
    }
}
