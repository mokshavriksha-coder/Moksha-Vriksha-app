package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.DownloadedMediaEntity
import com.example.data.local.LocalReminderSettings
import com.example.data.local.MokshaDao
import com.example.data.local.OfflineMediaManager
import com.example.data.local.UserPreferencesStore
import com.example.data.remote.MathaRepository
import com.example.media.AudioPlaybackState
import com.example.media.AudioPlayerController
import com.example.media.InspectedMediaResult
import com.example.media.MediaUploadValidator
import com.example.model.AdminAuditLog
import com.example.model.AdminUser
import com.example.model.AppLanguage
import com.example.model.BlessingAudio
import com.example.model.DonationCategory
import com.example.model.DonationQrConfig
import com.example.model.DonationRecord
import com.example.model.EnquiryStatus
import com.example.model.GalleryMediaItem
import com.example.model.GalleryMediaType
import com.example.model.HostelUpdate
import com.example.model.MaterialDonationEnquiry
import com.example.model.MaterialRequirement
import com.example.model.MathaEvent
import com.example.model.MathaMainConfig
import com.example.model.PaymentStatus
import com.example.model.PublicContributor
import com.example.model.UserProfile
import com.example.notifications.ReminderScheduler
import com.example.payment.UpiPaymentHelper
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

enum class SevaFlowStep {
  CHOOSE,
  PAY_QR_AND_UPI,
  STATUS_AND_RECEIPT,
}

data class ActiveSevaSession(
  val amountInr: Long = 1L,
  val category: DonationCategory = DonationCategory.DAILY_SEVA,
  val step: SevaFlowStep = SevaFlowStep.CHOOSE,
  val contributionDateKey: String = UpiPaymentHelper.currentContributionDateKey(),
  val transactionRef: String = UpiPaymentHelper.generateTransactionRef(),
  val createdDonationId: String? = null,
  val latestStatus: PaymentStatus = PaymentStatus.PENDING_VERIFICATION,
  val isSubmitting: Boolean = false,
  val wantsReceipt: Boolean = false,
  val hideDonorDetailsOnReceipt: Boolean = false,
  val receiptDonorName: String = "",
  val showThankYouPopup: Boolean = false,
  val thankYouStatus: PaymentStatus? = null,
)

