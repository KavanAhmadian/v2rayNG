package com.v2ray.ang.handler

import com.v2ray.ang.AppConfig
import com.v2ray.ang.dto.entities.SubscriptionItem
import com.v2ray.ang.util.LogUtil
import com.v2ray.ang.util.Utils

/**
 * Azad VPN bootstrap.
 *
 * Preloads curated free subscription sources on first launch so the app can
 * fetch free servers all by itself. Runs only once; a persistent flag guards
 * it, so if the user deletes any of these subscriptions they are never
 * re-added. Existing subscriptions (for example after updating over a
 * previous installation) are detected by URL and never duplicated.
 *
 * Sources are served through the jsDelivr CDN mirror of GitHub, which stays
 * reachable in many networks where raw.githubusercontent.com is blocked.
 */
object AzadBootstrap {

    private const val PREF_AZAD_PRELOAD_DONE = "azad_preload_done"
    private const val AZAD_SUB_UPDATE_INTERVAL_MINUTES = 180L // every 3 hours

    /** Curated, auto-updating public subscription sources. */
    private val AZAD_SUBSCRIPTIONS = listOf(
        SubscriptionItem(
            remarks = "Azad • همه سرورها (خودکار)",
            url = "https://cdn.jsdelivr.net/gh/MatinGhanbari/v2ray-configs@main/subscriptions/v2ray/all_sub.txt",
            enabled = true,
            autoUpdate = true,
            updateInterval = AZAD_SUB_UPDATE_INTERVAL_MINUTES
        ),
        SubscriptionItem(
            remarks = "Azad • بهترین‌ها (تست‌شده)",
            url = "https://cdn.jsdelivr.net/gh/MatinGhanbari/v2ray-configs@main/subscriptions/v2ray/super-sub.txt",
            enabled = true,
            autoUpdate = true,
            updateInterval = AZAD_SUB_UPDATE_INTERVAL_MINUTES
        ),
        SubscriptionItem(
            remarks = "Azad • پشتیبان",
            url = "https://cdn.jsdelivr.net/gh/mahdibland/V2RayAggregator@master/sub/sub_merge.txt",
            enabled = true,
            autoUpdate = true,
            updateInterval = AZAD_SUB_UPDATE_INTERVAL_MINUTES
        )
    )

    /**
     * Adds the curated subscriptions on first run and schedules their
     * periodic auto-update tasks. Safe to call on every process start.
     */
    fun preloadSubscriptionsOnce() {
        try {
            if (MmkvManager.decodeSettingsBool(PREF_AZAD_PRELOAD_DONE, false)) {
                return
            }

            val existingUrls = MmkvManager.decodeSubscriptions()
                .map { it.subscription.url }
                .toSet()

            AZAD_SUBSCRIPTIONS.forEach { sub ->
                if (sub.url !in existingUrls) {
                    MmkvManager.encodeSubscription(Utils.getUuid(), sub)
                }
            }

            MmkvManager.encodeSettings(PREF_AZAD_PRELOAD_DONE, true)

            // Kick off the first fetch right away and (re)schedule periodic work.
            SubscriptionUpdater.sync(forceReschedule = true)

            LogUtil.i(AppConfig.TAG, "AzadBootstrap: curated free subscriptions preloaded")
        } catch (e: Exception) {
            LogUtil.e(AppConfig.TAG, "AzadBootstrap failed: ${e.message}")
        }
    }
}
