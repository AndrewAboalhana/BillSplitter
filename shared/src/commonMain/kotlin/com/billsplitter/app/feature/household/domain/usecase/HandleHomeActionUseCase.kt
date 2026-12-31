/**
 * HandleHomeActionUseCase — a button pressed on a notification, without opening the app. The keys are the ones the server puts in data.actions.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.domain.usecase

import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.feature.household.domain.model.ShopDraft
import com.billsplitter.app.feature.household.domain.repository.HomeBillsRepository
import com.billsplitter.app.feature.household.domain.repository.HomeCatalogRepository
import com.billsplitter.app.feature.household.domain.repository.ShoppingRepository

enum class HomeAction(val key: String, /** Only opens the app. */ val opensApp: Boolean = false) {
    Claim("claim"), Decline("decline"), ClaimBill("claim_bill"), SwapYes("swap_yes"), SwapNo("swap_no"), AddDue("add_due"), HaveDue("have_due"), Add("add", true), Open("open", true);

    fun label(): String = when (this) {
        Claim -> tr("هجيبها", "I'll get it"); Decline -> tr("مش هقدر", "I can't"); ClaimBill -> tr("أنا هدفعها", "I'll pay it"); AddDue -> tr("ضيفهم", "Add them"); SwapYes -> tr("ماشي", "Yes"); SwapNo -> tr("لأ", "No")
        HaveDue -> tr("لسه عندنا", "We still have it"); Add -> tr("ضيف حاجة", "Add something"); Open -> tr("افتح", "Open")
    }

    companion object {
        /** "claim,decline" → actions; keys this build doesn't know are skipped. */
        fun parse(list: String?): List<HomeAction> = list.orEmpty().split(',').mapNotNull { k -> entries.firstOrNull { it.key == k.trim() } }
    }
}

/** What the notification carried. */
data class HomeActionTarget(val groupId: String?, val itemId: String?, val billId: String?, val cycle: Int?, val keys: List<String>)

class HandleHomeActionUseCase(private val shopping: ShoppingRepository, private val bills: HomeBillsRepository, private val catalog: HomeCatalogRepository) {
    suspend operator fun invoke(action: HomeAction, target: HomeActionTarget): Result<Unit> {
        val missing = Result.failure<Unit>(IllegalArgumentException("missing_target"))
        return when (action) {
            HomeAction.Claim -> shopping.claim(target.itemId ?: return missing, true)
            HomeAction.Decline -> shopping.decline(target.itemId ?: return missing)
            HomeAction.SwapYes, HomeAction.SwapNo -> shopping.answerSwap(target.itemId ?: return missing, action == HomeAction.SwapYes)
            HomeAction.ClaimBill -> bills.claim(target.billId ?: return missing, target.cycle ?: return missing, true)
            HomeAction.HaveDue -> shopping.answerSuggestion(target.groupId ?: return missing, target.keys, stillHave = true)
            HomeAction.AddDue -> {
                val group = target.groupId ?: return missing
                val list = shopping.list(group).getOrElse { return Result.failure(it) }
                val known = catalog.catalog()
                val items = target.keys.mapNotNull { k -> known[k] ?: list.own.firstOrNull { it.key == k } }.filter { list.onList(it.key) == null }
                if (items.isNotEmpty()) shopping.add(group, items.map { ShopDraft(it, it.measure.defaultQuantity) }).getOrElse { return Result.failure(it) }
                shopping.answerSuggestion(group, target.keys, stillHave = false)
            }
            HomeAction.Add, HomeAction.Open -> Result.success(Unit)
        }
    }
}