class MainViewModel(
  private val app: Application,
  val currentUserId: String,
  val currentUserEmail: String,
  val currentUserName: String,
  private val repository: MathaRepository,
  private val prefs: UserPreferencesStore,
  private val dao: MokshaDao,
  private val offlineMedia: OfflineMediaManager,
) : ViewModel() {

  private val audioPlayer = AudioPlayerController(app, viewModelScope)
  val audioState: StateFlow<AudioPlaybackState> = audioPlayer.state

  val language: StateFlow<AppLanguage> = prefs.languageFlow.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000L),
    initialValue = AppLanguage.KANNADA,
  )

  val reminderSettings: StateFlow<LocalReminderSettings> = prefs.reminderSettingsFlow.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000L),
    initialValue = LocalReminderSettings(),
  )

  private val _isOfflineMode = MutableStateFlow(false)
  val isOfflineMode: StateFlow<Boolean> = _isOfflineMode.asStateFlow()

  private val _toastMessage = MutableStateFlow<String?>(null)
  val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

  private val _sevaSession = MutableStateFlow(ActiveSevaSession())
  val sevaSession: StateFlow<ActiveSevaSession> = _sevaSession.asStateFlow()

  private val shownThankYouTransactionKeys = mutableSetOf<String>()

  val isAdmin: StateFlow<Boolean> = repository.observeIsAdmin(currentUserId)
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

  val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
    .catch { error ->
      unwrapAndLog("UserProfile", error)
      emit(null)
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

  val mathaConfig: StateFlow<MathaMainConfig> = repository.observeMathaConfig()
    .map {
      _isOfflineMode.value = false
      it
    }
    .catch { error ->
      unwrapAndLog("MathaConfig", error)
      _isOfflineMode.value = true
      emit(MathaMainConfig())
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), MathaMainConfig())

  val donationQr: StateFlow<DonationQrConfig?> = repository.observeDonationQr()
    .catch { error ->
      unwrapAndLog("DonationQr", error)
      emit(null)
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

  val publishedEvents: StateFlow<UiState<List<MathaEvent>>> =
    combine(
      repository.observePublishedEvents()
        .map<List<MathaEvent>, UiState<List<MathaEvent>>> { UiState.Success(it) }
        .catch { error ->
          unwrapAndLog("Events", error)
          _isOfflineMode.value = true
          emit(UiState.Error(extractErrorMessage(error)))
        },
      repository.observeCachedEvents(),
    ) { remote, cached ->
      when {
        remote is UiState.Success -> remote
        cached.isNotEmpty() -> UiState.Success(cached)
        else -> remote
      }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val publishedBlessings: StateFlow<UiState<List<BlessingAudio>>> =
    combine(
      repository.observePublishedBlessings()
        .map<List<BlessingAudio>, UiState<List<BlessingAudio>>> { UiState.Success(it) }
        .catch { error ->
          unwrapAndLog("Blessings", error)
          _isOfflineMode.value = true
          emit(UiState.Error(extractErrorMessage(error)))
        },
      repository.observeCachedBlessings(),
    ) { remote, cached ->
      when {
        remote is UiState.Success -> remote
        cached.isNotEmpty() -> UiState.Success(cached)
        else -> remote
      }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val publishedGalleryMedia: StateFlow<UiState<List<GalleryMediaItem>>> =
    combine(
      repository.observePublishedGalleryMedia()
        .map<List<GalleryMediaItem>, UiState<List<GalleryMediaItem>>> { UiState.Success(it) }
        .catch { error ->
          unwrapAndLog("GalleryMedia", error)
          _isOfflineMode.value = true
          emit(UiState.Error(extractErrorMessage(error)))
        },
      repository.observeCachedGalleryMedia(),
    ) { remote, cached ->
      when {
        remote is UiState.Success -> remote
        cached.isNotEmpty() -> UiState.Success(cached)
        else -> remote
      }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val materialRequirements: StateFlow<UiState<List<MaterialRequirement>>> =
    repository.observeActiveMaterialRequirements()
      .map<List<MaterialRequirement>, UiState<List<MaterialRequirement>>> { UiState.Success(it) }
      .catch { error ->
        unwrapAndLog("Materials", error)
        emit(UiState.Error(extractErrorMessage(error)))
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val hostelUpdates: StateFlow<UiState<List<HostelUpdate>>> =
    combine(
      repository.observePublishedHostelUpdates()
        .map<List<HostelUpdate>, UiState<List<HostelUpdate>>> { UiState.Success(it) }
        .catch { error ->
          unwrapAndLog("HostelUpdates", error)
          _isOfflineMode.value = true
          emit(UiState.Error(extractErrorMessage(error)))
        },
      repository.observeCachedHostelUpdates(),
    ) { remote, cached ->
      when {
        remote is UiState.Success -> remote
        cached.isNotEmpty() -> UiState.Success(cached)
        else -> remote
      }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  val userDonations: StateFlow<List<DonationRecord>> =
    combine(
      repository.observeUserDonations(currentUserId)
        .catch { error ->
          unwrapAndLog("UserDonations", error)
          emit(emptyList())
        },
      repository.observeLocalCachedDonations(currentUserId),
    ) { remote, cached ->
      if (remote.isNotEmpty()) remote else cached
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val userMaterialEnquiries: StateFlow<List<MaterialDonationEnquiry>> =
    repository.observeUserMaterialEnquiries(currentUserId)
      .catch { error ->
        unwrapAndLog("UserMaterialEnquiries", error)
        emit(emptyList())
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val publicContributors: StateFlow<List<PublicContributor>> =
    repository.observePublicContributors()
      .catch { error ->
        unwrapAndLog("PublicContributors", error)
        emit(emptyList())
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val downloadedMedia: StateFlow<List<DownloadedMediaEntity>> =
    dao.observeDownloadedMedia()
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  // Admin-gated streams (only attach when isAdmin is true)
  @OptIn(ExperimentalCoroutinesApi::class)
  val adminEvents: StateFlow<List<MathaEvent>> = isAdmin.flatMapLatest { admin ->
    if (!admin) flowOf(emptyList())
    else repository.observeAllEventsForAdmin().catch { emit(emptyList()) }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  @OptIn(ExperimentalCoroutinesApi::class)
  val adminBlessings: StateFlow<List<BlessingAudio>> = isAdmin.flatMapLatest { admin ->
    if (!admin) flowOf(emptyList())
    else repository.observeAllBlessingsForAdmin().catch { emit(emptyList()) }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  @OptIn(ExperimentalCoroutinesApi::class)
  val adminGalleryMedia: StateFlow<List<GalleryMediaItem>> = isAdmin.flatMapLatest { admin ->
    if (!admin) flowOf(emptyList())
    else repository.observeAllGalleryMediaForAdmin().catch { emit(emptyList()) }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  @OptIn(ExperimentalCoroutinesApi::class)
  val adminHostelUpdates: StateFlow<List<HostelUpdate>> = isAdmin.flatMapLatest { admin ->
    if (!admin) flowOf(emptyList())
    else repository.observeAllHostelUpdatesForAdmin().catch { emit(emptyList()) }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  @OptIn(ExperimentalCoroutinesApi::class)
  val adminMaterials: StateFlow<List<MaterialRequirement>> = isAdmin.flatMapLatest { admin ->
    if (!admin) flowOf(emptyList())
    else repository.observeAllMaterialRequirementsForAdmin().catch { emit(emptyList()) }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  @OptIn(ExperimentalCoroutinesApi::class)
  val adminMaterialEnquiries: StateFlow<List<MaterialDonationEnquiry>> = isAdmin.flatMapLatest { admin ->
    if (!admin) flowOf(emptyList())
    else repository.observeAllMaterialEnquiriesForAdmin().catch { emit(emptyList()) }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  @OptIn(ExperimentalCoroutinesApi::class)
  val adminAllDonations: StateFlow<List<DonationRecord>> = isAdmin.flatMapLatest { admin ->
    if (!admin) flowOf(emptyList())
    else repository.observeAllDonationsForAdmin().catch { emit(emptyList()) }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  @OptIn(ExperimentalCoroutinesApi::class)
  val adminAuditLogs: StateFlow<List<AdminAuditLog>> = isAdmin.flatMapLatest { admin ->
    if (!admin) flowOf(emptyList())
    else repository.observeAuditLogs().catch { emit(emptyList()) }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  @OptIn(ExperimentalCoroutinesApi::class)
  val adminStaffList: StateFlow<List<AdminUser>> = isAdmin.flatMapLatest { admin ->
    if (!admin) flowOf(emptyList())
    else repository.observeAdminUsers().catch { emit(emptyList()) }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  init {
    viewModelScope.launch {
      repository.ensureUserProfile(
        userId = currentUserId,
        displayName = currentUserName.ifBlank { "Devotee" },
        defaultLanguage = language.value.code,
      )
      val r = reminderSettings.value
      if (r.enabled) {
        ReminderScheduler.scheduleDaily(app, r.hour, r.minute)
      }
    }
  }

  private fun unwrapAndLog(tag: String, error: Throwable) {
    val firestoreError = generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    Log.w("MainVM-$tag", "Stream error", firestoreError ?: error)
  }

  private fun extractErrorMessage(error: Throwable): String {
    val firestoreError = generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()
    return (firestoreError ?: error).localizedMessage ?: "Unable to sync with Matha server"
  }

  fun clearToast() {
    _toastMessage.value = null
  }

  fun showToast(msg: String) {
    _toastMessage.value = msg
  }

  // --- LANGUAGE ---
  fun setLanguage(lang: AppLanguage) {
    viewModelScope.launch {
      prefs.setLanguage(lang)
      repository.updateUserProfile(currentUserId, language = lang.code)
    }
  }

  fun toggleLanguage() {
    val next = if (language.value == AppLanguage.KANNADA) AppLanguage.ENGLISH else AppLanguage.KANNADA
    setLanguage(next)
  }

  // --- REMINDERS ---
  fun setReminderEnabled(enabled: Boolean) {
    viewModelScope.launch {
      prefs.setReminderEnabled(enabled)
      val r = reminderSettings.value
      if (enabled) ReminderScheduler.scheduleDaily(app, r.hour, r.minute)
      else ReminderScheduler.cancel(app)
      repository.updateUserProfile(currentUserId, reminderEnabled = enabled)
    }
  }

  fun setReminderTime(hour: Int, minute: Int) {
    viewModelScope.launch {
      prefs.setReminderTime(hour, minute)
      if (reminderSettings.value.enabled) {
        ReminderScheduler.scheduleDaily(app, hour, minute)
      }
      repository.updateUserProfile(currentUserId, reminderHour = hour, reminderMinute = minute)
    }
  }

  fun snoozeReminderOneHour() {
    viewModelScope.launch {
      val until = ReminderScheduler.scheduleSnooze(app, 60)
      prefs.snoozeUntil(until)
      _toastMessage.value = if (language.value == AppLanguage.KANNADA) {
        "ನೆನಪನ್ನು 1 ಗಂಟೆ ಮುಂದೂಡಲಾಗಿದೆ"
      } else {
        "Reminder snoozed for 1 hour"
      }
    }
  }

  fun skipTodayReminder() {
    viewModelScope.launch {
      prefs.skipToday()
      _toastMessage.value = if (language.value == AppLanguage.KANNADA) {
        "ಇಂದಿನ ನೆನಪನ್ನು ಬಿಟ್ಟುಬಿಡಲಾಗಿದೆ"
      } else {
        "Today's reminder skipped"
      }
    }
  }

  fun pauseRemindersFor7Days() {
    viewModelScope.launch {
      val sevenDaysLater = System.currentTimeMillis() + 7L * 24L * 3600L * 1000L
      prefs.pauseUntil(sevenDaysLater)
      ReminderScheduler.cancel(app)
    }
  }

  fun resumeReminders() {
    viewModelScope.launch {
      prefs.pauseUntil(0L)
      prefs.clearSkip()
      prefs.setReminderEnabled(true)
      val r = reminderSettings.value
      ReminderScheduler.scheduleDaily(app, r.hour, r.minute)
    }
  }

  // --- SEVA / PAYMENT FLOW (HONEST STATUS, PRIVACY CONTROLS & THANK YOU POPUP) ---
  fun startSevaContribution(amountInr: Long, category: DonationCategory) {
    val lockedAmount = if (category == DonationCategory.DAILY_SEVA) 1L else amountInr.coerceAtLeast(1L)
    _sevaSession.value = ActiveSevaSession(
      amountInr = lockedAmount,
      category = category,
      step = SevaFlowStep.PAY_QR_AND_UPI,
      contributionDateKey = UpiPaymentHelper.currentContributionDateKey(),
      transactionRef = UpiPaymentHelper.generateTransactionRef(),
    )
  }

  fun resumeExistingAttempt(record: DonationRecord) {
    _sevaSession.value = ActiveSevaSession(
      amountInr = record.amountInr,
      category = DonationCategory.fromWire(record.category),
      step = SevaFlowStep.STATUS_AND_RECEIPT,
      contributionDateKey = record.contributionDateKey.ifBlank { UpiPaymentHelper.currentContributionDateKey() },
      transactionRef = record.transactionRef ?: UpiPaymentHelper.generateTransactionRef(),
      createdDonationId = record.id,
      latestStatus = PaymentStatus.fromWire(record.paymentStatus),
      wantsReceipt = record.wantsReceipt,
      hideDonorDetailsOnReceipt = record.hideDonorDetailsOnReceipt,
      receiptDonorName = record.receiptDonorName.orEmpty(),
    )
  }

  fun setReceiptPreferences(
    wantsReceipt: Boolean,
    hideDonorDetails: Boolean,
    donorName: String,
  ) {
    _sevaSession.value = _sevaSession.value.copy(
      wantsReceipt = wantsReceipt,
      hideDonorDetailsOnReceipt = hideDonorDetails,
      receiptDonorName = donorName.take(100),
    )
  }

  fun dismissThankYouPopup() {
    _sevaSession.value = _sevaSession.value.copy(showThankYouPopup = false)
  }

  fun resetSevaFlow() {
    _sevaSession.value = ActiveSevaSession()
  }

  fun updateUnverifiedDonationReceiptPrefs(
    donationId: String,
    wantsReceipt: Boolean,
    hideDonorDetails: Boolean,
    donorName: String,
  ) {
    viewModelScope.launch {
      repository.updateDonationReceiptPreferences(
        userId = currentUserId,
        donationId = donationId,
        wantsReceipt = wantsReceipt,
        hideDonorDetailsOnReceipt = hideDonorDetails,
        receiptDonorName = donorName,
      ).fold(
        onSuccess = {
          if (_sevaSession.value.createdDonationId == donationId) {
            _sevaSession.value = _sevaSession.value.copy(
              wantsReceipt = wantsReceipt,
              hideDonorDetailsOnReceipt = hideDonorDetails,
              receiptDonorName = donorName.take(100),
            )
          }
          _toastMessage.value = if (language.value == AppLanguage.KANNADA) {
            "ರಸೀದಿ ಮತ್ತು ಗೌಪ್ಯತೆ ಆಯ್ಕೆಗಳನ್ನು ನವೀಕರಿಸಲಾಗಿದೆ"
          } else {
            "Receipt and privacy preferences updated"
          }
        },
        onFailure = { e ->
          _toastMessage.value = e.localizedMessage ?: "Unable to update preferences"
        },
      )
    }
  }

  fun initiateUpiAttempt(onReadyToLaunch: (String) -> Unit) {
    val session = _sevaSession.value
    if (session.isSubmitting) return
    val existingId = session.createdDonationId
    viewModelScope.launch {
      _sevaSession.value = session.copy(isSubmitting = true)
      if (existingId == null) {
        val profile = userProfile.value
        val result = repository.createDonationRecord(
          userId = currentUserId,
          donorDisplayName = profile?.displayName ?: currentUserName,
          amountInr = session.amountInr,
          category = session.category.wire,
          paymentMethod = "upi_intent",
          initialStatus = PaymentStatus.INITIATED,
          contributionDateKey = session.contributionDateKey,
          transactionRef = session.transactionRef,
          upiTxnRef = null,
          referenceNote = null,
          qrConfigId = if (donationQr.value?.qrActive == true) "donation_qr" else null,
          publicAcknowledgement = profile?.publicRecognition == true,
          wantsReceipt = session.wantsReceipt,
          hideDonorDetailsOnReceipt = session.hideDonorDetailsOnReceipt,
          receiptDonorName = session.receiptDonorName.takeIf { session.wantsReceipt && !session.hideDonorDetailsOnReceipt },
        )
        result.fold(
          onSuccess = { docId ->
            _sevaSession.value = session.copy(
              isSubmitting = false,
              createdDonationId = docId,
              latestStatus = PaymentStatus.INITIATED,
            )
            onReadyToLaunch(session.transactionRef)
          },
          onFailure = { e ->
            _sevaSession.value = session.copy(isSubmitting = false)
            _toastMessage.value = e.localizedMessage ?: "Unable to initiate payment record"
          }
        )
      } else {
        repository.updateUserDonationStatus(
          userId = currentUserId,
          donationId = existingId,
          newStatus = PaymentStatus.INITIATED,
          paymentMethod = "upi_intent",
          wantsReceipt = session.wantsReceipt,
          hideDonorDetailsOnReceipt = session.hideDonorDetailsOnReceipt,
          receiptDonorName = session.receiptDonorName,
        ).fold(
          onSuccess = {
            _sevaSession.value = session.copy(isSubmitting = false, latestStatus = PaymentStatus.INITIATED)
            onReadyToLaunch(session.transactionRef)
          },
          onFailure = { e ->
            _sevaSession.value = session.copy(isSubmitting = false)
            _toastMessage.value = e.localizedMessage ?: "Unable to initiate payment record"
          }
        )
      }
    }
  }

  fun recordPaymentAttempt(
    paymentMethod: String,
    status: PaymentStatus,
    referenceNote: String? = null,
    upiTxnRef: String? = null,
  ) {
    val session = _sevaSession.value
    if (session.isSubmitting) return
    val existingId = session.createdDonationId
    viewModelScope.launch {
      _sevaSession.value = session.copy(isSubmitting = true)
      val safeStatus = if (status == PaymentStatus.VERIFIED) PaymentStatus.UNVERIFIED_USER_REPORTED else status
      val shouldTriggerThankYou = safeStatus != PaymentStatus.FAILED && safeStatus != PaymentStatus.CANCELLED
      if (existingId == null) {
        val profile = userProfile.value
        val result = repository.createDonationRecord(
          userId = currentUserId,
          donorDisplayName = profile?.displayName ?: currentUserName,
          amountInr = session.amountInr,
          category = session.category.wire,
          paymentMethod = paymentMethod,
          initialStatus = safeStatus,
          contributionDateKey = session.contributionDateKey,
          transactionRef = session.transactionRef,
          upiTxnRef = upiTxnRef,
          referenceNote = referenceNote,
          qrConfigId = if (donationQr.value?.qrActive == true) "donation_qr" else null,
          publicAcknowledgement = profile?.publicRecognition == true,
          wantsReceipt = session.wantsReceipt,
          hideDonorDetailsOnReceipt = session.hideDonorDetailsOnReceipt,
          receiptDonorName = session.receiptDonorName.takeIf { session.wantsReceipt && !session.hideDonorDetailsOnReceipt },
        )
        result.fold(
          onSuccess = { docId ->
            val txKey = docId.ifBlank { session.transactionRef }
            val showPopup = shouldTriggerThankYou && shownThankYouTransactionKeys.add(txKey)
            _sevaSession.value = session.copy(
              isSubmitting = false,
              createdDonationId = docId,
              latestStatus = safeStatus,
              step = SevaFlowStep.STATUS_AND_RECEIPT,
              showThankYouPopup = showPopup,
              thankYouStatus = if (showPopup) safeStatus else session.thankYouStatus,
            )
          },
          onFailure = { e ->
            _sevaSession.value = session.copy(isSubmitting = false)
            _toastMessage.value = e.localizedMessage ?: "Failed to record entry"
          }
        )
      } else {
        val result = repository.updateUserDonationStatus(
          userId = currentUserId,
          donationId = existingId,
          newStatus = safeStatus,
          paymentMethod = paymentMethod,
          upiTxnRef = upiTxnRef,
          referenceNote = referenceNote,
          wantsReceipt = session.wantsReceipt,
          hideDonorDetailsOnReceipt = session.hideDonorDetailsOnReceipt,
          receiptDonorName = session.receiptDonorName,
        )
        result.fold(
          onSuccess = {
            val txKey = existingId.ifBlank { session.transactionRef }
            val showPopup = shouldTriggerThankYou && shownThankYouTransactionKeys.add(txKey)
            _sevaSession.value = session.copy(
              isSubmitting = false,
              latestStatus = safeStatus,
              step = SevaFlowStep.STATUS_AND_RECEIPT,
              showThankYouPopup = showPopup,
              thankYouStatus = if (showPopup) safeStatus else session.thankYouStatus,
            )
          },
          onFailure = { e ->
            _sevaSession.value = session.copy(isSubmitting = false)
            _toastMessage.value = e.localizedMessage ?: "Failed to update entry"
          }
        )
      }
    }
  }

  fun submitMaterialEnquiry(
    requirement: MaterialRequirement,
    quantityOffered: String,
    deliveryNotes: String,
    onDone: (Boolean, String?) -> Unit,
  ) {
    if (quantityOffered.trim().isEmpty()) {
      onDone(false, "Please enter quantity offered.")
      return
    }
    viewModelScope.launch {
      val name = userProfile.value?.displayName ?: currentUserName.ifBlank { "Devotee" }
      val enquiry = MaterialDonationEnquiry(
        userId = currentUserId,
        donorDisplayName = name,
        requirementId = requirement.id,
        requirementNameKn = requirement.nameKn,
        requirementNameEn = requirement.nameEn,
        category = requirement.category,
        quantityOffered = quantityOffered.trim(),
        deliveryNotes = deliveryNotes.trim(),
      )
      repository.submitMaterialDonationEnquiry(enquiry).fold(
        onSuccess = { onDone(true, null) },
        onFailure = { onDone(false, it.localizedMessage) },
      )
    }
  }

  fun cancelMaterialEnquiry(pledgeId: String) {
    viewModelScope.launch {
      repository.cancelUserMaterialEnquiry(pledgeId)
    }
  }

  fun updateContributorPreferences(contributorType: String, publicRecognition: Boolean) {
    viewModelScope.launch {
      val name = userProfile.value?.displayName ?: currentUserName.ifBlank { "Devotee" }
      repository.updateUserProfile(
        userId = currentUserId,
        contributorType = contributorType,
        publicRecognition = publicRecognition,
      )
      repository.syncPublicContributorOptIn(
        userId = currentUserId,
        displayName = name,
        contributorType = contributorType,
        publicRecognition = publicRecognition,
      )
      _toastMessage.value = if (language.value == AppLanguage.KANNADA) {
        "ಸೇವಾ ಭಕ್ತರ ಆಯ್ಕೆಗಳನ್ನು ಉಳಿಸಲಾಗಿದೆ"
      } else {
        "Contributor preferences saved"
      }
    }
  }

  // --- AUDIO & OFFLINE DOWNLOADS ---
  fun toggleBlessingAudio(item: BlessingAudio) {
    val localMatch = downloadedMedia.value.firstOrNull { it.id == item.id }
    val source = when {
      localMatch != null && File(localMatch.localFilePath).exists() -> localMatch.localFilePath
      !item.audioUrl.isNullOrBlank() -> item.audioUrl
      else -> null
    }
    if (source == null) {
      _toastMessage.value = if (language.value == AppLanguage.KANNADA) {
        "ಆಡಿಯೋ ಫೈಲ್ ಅನ್ನು ಮಠದಿಂದ ಇನ್ನೂ ಅಪ್‌ಲೋಡ್ ಮಾಡಿಲ್ಲ."
      } else {
        "Audio recording has not been uploaded yet."
      }
      return
    }
    val title = if (language.value == AppLanguage.KANNADA) item.titleKn else item.titleEn
    audioPlayer.playOrToggle(item.id, title, source)
  }

  fun previewAdminAudioSource(id: String, title: String, source: String) {
    if (source.isBlank()) {
      _toastMessage.value = "Select an audio file or enter a valid HTTPS audio URL first."
      return
    }
    audioPlayer.playOrToggle(id, title.ifBlank { "Audio Preview" }, source)
  }

  fun toggleDownloadedAudio(item: DownloadedMediaEntity) {
    val title = if (language.value == AppLanguage.KANNADA) item.titleKn else item.titleEn
    audioPlayer.playOrToggle(item.id, title, item.localFilePath)
  }

  fun seekAudio(positionMs: Long) {
    audioPlayer.seekTo(positionMs)
  }

  fun stopAudio() {
    audioPlayer.stop()
  }

  fun downloadBlessingOffline(item: BlessingAudio) {
    val url = item.audioUrl
    if (url.isNullOrBlank()) {
      _toastMessage.value = if (language.value == AppLanguage.KANNADA) {
        "ಡೌನ್‌ಲೋಡ್ ಮಾಡಲು ಆಡಿಯೋ ಲಭ್ಯವಿಲ್ಲ"
      } else {
        "No downloadable audio URL available"
      }
      return
    }
    viewModelScope.launch {
      val result = if (url.startsWith("content://")) {
        offlineMedia.copyFromContentUri("blessing_${item.id}.mp3", Uri.parse(url))
      } else {
        offlineMedia.saveFromUrl("blessing_${item.id}.mp3", url)
      }
      result.fold(
        onSuccess = { file ->
          dao.upsertDownloadedMedia(
            DownloadedMediaEntity(
              id = item.id,
              mediaType = "audio",
              titleKn = item.titleKn,
              titleEn = item.titleEn,
              subtitleText = item.dateText,
              localFilePath = file.absolutePath,
              sizeBytes = file.length(),
            )
          )
          _toastMessage.value = if (language.value == AppLanguage.KANNADA) {
            "ಆಫ್‌ಲೈನ್‌ಗೆ ಉಳಿಸಲಾಗಿದೆ"
          } else {
            "Saved for offline listening"
          }
        },
        onFailure = { e ->
          _toastMessage.value = e.localizedMessage ?: "Download failed"
        }
      )
    }
  }

  fun saveBase64ImageOffline(
    id: String,
    titleKn: String,
    titleEn: String,
    subtitleText: String,
    base64: String,
  ) {
    viewModelScope.launch {
      val result = runCatching {
        val clean = base64.substringAfter("base64,", base64)
        val bytes = android.util.Base64.decode(clean, android.util.Base64.DEFAULT)
        offlineMedia.saveDrawableCopy("photo_$id.jpg", bytes).getOrThrow()
      }
      result.fold(
        onSuccess = { file ->
          dao.upsertDownloadedMedia(
            DownloadedMediaEntity(
              id = "photo_$id",
              mediaType = "image",
              titleKn = titleKn,
              titleEn = titleEn,
              subtitleText = subtitleText,
              localFilePath = file.absolutePath,
              sizeBytes = file.length(),
            )
          )
          _toastMessage.value = if (language.value == AppLanguage.KANNADA) {
            "ಚಿತ್ರವನ್ನು ಆಫ್‌ಲೈನ್‌ಗೆ ಉಳಿಸಲಾಗಿದೆ"
          } else {
            "Photo saved for offline viewing"
          }
        },
        onFailure = { e ->
          _toastMessage.value = e.localizedMessage ?: "Failed to save photo offline"
        }
      )
    }
  }

  fun savePickedVisualMediaOffline(uri: Uri) {
    viewModelScope.launch {
      val mime = app.contentResolver.getType(uri) ?: "image/jpeg"
      val isVideo = mime.startsWith("video/")
      val mediaType = if (isVideo) "video" else "image"
      val ext = when {
        mime.contains("mp4") -> "mp4"
        mime.contains("webm") -> "webm"
        mime.contains("png") -> "png"
        isVideo -> "mp4"
        else -> "jpg"
      }
      val ts = System.currentTimeMillis()
      val fileName = "${mediaType}_$ts.$ext"
      offlineMedia.copyFromContentUri(fileName, uri).fold(
        onSuccess = { file ->
          dao.upsertDownloadedMedia(
            DownloadedMediaEntity(
              id = "${mediaType}_$ts",
              mediaType = mediaType,
              titleKn = if (isVideo) "ಉಳಿಸಿದ ವೀಡಿಯೋ" else "ಉಳಿಸಿದ ಚಿತ್ರ",
              titleEn = if (isVideo) "Saved Video" else "Saved Photo",
              subtitleText = mime,
              localFilePath = file.absolutePath,
              sizeBytes = file.length(),
            )
          )
          _toastMessage.value = if (language.value == AppLanguage.KANNADA) {
            "ಆಫ್‌ಲೈನ್‌ಗೆ ಉಳಿಸಲಾಗಿದೆ"
          } else {
            "Saved for offline viewing"
          }
        },
        onFailure = { e ->
          _toastMessage.value = e.localizedMessage ?: "Failed to save media offline"
        }
      )
    }
  }

  fun deleteDownloadedItem(item: DownloadedMediaEntity) {
    viewModelScope.launch {
      if (audioState.value.activeId == item.id) audioPlayer.stop()
      offlineMedia.deleteFile(item.localFilePath)
      dao.deleteDownloadedMedia(item.id)
    }
  }

  // --- ADMIN OPERATIONS ---
  fun adminSaveMathaConfig(
    config: MathaMainConfig,
    gurujiPhotoUri: Uri? = null,
    clearGurujiPhoto: Boolean = false,
    onDone: (Boolean, String?) -> Unit,
  ) {
    viewModelScope.launch {
      val resolvedPhoto = when {
        clearGurujiPhoto -> null
        gurujiPhotoUri != null -> {
          val enc = repository.encodeImageUriToBase64(app, gurujiPhotoUri, maxDimPx = 720)
          if (enc.isFailure) {
            onDone(false, enc.exceptionOrNull()?.localizedMessage ?: "Invalid Guruji portrait image")
            return@launch
          }
          enc.getOrNull()
        }
        else -> config.gurujiPhotoBase64
      }
      repository.saveMathaConfig(config.copy(gurujiPhotoBase64 = resolvedPhoto)).fold(
        onSuccess = { onDone(true, null) },
        onFailure = { onDone(false, it.localizedMessage) },
      )
    }
  }

  fun adminSaveTrustSettings(
    trustNameKn: String,
    trustNameEn: String,
    trustDescriptionKn: String,
    trustDescriptionEn: String,
    trustAddressKn: String,
    trustAddressEn: String,
    trustContactKn: String,
    trustContactEn: String,
    trustReceiptNotesKn: String,
    trustReceiptNotesEn: String,
    trustDetailsPublished: Boolean,
    onDone: (Boolean, String?) -> Unit,
  ) {
    viewModelScope.launch {
      val current = mathaConfig.value
      val hadExistingTrustData = current.trustDetailsPublished ||
        current.trustNameKn.isNotBlank() ||
        current.trustNameEn.isNotBlank() ||
        current.trustDescriptionKn.isNotBlank() ||
        current.trustDescriptionEn.isNotBlank() ||
        current.trustAddressKn.isNotBlank() ||
        current.trustAddressEn.isNotBlank() ||
        current.trustContactKn.isNotBlank() ||
        current.trustContactEn.isNotBlank() ||
        current.trustReceiptNotesKn.isNotBlank() ||
        current.trustReceiptNotesEn.isNotBlank()

      val updated = current.copy(
        trustNameKn = trustNameKn.trim(),
        trustNameEn = trustNameEn.trim(),
        trustDescriptionKn = trustDescriptionKn.trim(),
        trustDescriptionEn = trustDescriptionEn.trim(),
        trustAddressKn = trustAddressKn.trim(),
        trustAddressEn = trustAddressEn.trim(),
        trustContactKn = trustContactKn.trim(),
        trustContactEn = trustContactEn.trim(),
        trustReceiptNotesKn = trustReceiptNotesKn.trim(),
        trustReceiptNotesEn = trustReceiptNotesEn.trim(),
        trustDetailsPublished = trustDetailsPublished,
        prevTrustNameKn = if (hadExistingTrustData) current.trustNameKn else current.prevTrustNameKn,
        prevTrustNameEn = if (hadExistingTrustData) current.trustNameEn else current.prevTrustNameEn,
        prevTrustDescriptionKn = if (hadExistingTrustData) current.trustDescriptionKn else current.prevTrustDescriptionKn,
        prevTrustDescriptionEn = if (hadExistingTrustData) current.trustDescriptionEn else current.prevTrustDescriptionEn,
        prevTrustAddressKn = if (hadExistingTrustData) current.trustAddressKn else current.prevTrustAddressKn,
        prevTrustAddressEn = if (hadExistingTrustData) current.trustAddressEn else current.prevTrustAddressEn,
        prevTrustContactKn = if (hadExistingTrustData) current.trustContactKn else current.prevTrustContactKn,
        prevTrustContactEn = if (hadExistingTrustData) current.trustContactEn else current.prevTrustContactEn,
        prevTrustReceiptNotesKn = if (hadExistingTrustData) current.trustReceiptNotesKn else current.prevTrustReceiptNotesKn,
        prevTrustReceiptNotesEn = if (hadExistingTrustData) current.trustReceiptNotesEn else current.prevTrustReceiptNotesEn,
        trustHasPreviousVersion = hadExistingTrustData || current.trustHasPreviousVersion,
      )
      repository.saveMathaConfig(updated).fold(
        onSuccess = { onDone(true, null) },
        onFailure = { onDone(false, it.localizedMessage) },
      )
    }
  }

  fun adminRestorePreviousTrustSettings(onDone: (Boolean, String?) -> Unit) {
    viewModelScope.launch {
      val current = mathaConfig.value
      if (!current.trustHasPreviousVersion) {
        onDone(false, "No previous approved trust version is available to restore.")
        return@launch
      }
      val restored = current.copy(
        trustNameKn = current.prevTrustNameKn,
        trustNameEn = current.prevTrustNameEn,
        trustDescriptionKn = current.prevTrustDescriptionKn,
        trustDescriptionEn = current.prevTrustDescriptionEn,
        trustAddressKn = current.prevTrustAddressKn,
        trustAddressEn = current.prevTrustAddressEn,
        trustContactKn = current.prevTrustContactKn,
        trustContactEn = current.prevTrustContactEn,
        trustReceiptNotesKn = current.prevTrustReceiptNotesKn,
        trustReceiptNotesEn = current.prevTrustReceiptNotesEn,
        prevTrustNameKn = current.trustNameKn,
        prevTrustNameEn = current.trustNameEn,
        prevTrustDescriptionKn = current.trustDescriptionKn,
        prevTrustDescriptionEn = current.trustDescriptionEn,
        prevTrustAddressKn = current.trustAddressKn,
        prevTrustAddressEn = current.trustAddressEn,
        prevTrustContactKn = current.trustContactKn,
        prevTrustContactEn = current.trustContactEn,
        prevTrustReceiptNotesKn = current.trustReceiptNotesKn,
        prevTrustReceiptNotesEn = current.trustReceiptNotesEn,
        trustHasPreviousVersion = true,
      )
      repository.saveMathaConfig(restored).fold(
        onSuccess = { onDone(true, null) },
        onFailure = { onDone(false, it.localizedMessage) },
      )
    }
  }

  fun adminUploadQrFromUri(
    uri: Uri,
    beneficiaryName: String,
    upiOrBankSummary: String,
    upiId: String,
    upiPaymentLink: String,
    qrClassification: String,
    verificationNotes: String,
    accountConfirmed: Boolean,
    qrActive: Boolean,
    onDone: (Boolean, String?) -> Unit,
  ) {
    viewModelScope.launch {
      val encoded = repository.encodeImageUriToBase64(app, uri, maxDimPx = 640)
      encoded.fold(
        onSuccess = { base64 ->
          repository.saveDonationQr(
            qrImageBase64 = base64,
            beneficiaryName = beneficiaryName,
            upiOrBankSummary = upiOrBankSummary,
            upiId = upiId,
            upiPaymentLink = upiPaymentLink,
            qrClassification = qrClassification,
            verificationNotes = verificationNotes,
            accountConfirmed = accountConfirmed,
            qrActive = qrActive,
          ).fold(
            onSuccess = { onDone(true, null) },
            onFailure = { onDone(false, it.localizedMessage) },
          )
        },
        onFailure = { onDone(false, it.localizedMessage) },
      )
    }
  }

  fun adminUpdateExistingQrMetadata(
    existingBase64: String,
    beneficiaryName: String,
    upiOrBankSummary: String,
    upiId: String,
    upiPaymentLink: String,
    qrClassification: String,
    verificationNotes: String,
    accountConfirmed: Boolean,
    qrActive: Boolean,
    onDone: (Boolean, String?) -> Unit,
  ) {
    viewModelScope.launch {
      repository.saveDonationQr(
        qrImageBase64 = existingBase64,
        beneficiaryName = beneficiaryName,
        upiOrBankSummary = upiOrBankSummary,
        upiId = upiId,
        upiPaymentLink = upiPaymentLink,
        qrClassification = qrClassification,
        verificationNotes = verificationNotes,
        accountConfirmed = accountConfirmed,
        qrActive = qrActive,
      ).fold(
        onSuccess = { onDone(true, null) },
        onFailure = { onDone(false, it.localizedMessage) },
      )
    }
  }

  fun adminDeleteQr(onDone: (Boolean, String?) -> Unit) {
    viewModelScope.launch {
      repository.deleteDonationQr().fold(
        onSuccess = { onDone(true, null) },
        onFailure = { onDone(false, it.localizedMessage) },
      )
    }
  }

  fun adminSaveEvent(
    event: MathaEvent,
    imageUri: Uri?,
    clearPhoto: Boolean = false,
    onDone: (Boolean, String?) -> Unit,
  ) {
    viewModelScope.launch {
      val imgBase64 = when {
        clearPhoto -> null
        imageUri != null -> {
          val enc = repository.encodeImageUriToBase64(app, imageUri, maxDimPx = 720)
          if (enc.isFailure) {
            onDone(false, enc.exceptionOrNull()?.localizedMessage ?: "Invalid event image")
            return@launch
          }
          enc.getOrNull()
        }
        else -> event.imageBase64
      }
      repository.saveEvent(event.copy(imageBase64 = imgBase64)).fold(
        onSuccess = { onDone(true, null) },
        onFailure = { onDone(false, it.localizedMessage) },
      )
    }
  }

  fun adminDeleteEvent(id: String) {
    viewModelScope.launch {
      repository.deleteEvent(id)
    }
  }

  fun adminInspectAndStageAudio(
    uri: Uri,
    onResult: (InspectedMediaResult, String?) -> Unit,
  ) {
    viewModelScope.launch {
      val inspected = withContext(Dispatchers.IO) {
        MediaUploadValidator.inspectPickedAudio(app, uri)
      }
      if (!inspected.valid) {
        onResult(inspected, null)
        return@launch
      }
      val ext = inspected.displayName.substringAfterLast('.', "mp3").lowercase().take(5)
      val fileName = "staged_audio_${System.currentTimeMillis()}.$ext"
      val copied = offlineMedia.copyFromContentUri(fileName, uri)
      onResult(inspected, copied.getOrNull()?.absolutePath)
    }
  }

  fun adminInspectAndStageVideo(
    uri: Uri,
    onResult: (InspectedMediaResult, String?) -> Unit,
  ) {
    viewModelScope.launch {
      val inspected = withContext(Dispatchers.IO) {
        MediaUploadValidator.inspectPickedVideo(app, uri)
      }
      if (!inspected.valid) {
        onResult(inspected, null)
        return@launch
      }
      val ext = inspected.displayName.substringAfterLast('.', "mp4").lowercase().take(5)
      val fileName = "staged_video_${System.currentTimeMillis()}.$ext"
      val copied = offlineMedia.copyFromContentUri(fileName, uri)
      onResult(inspected, copied.getOrNull()?.absolutePath)
    }
  }

  fun adminSaveBlessing(item: BlessingAudio, onDone: (Boolean, String?) -> Unit) {
    viewModelScope.launch {
      repository.saveBlessing(item).fold(
        onSuccess = { onDone(true, null) },
        onFailure = { onDone(false, it.localizedMessage) },
      )
    }
  }

  fun adminDeleteBlessing(id: String) {
    viewModelScope.launch {
      repository.deleteBlessing(id)
    }
  }

  fun adminSaveGalleryMedia(
    item: GalleryMediaItem,
    pickedPhotoUri: Uri? = null,
    pickedVideoThumbnailBase64: String? = null,
    clearPhoto: Boolean = false,
    onDone: (Boolean, String?) -> Unit,
  ) {
    viewModelScope.launch {
      val resolvedBase64 = when {
        clearPhoto -> null
        pickedPhotoUri != null && item.mediaType == GalleryMediaType.PHOTO.wire -> {
          val enc = repository.encodeImageUriToBase64(app, pickedPhotoUri, maxDimPx = 900)
          if (enc.isFailure) {
            onDone(false, enc.exceptionOrNull()?.localizedMessage ?: "Invalid photo")
            return@launch
          }
          enc.getOrNull()
        }
        pickedVideoThumbnailBase64 != null -> pickedVideoThumbnailBase64
        else -> item.imageBase64
      }
      repository.saveGalleryMedia(item.copy(imageBase64 = resolvedBase64)).fold(
        onSuccess = { onDone(true, null) },
        onFailure = { onDone(false, it.localizedMessage) },
      )
    }
  }

  fun isGalleryMediaReferencedByPublishedContent(mediaId: String): Boolean {
    if (mediaId.isBlank()) return false
    return adminEvents.value.any { it.published && it.galleryMediaId == mediaId }
  }

  fun adminDeleteGalleryMedia(id: String) {
    viewModelScope.launch {
      repository.deleteGalleryMedia(id)
    }
  }

  fun adminSaveMaterial(item: MaterialRequirement, onDone: (Boolean, String?) -> Unit) {
    viewModelScope.launch {
      repository.saveMaterialRequirement(item).fold(
        onSuccess = { onDone(true, null) },
        onFailure = { onDone(false, it.localizedMessage) },
      )
    }
  }

  fun adminDeleteMaterial(id: String) {
    viewModelScope.launch {
      repository.deleteMaterialRequirement(id)
    }
  }

  fun adminSaveHostelUpdate(
    update: HostelUpdate,
    imageUri: Uri?,
    clearPhoto: Boolean = false,
    onDone: (Boolean, String?) -> Unit,
  ) {
    viewModelScope.launch {
      val imgBase64 = when {
        clearPhoto -> null
        imageUri != null -> {
          val enc = repository.encodeImageUriToBase64(app, imageUri, maxDimPx = 720)
          if (enc.isFailure) {
            onDone(false, enc.exceptionOrNull()?.localizedMessage ?: "Invalid hostel update photo")
            return@launch
          }
          enc.getOrNull()
        }
        else -> update.imageBase64
      }
      repository.saveHostelUpdate(update.copy(imageBase64 = imgBase64)).fold(
        onSuccess = { onDone(true, null) },
        onFailure = { onDone(false, it.localizedMessage) },
      )
    }
  }

  fun adminDeleteHostelUpdate(id: String) {
    viewModelScope.launch {
      repository.deleteHostelUpdate(id)
    }
  }

  fun adminVerifyDonation(
    donorUserId: String,
    donationId: String,
    contributionDateKey: String,
    newStatus: PaymentStatus,
    verificationSource: String,
    customReceiptNumber: String?,
    note: String?,
    onDone: (Boolean, String?) -> Unit,
  ) {
    viewModelScope.launch {
      repository.adminVerifyDonation(
        donorUserId = donorUserId,
        donationId = donationId,
        contributionDateKey = contributionDateKey,
        newStatus = newStatus,
        verificationSource = verificationSource,
        customReceiptNumber = customReceiptNumber,
        note = note,
      ).fold(
        onSuccess = { onDone(true, null) },
        onFailure = { onDone(false, it.localizedMessage) },
      )
    }
  }

  fun adminReviewMaterialEnquiry(
    pledgeId: String,
    newStatus: EnquiryStatus,
    verificationSource: String,
    onDone: (Boolean, String?) -> Unit,
  ) {
    viewModelScope.launch {
      repository.adminReviewMaterialEnquiry(pledgeId, newStatus, verificationSource).fold(
        onSuccess = { onDone(true, null) },
        onFailure = { onDone(false, it.localizedMessage) },
      )
    }
  }

  fun adminAddStaff(uid: String, email: String, label: String, onDone: (Boolean, String?) -> Unit) {
    viewModelScope.launch {
      repository.addAdminStaff(uid, email, label).fold(
        onSuccess = { onDone(true, null) },
        onFailure = { onDone(false, it.localizedMessage) },
      )
    }
  }

  fun adminRemoveStaff(uid: String) {
    viewModelScope.launch {
      repository.removeAdminStaff(uid)
    }
  }

  fun buildDonationCsvReport(rows: List<DonationRecord> = adminAllDonations.value): String {
    val sb = StringBuilder("donation_id,date_key,user_id,donor_name,amount_inr,category,method,status,transaction_ref,upi_txn_ref,receipt_number,verification_source,reference_note,wants_receipt,hide_donor_details,test_tx\n")
    rows.forEach { d ->
      sb.append(
        listOf(
          d.id,
          d.contributionDateKey,
          d.userId,
          d.donorDisplayName ?: "",
          d.amountInr.toString(),
          d.category,
          d.paymentMethod,
          d.paymentStatus,
          d.transactionRef ?: "",
          d.upiTxnRef ?: "",
          d.receiptNumber ?: "",
          d.verificationSource ?: "",
          d.referenceNote ?: "",
          d.wantsReceipt.toString(),
          d.hideDonorDetailsOnReceipt.toString(),
          d.isTestTransaction.toString(),
        ).joinToString(",") { cell -> "\"${cell.replace("\"", "\"\"")}\"" }
      ).append("\n")
    }
    return sb.toString()
  }

  override fun onCleared() {
    super.onCleared()
    audioPlayer.release()
  }
}
