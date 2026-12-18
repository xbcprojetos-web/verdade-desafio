package com.example.domain.billing

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.android.billingclient.api.*
import com.example.domain.premium.PremiumManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ProductCatalogState {
    LOADING,
    AVAILABLE,
    UNAVAILABLE
}

internal data class BillingPurchaseRecord(
    val products: List<String>,
    val purchaseState: Int,
    val isAcknowledged: Boolean,
    val purchaseToken: String
)

internal data class BillingProductRecord(
    val productId: String,
    val formattedPrice: String?,
    val productDetails: ProductDetails? = null
)

internal interface BillingGateway {
    val isReady: Boolean
    fun startConnection()
    fun hasProductDetails(productId: String): Boolean
    fun hasOfferToken(productId: String): Boolean
    fun launchBillingFlow(activity: Activity, productId: String): BillingResult
    fun querySubscriptions(onResult: (BillingResult, List<BillingProductRecord>) -> Unit)
    fun queryActiveSubscriptions(onResult: (BillingResult, List<BillingPurchaseRecord>) -> Unit)
    fun acknowledgePurchase(purchaseToken: String, onResult: (BillingResult) -> Unit)
}

/**
 * Gerenciador Oficial do Google Play Billing.
 * Responsável por conectar à Google Play Store, consultar SKUs/planos oficiais,
 * abrir o fluxo nativo de pagamento (cartão/Pix/saldo Play),
 * confirmar o recebimento (Acknowledge) e restaurar assinaturas ativas.
 */
object PlayBillingManager : PurchasesUpdatedListener, BillingClientStateListener {

    private const val TAG = "PlayBillingManager"

    // IDs Oficiais das Assinaturas no Google Play Console
    const val PRODUCT_WEEKLY = "vip_weekly"
    const val PRODUCT_MONTHLY = "vip_monthly"
    const val PRODUCT_ANNUAL = "vip_annual"

    private val SUBSCRIPTION_PRODUCT_IDS = listOf(
        PRODUCT_WEEKLY,
        PRODUCT_MONTHLY,
        PRODUCT_ANNUAL
    )

    private var billingClient: BillingClient? = null
    private var gateway: BillingGateway? = null
    private var isConnected = false
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val mainHandler = Handler(Looper.getMainLooper())

    // Cache de detalhes dos produtos obtidos da Google Play Store
    private val _productDetailsMap = MutableStateFlow<Map<String, ProductDetails>>(emptyMap())
    val productDetailsMap: StateFlow<Map<String, ProductDetails>> = _productDetailsMap.asStateFlow()

    // Mapa reativo de preços oficiais formatados pela Google Play (nunca valores fictícios)
    private val _formattedPrices = MutableStateFlow<Map<String, String>>(emptyMap())
    val formattedPrices: StateFlow<Map<String, String>> = _formattedPrices.asStateFlow()

    private val _catalogState = MutableStateFlow(ProductCatalogState.LOADING)
    val catalogState: StateFlow<ProductCatalogState> = _catalogState.asStateFlow()

    private val _billingStatus = MutableStateFlow<String>("Inicializando Google Play...")
    val billingStatus: StateFlow<String> = _billingStatus.asStateFlow()

    fun init(context: Context) {
        if (gateway != null) return

        try {
            val pendingPurchasesParams = PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()

            val client = BillingClient.newBuilder(context.applicationContext)
                .setListener(this)
                .enablePendingPurchases(pendingPurchasesParams)
                .build()

            billingClient = client
            gateway = GooglePlayBillingGateway(client)
            connectToPlayStore()
        } catch (e: Exception) {
            Log.e(TAG, "Falha ao instanciar BillingClient: ${e.message}")
            _catalogState.value = ProductCatalogState.UNAVAILABLE
            _billingStatus.value = "Google Play Services não disponível"
        }
    }

