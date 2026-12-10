package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Color
import java.util.Locale
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.MokshaDatabase
import com.example.data.local.OfflineMediaManager
import com.example.data.local.UserPreferencesStore
import com.example.data.remote.MathaRepository
import com.example.model.AppLanguage
import com.example.ui.components.ActiveAudioPlayerBar
import com.example.ui.components.SubScreenTopBar
import com.example.ui.screens.AboutMathaScreen
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ContactMathaScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.EventsScreen
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.GurujiScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HostelScreen
import com.example.ui.screens.MoreMenuScreen
import com.example.ui.screens.MoreSubDestination
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SevaScreen
import com.example.ui.screens.WhatsAppCommunityScreen
import com.example.ui.strings.AppStringsProvider
import com.example.ui.theme.DeepOrange
import com.example.ui.theme.MokshaVrikshaTheme
import com.example.ui.theme.MutedOrangeInk
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftOrangeBackground
import com.example.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class MainTab {
  HOME,
  SEVA,
  HOSTEL,
  GURUJI,
  MORE,
}

class MainActivity : ComponentActivity() {
  private val pendingDeepLinkTab = mutableStateOf<MainTab?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    handleIntent(intent)
    setContent {
      MokshaVrikshaTheme {
        var showWelcome by remember { mutableStateOf(true) }
        if (showWelcome) {
          GurujiWelcomeScreen(onContinue = { showWelcome = false })
        } else {
          AppRoot(
            deepLinkTab = pendingDeepLinkTab.value,
            onConsumedDeepLink = { pendingDeepLinkTab.value = null },
          )
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleIntent(intent)
  }

  private fun handleIntent(intent: Intent?) {
    if (intent?.getStringExtra("open_tab") == "seva") {
      pendingDeepLinkTab.value = MainTab.SEVA
    }
  }
}


@Composable
private fun GurujiWelcomeScreen(onContinue: () -> Unit) {
  val context = LocalContext.current
  var ttsReady by remember { mutableStateOf(false) }
  var tts by remember { mutableStateOf<TextToSpeech?>(null) }

  DisposableEffect(context) {
    val engine = TextToSpeech(context) { status ->
      ttsReady = status == TextToSpeech.SUCCESS
      if (ttsReady) tts?.language = Locale("en", "IN")
    }
    tts = engine
    onDispose {
      engine.stop()
      engine.shutdown()
      tts = null
    }
  }

  LaunchedEffect(Unit) {
    kotlinx.coroutines.delay(4200)
    onContinue()
  }

  val pulse = rememberInfiniteTransition(label = "guruji-pulse")
  val scale by pulse.animateFloat(
    initialValue = 0.97f,
    targetValue = 1.03f,
    animationSpec = infiniteRepeatable(
      animation = tween(2200, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "portrait-scale",
  )

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          listOf(Color(0xFFFFF8F0), Color(0xFFFFE0B8), Color(0xFFFFFDF9)),
        ),
      ),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier.padding(28.dp),
    ) {
      Image(
        painter = painterResource(id = R.drawable.guruji_portrait_primary),
        contentDescription = "Guruji",
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .size(250.dp)
          .scale(scale)
          .clip(CircleShape),
      )
      Spacer(Modifier.size(28.dp))
      Text(
        text = "OM NAHMAHA SHIVAYA",
        color = Color(0xFF9A3D00),
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.headlineSmall,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.size(14.dp))
      Text(
        text = "Tap to hear the mantra",
        color = Color(0xFF70452B),
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
        modifier = Modifier.clickable {
          if (ttsReady) {
            tts?.let { engine ->
              engine.speak("Om Nahmaha Shivaya", TextToSpeech.QUEUE_FLUSH, null, "moksha-mantra")
            }
          }
        },
      )
      Spacer(Modifier.size(12.dp))
      Text(
        text = "Tap to continue",
        color = Color(0xFF70452B),
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.clickable(onClick = onContinue),
      )
    }
  }
}

