package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.billing.BillingUiState
import com.example.model.CanonScene
import com.example.model.NakanoRoster
import com.example.model.NakanoSister
import com.example.model.SeasonEdition
import com.example.model.SisterId
import com.example.model.SisterMessage
import com.example.model.SisterProgressState
import com.example.model.SubscriptionTier
import com.example.ui.components.EditorialSisterSpotlight
import com.example.ui.components.EditorialWelcomeBlock
import com.example.ui.components.FloatingLorePill
import com.example.ui.components.NaturalInputBar
import com.example.ui.components.SeasonalBackdrop
import com.example.ui.components.SisterChatBubble
import com.example.ui.components.SisterDrawerSheet
import com.example.ui.components.SisterThinkingBubble
import com.example.ui.components.SleekStudioHeader
import com.example.ui.components.StageErrorCard
import com.example.ui.components.TopicChipStrip
import com.example.ui.components.UserChatBubble
import com.example.ui.viewmodel.ResponseStreamState
import com.example.ui.viewmodel.StageViewModel
import com.example.ui.viewmodel.WelcomeStreamState
import android.app.Activity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class SisterLoreNotification(
  val sister: NakanoSister,
  val factText: String,
  val eventId: Long,
)

@Composable
fun StudioScreen(
  viewModel: StageViewModel,
  userEmail: String?,
  userDisplayName: String?,
  billingState: BillingUiState = BillingUiState(),
  onLaunchPlayBilling: (Activity, SubscriptionTier) -> Unit = { _, _ -> },
  onRestorePlayPurchases: () -> Unit = {},
  onDismissBillingMessages: () -> Unit = {},
  onSignOut: () -> Unit,
) {
  val selectedId by viewModel.selectedSisterId.collectAsStateWithLifecycle()
  val accountState by viewModel.accountState.collectAsStateWithLifecycle()
  val activeSisterState by viewModel.activeSisterState.collectAsStateWithLifecycle()
  val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
  val mutationBusy by viewModel.mutationBusy.collectAsStateWithLifecycle()
  val mutationError by viewModel.mutationError.collectAsStateWithLifecycle()
  val allHistories by viewModel.allHistories.collectAsStateWithLifecycle()
  val history by viewModel.historyForSelected.collectAsStateWithLifecycle()
  val welcomeState by viewModel.welcomeState.collectAsStateWithLifecycle()
  val streamState by viewModel.streamState.collectAsStateWithLifecycle()
  val pendingPrompt by viewModel.pendingPrompt.collectAsStateWithLifecycle()
  val inputText by viewModel.inputText.collectAsStateWithLifecycle()
  val tryModelState by viewModel.tryModelState.collectAsStateWithLifecycle()

  val sister = NakanoRoster.findById(selectedId)
  val isDark = isSystemInDarkTheme()
  val isDemoMode = accountState.isDemoMode
  val hasApiKey = accountState.hasActiveKey
  val canUseAi = accountState.canUseAi
  val isReplying = streamState is ResponseStreamState.WaitingFirstToken ||
    streamState is ResponseStreamState.Streaming

  var showProfileSheet by remember { mutableStateOf(false) }
  var showHistorySheet by remember { mutableStateOf(false) }
  var showApiKeySheet by remember { mutableStateOf(false) }
  var showSeasonSheet by remember { mutableStateOf(false) }
  var payHighlightedTier by remember { mutableStateOf<SubscriptionTier?>(null) }
  var showPaySheet by remember { mutableStateOf(false) }
  var showTryModelSheet by remember { mutableStateOf(false) }
  var clearTargetSisterId by remember { mutableStateOf<SisterId?>(null) }

  // Rotating per-sister lore notification state (triggers only when sister changes)
  var lastObservedSisterId by remember { mutableStateOf(selectedId) }
  var loreIndexMap by remember { mutableStateOf<Map<SisterId, Int>>(emptyMap()) }
  var loreEventCounter by remember { mutableLongStateOf(0L) }
  var activeLoreToast by remember { mutableStateOf<SisterLoreNotification?>(null) }

  LaunchedEffect(selectedId) {
    if (selectedId != lastObservedSisterId) {
      lastObservedSisterId = selectedId
      val switchedSister = NakanoRoster.findById(selectedId)
      val facts = switchedSister.microLoreFacts
      if (facts.isNotEmpty()) {
        val currentIdx = loreIndexMap[selectedId] ?: 0
        val fact = facts[currentIdx % facts.size]
        loreIndexMap = loreIndexMap + (selectedId to (currentIdx + 1))
        loreEventCounter += 1L
        activeLoreToast = SisterLoreNotification(
          sister = switchedSister,
          factText = fact,
          eventId = loreEventCounter,
        )
      }
    }
  }

  LaunchedEffect(activeLoreToast?.eventId) {
    val toast = activeLoreToast ?: return@LaunchedEffect
    delay(4_800L)
    if (activeLoreToast?.eventId == toast.eventId) {
      activeLoreToast = null
    }
  }

  val bookmarkedQuotesForSelected = remember(bookmarks, selectedId) {
    bookmarks
      .filter { it.sisterId == selectedId.name }
      .map { it.quoteText.trim() }
      .toSet()
  }

  val allExchanges = remember(history) { extractExchanges(history) }

  val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
  val drawerScope = rememberCoroutineScope()
  val focusManager = LocalFocusManager.current
  val density = LocalDensity.current
  var isInputFocused by remember { mutableStateOf(false) }
  val isImeVisible = WindowInsets.ime.getBottom(density) > 0
  var wasImeVisible by remember { mutableStateOf(false) }

  LaunchedEffect(isImeVisible) {
    if (wasImeVisible && !isImeVisible) {
      focusManager.clearFocus()
    }
    wasImeVisible = isImeVisible
  }

  val isTypingFocused = isInputFocused || isImeVisible

  LaunchedEffect(isTypingFocused) {
    if (isTypingFocused) {
      activeLoreToast = null
    }
  }

  BackHandler(enabled = drawerState.isOpen) {
    drawerScope.launch { drawerState.close() }
  }

  val currentSisterIdState by rememberUpdatedState(selectedId)
  val swipeThresholdPx = with(density) { 64.dp.toPx() }

  ModalNavigationDrawer(
    drawerState = drawerState,
    gesturesEnabled = true,
    drawerContent = {
      val messageCounts = remember(allHistories) {
        allHistories.mapValues { it.value.size }
      }
      SisterDrawerSheet(
        sisters = NakanoRoster.all,
        selectedSister = sister,
        messageCounts = messageCounts,
        resolvedSeason = accountState.resolvedSeason,
        seasonIcon = seasonIconFor(accountState.resolvedSeason),
        seasonAccent = seasonAccentFor(accountState.resolvedSeason),
        isDemoMode = isDemoMode,
        isDark = isDark,
        trialTurnsRemaining = accountState.trialTurnsRemaining,
        onSelectSister = { chosenId ->
          viewModel.selectSister(chosenId)
          drawerScope.launch { drawerState.close() }
        },
        onOpenHistory = {
          drawerScope.launch { drawerState.close() }
          showHistorySheet = true
        },
        onOpenTryModels = {
          drawerScope.launch { drawerState.close() }
          viewModel.selectPlaygroundSister(sister.id)
          showTryModelSheet = true
        },
        onOpenPayPage = {
          drawerScope.launch { drawerState.close() }
          payHighlightedTier = if (accountState.entitledTier == SubscriptionTier.PRO) {
            SubscriptionTier.VIP
          } else {
            SubscriptionTier.PRO
          }
          showPaySheet = true
        },
        onOpenSeason = {
          drawerScope.launch { drawerState.close() }
          showSeasonSheet = true
        },
        onOpenAccount = {
          drawerScope.launch { drawerState.close() }
          showApiKeySheet = true
        },
      )
    },
  ) {
    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
      Box(modifier = Modifier.fillMaxSize()) {
        SeasonalBackdrop(
          season = accountState.resolvedSeason,
          isDark = isDark,
          sisterAccent = sister.accentColor,
        )

        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Column(
            modifier = Modifier
              .widthIn(max = 760.dp)
              .weight(1f)
              .fillMaxWidth(),
          ) {
            SleekStudioHeader(
              selectedSister = sister,
              isDemoMode = isDemoMode,
              hasApiKey = hasApiKey,
              activeProfileLabel = accountState.activeProfile?.label,
              resolvedSeason = accountState.resolvedSeason,
              isDark = isDark,
              isTypingFocused = isTypingFocused,
              onOpenSisterDrawer = {
                focusManager.clearFocus()
                drawerScope.launch { drawerState.open() }
              },
              onOpenSeason = { showSeasonSheet = true },
              onOpenApiKey = { showApiKeySheet = true },
              onOpenHistory = { showHistorySheet = true },
              onOpenProfile = { showProfileSheet = true },
            )

            Box(
              modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(Unit) {
                  var totalDrag = 0f
                  detectHorizontalDragGestures(
                    onDragStart = { totalDrag = 0f },
                    onDragCancel = { totalDrag = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                      totalDrag += dragAmount
                    },
                    onDragEnd = {
                      if (kotlin.math.abs(totalDrag) >= swipeThresholdPx) {
                        val roster = NakanoRoster.all
                        val currentIdx = roster.indexOfFirst { it.id == currentSisterIdState }
                        if (currentIdx >= 0) {
                          val nextIdx = if (totalDrag < 0) {
                            (currentIdx + 1) % roster.size
                          } else {
                            (currentIdx - 1 + roster.size) % roster.size
                          }
                          focusManager.clearFocus()
                          viewModel.selectSister(roster[nextIdx].id)
                        }
                      }
                      totalDrag = 0f
                    },
                  )
                },
            ) {
              AnimatedContent(
                targetState = sister.id,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                label = "sister_stage_transition",
                modifier = Modifier.fillMaxSize(),
              ) { targetId ->
                val targetSister = NakanoRoster.findById(targetId)
                MessengerConversationStream(
                  sister = targetSister,
                  sisterState = activeSisterState,
                  resolvedSeason = accountState.resolvedSeason,
                  bookmarkedQuotes = bookmarkedQuotesForSelected,
                  exchanges = allExchanges,
                  isDark = isDark,
                  isTypingFocused = isTypingFocused,
                  welcomeState = welcomeState,
                  pendingPrompt = pendingPrompt,
                  streamState = streamState,
                  isReplying = isReplying,
                  onSelectScene = viewModel::selectScene,
                  onToggleBookmark = viewModel::toggleBookmark,
                  onOpenApiKey = { showApiKeySheet = true },
                  onRefreshWelcome = viewModel::refreshWelcome,
                  onRetryReply = viewModel::retryFailedPrompt,
                  onDismissReplyError = viewModel::dismissReplyError,
                  onOpenProfile = { showProfileSheet = true },
                  onClearTypingFocus = { focusManager.clearFocus() },
                )
              }

              // Floating Pill Lore Toast anchored near top of conversation stage
              androidx.compose.animation.AnimatedVisibility(
                visible = activeLoreToast != null && !isTypingFocused,
                enter = slideInVertically(tween(240)) { -it / 2 } + fadeIn(tween(220)),
                exit = slideOutVertically(tween(200)) { -it / 2 } + fadeOut(tween(180)),
                modifier = Modifier
                  .align(Alignment.TopCenter)
                  .padding(top = 6.dp),
              ) {
                activeLoreToast?.let { toast ->
                  FloatingLorePill(
                    sister = toast.sister,
                    factText = toast.factText,
                    isDark = isDark,
                    onTapDossier = {
                      activeLoreToast = null
                      showProfileSheet = true
                    },
                    onDismiss = {
                      activeLoreToast = null
                    },
                  )
                }
              }
            }
          }

          TopicChipStrip(
            sister = sister,
            resolvedSeason = accountState.resolvedSeason,
            isDark = isDark,
            enabled = canUseAi && !isReplying,
            onSelectTopic = {
              focusManager.clearFocus()
              viewModel.sendPrompt(it)
            },
          )
          NaturalInputBar(
            sister = sister,
            inputText = inputText,
            hasApiKey = canUseAi,
            isSending = isReplying,
            isDark = isDark,
            onInputChanged = viewModel::onInputChanged,
            onFocusChanged = { isInputFocused = it },
            onSend = {
              focusManager.clearFocus()
              viewModel.sendPrompt()
            },
            onOpenApiKey = { showApiKeySheet = true },
          )
        }
      }
    }
  }

  if (showSeasonSheet) {
    SeasonPickerSheet(
      currentPreference = accountState.seasonPreference,
      resolvedSeason = accountState.resolvedSeason,
      sisterAccent = sister.accentColor,
      isDark = isDark,
      onSelectPreference = viewModel::selectSeasonPreference,
      onDismiss = { showSeasonSheet = false },
    )
  }

  if (showApiKeySheet) {
    if (isDemoMode) {
      DemoAccountSheet(
        sister = sister,
        isDark = isDark,
        onSignInRequested = onSignOut,
        onDismiss = { showApiKeySheet = false },
      )
    } else {
      AccountKeysSheet(
        sister = sister,
        isDark = isDark,
        userEmail = userEmail,
        userDisplayName = userDisplayName,
        accountState = accountState,
        mutationBusy = mutationBusy,
        mutationError = mutationError,
        onDismiss = { showApiKeySheet = false },
        onSaveProfile = { existingId, label, key, model ->
          viewModel.saveKeyProfile(
            existingProfileId = existingId,
            label = label,
            apiKey = key,
            modelId = model,
          )
        },
        onSwitchProfile = viewModel::switchActiveProfile,
        onDeleteProfile = viewModel::deleteKeyProfile,
        onSelectModel = { chosenModel ->
          val allowed = viewModel.selectModel(chosenModel)
          if (!allowed) {
            showApiKeySheet = false
            payHighlightedTier = com.example.model.GeminiModels.requiredTierFor(chosenModel)
            showPaySheet = true
          }
        },
        onOpenPayPage = { targetTier ->
          payHighlightedTier = targetTier
          showPaySheet = true
        },
        onOpenTryModels = { modelId ->
          viewModel.selectPlaygroundSister(sister.id)
          if (!modelId.isNullOrBlank()) viewModel.selectPlaygroundModel(modelId)
          showTryModelSheet = true
        },
        onDismissError = viewModel::dismissMutationError,
        onSignOut = onSignOut,
      )
    }
  }

  if (showPaySheet) {
    PayUpgradeSheet(
      sister = sister,
      isDark = isDark,
      entitledTier = accountState.entitledTier,
      highlightedTier = payHighlightedTier,
      trialTurnsRemaining = accountState.trialTurnsRemaining,
      billingState = billingState,
      onDismiss = { showPaySheet = false },
      onStartPlayPurchase = onLaunchPlayBilling,
      onRestorePurchases = onRestorePlayPurchases,
      onOpenTryModels = { previewModel ->
        viewModel.selectPlaygroundSister(sister.id)
        if (!previewModel.isNullOrBlank()) viewModel.selectPlaygroundModel(previewModel)
        showTryModelSheet = true
      },
      onDismissBillingMessage = onDismissBillingMessages,
    )
  }

  if (showTryModelSheet) {
    TryModelSheet(
      playgroundState = tryModelState,
      entitledTier = accountState.entitledTier,
      trialTurnsRemaining = accountState.trialTurnsRemaining,
      isDark = isDark,
      onSelectSister = viewModel::selectPlaygroundSister,
      onSelectModel = viewModel::selectPlaygroundModel,
      onPromptChanged = viewModel::onPlaygroundPromptChanged,
      onSendTestPrompt = viewModel::runTryModelPrompt,
      onClearError = viewModel::clearTryModelError,
      onOpenPayPage = { targetTier ->
        payHighlightedTier = targetTier
        showPaySheet = true
      },
      onDismiss = { showTryModelSheet = false },
    )
  }

  if (showProfileSheet) {
    CharacterProfileSheet(
      sister = sister,
      sisterState = activeSisterState,
      isDark = isDark,
      onSelectArcStage = viewModel::selectArcStage,
      onResetToCanon = viewModel::resetSelectedSisterToCanon,
      onDismiss = { showProfileSheet = false },
    )
  }

  if (showHistorySheet) {
    ConversationHistorySheet(
      activeSister = sister,
      allHistories = allHistories,
      bookmarks = bookmarks,
      isDark = isDark,
      onDismiss = { showHistorySheet = false },
      onSelectSisterChat = { chosenId ->
        focusManager.clearFocus()
        viewModel.selectSister(chosenId)
      },
      onRequestClearHistory = { targetSisterId ->
        showHistorySheet = false
        clearTargetSisterId = targetSisterId
      },
      onDeleteBookmark = viewModel::deleteBookmark,
    )
  }

  clearTargetSisterId?.let { targetId ->
    val targetSister = NakanoRoster.findById(targetId)
    AlertDialog(
      onDismissRequest = { clearTargetSisterId = null },
      title = { Text(stringResource(R.string.dialog_clear_title, targetSister.firstName)) },
      text = { Text(stringResource(R.string.dialog_clear_body, targetSister.firstName)) },
      confirmButton = {
        Button(
          onClick = {
            viewModel.clearHistory(targetId)
            clearTargetSisterId = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = targetSister.accentColor),
          modifier = Modifier.testTag("confirm_clear_button"),
        ) {
          Text(stringResource(R.string.dialog_clear_confirm))
        }
      },
      dismissButton = {
        TextButton(onClick = { clearTargetSisterId = null }) {
          Text(stringResource(R.string.dialog_cancel))
        }
      },
    )
  }
}