    internal fun setGatewayForTesting(testGateway: BillingGateway?) {
        billingClient = null
        gateway = testGateway
        isConnected = testGateway?.isReady == true
        if (testGateway == null) {
            _catalogState.value = ProductCatalogState.UNAVAILABLE
        }
    }

    internal fun resetForTesting() {
        billingClient = null
        gateway = null
        isConnected = false
        _productDetailsMap.value = emptyMap()
        _formattedPrices.value = emptyMap()
        _catalogState.value = ProductCatalogState.LOADING
        _billingStatus.value = "Inicializando Google Play..."
    }

    fun isBillingReady(): Boolean = gateway?.isReady == true

    private fun invokeOnMainThread(action: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action()
        } else {
            mainHandler.post(action)
        }
    }

    private fun connectToPlayStore() {
        val activeGateway = gateway ?: return
        if (activeGateway.isReady) {
            isConnected = true
            querySubscriptions()
            restorePurchases()
            return
        }

        if (_formattedPrices.value.isEmpty()) {
            _catalogState.value = ProductCatalogState.LOADING
        }
        _billingStatus.value = "Conectando à Google Play..."
        activeGateway.startConnection()
    }

    /**
     * Sincroniza assinaturas e catálogo quando o aplicativo retorna ao primeiro plano.
     * - Se desconectado, delega ao fluxo de reconexão existente sem revogar Premium local.
     * - Se conectado, consulta compras ativas (atualizando compras PENDING aprovadas em segundo plano
     *   ou revogando Premium local apenas se a Google Play confirmar OK sem assinaturas válidas).
     */
    fun syncOnForeground() {
        val activeGateway = gateway ?: return
        if (!activeGateway.isReady) {
            Log.i(TAG, "Retorno ao primeiro plano com Billing desconectado. Reconectando sem revogar Premium local.")
            connectToPlayStore()
            return
        }

        if (_formattedPrices.value.isEmpty()) {
            querySubscriptions()
        }
        restorePurchases()
    }

    override fun onBillingSetupFinished(billingResult: BillingResult) {
        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
            Log.i(TAG, "Google Play Billing conectado com sucesso.")
            isConnected = true
            _billingStatus.value = "Conectado à Google Play"
            querySubscriptions()
            restorePurchases()
        } else {
            Log.w(TAG, "Setup do Billing falhou: ${billingResult.debugMessage} (código ${billingResult.responseCode})")
            isConnected = false
            if (_formattedPrices.value.isEmpty()) {
                _catalogState.value = ProductCatalogState.UNAVAILABLE
            }
            _billingStatus.value = "Play Store offline (código ${billingResult.responseCode})"
        }
    }

    override fun onBillingServiceDisconnected() {
        Log.w(TAG, "Serviço de Billing desconectado. Tentando reconectar...")
        isConnected = false
        _billingStatus.value = "Reconectando à Google Play..."
        scope.launch {
            delay(3000)
            connectToPlayStore()
        }
    }

    /**
     * Consulta os preços e detalhes oficiais das assinaturas cadastradas no Google Play Console.
     */
    fun querySubscriptions() {
        val activeGateway = gateway
        if (activeGateway == null || !activeGateway.isReady) {
            Log.w(TAG, "BillingClient não está pronto para consultar produtos.")
            if (_formattedPrices.value.isEmpty()) {
                _catalogState.value = ProductCatalogState.UNAVAILABLE
            }
            return
        }

        if (_formattedPrices.value.isEmpty()) {
            _catalogState.value = ProductCatalogState.LOADING
        }

        activeGateway.querySubscriptions { billingResult, records ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val detailsMap = records
                    .mapNotNull { record -> record.productDetails?.let { record.productId to it } }
                    .toMap()
                val priceMap = records
                    .mapNotNull { record ->
                        val price = record.formattedPrice?.takeIf { it.isNotBlank() }
                        price?.let { record.productId to it }
                    }
                    .toMap()

                _productDetailsMap.value = detailsMap
                _formattedPrices.value = priceMap
                _catalogState.value = if (priceMap.isNotEmpty()) {
                    ProductCatalogState.AVAILABLE
                } else {
                    ProductCatalogState.UNAVAILABLE
                }
                Log.i(TAG, "Produtos obtidos da Google Play: ${priceMap.keys}")
                _billingStatus.value = if (priceMap.isNotEmpty()) {
                    "Planos sincronizados com a Play Store"
                } else {
                    "Aguardando cadastro dos produtos no Console"
                }
            } else {
                Log.w(TAG, "Erro ao buscar detalhes de produtos: ${billingResult.debugMessage}")
                if (_formattedPrices.value.isEmpty()) {
                    _catalogState.value = ProductCatalogState.UNAVAILABLE
                }
                _billingStatus.value = "Aguardando cadastro dos produtos no Console"
            }
        }
    }

    /**
     * Inicia o fluxo oficial de pagamento da Google Play.
     * Nunca concede Premium por fallback em caso de indisponibilidade, desconexão ou falha.
     */
    fun launchPurchaseFlow(
        activity: Activity,
        selectedPlanId: String,
        onError: (String) -> Unit = {}
    ): Boolean {
        val activeGateway = gateway
        val productId = when (selectedPlanId) {
            "weekly" -> PRODUCT_WEEKLY
            "annual" -> PRODUCT_ANNUAL
            else -> PRODUCT_MONTHLY
        }

        if (activeGateway == null) {
            val message = "Google Play Billing não inicializado. Tente novamente."
            Log.w(TAG, "Compra bloqueada: BillingClient nulo.")
            _billingStatus.value = message
            onError(message)
            return false
        }

        if (!activeGateway.isReady) {
            val message = "Conectando à Google Play Store. Tente novamente em instantes."
            Log.w(TAG, "Compra bloqueada: BillingClient desconectado ou não pronto.")
            _billingStatus.value = message
            connectToPlayStore()
            onError(message)
            return false
        }

        if (!activeGateway.hasProductDetails(productId)) {
            val message = "Plano indisponível no momento na Google Play Store. Tente novamente."
            Log.w(TAG, "Compra bloqueada: ProductDetails ausente para $productId.")
            _billingStatus.value = message
            querySubscriptions()
            onError(message)
            return false
        }

        if (!activeGateway.hasOfferToken(productId)) {
            val message = "Oferta de assinatura indisponível na Google Play Store."
            Log.w(TAG, "Compra bloqueada: offerToken ausente para $productId.")
            _billingStatus.value = message
            onError(message)
            return false
        }

        val result = activeGateway.launchBillingFlow(activity, productId)
        if (result.responseCode == BillingClient.BillingResponseCode.OK) {
            return true
        }

        val message = "Não foi possível abrir o pagamento na Google Play (código ${result.responseCode})."
        Log.w(TAG, "Falha ao abrir BillingFlow: ${result.debugMessage} (código ${result.responseCode})")
        _billingStatus.value = message
        onError(message)
        return false
    }

    /**
     * Trata o retorno da compra finalizada pelo usuário.
     */
    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        val records = purchases?.map {
            BillingPurchaseRecord(
                products = it.products,
                purchaseState = it.purchaseState,
                isAcknowledged = it.isAcknowledged,
                purchaseToken = it.purchaseToken
            )
        }
        onPurchasesUpdatedInternal(billingResult, records)
    }

    internal fun onPurchasesUpdatedInternal(
        billingResult: BillingResult,
        purchases: List<BillingPurchaseRecord>?
    ) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (!purchases.isNullOrEmpty()) {
                    for (purchase in purchases) {
                        handlePurchase(purchase)
                    }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                Log.i(TAG, "Compra cancelada pelo usuário.")
                _billingStatus.value = "Compra cancelada"
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                Log.i(TAG, "Item já pertence ao usuário. Consultando compras ativas na Google Play...")
                _billingStatus.value = "Verificando assinatura ativa na Google Play..."
                restorePurchases()
            }
            else -> {
                Log.e(TAG, "Erro na compra: ${billingResult.debugMessage} (código ${billingResult.responseCode})")
                _billingStatus.value = "Erro no pagamento (código ${billingResult.responseCode})"
            }
        }
    }

    /**
     * Confirma e reconhece a compra (Acknowledge obrigatório pelo Google Play em até 3 dias).
     */
    private fun handlePurchase(purchase: BillingPurchaseRecord) {
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) {
            Log.i(TAG, "Compra não concluída (estado ${purchase.purchaseState}). Premium não concedido.")
            return
        }

        val purchasedProduct = purchase.products.firstOrNull { it in SUBSCRIPTION_PRODUCT_IDS }
        if (purchasedProduct == null) {
            Log.w(TAG, "Compra ignorada: produto não reconhecido (${purchase.products}).")
            return
        }

        val planId = when (purchasedProduct) {
            PRODUCT_WEEKLY -> "weekly"
            PRODUCT_ANNUAL -> "annual"
            else -> "monthly"
        }

        PremiumManager.unlockPremium(planId)
        Log.i(TAG, "Assinatura VIP liberada com sucesso para o produto: $purchasedProduct (plano: $planId)")

        if (!purchase.isAcknowledged) {
            val activeGateway = gateway ?: return
            activeGateway.acknowledgePurchase(purchase.purchaseToken) { result ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    Log.i(TAG, "Compra confirmada (acknowledged) com sucesso junto à Google Play.")
                } else {
                    Log.w(TAG, "Falha no acknowledge da compra: ${result.debugMessage} (código ${result.responseCode})")
                }
            }
        }
    }

    /**
     * Restaura compras ativas na conta Google do usuário.
     * - Mantém a consulta no thread de trabalho do BillingClient.
     * - Garante entrega de [onComplete] na Main Thread para segurança de efeitos de UI.
     * - Revoga o status Premium local SOMENTE quando a Google Play responder OK
     *   e confirmar ausência de assinaturas ativas. Nunca revoga em falha de rede/serviço.
     */
    fun restorePurchases(onComplete: ((Boolean) -> Unit)? = null) {
        val activeGateway = gateway
        if (activeGateway == null || !activeGateway.isReady) {
            Log.w(TAG, "Restauração indisponível: BillingClient desconectado. Estado local preservado.")
            if (activeGateway != null) {
                connectToPlayStore()
            }
            onComplete?.let { callback ->
                invokeOnMainThread { callback(false) }
            }
            return
        }

        activeGateway.queryActiveSubscriptions { billingResult, purchaseList ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                var foundActive = false
                for (purchase in purchaseList) {
                    val hasKnownProduct = purchase.products.any { it in SUBSCRIPTION_PRODUCT_IDS }
                    if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED && hasKnownProduct) {
                        handlePurchase(purchase)
                        foundActive = true
                    }
                }
                if (!foundActive) {
                    Log.i(TAG, "Google Play confirmou ausência de assinaturas ativas. Revogando estado Premium local.")
                    PremiumManager.setPremiumStatus(false)
                }
                onComplete?.let { callback ->
                    invokeOnMainThread { callback(foundActive) }
                }
            } else {
                Log.w(TAG, "Erro ao consultar compras (código ${billingResult.responseCode}): ${billingResult.debugMessage}. Estado local preservado.")
                onComplete?.let { callback ->
                    invokeOnMainThread { callback(false) }
                }
            }
        }
    }

    /**
     * Retorna exclusivamente o preço oficial formatado pela Google Play, ou null se indisponível.
     */
    fun getOfficialPrice(productId: String): String? {
        val fromDetails = _productDetailsMap.value[productId]
            ?.subscriptionOfferDetails?.firstOrNull()
            ?.pricingPhases?.pricingPhaseList?.firstOrNull()
            ?.formattedPrice
            ?.takeIf { it.isNotBlank() }
        return fromDetails ?: _formattedPrices.value[productId]?.takeIf { it.isNotBlank() }
    }

    fun getDisplayPrice(productId: String, defaultPrice: String): String {
        return getOfficialPrice(productId) ?: defaultPrice
    }

    private class GooglePlayBillingGateway(
        private val client: BillingClient
    ) : BillingGateway {

        override val isReady: Boolean
            get() = client.isReady

        override fun startConnection() {
            client.startConnection(PlayBillingManager)
        }

        override fun hasProductDetails(productId: String): Boolean {
            return _productDetailsMap.value[productId] != null
        }

        override fun hasOfferToken(productId: String): Boolean {
            return _productDetailsMap.value[productId]
                ?.subscriptionOfferDetails
                ?.firstOrNull()
                ?.offerToken != null
        }

        override fun launchBillingFlow(activity: Activity, productId: String): BillingResult {
            val productDetails = _productDetailsMap.value[productId]
                ?: return BillingResult.newBuilder()
                    .setResponseCode(BillingClient.BillingResponseCode.ITEM_UNAVAILABLE)
                    .setDebugMessage("ProductDetails ausente para $productId")
                    .build()

            val offerToken = productDetails.subscriptionOfferDetails?.firstOrNull()?.offerToken
                ?: return BillingResult.newBuilder()
                    .setResponseCode(BillingClient.BillingResponseCode.ITEM_UNAVAILABLE)
                    .setDebugMessage("OfferToken ausente para $productId")
                    .build()

            val productDetailsParamsList = listOf(
                BillingFlowParams.ProductDetailsParams.newBuilder()
                    .setProductDetails(productDetails)
                    .setOfferToken(offerToken)
                    .build()
            )

            val billingFlowParams = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(productDetailsParamsList)
                .build()

            return client.launchBillingFlow(activity, billingFlowParams)
        }

        override fun querySubscriptions(onResult: (BillingResult, List<BillingProductRecord>) -> Unit) {
            val productList = SUBSCRIPTION_PRODUCT_IDS.map { productId ->
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(productId)
                    .setProductType(BillingClient.ProductType.SUBS)
                    .build()
            }

            val params = QueryProductDetailsParams.newBuilder()
                .setProductList(productList)
                .build()

            client.queryProductDetailsAsync(params) { billingResult, queryProductDetailsResult ->
                val detailsList = queryProductDetailsResult.productDetailsList ?: emptyList()
                val records = detailsList.map { details ->
                    val formatted = details.subscriptionOfferDetails?.firstOrNull()
                        ?.pricingPhases?.pricingPhaseList?.firstOrNull()
                        ?.formattedPrice
                    BillingProductRecord(
                        productId = details.productId,
                        formattedPrice = formatted,
                        productDetails = details
                    )
                }
                onResult(billingResult, records)
            }
        }

        override fun queryActiveSubscriptions(
            onResult: (BillingResult, List<BillingPurchaseRecord>) -> Unit
        ) {
            val queryPurchasesParams = QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.SUBS)
                .build()

            client.queryPurchasesAsync(queryPurchasesParams) { billingResult, purchaseList ->
                val records = purchaseList.map {
                    BillingPurchaseRecord(
                        products = it.products,
                        purchaseState = it.purchaseState,
                        isAcknowledged = it.isAcknowledged,
                        purchaseToken = it.purchaseToken
                    )
                }
                onResult(billingResult, records)
            }
        }

        override fun acknowledgePurchase(
            purchaseToken: String,
            onResult: (BillingResult) -> Unit
        ) {
            val acknowledgePurchaseParams = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchaseToken)
                .build()

            client.acknowledgePurchase(acknowledgePurchaseParams) { result ->
                onResult(result)
            }
        }
    }
}
