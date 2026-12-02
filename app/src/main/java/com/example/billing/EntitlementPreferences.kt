package com.example.billing

import android.content.Context
import com.example.model.SubscriptionTier

class EntitlementPreferences(context: Context) {
  private val prefs = context.applicationContext.getSharedPreferences(
    "nakano_entitlement_prefs_v1",
    Context.MODE_PRIVATE,
  )

  fun getTrialTurnsUsed(userId: String?): Int {
    val key = trialKey(userId)
    return prefs.getInt(key, 0).coerceIn(0, SubscriptionTier.MAX_TRIAL_TURNS)
  }

  fun setTrialTurnsUsed(userId: String?, count: Int) {
    val clamped = count.coerceIn(0, SubscriptionTier.MAX_TRIAL_TURNS)
    val current = getTrialTurnsUsed(userId)
    if (clamped > current) {
      prefs.edit().putInt(trialKey(userId), clamped).apply()
    }
  }

  fun getCachedPlayTier(userId: String?): SubscriptionTier {
    val raw = prefs.getString(tierKey(userId), SubscriptionTier.FREE.name)
    return SubscriptionTier.fromRaw(raw)
  }

  fun setCachedPlayTier(userId: String?, tier: SubscriptionTier) {
    val current = getCachedPlayTier(userId)
    if (tier.level > current.level) {
      prefs.edit().putString(tierKey(userId), tier.name).apply()
    }
  }

  private fun trialKey(userId: String?): String {
    val scope = userId?.takeIf { it.isNotBlank() } ?: "guest"
    return "trial_turns_used_$scope"
  }

  private fun tierKey(userId: String?): String {
    val scope = userId?.takeIf { it.isNotBlank() } ?: "guest"
    return "play_tier_$scope"
  }
}