@Composable
private fun AppRoot(
  deepLinkTab: MainTab?,
  onConsumedDeepLink: () -> Unit,
) {
  val context = LocalContext.current
  val app = context.applicationContext as android.app.Application
  val prefs = remember(app) { UserPreferencesStore(app) }
  val preAuthLanguage by prefs.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.KANNADA)
  val scope = rememberCoroutineScope()

  var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

  DisposableEffect(Unit) {
    val auth = Firebase.auth
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
      currentUser = firebaseAuth.currentUser
    }
    auth.addAuthStateListener(listener)
    onDispose {
      auth.removeAuthStateListener(listener)
    }
  }

  val user = currentUser
  if (user == null) {
    AuthScreen(
      language = preAuthLanguage,
      onToggleLanguage = {
        val next = if (preAuthLanguage == AppLanguage.KANNADA) AppLanguage.ENGLISH else AppLanguage.KANNADA
        scope.launch { prefs.setLanguage(next) }
      },
      onAuthSuccess = {
        currentUser = Firebase.auth.currentUser
      },
    )
  } else {
    key(user.uid) {
      val db = remember(app) { MokshaDatabase.getInstance(app) }
      val dao = remember(db) { db.mokshaDao() }
      val offlineMedia = remember(app) { OfflineMediaManager(app) }
      val repository = remember(app, dao) { MathaRepository(app, dao) }

      val viewModel: MainViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
          initializer {
            MainViewModel(
              app = app,
              currentUserId = user.uid,
              currentUserEmail = user.email ?: "",
              currentUserName = user.displayName ?: "Devotee",
              repository = repository,
              prefs = prefs,
              dao = dao,
              offlineMedia = offlineMedia,
            )
          }
        },
      )

      AuthenticatedAppShell(
        viewModel = viewModel,
        deepLinkTab = deepLinkTab,
        onConsumedDeepLink = onConsumedDeepLink,
        onSignOut = {
          scope.launch {
            withContext(NonCancellable) {
              runCatching {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
              }
              Firebase.auth.signOut()
            }
          }
        },
      )
    }
  }
}

