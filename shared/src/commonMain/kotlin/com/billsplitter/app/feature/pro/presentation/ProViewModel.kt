/**
 * ProViewModel
 *
 * Pro paywall/status logic: loads the store product, buys (PurchaseProUseCase → verify-purchase Edge Function), restores, opens store management. Pending = slow payment methods confirmed later via RTDN.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.pro.presentation

import com.billsplitter.app.core.i18n.tr
import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.feature.auth.domain.usecase.ObserveAuthUserUseCase
import com.billsplitter.app.feature.pro.domain.model.PurchaseResult
import com.billsplitter.app.feature.pro.domain.usecase.LoadProProductUseCase
import com.billsplitter.app.feature.pro.domain.usecase.ManageSubscriptionUrlUseCase
import com.billsplitter.app.feature.pro.domain.usecase.ObserveProStateUseCase
import com.billsplitter.app.feature.pro.domain.usecase.PurchaseProUseCase
import com.billsplitter.app.feature.pro.domain.usecase.RefreshProUseCase
import com.billsplitter.app.feature.pro.domain.usecase.RestorePurchasesUseCase
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class ProViewModel(
    private val remoteConfig: com.billsplitter.app.feature.update.domain.usecase.ObserveRemoteConfigUseCase,
    observeUser: ObserveAuthUserUseCase,
    observePro: ObserveProStateUseCase,
    private val refreshPro: RefreshProUseCase,
    private val loadProduct: LoadProProductUseCase,
    private val purchase: PurchaseProUseCase,
    private val restore: RestorePurchasesUseCase,
    private val manageUrl: ManageSubscriptionUrlUseCase,
) : BaseViewModel<ProIntent, ProUiState, ProUiEffect>(ProUiState()) {

    init {
        // Paywall copy can be tuned from the dashboard (values pro_subtitle_ar / pro_subtitle_en).
        viewModelScope.launch {
            remoteConfig().collect { setState { copy(subtitle = com.billsplitter.app.core.i18n.tr(remoteConfig.value("pro_subtitle_ar") ?: "", remoteConfig.value("pro_subtitle_en") ?: "").ifBlank { null }) } }
        }
        viewModelScope.launch {
            combine(observeUser(), observePro()) { u, p -> (u != null) to p }.collect { (signedIn, pro) ->
                setState { copy(signedIn = signedIn, pro = pro, pending = if (pro.isPro) false else pending) }
            }
        }
        viewModelScope.launch {
            refreshPro()
            val products = loadProduct()
            setState { copy(products = products, productLoaded = true, selectedPlan = if (products.any { it.plan == com.billsplitter.app.core.platform.ProPlan.Yearly }) com.billsplitter.app.core.platform.ProPlan.Yearly else products.firstOrNull()?.plan ?: selectedPlan) }
        }
    }

    override fun onIntent(intent: ProIntent) {
        when (intent) {
            is ProIntent.PlanSelected -> setState { copy(selectedPlan = intent.plan) }
            // Server switch (app_config.flags.pro): new subscriptions can be paused; existing Pro keeps working.
            ProIntent.SubscribeClicked ->
                if (!remoteConfig.isOn(com.billsplitter.app.feature.update.domain.model.Flags.PRO)) sendEffect(ProUiEffect.Ui.ShowMessage(com.billsplitter.app.core.i18n.tr("الاشتراك متوقف مؤقتاً — جرّب كمان شوية", "Subscriptions are paused for now — try again later")))
                else subscribe()
            ProIntent.RestoreClicked -> restorePurchases()
            ProIntent.ManageClicked -> sendEffect(ProUiEffect.Ui.OpenUrl(manageUrl()))
            ProIntent.SignInClicked -> sendEffect(ProUiEffect.Navigation.ToAuth)
            ProIntent.BackClicked -> sendEffect(ProUiEffect.Navigation.NavigateBack)
        }
    }

    private fun subscribe() {
        if (uiState.value.purchasing) return
        viewModelScope.launch {
            setState { copy(purchasing = true, errorMessage = null) }
            when (val r = purchase(uiState.value.product?.plan ?: uiState.value.selectedPlan)) {
                PurchaseResult.Success -> {
                    setState { copy(purchasing = false, pending = false) }
                    sendEffect(ProUiEffect.Ui.ShowMessage(tr("أهلاً في Pro! 🎉", "Welcome to Pro! 🎉")))
                }
                PurchaseResult.Pending -> setState { copy(purchasing = false, pending = true) }
                PurchaseResult.Cancelled -> setState { copy(purchasing = false) }
                is PurchaseResult.Failed -> setState { copy(purchasing = false, errorMessage = message(r.code)) }
            }
        }
    }

    private fun restorePurchases() {
        if (uiState.value.purchasing) return
        viewModelScope.launch {
            setState { copy(purchasing = true, errorMessage = null) }
            val r = restore()
            setState { copy(purchasing = false) }
            sendEffect(
                ProUiEffect.Ui.ShowMessage(
                    when (r) {
                        PurchaseResult.Success -> tr("تمام، Pro شغّال ✅", "Done, Pro is active ✅")
                        is PurchaseResult.Failed -> message(r.code)
                        else -> tr("ملقيناش اشتراك على حسابك في المتجر", "We couldn't find a subscription on your store account")
                    },
                ),
            )
        }
    }

    private fun message(code: String) = when {
        code.contains("belongs_to_other_account") || code.contains("token_owned_by_other") ->
            tr("الاشتراك ده مربوط بحساب Split تاني. ادخل بالحساب اللي اشتركت بيه.", "This subscription belongs to another Split account. Sign in with the account you subscribed with.")
        code.startsWith("verify_failed:") -> tr("لقينا اشتراكك بس السيرفر لسه مأكدهوش. جرّب كمان شوية.", "We found your subscription but the server hasn't confirmed it yet. Try again shortly.") + " (${code.removePrefix("verify_failed:").take(60)})"
        else -> messageFor(code)
    }

    private fun messageFor(code: String) = when (code) {
        "sign_in_required" -> tr("سجّل دخول بحساب الأول", "Sign in with an account first")
        "already_owned" -> tr("عندك اشتراك بالفعل — جرّب «استعادة المشتريات»", "You already have a subscription — try «Restore purchases»")
        "product_unavailable" -> tr("الاشتراك مش متاح دلوقتي، جرّب بعد شوية", "Subscriptions aren't available right now, try again in a bit")
        "unsupported" -> tr("الشراء على iPhone لسه مش متاح", "Purchasing on iPhone isn't available yet")
        "verify_failed" -> tr("الدفع تم لكن لسه مأكدناش — جرّب «اتأكد من الدفع»", "Payment went through but we haven't confirmed it yet — try «Check payment»")
        // Code shown small at the end so a screenshot tells us what went wrong.
        else -> tr("الدفع مانجحش. لو اتخصم منك، دوس «استرجع المشتريات».", "Payment didn't go through. If you were charged, tap «Restore purchases».") + " ($code)"
    }
}
