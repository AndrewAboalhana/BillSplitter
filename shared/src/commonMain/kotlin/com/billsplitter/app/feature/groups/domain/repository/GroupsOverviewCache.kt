/**
 * GroupsOverviewCache — the last groups + balances shown on Home, so the next launch opens with them at once.
 *
 * Belongs to one account: [read] returns null for anyone else, and [clear] runs on sign-out.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.domain.repository

import com.billsplitter.app.feature.groups.domain.usecase.GroupOverview

interface GroupsOverviewCache {
    /** null = never saved for this account; an empty list = known to have no groups. */
    fun read(userId: String): List<GroupOverview>?
    fun write(userId: String, groups: List<GroupOverview>)
    fun clear()
}