@Composable
private fun MessengerConversationStream(
  sister: NakanoSister,
  sisterState: SisterProgressState,
  resolvedSeason: SeasonEdition,
  bookmarkedQuotes: Set<String>,
  exchanges: List<Pair<String, String>>,
  isDark: Boolean,
  isTypingFocused: Boolean,
  welcomeState: WelcomeStreamState,
  pendingPrompt: String?,
  streamState: ResponseStreamState,
  isReplying: Boolean,
  onSelectScene: (CanonScene) -> Unit,
  onToggleBookmark: (String) -> Unit,
  onOpenApiKey: () -> Unit,
  onRefreshWelcome: () -> Unit,
  onRetryReply: () -> Unit,
  onDismissReplyError: () -> Unit,
  onOpenProfile: () -> Unit,
  onClearTypingFocus: () -> Unit,
) {
  val listState = rememberLazyListState()

  val totalStreamItems = exchanges.size * 2 +
    if (streamState !is ResponseStreamState.Idle) 2 else 0

  LaunchedEffect(sister.id, totalStreamItems, streamState) {
    if (totalStreamItems > 0) {
      val lastIndex = listState.layoutInfo.totalItemsCount - 1
      if (lastIndex >= 0) {
        listState.animateScrollToItem(lastIndex)
      }
    }
  }

  LazyColumn(
    state = listState,
    contentPadding = PaddingValues(top = 4.dp, bottom = 14.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    modifier = Modifier
      .fillMaxSize()
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onClearTypingFocus,
      ),
  ) {
    item(key = "spotlight_${sister.id.name}") {
      EditorialSisterSpotlight(
        sister = sister,
        sisterState = sisterState,
        resolvedSeason = resolvedSeason,
        isDark = isDark,
        isTypingFocused = isTypingFocused,
        onSelectScene = onSelectScene,
        onOpenProfile = onOpenProfile,
      )
    }

    item(key = "welcome_${sister.id.name}") {
      EditorialWelcomeBlock(
        sister = sister,
        sisterState = sisterState,
        bookmarkedQuotes = bookmarkedQuotes,
        welcomeState = welcomeState,
        onToggleBookmark = onToggleBookmark,
        onOpenApiKey = onOpenApiKey,
        onRefreshWelcome = onRefreshWelcome,
      )
    }

    if (exchanges.isNotEmpty() || streamState !is ResponseStreamState.Idle) {
      item(key = "divider_thread") {
        HorizontalDivider(
          thickness = 1.dp,
          color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
          modifier = Modifier.padding(horizontal = 20.dp),
        )
      }
    }

    itemsIndexed(
      items = exchanges,
      key = { idx, pair -> "${sister.id.name}_ex_${idx}_${pair.first.hashCode()}" },
    ) { index, (prompt, reply) ->
      val isLastSaved = index == exchanges.lastIndex && streamState is ResponseStreamState.Idle
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        UserChatBubble(
          text = prompt,
          accentColor = sister.accentColor,
        )
        SisterChatBubble(
          sister = sister,
          text = reply,
          isDark = isDark,
          isBookmarked = bookmarkedQuotes.contains(reply.trim()),
          isLatest = isLastSaved,
          isReplying = isReplying,
          onToggleBookmark = onToggleBookmark,
        )
      }
    }

    when (streamState) {
      is ResponseStreamState.WaitingFirstToken -> {
        item(key = "stream_pending") {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!pendingPrompt.isNullOrBlank()) {
              UserChatBubble(
                text = pendingPrompt,
                accentColor = sister.accentColor,
              )
            }
            SisterThinkingBubble(sister = sister, isDark = isDark)
          }
        }
      }
      is ResponseStreamState.Streaming -> {
        item(key = "stream_live") {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            UserChatBubble(
              text = streamState.userPrompt,
              accentColor = sister.accentColor,
            )
            SisterChatBubble(
              sister = sister,
              text = streamState.partialReply,
              isDark = isDark,
              isBookmarked = false,
              isLatest = true,
              isReplying = true,
              onToggleBookmark = onToggleBookmark,
            )
          }
        }
      }
      is ResponseStreamState.Error -> {
        item(key = "stream_error") {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            UserChatBubble(
              text = streamState.userPrompt,
              accentColor = sister.accentColor,
            )
            StageErrorCard(
              message = streamState.message,
              accentColor = sister.accentColor,
              onRetry = onRetryReply,
              onDismiss = onDismissReplyError,
              modifier = Modifier.padding(horizontal = 16.dp),
            )
          }
        }
      }
      ResponseStreamState.Idle -> Unit
    }
  }
}

private fun extractExchanges(history: List<SisterMessage>): List<Pair<String, String>> {
  val list = mutableListOf<Pair<String, String>>()
  var currentPrompt: String? = null
  for (msg in history) {
    if (msg.isFromUser) {
      currentPrompt = msg.text
    } else if (currentPrompt != null) {
      list.add(currentPrompt to msg.text)
      currentPrompt = null
    }
  }
  return list
}