@Composable
private fun AuthenticatedAppShell(
  viewModel: MainViewModel,
  deepLinkTab: MainTab?,
  onConsumedDeepLink: () -> Unit,
  onSignOut: () -> Unit,
) {
  val developerContext = LocalContext.current
  val language by viewModel.language.collectAsStateWithLifecycle()
  val strings = AppStringsProvider.forLanguage(language)
  val config by viewModel.mathaConfig.collectAsStateWithLifecycle()
  val donationQr by viewModel.donationQr.collectAsStateWithLifecycle()
  val eventsState by viewModel.publishedEvents.collectAsStateWithLifecycle()
  val blessingsState by viewModel.publishedBlessings.collectAsStateWithLifecycle()
  val galleryState by viewModel.publishedGalleryMedia.collectAsStateWithLifecycle()
  val materialsState by viewModel.materialRequirements.collectAsStateWithLifecycle()
  val hostelUpdatesState by viewModel.hostelUpdates.collectAsStateWithLifecycle()
  val reminderSettings by viewModel.reminderSettings.collectAsStateWithLifecycle()
  val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
  val userDonations by viewModel.userDonations.collectAsStateWithLifecycle()
  val userMaterialEnquiries by viewModel.userMaterialEnquiries.collectAsStateWithLifecycle()
  val publicContributors by viewModel.publicContributors.collectAsStateWithLifecycle()
  val downloadedMedia by viewModel.downloadedMedia.collectAsStateWithLifecycle()
  val audioState by viewModel.audioState.collectAsStateWithLifecycle()
  val sevaSession by viewModel.sevaSession.collectAsStateWithLifecycle()
  val isOffline by viewModel.isOfflineMode.collectAsStateWithLifecycle()
  val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
  val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

  val adminEvents by viewModel.adminEvents.collectAsStateWithLifecycle()
  val adminBlessings by viewModel.adminBlessings.collectAsStateWithLifecycle()
  val adminGalleryMedia by viewModel.adminGalleryMedia.collectAsStateWithLifecycle()
  val adminHostelUpdates by viewModel.adminHostelUpdates.collectAsStateWithLifecycle()
  val adminMaterials by viewModel.adminMaterials.collectAsStateWithLifecycle()
  val adminMaterialEnquiries by viewModel.adminMaterialEnquiries.collectAsStateWithLifecycle()
  val adminDonations by viewModel.adminAllDonations.collectAsStateWithLifecycle()
  val adminAuditLogs by viewModel.adminAuditLogs.collectAsStateWithLifecycle()
  val adminStaff by viewModel.adminStaffList.collectAsStateWithLifecycle()

  var selectedTab by remember { mutableStateOf(MainTab.HOME) }
  var sevaSectionTarget by remember { mutableIntStateOf(0) }
  var moreSubDestination by remember { mutableStateOf(MoreSubDestination.MENU) }

  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(deepLinkTab) {
    if (deepLinkTab != null) {
      selectedTab = deepLinkTab
      if (deepLinkTab == MainTab.SEVA) {
        sevaSectionTarget = 0
      }
      onConsumedDeepLink()
    }
  }

  LaunchedEffect(toastMessage) {
    val msg = toastMessage
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearToast()
    }
  }

  BackHandler(enabled = selectedTab == MainTab.MORE && moreSubDestination != MoreSubDestination.MENU) {
    moreSubDestination = MoreSubDestination.MENU
  }

  BackHandler(enabled = selectedTab != MainTab.HOME && !(selectedTab == MainTab.MORE && moreSubDestination != MoreSubDestination.MENU)) {
    selectedTab = MainTab.HOME
  }

  val navItems: List<Triple<MainTab, String, ImageVector>> = listOf(
    Triple(MainTab.HOME, strings.navHome, Icons.Filled.Home),
    Triple(MainTab.SEVA, strings.navSeva, Icons.Filled.VolunteerActivism),
    Triple(MainTab.HOSTEL, strings.navHostel, Icons.Filled.Apartment),
    Triple(MainTab.GURUJI, strings.navGuruji, Icons.Filled.AutoAwesome),
    Triple(MainTab.MORE, strings.navMore, Icons.Filled.Menu),
  )

  val subScreenTitle: String? = if (selectedTab == MainTab.MORE && moreSubDestination != MoreSubDestination.MENU) {
    when (moreSubDestination) {
      MoreSubDestination.EVENTS -> strings.eventsTitle
      MoreSubDestination.GALLERY -> strings.galleryTitle
      MoreSubDestination.ABOUT -> strings.aboutMathaTitle
      MoreSubDestination.CONTACT -> strings.contactMathaTitle
      MoreSubDestination.WHATSAPP -> strings.whatsappCommunityTitle
      MoreSubDestination.DOWNLOADS -> strings.downloadsTitle
      MoreSubDestination.SETTINGS -> strings.settingsTitle
      MoreSubDestination.ADMIN -> strings.adminPanelTitle
      MoreSubDestination.MENU -> null
    }
  } else {
    null
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Row(modifier = Modifier.fillMaxSize()) {
      if (useRail) {
        NavigationRail(
          containerColor = PureWhite,
          modifier = Modifier.fillMaxHeight(),
        ) {
          navItems.forEach { (tab, label, icon) ->
            NavigationRailItem(
              selected = selectedTab == tab,
              onClick = {
                selectedTab = tab
                if (tab != MainTab.MORE) moreSubDestination = MoreSubDestination.MENU
              },
              icon = { Icon(icon, contentDescription = label) },
              label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
              colors = NavigationRailItemDefaults.colors(
                selectedIconColor = DeepOrange,
                selectedTextColor = DeepOrange,
                indicatorColor = SoftOrangeBackground,
                unselectedIconColor = MutedOrangeInk,
                unselectedTextColor = MutedOrangeInk,
              ),
              modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
            )
          }
        }
      }

      Scaffold(
        modifier = Modifier.weight(1f),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
          if (subScreenTitle != null) {
            SubScreenTopBar(
              title = subScreenTitle,
              backDescription = strings.back,
              onBack = { moreSubDestination = MoreSubDestination.MENU },
            )
          }
        },
        bottomBar = {
          Column {
            ActiveAudioPlayerBar(
              playback = audioState,
              onTogglePlayPause = {
                val activeId = audioState.activeId
                val match = (blessingsState as? com.example.viewmodel.UiState.Success)?.data
                  ?.firstOrNull { it.id == activeId }
                if (match != null) {
                  viewModel.toggleBlessingAudio(match)
                } else {
                  val dl = downloadedMedia.firstOrNull { it.id == activeId }
                  if (dl != null) viewModel.toggleDownloadedAudio(dl)
                }
              },
              onSeek = { viewModel.seekAudio(it) },
              onClose = { viewModel.stopAudio() },
              playDesc = strings.playBtn,
              pauseDesc = strings.pauseBtn,
              closeDesc = strings.cancel,
            )
            if (!useRail) {
              NavigationBar(
                containerColor = PureWhite,
              ) {
                navItems.forEach { (tab, label, icon) ->
                  NavigationBarItem(
                    selected = selectedTab == tab,
                    onClick = {
                      selectedTab = tab
                      if (tab != MainTab.MORE) moreSubDestination = MoreSubDestination.MENU
                    },
                    icon = { Icon(icon, contentDescription = label) },
                    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    colors = NavigationBarItemDefaults.colors(
                      selectedIconColor = DeepOrange,
                      selectedTextColor = DeepOrange,
                      indicatorColor = SoftOrangeBackground,
                      unselectedIconColor = MutedOrangeInk,
                      unselectedTextColor = MutedOrangeInk,
                    ),
                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                  )
                }
              }
            }
            Text(
              text = "Developed by www.Svanamsofs.com — Vijayapura",
              color = MutedOrangeInk,
              style = MaterialTheme.typography.labelSmall,
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  developerContext.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.svanamsofs.com")))
                }
                .padding(vertical = 8.dp),
              textAlign = TextAlign.Center,
            )
          }
        },
      ) { innerPadding ->
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
          contentAlignment = Alignment.TopCenter,
        ) {
          when (selectedTab) {
            MainTab.HOME -> HomeScreen(
              language = language,
              config = config,
              eventsState = eventsState,
              blessingsState = blessingsState,
              isOffline = isOffline,
              onToggleLanguage = { viewModel.toggleLanguage() },
              onOpenDailySeva = {
                sevaSectionTarget = 0
                selectedTab = MainTab.SEVA
              },
              onOpenOtherDonations = {
                sevaSectionTarget = 1
                selectedTab = MainTab.SEVA
              },
              onOpenMaterialDonations = {
                sevaSectionTarget = 2
                selectedTab = MainTab.SEVA
              },
              onOpenHostel = { selectedTab = MainTab.HOSTEL },
              onOpenGuruji = { selectedTab = MainTab.GURUJI },
              onOpenEvents = {
                selectedTab = MainTab.MORE
                moreSubDestination = MoreSubDestination.EVENTS
              },
              onPlayBlessing = { blessing ->
                viewModel.toggleBlessingAudio(blessing)
                selectedTab = MainTab.GURUJI
              },
            )

            MainTab.SEVA -> SevaScreen(
              language = language,
              config = config,
              donationQr = donationQr,
              sevaSession = sevaSession,
              reminderSettings = reminderSettings,
              userProfile = userProfile,
              userDonations = userDonations,
              userMaterialEnquiries = userMaterialEnquiries,
              publicContributors = publicContributors,
              materialsState = materialsState,
              initialSubSection = sevaSectionTarget,
              onStartContribution = { amount, category ->
                viewModel.startSevaContribution(amount, category)
              },
              onResumeAttempt = { rec -> viewModel.resumeExistingAttempt(rec) },
              onSetReceiptPreferences = { wants, hide, donorName ->
                viewModel.setReceiptPreferences(wants, hide, donorName)
              },
              onUpdateDonationReceiptPrefs = { id, wants, hide, donorName ->
                viewModel.updateUnverifiedDonationReceiptPrefs(id, wants, hide, donorName)
              },
              onDismissThankYou = { viewModel.dismissThankYouPopup() },
              onInitiateUpi = { onReady -> viewModel.initiateUpiAttempt(onReady) },
              onRecordPayment = { method, status, note, upiTxnRef ->
                viewModel.recordPaymentAttempt(method, status, note, upiTxnRef)
              },
              onResetSevaFlow = { viewModel.resetSevaFlow() },
              onOpenBlessingsTab = { selectedTab = MainTab.GURUJI },
              onSetReminderEnabled = { viewModel.setReminderEnabled(it) },
              onSetReminderTime = { h, m -> viewModel.setReminderTime(h, m) },
              onSnooze1Hr = { viewModel.snoozeReminderOneHour() },
              onSkipToday = { viewModel.skipTodayReminder() },
              onPause7Days = { viewModel.pauseRemindersFor7Days() },
              onResumeReminders = { viewModel.resumeReminders() },
              onSaveContributorPrefs = { type, publicRec ->
                viewModel.updateContributorPreferences(type, publicRec)
              },
              onSubmitMaterialEnquiry = { req, qty, notes, onDone ->
                viewModel.submitMaterialEnquiry(req, qty, notes, onDone)
              },
              onCancelMaterialEnquiry = { id -> viewModel.cancelMaterialEnquiry(id) },
              onShowToast = { viewModel.showToast(it) },
            )

            MainTab.HOSTEL -> HostelScreen(
              language = language,
              config = config,
              hostelUpdatesState = hostelUpdatesState,
              materialsState = materialsState,
              onOpenDailySeva = {
                sevaSectionTarget = 0
                selectedTab = MainTab.SEVA
              },
              onOpenMaterialSeva = {
                sevaSectionTarget = 2
                selectedTab = MainTab.SEVA
              },
              onSavePhotoOffline = { upd ->
                val img = upd.imageBase64
                if (!img.isNullOrBlank()) {
                  viewModel.saveBase64ImageOffline(
                    id = "hostel_${upd.id}",
                    titleKn = upd.titleKn,
                    titleEn = upd.titleEn,
                    subtitleText = upd.dateText,
                    base64 = img,
                  )
                }
              },
            )

            MainTab.GURUJI -> GurujiScreen(
              language = language,
              config = config,
              blessingsState = blessingsState,
              downloadedMedia = downloadedMedia,
              audioState = audioState,
              onPlayToggle = { viewModel.toggleBlessingAudio(it) },
              onDownloadOffline = { viewModel.downloadBlessingOffline(it) },
              onDeleteDownloaded = { viewModel.deleteDownloadedItem(it) },
            )

            MainTab.MORE -> when (moreSubDestination) {
              MoreSubDestination.MENU -> MoreMenuScreen(
                language = language,
                isAdmin = isAdmin,
                userEmail = viewModel.currentUserEmail,
                onNavigate = { moreSubDestination = it },
                onSignOut = onSignOut,
              )

              MoreSubDestination.EVENTS -> EventsScreen(
                language = language,
                eventsState = eventsState,
                onSavePhotoOffline = { ev ->
                  val img = ev.imageBase64
                  if (!img.isNullOrBlank()) {
                    viewModel.saveBase64ImageOffline(
                      id = "event_${ev.id}",
                      titleKn = ev.titleKn,
                      titleEn = ev.titleEn,
                      subtitleText = ev.eventDateText,
                      base64 = img,
                    )
                  }
                },
              )

              MoreSubDestination.GALLERY -> GalleryScreen(
                language = language,
                galleryState = galleryState,
                onPlayAudioPreview = { item ->
                  val url = item.mediaUrl ?: ""
                  val title = if (language == AppLanguage.KANNADA) item.titleKn else item.titleEn
                  viewModel.previewAdminAudioSource(item.id, title, url)
                },
                onSavePhotoOffline = { item ->
                  val img = item.imageBase64
                  if (!img.isNullOrBlank()) {
                    viewModel.saveBase64ImageOffline(
                      id = "gallery_${item.id}",
                      titleKn = item.titleKn,
                      titleEn = item.titleEn,
                      subtitleText = item.dateText,
                      base64 = img,
                    )
                  }
                },
              )

              MoreSubDestination.ABOUT -> AboutMathaScreen(
                language = language,
                config = config,
              )

              MoreSubDestination.CONTACT -> ContactMathaScreen(
                language = language,
                config = config,
              )

              MoreSubDestination.WHATSAPP -> WhatsAppCommunityScreen(
                language = language,
                config = config,
              )

              MoreSubDestination.DOWNLOADS -> DownloadsScreen(
                language = language,
                downloadedMedia = downloadedMedia,
                audioState = audioState,
                onPlayDownloaded = { viewModel.toggleDownloadedAudio(it) },
                onDeleteDownloaded = { viewModel.deleteDownloadedItem(it) },
                onSaveLocalMedia = { uri -> viewModel.savePickedVisualMediaOffline(uri) },
              )

              MoreSubDestination.SETTINGS -> SettingsScreen(
                language = language,
                onSelectLanguage = { viewModel.setLanguage(it) },
              )

              MoreSubDestination.ADMIN -> if (isAdmin) {
                AdminPanelScreen(
                  language = language,
                  viewModel = viewModel,
                  config = config,
                  donationQr = donationQr,
                  events = adminEvents,
                  blessings = adminBlessings,
                  galleryMedia = adminGalleryMedia,
                  hostelUpdates = adminHostelUpdates,
                  materials = adminMaterials,
                  allDonations = adminDonations,
                  materialEnquiries = adminMaterialEnquiries,
                  auditLogs = adminAuditLogs,
                  adminStaff = adminStaff,
                  onOpenSettings = { moreSubDestination = MoreSubDestination.SETTINGS },
                  onSignOut = onSignOut,
                )
              } else {
                MoreMenuScreen(
                  language = language,
                  isAdmin = false,
                  userEmail = viewModel.currentUserEmail,
                  onNavigate = { moreSubDestination = it },
                  onSignOut = onSignOut,
                )
              }
            }
          }
        }
      }
    }
  }
}
