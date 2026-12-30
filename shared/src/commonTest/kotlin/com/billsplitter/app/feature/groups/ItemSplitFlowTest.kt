/**
 * ItemSplitFlowTest — the group expense form keeps the item split: nothing on the form may silently undo it.
 * Plays the form, scanner and item screen the way AppRoot wires them.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups

import com.billsplitter.app.core.navigation.AppNavigator
import com.billsplitter.app.core.navigation.Route
import com.billsplitter.app.feature.assign.presentation.AssignIntent
import com.billsplitter.app.feature.assign.presentation.AssignViewModel
import com.billsplitter.app.feature.assign.presentation.personLabels
import com.billsplitter.app.feature.bill.data.BillRepositoryImpl
import com.billsplitter.app.feature.bill.domain.model.BillItem
import com.billsplitter.app.feature.bill.domain.model.Person
import com.billsplitter.app.feature.bill.domain.usecase.*
import com.billsplitter.app.feature.groups.domain.GroupScanSession
import com.billsplitter.app.feature.groups.domain.model.*
import com.billsplitter.app.feature.groups.domain.repository.GroupsRepository
import com.billsplitter.app.feature.groups.domain.usecase.*
import com.billsplitter.app.feature.groups.presentation.AddExpenseIntent
import com.billsplitter.app.feature.groups.presentation.AddExpenseViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ItemSplitFlowTest {
    internal class FakeGroups : GroupsRepository {
        var saved: Map<String, Long>? = null
        var savedCents = 0L
        override val activeGroupId = MutableStateFlow<String?>("g")
        override fun openGroup(id: String) = Unit
        override suspend fun getMyBalance(id: String) = Result.success(0L)
        override suspend fun getGroup(id: String) = Result.success(
            GroupDetail("g", "G", "EGP", listOf("a", "b", "c").map { Member(it, "N$it", isGhost = it != "a", isMe = it == "a", isOwner = it == "a", balanceCents = 0) }, emptyList(), emptyList(), "a", true),
        )
        override suspend fun createExpense(groupId: String, title: String, amountCents: Long, payers: Map<String, Long>, splits: Map<String, Long>, parts: List<com.billsplitter.app.feature.groups.domain.ExpensePart>): Result<Unit> {
            saved = splits; savedCents = amountCents; return Result.success(Unit)
        }
        override suspend fun listGroups() = Result.success(emptyList<GroupSummary>())
        override suspend fun createGroup(name: String, icon: String) = Result.success("")
        override suspend fun addGhostMember(groupId: String, name: String) = Result.success("")
        override suspend fun createInvite(groupId: String, ghostMemberId: String?) = Result.success("")
        override suspend fun revokeInvites(groupId: String) = Result.success(Unit)
        override suspend fun previewInvite(code: String): Result<InvitePreview> = Result.failure(Exception())
        override suspend fun joinGroup(code: String) = Result.success("")
        override suspend fun leaveGroup(groupId: String) = Result.success(Unit)
        override suspend fun sendReminders(groupId: String, memberId: String?) = Result.success(0)
        override suspend fun removeMember(groupId: String, memberId: String) = Result.success(true)
        override suspend fun deleteExpense(expenseId: String) = Result.success(Unit)
        override suspend fun setGroupDueDate(groupId: String, isoDate: String?) = Result.success(Unit)
        override suspend fun setInstapayAddress(address: String) = Result.success(Unit)
        override suspend fun getMyInstapayAddress() = Result.success("")
        override suspend fun recordSettlement(groupId: String, fromId: String, toId: String, amountCents: Long) = Result.success(Unit)
    }

    private val groups = FakeGroups()
    private val bills = BillRepositoryImpl()
    private val session = GroupScanSession()
    private val shares = CalculateSharesUseCase()
    private val prepare = PrepareItemDraftUseCase(MembersToBillPeopleUseCase())
    private val build = BuildItemSplitUseCase(shares)
    private lateinit var form: AddExpenseViewModel
    private lateinit var items: AssignViewModel
    private val state get() = form.uiState.value

    @BeforeTest fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        form = AddExpenseViewModel(
            ObserveActiveGroupIdUseCase(groups), GetGroupDetailUseCase(groups), AddExpenseUseCase(groups, SplitEquallyUseCase()), session, ResetBillUseCase(bills),
            ObserveBillUseCase(bills), RestoreBillUseCase(bills), prepare, build, ItemNamesByMemberUseCase(), shares, com.billsplitter.app.feature.groups.domain.usecase.BuildExpensePartsUseCase(shares),
        )
        items = AssignViewModel(
            ObserveBillUseCase(bills), ToggleAssignmentUseCase(bills), AssignAllToEveryoneUseCase(bills), ToggleUnitAssignmentUseCase(bills), ResetUnitsUseCase(bills), shares,
            ToggleSeededUnitUseCase(bills), MergeUnitsUseCase(bills), ToggleEveryoneUseCase(bills), AddItemUseCase(bills), UpdateItemUseCase(bills), RemoveItemUseCase(bills),
        )
        form.onIntent(AddExpenseIntent.Started)
    }

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun scan(vararg list: Pair<String, Double>, qty: List<Int> = emptyList()) = ReplaceItemsUseCase(bills)(list.toList(), qty)
    /** Scanner "التالي" in item mode (AppRoot). */
    private fun toItems() = bills.update { prepare(it, session.members.value) }
    private fun put(item: String, vararg who: String) = who.forEach { items.onIntent(AssignIntent.ItemPersonToggled(item, it)) }
    private fun done() { session.itemSplit.value = build(bills.bill.value); back() }
    private fun back() = form.onIntent(AddExpenseIntent.Started)

    /** h 10 → a, b 20 → b, c 30 → c: the bill from the bug report. */
    private fun splitThree() {
        form.onIntent(AddExpenseIntent.ItemSplitClicked)
        scan("h" to 10.0, "b" to 20.0, "c" to 30.0); toItems()
        put("i0", "a"); put("i1", "b"); put("i2", "c"); done()
    }
    private val three = mapOf("a" to 1000L, "b" to 2000L, "c" to 3000L)

    @Test fun finishedSplitFillsTheForm() {
        splitThree()
        assertTrue(state.byItems); assertEquals("60.00", state.amountText); assertEquals(three, state.itemSplits)
        assertEquals(listOf("h"), state.itemNames["a"]); assertEquals(3, state.itemCount); assertEquals(0, state.itemsLeft)
    }

    @Test fun equallyAndBackKeepsTheSplit() {
        splitThree()
        form.onIntent(AddExpenseIntent.EqualSplitClicked)
        assertFalse(state.byItems); assertTrue(state.hasItemSplit)
        form.onIntent(AddExpenseIntent.ParticipantToggled("b"))
        form.onIntent(AddExpenseIntent.SelectAllClicked)
        form.onIntent(AddExpenseIntent.AmountChanged("99"))
        form.onIntent(AddExpenseIntent.ItemSplitClicked)
        assertTrue(state.byItems); assertEquals(three, state.itemSplits); assertEquals("60.00", state.amountText)
        assertFalse(session.active.value, "no scanner needed")
    }

    @Test fun amountIsLockedByItems() {
        splitThree()
        form.onIntent(AddExpenseIntent.AmountChanged("5"))
        assertEquals("60.00", state.amountText); assertNotNull(state.itemSplits)
    }

    @Test fun saveUsesTheChosenWay() {
        splitThree()
        form.onIntent(AddExpenseIntent.SaveClicked)
        assertEquals(three, groups.saved); assertEquals(6000L, groups.savedCents)
        form.onIntent(AddExpenseIntent.EqualSplitClicked)
        form.onIntent(AddExpenseIntent.SaveClicked)
        assertEquals(mapOf("a" to 2000L, "b" to 2000L, "c" to 2000L), groups.saved)
    }

    @Test fun editReopensTheSameItems() {
        splitThree()
        ResetBillUseCase(bills)() // someone else used the shared bill meanwhile
        form.onIntent(AddExpenseIntent.EditItemSplitClicked)
        assertTrue(session.active.value && session.splitByItems.value)
        assertEquals(setOf("b"), bills.bill.value.assignments["i1"])
        put("i1", "a"); done()
        assertEquals(mapOf("a" to 2000L, "b" to 1000L, "c" to 3000L), state.itemSplits)
    }

    @Test fun unfinishedEditBlocksSaveInsteadOfGoingEqual() {
        splitThree()
        form.onIntent(AddExpenseIntent.EditItemSplitClicked)
        put("i1", "b"); back() // now nobody is on it
        assertTrue(state.byItems); assertNull(state.itemSplits); assertEquals(1, state.itemsLeft); assertEquals("60.00", state.amountText)
        form.onIntent(AddExpenseIntent.SaveClicked)
        assertNull(groups.saved); assertNotNull(state.formError)
    }

    @Test fun unfinishedFirstTimeIsKept() {
        form.onIntent(AddExpenseIntent.ItemSplitClicked)
        scan("h" to 10.0, "b" to 20.0); toItems(); put("i0", "a")
        toItems() // back to the items list and "next" again
        assertEquals(setOf("a"), bills.bill.value.assignments["i0"])
        back()
        assertFalse(state.byItems); assertTrue(state.hasItemSplit)
        form.onIntent(AddExpenseIntent.ItemSplitClicked)
        assertEquals(setOf("a"), bills.bill.value.assignments["i0"], "opens where it was left")
    }

    @Test fun newScanAsksFirstAndBackingOutLosesNothing() {
        splitThree()
        form.onIntent(AddExpenseIntent.ScanClicked)
        assertTrue(state.confirmRescan); assertFalse(session.active.value)
        form.onIntent(AddExpenseIntent.RescanDismissed)
        assertFalse(state.confirmRescan)
        form.onIntent(AddExpenseIntent.ScanClicked); form.onIntent(AddExpenseIntent.RescanConfirmed)
        assertTrue(session.active.value)
        back() // no photo taken
        assertEquals(three, state.itemSplits); assertTrue(state.byItems)
        form.onIntent(AddExpenseIntent.EditItemSplitClicked)
        assertEquals(3, bills.bill.value.items.size)
    }

    @Test fun equalScanThenByItemsNeedsNoSecondScan() {
        form.onIntent(AddExpenseIntent.ScanClicked)
        assertFalse(session.splitByItems.value)
        scan("h" to 10.0, "b" to 20.0)
        session.scannedAmount.value = "30"; back()
        assertEquals("30", state.amountText); assertFalse(state.byItems); assertFalse(state.hasItemSplit)
        form.onIntent(AddExpenseIntent.ItemSplitClicked)
        assertEquals(2, bills.bill.value.items.size); assertEquals(3, bills.bill.value.people.size)
        items.onIntent(AssignIntent.EveryoneToggled("i0")); items.onIntent(AssignIntent.EveryoneToggled("i1")); done()
        assertTrue(state.byItems); assertEquals("30.00", state.amountText)
    }

    @Test fun deletingEveryItemClearsTheSplit() {
        splitThree()
        form.onIntent(AddExpenseIntent.EditItemSplitClicked)
        listOf("i0", "i1", "i2").forEach { items.onIntent(AssignIntent.EditorOpened(it)); items.onIntent(AssignIntent.EditorDeleted) }
        back()
        assertFalse(state.byItems); assertFalse(state.hasItemSplit); assertNull(state.itemSplits)
    }

    @Test fun reopeningTheFormStartsClean() {
        splitThree(); form.onIntent(AddExpenseIntent.Started)
        assertFalse(state.byItems); assertFalse(state.hasItemSplit); assertEquals("", state.amountText)
    }

    @Test fun editingAnItemKeepsItsPeople() {
        form.onIntent(AddExpenseIntent.ItemSplitClicked)
        scan("Bizza" to 18.0); toItems(); put("i0", "a", "b")
        items.onIntent(AssignIntent.EditorOpened("i0")); items.onIntent(AssignIntent.EditorSaved("Pizza", "90", 2))
        val b = bills.bill.value
        assertEquals("Pizza", b.items.single().name); assertEquals(180.0, b.items.single().price); assertEquals(setOf("a", "b"), b.assignments["i0"])
        assertNull(items.uiState.value.editor)
        items.onIntent(AssignIntent.EditorOpened(null)); items.onIntent(AssignIntent.EditorSaved("", "5", 1))
        assertNotNull(items.uiState.value.editor?.error)
        items.onIntent(AssignIntent.EditorSaved("Cola", "٢٥", 1))
        assertEquals(25.0, bills.bill.value.items.last().price)
    }

    @Test fun unitsStartFromTheWholeLineAndMergeBack() {
        form.onIntent(AddExpenseIntent.ItemSplitClicked)
        scan("Pizza" to 180.0, qty = listOf(2)); toItems(); put("i0", "a", "b")
        items.onIntent(AssignIntent.UnitPersonToggled("i0", 1, "b"))
        var b = bills.bill.value; val pizza = b.items.single()
        assertEquals(setOf("a", "b"), b.unitPeople(pizza, 0)); assertEquals(setOf("a"), b.unitPeople(pizza, 1)); assertTrue(b.isAssigned(pizza))
        assertEquals(mapOf("a" to 13500L, "b" to 4500L), build(b).splits)
        // 2 → 3 adds an empty unit, 3 → 1 keeps the first unit's people
        items.onIntent(AssignIntent.EditorOpened("i0")); items.onIntent(AssignIntent.EditorSaved("Pizza", "90", 3))
        b = bills.bill.value; assertEquals(2, b.assignedUnits(b.items.single()))
        items.onIntent(AssignIntent.UnitsMerged("i0"))
        assertEquals(setOf("a", "b"), bills.bill.value.assignments["i0"]); assertFalse(bills.bill.value.isPerUnit(bills.bill.value.items.single()))
        items.onIntent(AssignIntent.UnitPersonToggled("i0", 0, "a"))
        items.onIntent(AssignIntent.EditorOpened("i0")); items.onIntent(AssignIntent.EditorSaved("Pizza", "90", 1))
        assertEquals(setOf("b"), bills.bill.value.assignments["i0"])
    }

    @Test fun everyoneTogglesOnAndOff() {
        form.onIntent(AddExpenseIntent.ItemSplitClicked); scan("h" to 9.0); toItems(); put("i0", "a")
        items.onIntent(AssignIntent.EveryoneToggled("i0")); assertEquals(3, bills.bill.value.assignments["i0"]?.size)
        items.onIntent(AssignIntent.EveryoneToggled("i0")); assertEquals(0, bills.bill.value.assignments["i0"]?.size)
    }

    @Test fun renamingNeverMovesMoney() {
        val i = BillItem("i0", "x", 100.0, 3)
        assertEquals("33.33", i.unitPriceText())
        assertEquals(100.0, editedLinePrice(i, "33.33", 3)); assertEquals(200.0, editedLinePrice(i, "33.33", 6)); assertEquals(105.0, editedLinePrice(i, "35", 3))
    }

    @Test fun sameNamesAreToldApart() {
        val me = Person("1", "Andrew", "", 0, isMe = true)
        assertEquals("andrew", personLabels(listOf(me, Person("2", "andrew", "", 1)))["2"])
        val l = personLabels(listOf(me, Person("2", "Sara", "", 1), Person("3", "sara ", "", 2)))
        assertEquals("Sara 1", l["2"]); assertEquals("sara 2", l["3"])
    }

    @Test fun backToFormFromEitherPath() {
        val n = AppNavigator()
        n.resetTo(Route.Home); n.navigate(Route.AddExpense); n.navigate(Route.Assign); n.backTo(Route.AddExpense)
        assertEquals(listOf(Route.Home, Route.AddExpense), n.stack.value)
        n.navigate(Route.Scan); n.navigate(Route.Assign); n.backTo(Route.AddExpense); n.backTo(Route.AddExpense)
        assertEquals(listOf(Route.Home, Route.AddExpense), n.stack.value)
    }
}
