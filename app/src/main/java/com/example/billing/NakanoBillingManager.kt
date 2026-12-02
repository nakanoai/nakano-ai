package com.example.billing

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.example.model.SubscriptionTier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

private const val TAG = "NakanoBillingManager"

enum class BillingConnectionStatus {
  CONNECTING,
  READY,
  UNAVAILABLE,
}

data class BillingProductOffer(
  val tier: SubscriptionTier,
  val productId: String,
  val formattedPrice: String,
  val productDetails: ProductDetails,
  val offerToken: String?,
)

data class BillingUiState(
  val connectionStatus: BillingConnectionStatus = BillingConnectionStatus.CONNECTING,
  val offers: Map<SubscriptionTier, BillingProductOffer> = emptyMap(),
  val ownedTier: SubscriptionTier = SubscriptionTier.FREE,
  val isPurchaseBusy: Boolean = false,
  val statusMessage: String? = null,
  val errorMessage: String? = null,
)

class NakanoBillingManager(
  context: Context,
  private val onTierUnlocked: (SubscriptionTier) -> Unit = {},
) {
  private val appContext = context.applicationContext

  private val _state = MutableStateFlow(BillingUiState())
  val state: StateFlow<BillingUiState> = _state.asStateFlow()

  private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
    when (billingResult.responseCode) {
      BillingClient.BillingResponseCode.OK -> {
        _state.update { it.copy(isPurchaseBusy = false, errorMessage = null) }
        handlePurchases(purchases.orEmpty(), notifyUnlock = true)
      }
      BillingClient.BillingResponseCode.USER_CANCELED -> {
        _state.update {
          it.copy(
            isPurchaseBusy = false,
            statusMessage = "Purchase canceled.",
          )
        }
      }
      BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
        _state.update { it.copy(isPurchaseBusy = false) }
        queryOwnedPurchases()
      }
      else -> {
        _state.update {
          it.copy(
            isPurchaseBusy = false,
            errorMessage = friendlyBillingError(billingResult),
          )
        }
      }
    }
  }

  private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
    .setListener(purchasesUpdatedListener)
    .enablePendingPurchases(
      PendingPurchasesParams.newBuilder()
        .enableOneTimeProducts()
        .enablePrepaidPlans()
        .build()
    )
    .enableAutoServiceReconnection()
    .build()

  fun connectAndRefresh() {
    if (billingClient.isReady) {
      queryCatalog()
      queryOwnedPurchases()
      return
    }
    _state.update { it.copy(connectionStatus = BillingConnectionStatus.CONNECTING) }
    billingClient.startConnection(object : BillingClientStateListener {
      override fun onBillingSetupFinished(billingResult: BillingResult) {
        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
          _state.update {
            it.copy(
              connectionStatus = BillingConnectionStatus.READY,
              errorMessage = null,
            )
          }
          queryCatalog()
          queryOwnedPurchases()
        } else {
          Log.w(TAG, "Billing setup unavailable: ${billingResult.responseCode} ${billingResult.debugMessage}")
          _state.update {
            it.copy(
              connectionStatus = BillingConnectionStatus.UNAVAILABLE,
              statusMessage = friendlyBillingError(billingResult),
            )
          }
        }
      }

      override fun onBillingServiceDisconnected() {
        _state.update {
          it.copy(
            connectionStatus = BillingConnectionStatus.CONNECTING,
            isPurchaseBusy = false,
          )
        }
      }
    })
  }

  fun queryOwnedPurchases() {
    if (!billingClient.isReady) {
      connectAndRefresh()
      return
    }
    val subsParams = QueryPurchasesParams.newBuilder()
      .setProductType(BillingClient.ProductType.SUBS)
      .build()
    billingClient.queryPurchasesAsync(subsParams) { result, subsList ->
      val combined = mutableListOf<Purchase>()
      if (result.responseCode == BillingClient.BillingResponseCode.OK) {
        combined += subsList
      }
      val inAppParams = QueryPurchasesParams.newBuilder()
        .setProductType(BillingClient.ProductType.INAPP)
        .build()
      billingClient.queryPurchasesAsync(inAppParams) { inAppResult, inAppList ->
        if (inAppResult.responseCode == BillingClient.BillingResponseCode.OK) {
          combined += inAppList
        }
        handlePurchases(combined, notifyUnlock = true)
      }
    }
  }

  fun launchUpgradeFlow(activity: Activity, targetTier: SubscriptionTier) {
    if (targetTier == SubscriptionTier.FREE) return
    if (!billingClient.isReady) {
      _state.update {
        it.copy(
          errorMessage = "Google Play Billing is unavailable on this device or sideloaded build. Install from Google Play or use Web Checkout.",
        )
      }
      connectAndRefresh()
      return
    }

    val offer = _state.value.offers[targetTier]
    if (offer == null) {
      _state.update {
        it.copy(
          errorMessage = "Play Store product \"${targetTier.playProductId}\" is not published for this package yet. Configure it in Google Play Console or use Web Checkout.",
        )
      }
      queryCatalog()
      return
    }

    val productDetailsParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
      .setProductDetails(offer.productDetails)
    if (!offer.offerToken.isNullOrBlank()) {
      productDetailsParamsBuilder.setOfferToken(offer.offerToken)
    }

    val flowParams = BillingFlowParams.newBuilder()
      .setProductDetailsParamsList(listOf(productDetailsParamsBuilder.build()))
      .build()

    _state.update { it.copy(isPurchaseBusy = true, errorMessage = null, statusMessage = null) }
    val launchResult = billingClient.launchBillingFlow(activity, flowParams)
    if (launchResult.responseCode != BillingClient.BillingResponseCode.OK) {
      _state.update {
        it.copy(
          isPurchaseBusy = false,
          errorMessage = friendlyBillingError(launchResult),
        )
      }
    }
  }

  fun clearMessages() {
    _state.update { it.copy(statusMessage = null, errorMessage = null) }
  }

  fun endConnection() {
    if (billingClient.isReady) {
      billingClient.endConnection()
    }
  }

  private fun queryCatalog() {
    val subProducts = listOf(SubscriptionTier.PRO, SubscriptionTier.VIP)
      .mapNotNull { tier ->
        tier.playProductId?.let { sku ->
          QueryProductDetailsParams.Product.newBuilder()
            .setProductId(sku)
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        }
      }
    if (subProducts.isEmpty()) return

    val params = QueryProductDetailsParams.newBuilder()
      .setProductList(subProducts)
      .build()

    billingClient.queryProductDetailsAsync(params) { billingResult, productDetailsResult ->
      if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
        Log.w(TAG, "Product details query failed: ${billingResult.debugMessage}")
        return@queryProductDetailsAsync
      }
      val resolved = buildMap {
        productDetailsResult.productDetailsList.forEach { details ->
          val tier = when (details.productId) {
            SubscriptionTier.PRO.playProductId -> SubscriptionTier.PRO
            SubscriptionTier.VIP.playProductId -> SubscriptionTier.VIP
            else -> null
          } ?: return@forEach

          val subOffer = details.subscriptionOfferDetails?.firstOrNull()
          val price = subOffer?.pricingPhases?.pricingPhaseList?.firstOrNull()?.formattedPrice
            ?: details.oneTimePurchaseOfferDetails?.formattedPrice
            ?: tier.fallbackPriceLabel

          put(
            tier,
            BillingProductOffer(
              tier = tier,
              productId = details.productId,
              formattedPrice = price,
              productDetails = details,
              offerToken = subOffer?.offerToken,
            ),
          )
        }
      }
      _state.update { it.copy(offers = resolved) }
    }
  }

  private fun handlePurchases(purchases: List<Purchase>, notifyUnlock: Boolean) {
    var highestTier = SubscriptionTier.FREE
    var hasPending = false

    purchases.forEach { purchase ->
      when (purchase.purchaseState) {
        Purchase.PurchaseState.PURCHASED -> {
          if (!purchase.isAcknowledged) {
            val ackParams = AcknowledgePurchaseParams.newBuilder()
              .setPurchaseToken(purchase.purchaseToken)
              .build()
            billingClient.acknowledgePurchase(ackParams) { ackResult ->
              if (ackResult.responseCode != BillingClient.BillingResponseCode.OK) {
                Log.w(TAG, "Acknowledge failed: ${ackResult.debugMessage}")
              }
            }
          }
          purchase.products.forEach { productId ->
            val tier = when (productId) {
              SubscriptionTier.VIP.playProductId -> SubscriptionTier.VIP
              SubscriptionTier.PRO.playProductId -> SubscriptionTier.PRO
              else -> SubscriptionTier.FREE
            }
            if (tier.level > highestTier.level) {
              highestTier = tier
            }
          }
        }
        Purchase.PurchaseState.PENDING -> {
          hasPending = true
        }
      }
    }

    _state.update { current ->
      current.copy(
        ownedTier = highestTier,
        statusMessage = when {
          hasPending -> "Payment is pending confirmation from Google Play."
          highestTier != SubscriptionTier.FREE && notifyUnlock -> "${highestTier.displayName} active via Google Play."
          else -> current.statusMessage
        },
      )
    }

    if (notifyUnlock && highestTier != SubscriptionTier.FREE) {
      onTierUnlocked(highestTier)
    }
  }

  private fun friendlyBillingError(result: BillingResult): String {
    return when (result.responseCode) {
      BillingClient.BillingResponseCode.BILLING_UNAVAILABLE,
      BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
      -> "Google Play Billing is unavailable on this device or sideloaded APK. Use Web Checkout or install from Play Store."
      BillingClient.BillingResponseCode.ITEM_UNAVAILABLE ->
        "Play product SKU is not active in Play Console yet. Use Web Checkout meanwhile."
      else -> result.debugMessage.ifBlank { "Google Play Billing error (${result.responseCode})." }
    }
  }
}
