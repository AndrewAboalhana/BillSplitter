/**
 * ProfileViewModel
 *
 * Own profile + editor (root-scoped, shared by Route.Profile and Route.ProfileEdit).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.profile.presentation

import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.backend.BackendException
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.core.deeplink.ProfileLinks
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.feature.pro.domain.repository.ProRepository
import com.billsplitter.app.feature.profile.domain.model.ProfileEdit
import com.billsplitter.app.feature.profile.domain.usecase.CheckUsernameUseCase
import com.billsplitter.app.feature.profile.domain.usecase.GetMyProfileUseCase
import com.billsplitter.app.feature.profile.domain.usecase.SetAvatarUseCase
import com.billsplitter.app.feature.profile.domain.usecase.SetInstapayUseCase
import com.billsplitter.app.feature.profile.domain.usecase.UpdateProfileUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val getMyProfile: GetMyProfileUseCase,
    private val checkUsername: CheckUsernameUseCase,
    private val updateProfile: UpdateProfileUseCase,
    private val setAvatar: SetAvatarUseCase,
    private val setInstapay: SetInstapayUseCase,
    private val pro: ProRepository,
    private val remote: com.billsplitter.app.feature.update.domain.usecase.ObserveRemoteConfigUseCase,
) : BaseViewModel<ProfileIntent, ProfileUiState, ProfileUiEffect>(ProfileUiState()) {

    private var usernameJob: Job? = null

    init {
        viewModelScope.launch { pro.state.collect { s -> setState { copy(isPro = s.isPro || profile?.isPro == true) } } }
        // Dashboard switches for the profile extras (search, story card).
        viewModelScope.launch { remote().collect { setState { copy(analysisEnabled = remote.isOn(com.billsplitter.app.feature.update.domain.model.Flags.ANALYSIS), searchEnabled = remote.isOn(com.billsplitter.app.feature.update.domain.model.Flags.PROFILE_SEARCH), shareCardEnabled = remote.isOn(com.billsplitter.app.feature.update.domain.model.Flags.SHARE_CARD)) } } }
    }

    override fun onIntent(intent: ProfileIntent) {
        when (intent) {
            ProfileIntent.Load -> load()
            ProfileIntent.BackClicked -> sendEffect(ProfileUiEffect.Navigation.NavigateBack)
            ProfileIntent.AnalysisClicked -> sendEffect(ProfileUiEffect.Navigation.ToAnalysis)
            ProfileIntent.EditClicked -> { fillEditor(); sendEffect(ProfileUiEffect.Navigation.ToEdit) }
            ProfileIntent.UpsellClicked -> sendEffect(ProfileUiEffect.Navigation.ToPro)
            ProfileIntent.ShareCardClicked -> if (uiState.value.shareCardEnabled) withUsername { setState { copy(showShareCard = true) } }
            ProfileIntent.QrClicked -> setState { copy(showQr = true) }
            ProfileIntent.ShareLinkClicked -> withUsername { sendEffect(ProfileUiEffect.Ui.ShareText(shareText(it))) }
            ProfileIntent.SheetDismissed -> setState { copy(showShareCard = false, showQr = false) }
            ProfileIntent.PayLinkClicked -> payLink()
            is ProfileIntent.SearchChanged -> setState { copy(search = intent.value.lowercase().filter { it in 'a'..'z' || it in '0'..'9' || it == '_' || it == '@' }.take(21)) }
            ProfileIntent.SearchSubmitted -> if (uiState.value.searchEnabled) {
                val u = uiState.value.search.removePrefix("@")
                when {
                    !ProfileLinks.isValidUsername(u) -> sendEffect(ProfileUiEffect.Ui.ShowMessage(tr("اكتب الـ @username كامل بالظبط", "Type the exact @username")))
                    u == uiState.value.profile?.username -> sendEffect(ProfileUiEffect.Ui.ShowMessage(tr("ده إنت 😄", "That's you 😄")))
                    else -> { setState { copy(search = "") }; sendEffect(ProfileUiEffect.Navigation.ToPublicProfile(u)) }
                }
            }
            is ProfileIntent.NameChanged -> setState { copy(editName = intent.value.take(60)) }
            is ProfileIntent.UsernameChanged -> onUsername(intent.value)
            is ProfileIntent.TitleSelected -> proOnly { setState { copy(editTitle = intent.title) } }
            is ProfileIntent.AccentSelected -> proOnly { setState { copy(editAccent = intent.accent) } }
            is ProfileIntent.PrivateToggled -> setState { copy(editPrivate = intent.value) }
            is ProfileIntent.InstapayChanged -> setState { copy(editInstapay = intent.value.take(80)) }
            ProfileIntent.PhotoClicked -> sendEffect(ProfileUiEffect.Ui.PickPhoto)
            is ProfileIntent.PhotoPicked -> avatar(intent.jpeg)
            ProfileIntent.RemovePhotoClicked -> avatar(null)
            ProfileIntent.SaveClicked -> save()
        }
    }

    private fun load() {
        viewModelScope.launch {
            setState { copy(isLoading = profile == null, errorMessage = null) }
            getMyProfile()
                .onSuccess { p -> setState { copy(isLoading = false, profile = p, isPro = isPro || p.isPro) } }
                .onFailure { e -> setState { copy(isLoading = false, errorMessage = message(e)) } }
        }
    }

    private fun fillEditor() {
        val p = uiState.value.profile ?: return
        setState {
            copy(
                editName = p.name, editUsername = p.username.orEmpty(), usernameStatus = UsernameStatus.Idle,
                editTitle = p.title, editAccent = p.accent, editPrivate = p.isPrivate, editInstapay = p.instapay,
            )
        }
    }

    private fun onUsername(raw: String) {
        val v = raw.lowercase().filter { it in 'a'..'z' || it in '0'..'9' || it == '_' }.take(20)
        setState { copy(editUsername = v) }
        usernameJob?.cancel()
        when {
            v.isEmpty() || v == uiState.value.profile?.username -> setState { copy(usernameStatus = UsernameStatus.Idle) }
            !ProfileLinks.isValidUsername(v) -> setState { copy(usernameStatus = UsernameStatus.Invalid) }
            else -> {
                setState { copy(usernameStatus = UsernameStatus.Checking) }
                usernameJob = viewModelScope.launch {
                    delay(400)
                    checkUsername(v).onSuccess { ok ->
                        setState { copy(usernameStatus = if (ok) UsernameStatus.Available else UsernameStatus.Taken) }
                    }.onFailure { setState { copy(usernameStatus = UsernameStatus.Idle) } }
                }
            }
        }
    }

    private fun save() {
        val s = uiState.value
        if (!s.canSave) return
        viewModelScope.launch {
            setState { copy(isSaving = true) }
            val edit = ProfileEdit(s.editName, s.editUsername, s.editTitle, s.editAccent.takeIf { s.isPro }, s.editPrivate)
            val result = updateProfile(edit, s.isPro).mapCatching {
                if (s.editInstapay.trim() != s.profile?.instapay) setInstapay(s.editInstapay).getOrThrow()
            }
            result.onSuccess {
                setState { copy(isSaving = false) }
                sendEffect(ProfileUiEffect.Ui.ShowMessage(tr("اتحفظ ✅", "Saved ✅")))
                sendEffect(ProfileUiEffect.Navigation.NavigateBack)
                load()
            }.onFailure { e ->
                setState { copy(isSaving = false, usernameStatus = if (code(e) == "username_taken") UsernameStatus.Taken else usernameStatus) }
                sendEffect(ProfileUiEffect.Ui.ShowMessage(message(e)))
            }
        }
    }

    private fun avatar(jpeg: ByteArray?) {
        viewModelScope.launch {
            setState { copy(isUploadingAvatar = true) }
            setAvatar(jpeg)
                .onSuccess { setState { copy(isUploadingAvatar = false) }; load() }
                .onFailure { e -> setState { copy(isUploadingAvatar = false) }; sendEffect(ProfileUiEffect.Ui.ShowMessage(message(e))) }
        }
    }

    private fun payLink() {
        val ip = uiState.value.profile?.instapay.orEmpty()
        if (ip.isBlank()) {
            sendEffect(ProfileUiEffect.Ui.ShowMessage(tr("ضيف عنوان إنستاباي علشان صحابك يدفعولك", "Add your InstaPay address so friends can pay you")))
            fillEditor(); sendEffect(ProfileUiEffect.Navigation.ToEdit); return
        }
        sendEffect(ProfileUiEffect.Ui.ShareText(tr("ادفعلي على إنستاباي: $ip", "Pay me on InstaPay: $ip")))
    }

    private inline fun withUsername(block: (String) -> Unit) {
        val u = uiState.value.profile?.username
        if (u.isNullOrBlank()) {
            sendEffect(ProfileUiEffect.Ui.ShowMessage(tr("اختار @username الأول علشان يبقى ليك لينك", "Pick a @username first to get your link")))
            fillEditor(); sendEffect(ProfileUiEffect.Navigation.ToEdit)
        } else block(u)
    }

    private inline fun proOnly(block: () -> Unit) {
        if (uiState.value.isPro) block() else sendEffect(ProfileUiEffect.Navigation.ToPro)
    }

    /** QR dialog without a username → jump to the editor to pick one. */
    fun pickUsername() { setState { copy(showQr = false) }; fillEditor(); sendEffect(ProfileUiEffect.Navigation.ToEdit) }

    fun shareCardText(): String = uiState.value.profile?.username?.let { shareText(it) }.orEmpty()

    private fun shareText(username: String) =
        tr("ضيفني على Split علشان نقسم الحساب بسهولة 👇\n${ProfileLinks.webLink(username)}", "Add me on Split so we can split bills easily 👇\n${ProfileLinks.webLink(username)}")

    private fun code(e: Throwable) = (e as? BackendException)?.code.orEmpty()

    private fun message(e: Throwable): String = when (code(e)) {
        "name_not_allowed" -> tr("الاسم ده فيه كلمة مش مسموحة، جرّب غيره", "That name contains a word that isn't allowed, try another")
        "username_taken" -> tr("الاسم ده محجوز، جرّب غيره", "That username is taken")
        "bad_username" -> tr("من ٣ لـ ٢٠ حرف إنجليزي أو أرقام أو _", "3–20 letters, digits or _")
        "bad_name" -> tr("اكتب اسمك", "Enter your name")
        "pro_required" -> tr("دي ميزة Pro", "That's a Pro feature")
        "banned" -> tr("حسابك موقوف", "Your account is suspended")
        "network" -> tr("مفيش نت، جرّب تاني", "No connection, try again")
        else -> tr("حصلت مشكلة، جرّب تاني", "Something went wrong, try again") + code(e).takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
    }
}
