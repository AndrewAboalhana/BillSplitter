/**
 * HomeOverview — what the Home screen shows for each home group: what is missing, who is out buying, the next bill.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.domain.model

data class NextBill(val id: String, val kind: String, val name: String, val cents: Long?, val daysLeft: Int, val cycle: Int, val isMine: Boolean, val onlyUs: Boolean)

data class HomeOverview(val groupId: String, val name: String, val currency: String, val count: Int, val itemKeys: List<String>, val shopperName: String?, val iAmShopping: Boolean, val bill: NextBill?)
