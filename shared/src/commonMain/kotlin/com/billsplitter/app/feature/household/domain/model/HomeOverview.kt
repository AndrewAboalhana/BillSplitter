/**
 * HomeOverview — what the Home screen shows for each home group: what is missing, who is out buying, the next bill.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.domain.model

data class BillPerson(val name: String, val isMe: Boolean)

/** What I want to hear about from my homes. */
data class HomePrefs(val urgent: Boolean = true, val items: Boolean = true, val bills: Boolean = true, val suggest: Boolean = true)

data class NextBill(val id: String, val kind: String, val name: String, val cents: Long?, val daysLeft: Int, val cycle: Int, val isMine: Boolean, val onlyUs: Boolean, val shared: Boolean = false, val people: List<BillPerson> = emptyList(), val paidCount: Int = 0, val claimedBy: BillPerson? = null)

data class HomeOverview(val groupId: String, val name: String, val currency: String, val count: Int, val itemKeys: List<String>, val shopperName: String?, val iAmShopping: Boolean, val bill: NextBill?, /** Bills late, today or tomorrow. */ val billsSoon: Int = 0)
