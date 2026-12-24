/**
 * SettleTest — the "Settle up" screen for all groups: who shows in which card, and what each button does.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.settle

import com.billsplitter.app.core.backend.BackendException
import com.billsplitter.app.core.deeplink.PendingGroupOpen
import com.billsplitter.app.feature.auth.domain.model.AuthUser
import com.billsplitter.app.feature.auth.domain.model.SignUpOutcome
import com.billsplitter.app.feature.auth.domain.repository.AuthRepository
import com.billsplitter.app.feature.auth.domain.usecase.ObserveAuthUserUseCase
import com.billsplitter.app.feature.groups.ItemSplitFlowTest
import com.billsplitter.app.feature.groups.domain.model.Member
import com.billsplitter.app.feature.groups.domain.repository.GroupsRepository
import com.billsplitter.app.feature.groups.domain.usecase.SendRemindersUseCase
import com.billsplitter.app.feature.groups.domain.usecase.SuggestSettlementsUseCase
import com.billsplitter.app.feature.settle.domain.model.*
import com.billsplitter.app.feature.settle.domain.repository.SettleRepository
import com.billsplitter.app.feature.settle.domain.usecase.*
import com.billsplitter.app.feature.settle.presentation.SettleIntent
import com.billsplitter.app.feature.settle.presentation.SettleUiEffect
import com.billsplitter.app.feature.settle.presentation.SettleViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SettleTest {
    @BeforeTest fun up() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @AfterTest fun down() = Dispatchers.resetMain()

    private fun m(id: String, cents: Long, ghost: Boolean = false) = Member(id, id, isGhost = ghost, isMe = id == "me", isOwner = false, balanceCents = cents)
    private fun group(id: String, vararg members: Member, claims: List<SettleClaim> = emptyList(), own: Boolean = false) = SettleGroup(id, id, "sparkle", "EGP", own, members.toList(), claims)
    private val lines = BuildSettleLinesUseCase(SuggestSettlementsUseCase())

    @Test
    fun netInsideTheGroup() {
        // I owe Sara 200 and Karim owes me 100: my net is 100, so one row, straight to Sara.
        val l = lines(group("sahel", m("me", -10000), m("sara", 20000), m("karim", -10000)))
        assertEquals(listOf(Triple("sara", 10000L, SettleKind.Pay)), l.map { Triple(it.person.id, it.amountCents, it.kind) })
    }

    @Test
    fun waitingClaimIsNotAskedAgain() {
        val c = SettleClaim("c", "me", "sara", 10000, canNudge = false)
        val l = lines(group("g", m("me", -15000), m("sara", 10000), m("omar", 5000), claims = listOf(c)))
        assertEquals(listOf("omar" to SettleKind.Pay, "sara" to SettleKind.PayWaiting), l.map { it.person.id to it.kind })
        assertEquals(listOf(5000L, 10000L), l.map { it.amountCents })
    }

    @Test
    fun newExpenseWhileWaitingShowsOnlyTheRest() {
        val c = SettleClaim("c", "me", "sara", 10000, canNudge = true)
        val l = lines(group("g", m("me", -13000), m("sara", 13000), claims = listOf(c)))
        assertEquals(listOf(3000L to SettleKind.Pay, 10000L to SettleKind.PayWaiting), l.map { it.amountCents to it.kind })
    }

    @Test
    fun receiverAnswersFirstAndOthersSeeNothing() {
        val c = SettleClaim("c", "omar", "me", 5000, canNudge = true)
        val mine = lines(group("g", m("me", 8000), m("omar", -5000), m("mina", -3000, ghost = true), claims = listOf(c)))
        assertEquals(listOf("omar" to SettleKind.Answer, "mina" to SettleKind.Owed), mine.map { it.person.id to it.kind })
        assertTrue(lines(group("g", m("me", 0), m("a", -5), m("b", 5), claims = listOf(SettleClaim("x", "a", "b", 5, true)))).isEmpty())
        // The receiver left the app: the owner answers instead.
        val left = group("g", m("me", 0), m("a", -5), m("b", 5, ghost = true), claims = listOf(SettleClaim("x", "a", "b", 5, true)), own = true)
        assertEquals(SettleKind.Answer, lines(left).single().kind)
    }

    private class FakeAuth : AuthRepository {
        override val user = MutableStateFlow<AuthUser?>(AuthUser("me", "m@x.com", "Me"))
        override val hasSession = MutableStateFlow(true)
        override suspend fun ensureGuestSession() = Result.success(Unit)
        override suspend fun signIn(email: String, password: String) = Result.success(Unit)
        override suspend fun signInWithIdToken(provider: String, idToken: String, nonce: String?, name: String?) = Result.success(Unit)
        override suspend fun signUp(name: String, email: String, password: String) = Result.success(SignUpOutcome.SignedIn)
        override fun signOut() { user.value = null }
        override suspend fun deleteAccount() = Result.success(Unit)
    }

    private inner class FakeSettle : SettleRepository {
        var groups = listOf(
            group("sahel", m("me", -10000), m("sara", 10000)),
            group("flat", m("me", 17000), m("karim", -10000), m("mina", -7000, ghost = true)),
            group("dinner", m("me", 0), m("x", 0)),
        )
        val calls = mutableListOf<String>()
        var failWith: String? = null
        override suspend fun overview() = Result.success(groups)
        override suspend fun claimPayment(groupId: String, toId: String, amountCents: Long): Result<ClaimResult> {
            calls += "claim $toId $amountCents"
            failWith?.let { return Result.failure(BackendException(it)) }
            groups = groups.map { if (it.id == groupId) it.copy(claims = listOf(SettleClaim("c", "me", toId, amountCents, false))) else it }
            return Result.success(ClaimResult.Waiting)
        }
        override suspend fun respond(claimId: String, received: Boolean): Result<Unit> { calls += "respond $received"; return Result.success(Unit) }
        override suspend fun cancel(claimId: String): Result<Unit> { calls += "cancel"; groups = groups.map { it.copy(claims = emptyList()) }; return Result.success(Unit) }
        override suspend fun nudge(claimId: String): Result<Boolean> { calls += "nudge"; return Result.success(true) }
        override suspend fun markReceived(groupId: String, fromId: String, amountCents: Long): Result<Unit> { calls += "received $fromId $amountCents"; return Result.success(Unit) }
    }

    private class Reminders(val sent: MutableList<String> = mutableListOf()) : GroupsRepository by ItemSplitFlowTest.FakeGroups() {
        override suspend fun sendReminders(groupId: String, memberId: String?): Result<Int> { sent += "$groupId/$memberId"; return Result.success(1) }
    }

    private val repo = FakeSettle()
    private val reminders = Reminders()
    private val pending = PendingGroupOpen()
    private val auth = FakeAuth()
    private fun vm() = SettleViewModel(
        GetSettleOverviewUseCase(repo), lines, ClaimPaymentUseCase(repo), RespondClaimUseCase(repo), CancelClaimUseCase(repo),
        NudgeClaimUseCase(repo), MarkReceivedUseCase(repo), SendRemindersUseCase(reminders), pending, ObserveAuthUserUseCase(auth),
    ).also { it.onIntent(SettleIntent.Refresh) }

    @Test
    fun payAsksThenWaitsAndCanBeTakenBack() = runTest {
        val vm = vm()
        assertEquals(listOf("sahel", "flat"), vm.uiState.value.cards.map { it.groupId }) // what I owe comes first
        assertEquals(17000L to 10000L, vm.uiState.value.let { it.owedCents to it.oweCents })
        assertEquals(listOf("dinner"), vm.uiState.value.settledNames)
        vm.onIntent(SettleIntent.PayClicked(vm.uiState.value.cards[0].lines[0]))
        assertTrue(repo.calls.isEmpty()) // nothing is sent before the sheet is confirmed
        vm.onIntent(SettleIntent.PayConfirmed)
        assertEquals(listOf("claim sara 10000"), repo.calls)
        val waiting = vm.uiState.value.cards.first { it.groupId == "sahel" }.lines.single()
        assertEquals(SettleKind.PayWaiting, waiting.kind)
        assertEquals(10000L, vm.uiState.value.oweCents) // still owed until Sara confirms
        vm.onIntent(SettleIntent.WaitingClicked(waiting)); vm.onIntent(SettleIntent.CancelClaimClicked)
        assertEquals(SettleKind.Pay, vm.uiState.value.cards.first { it.groupId == "sahel" }.lines.single().kind)
        assertNull(vm.uiState.value.busyKey)
    }

    @Test
    fun gotItAsksFirstUnlessTheySaidTheyPaid() = runTest {
        val vm = vm()
        val karim = vm.uiState.value.cards.first { it.groupId == "flat" }.lines.first { it.person.id == "karim" }
        vm.onIntent(SettleIntent.ReceivedClicked(karim))
        assertTrue(repo.calls.isEmpty()); vm.onIntent(SettleIntent.ReceivedConfirmed)
        assertEquals(listOf("received karim 10000"), repo.calls)
        repo.groups = listOf(group("flat", m("me", 10000), m("karim", -10000), claims = listOf(SettleClaim("c", "karim", "me", 10000, true))))
        vm.onIntent(SettleIntent.Refresh)
        vm.onIntent(SettleIntent.ReceivedClicked(vm.uiState.value.cards.single().lines.single()))
        assertEquals("respond true", repo.calls.last())
    }

    @Test
    fun remindersGoByPushOrWhatsApp() = runTest {
        val vm = vm()
        val flat = vm.uiState.value.cards.first { it.groupId == "flat" }.lines
        vm.onIntent(SettleIntent.RemindClicked(flat.first { it.person.id == "karim" }))
        assertEquals(listOf("flat/karim"), reminders.sent)
        assertTrue(vm.effect.first() is SettleUiEffect.Ui.ShowMessage)
        vm.onIntent(SettleIntent.RemindClicked(flat.first { it.person.id == "mina" }))
        assertEquals(1, reminders.sent.size) // no account: no push
        val wa = vm.effect.first() as SettleUiEffect.Ui.OpenWhatsApp
        assertTrue("70" in wa.text && "flat" in wa.text)
    }

    @Test
    fun changedBalanceReloadsAndFreesTheButtons() = runTest {
        repo.failWith = "balance_changed"
        val vm = vm()
        vm.onIntent(SettleIntent.PayClicked(vm.uiState.value.cards[0].lines[0])); vm.onIntent(SettleIntent.PayConfirmed)
        assertNull(vm.uiState.value.busyKey)
        assertTrue(vm.effect.first() is SettleUiEffect.Ui.ShowMessage)
    }

    @Test
    fun settlePushOpensThisScreenWithItsGroupFirst() = runTest {
        val vm = vm()
        pending.offerTap("flat", "settle")
        assertNull(pending.groupId.value) // the group screen must not open too
        assertEquals("settle", pending.route.value)
        assertEquals("flat", vm.uiState.value.cards.first().groupId)
        pending.offerTap("g", "")
        assertEquals("g", pending.groupId.value)
    }

    @Test
    fun anotherAccountSeesNothingOfMine() = runTest {
        val vm = vm()
        assertTrue(vm.uiState.value.cards.isNotEmpty())
        auth.signOut()
        assertTrue(vm.uiState.value.cards.isEmpty())
    }
}
