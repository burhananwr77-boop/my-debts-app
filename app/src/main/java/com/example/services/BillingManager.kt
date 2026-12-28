package com.example.services

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.example.data.preferences.PremiumPlan
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class BillingUiState(
    val isConnected: Boolean = false,
    val products: Map<String, ProductDetails> = emptyMap(),
    val statusMessage: String? = null,
    val isBusy: Boolean = false
)

class BillingManager(
    context: Context,
    private val onPlanActivated: (PremiumPlan, Long) -> Unit
) : PurchasesUpdatedListener {

    private val _state = MutableStateFlow(BillingUiState())
    val state: StateFlow<BillingUiState> = _state.asStateFlow()

    private val billingClient: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases()
        .build()

    fun connect() {
        if (billingClient.isReady) {
            queryAllProducts()
            restorePurchases()
            return
        }
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    _state.value = _state.value.copy(isConnected = true, statusMessage = null)
                    queryAllProducts()
                    restorePurchases()
                } else {
                    _state.value = _state.value.copy(
                        isConnected = false,
                        statusMessage = "خدمة الدفع عبر Google Play غير متاحة حالياً. يمكنك استخدام كود التفعيل الخاص باليمن."
                    )
                }
            }

            override fun onBillingServiceDisconnected() {
                _state.value = _state.value.copy(isConnected = false)
            }
        })
    }

    private fun queryAllProducts() {
        val subsParams = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(PRODUCT_MONTHLY)
                        .setProductType(BillingClient.ProductType.SUBS)
                        .build(),
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(PRODUCT_YEARLY)
                        .setProductType(BillingClient.ProductType.SUBS)
                        .build()
                )
            )
            .build()

        val inAppParams = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(PRODUCT_LIFETIME)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                )
            )
            .build()

        val collected = mutableMapOf<String, ProductDetails>()
        billingClient.queryProductDetailsAsync(subsParams) { result, details ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                details.forEach { collected[it.productId] = it }
                _state.value = _state.value.copy(products = _state.value.products + collected)
            }
        }
        billingClient.queryProductDetailsAsync(inAppParams) { result, details ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                details.forEach { collected[it.productId] = it }
                _state.value = _state.value.copy(products = _state.value.products + collected)
            }
        }
    }

    fun launchPurchase(activity: Activity, productId: String) {
        val details = _state.value.products[productId]
        if (details == null) {
            _state.value = _state.value.copy(
                statusMessage = "تعذر تحميل تفاصيل الباقة من Google Play حالياً. جرّب كود التفعيل أو تحقق من الاتصال."
            )
            return
        }

        val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)

        if (details.productType == BillingClient.ProductType.SUBS) {
            val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
            if (offerToken != null) {
                productParamsBuilder.setOfferToken(offerToken)
            }
        }

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
            .build()

        _state.value = _state.value.copy(isBusy = true, statusMessage = null)
        billingClient.launchBillingFlow(activity, flowParams)
    }

    fun restorePurchases() {
        if (!billingClient.isReady) {
            connect()
            return
        }
        val subsQuery = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        billingClient.queryPurchasesAsync(subsQuery) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                purchases.forEach { handlePurchase(it) }
            }
        }
        val inAppQuery = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        billingClient.queryPurchasesAsync(inAppQuery) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                purchases.forEach { handlePurchase(it) }
            }
        }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        _state.value = _state.value.copy(isBusy = false)
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases?.forEach { handlePurchase(it) }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _state.value = _state.value.copy(statusMessage = "تم إلغاء عملية الشراء")
            }
            else -> {
                _state.value = _state.value.copy(statusMessage = "لم تكتمل عملية الشراء. يمكنك المحاولة لاحقاً أو استخدام كود التفعيل.")
            }
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return
        if (!purchase.isAcknowledged) {
            val ackParams = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            billingClient.acknowledgePurchase(ackParams) { ackResult ->
                if (ackResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    grantEntitlement(purchase)
                }
            }
        } else {
            grantEntitlement(purchase)
        }
    }

    private fun grantEntitlement(purchase: Purchase) {
        val now = System.currentTimeMillis()
        when {
            purchase.products.contains(PRODUCT_LIFETIME) ->
                onPlanActivated(PremiumPlan.LIFETIME, 0L)
            purchase.products.contains(PRODUCT_YEARLY) ->
                onPlanActivated(PremiumPlan.YEARLY, now + 366L * 24 * 60 * 60 * 1000L)
            purchase.products.contains(PRODUCT_MONTHLY) ->
                onPlanActivated(PremiumPlan.MONTHLY, now + 32L * 24 * 60 * 60 * 1000L)
        }
        _state.value = _state.value.copy(statusMessage = "تم تفعيل الباقة الاحترافية بنجاح!")
    }

    fun clearMessage() {
        _state.value = _state.value.copy(statusMessage = null)
    }

    fun release() {
        runCatching { billingClient.endConnection() }
    }

    companion object {
        const val PRODUCT_MONTHLY = "smartdebt_monthly"
        const val PRODUCT_YEARLY = "smartdebt_yearly"
        const val PRODUCT_LIFETIME = "smartdebt_lifetime"
    }
}
