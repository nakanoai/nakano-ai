package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.CanonScene
import com.example.model.NakanoRoster
import com.example.model.NakanoSister
import com.example.model.SeasonEdition
import com.example.model.SeasonPreference
import com.example.model.SeasonalTopicPack
import com.example.model.SisterId
import com.example.model.SisterMessage
import com.example.model.SisterProgressState
import com.example.ui.components.NakanoAvatar
import com.example.ui.components.SeasonalBackdrop
import com.example.ui.viewmodel.ResponseStreamState
import com.example.ui.viewmodel.StageViewModel
import com.example.ui.viewmodel.WelcomeStreamState

@Composable
fun StudioScreen(
  viewModel: StageViewModel,
  userEmail: String?,
  userDisplayName: String?,
  onSignOut: () -> Unit,
) {
  val selectedId by viewModel.selectedSisterId.collectAsStateWithLifecycle()
  val accountState by viewModel.accountState.collectAsStateWithLifecycle()
  val activeSisterState by viewModel.activeSisterState.collectAsStateWithLifecycle()
  val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
  val mutationBusy by viewModel.mutationBusy.collectAsStateWithLifecycle()
  val mutationError by viewModel.mutationError.collectAsStateWithLifecycle()
  val history by viewModel.historyForSelected.collectAsStateWithLifecycle()
  val welcomeState by viewModel.welcomeState.collectAsStateWithLifecycle()
  val streamState by viewModel.streamState.collectAsStateWithLifecycle()
  val pendingPrompt by viewModel.pendingPrompt.collectAsStateWithLifecycle()
  val inputText by viewModel.inputText.collectAsStateWithLifecycle()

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
  var showClearDialog by remember { mutableStateOf(false) }

  val bookmarkedQuotesForSelected = remember(bookmarks, selectedId) {
    bookmarks
      .filter { it.sisterId == selectedId.name }
      .map { it.quoteText.trim() }
      .toSet()
  }

  val latestExchange = remember(history) { extractLatestExchange(history) }
  val activeUserPrompt = when (val state = streamState) {
    is ResponseStreamState.Streaming -> state.userPrompt
    is ResponseStreamState.Error -> state.userPrompt
    ResponseStreamState.WaitingFirstToken -> pendingPrompt
    ResponseStreamState.Idle -> latestExchange?.first
  }
  val activeSisterReply = when (val state = streamState) {
    is ResponseStreamState.Streaming -> state.partialReply
    is ResponseStreamState.Error -> null
    ResponseStreamState.WaitingFirstToken -> null
    ResponseStreamState.Idle -> latestExchange?.second
  }

  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    containerColor = MaterialTheme.colorScheme.background,
  ) { innerPadding ->
    Box(modifier = Modifier.fillMaxSize()) {
      SeasonalBackdrop(
        season = accountState.resolvedSeason,
        isDark = isDark,
      )

      BoxWithConstraints(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        val isWideLayout = maxWidth >= 720.dp

        if (isWideLayout) {
          WideAdaptiveStage(
            sisters = NakanoRoster.all,
            selectedSister = sister,
            sisterState = activeSisterState,
            seasonPreference = accountState.seasonPreference,
            resolvedSeason = accountState.resolvedSeason,
            bookmarkedQuotes = bookmarkedQuotesForSelected,
            isDark = isDark,
            isDemoMode = isDemoMode,
            hasApiKey = hasApiKey,
            canUseAi = canUseAi,
            activeProfileLabel = accountState.activeProfile?.label,
            welcomeState = welcomeState,
            userPrompt = activeUserPrompt,
            sisterReply = activeSisterReply,
            streamState = streamState,
            inputText = inputText,
            isReplying = isReplying,
            onSelectSister = viewModel::selectSister,
            onSelectScene = viewModel::selectScene,
            onToggleBookmark = viewModel::toggleBookmark,
            onOpenSeason = { showSeasonSheet = true },
            onOpenApiKey = { showApiKeySheet = true },
            onOpenHistory = { showHistorySheet = true },
            onOpenProfile = { showProfileSheet = true },
            onRefreshWelcome = viewModel::refreshWelcome,
            onRetryReply = viewModel::retryFailedPrompt,
            onDismissReplyError = viewModel::dismissReplyError,
            onSelectTopic = { viewModel.sendPrompt(it) },
            onInputChanged = viewModel::onInputChanged,
            onSend = { viewModel.sendPrompt() },
          )
        } else {
          CompactPhoneStage(
            sisters = NakanoRoster.all,
            selectedSister = sister,
            sisterState = activeSisterState,
            seasonPreference = accountState.seasonPreference,
            resolvedSeason = accountState.resolvedSeason,
            bookmarkedQuotes = bookmarkedQuotesForSelected,
            isDark = isDark,
            isDemoMode = isDemoMode,
            hasApiKey = hasApiKey,
            canUseAi = canUseAi,
            activeProfileLabel = accountState.activeProfile?.label,
            welcomeState = welcomeState,
            userPrompt = activeUserPrompt,
            sisterReply = activeSisterReply,
            streamState = streamState,
            inputText = inputText,
            isReplying = isReplying,
            onSelectSister = viewModel::selectSister,
            onSelectScene = viewModel::selectScene,
            onToggleBookmark = viewModel::toggleBookmark,
            onOpenSeason = { showSeasonSheet = true },
            onOpenApiKey = { showApiKeySheet = true },
            onOpenHistory = { showHistorySheet = true },
            onOpenProfile = { showProfileSheet = true },
            onRefreshWelcome = viewModel::refreshWelcome,
            onRetryReply = viewModel::retryFailedPrompt,
            onDismissReplyError = viewModel::dismissReplyError,
            onSelectTopic = { viewModel.sendPrompt(it) },
            onInputChanged = viewModel::onInputChanged,
            onSend = { viewModel.sendPrompt() },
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
        onSelectModel = viewModel::selectModel,
        onDismissError = viewModel::dismissMutationError,
        onSignOut = onSignOut,
      )
    }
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
      sister = sister,
      history = history,
      bookmarks = bookmarks,
      isDark = isDark,
      onDismiss = { showHistorySheet = false },
      onRequestClearHistory = {
        showHistorySheet = false
        showClearDialog = true
      },
      onDeleteBookmark = viewModel::deleteBookmark,
    )
  }

  if (showClearDialog) {
    AlertDialog(
      onDismissRequest = { showClearDialog = false },
      title = { Text(stringResource(R.string.dialog_clear_title, sister.firstName)) },
      text = { Text(stringResource(R.string.dialog_clear_body, sister.firstName)) },
      confirmButton = {
        Button(
          onClick = {
            viewModel.clearHistory()
            showClearDialog = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = sister.accentColor),
          modifier = Modifier.testTag("confirm_clear_button"),
        ) {
          Text(stringResource(R.string.dialog_clear_confirm))
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearDialog = false }) {
          Text(stringResource(R.string.dialog_cancel))
        }
      },
    )
  }
}

@Composable
private fun CompactPhoneStage(
  sisters: List<NakanoSister>,
  selectedSister: NakanoSister,
  sisterState: SisterProgressState,
  seasonPreference: SeasonPreference,
  resolvedSeason: SeasonEdition,
  bookmarkedQuotes: Set<String>,
  isDark: Boolean,
  isDemoMode: Boolean,
  hasApiKey: Boolean,
  canUseAi: Boolean,
  activeProfileLabel: String?,
  welcomeState: WelcomeStreamState,
  userPrompt: String?,
  sisterReply: String?,
  streamState: ResponseStreamState,
  inputText: String,
  isReplying: Boolean,
  onSelectSister: (SisterId) -> Unit,
  onSelectScene: (CanonScene) -> Unit,
  onToggleBookmark: (String) -> Unit,
  onOpenSeason: () -> Unit,
  onOpenApiKey: () -> Unit,
  onOpenHistory: () -> Unit,
  onOpenProfile: () -> Unit,
  onRefreshWelcome: () -> Unit,
  onRetryReply: () -> Unit,
  onDismissReplyError: () -> Unit,
  onSelectTopic: (String) -> Unit,
  onInputChanged: (String) -> Unit,
  onSend: () -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxSize(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 760.dp)
        .weight(1f)
        .fillMaxWidth()
        .padding(horizontal = 18.dp),
    ) {
      StudioTopBar(
        isDemoMode = isDemoMode,
        hasApiKey = hasApiKey,
        activeProfileLabel = activeProfileLabel,
        seasonPreference = seasonPreference,
        resolvedSeason = resolvedSeason,
        accentColor = selectedSister.accentColor,
        isDark = isDark,
        onOpenSeason = onOpenSeason,
        onOpenApiKey = onOpenApiKey,
        onOpenHistory = onOpenHistory,
        onOpenProfile = onOpenProfile,
        showTitle = true,
      )

      Spacer(modifier = Modifier.height(10.dp))

      SisterPortraitStrip(
        sisters = sisters,
        selectedId = selectedSister.id,
        onSelectSister = onSelectSister,
      )

      Spacer(modifier = Modifier.height(16.dp))

      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
      ) {
        AnimatedContent(
          targetState = selectedSister.id,
          transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
          label = "sister_stage_transition_compact",
        ) { targetId ->
          CharacterStageCard(
            sister = NakanoRoster.findById(targetId),
            sisterState = sisterState,
            resolvedSeason = resolvedSeason,
            bookmarkedQuotes = bookmarkedQuotes,
            isDark = isDark,
            welcomeState = welcomeState,
            userPrompt = userPrompt,
            sisterReply = sisterReply,
            streamState = streamState,
            isReplying = isReplying,
            onSelectScene = onSelectScene,
            onToggleBookmark = onToggleBookmark,
            onOpenApiKey = onOpenApiKey,
            onRefreshWelcome = onRefreshWelcome,
            onRetryReply = onRetryReply,
            onDismissReplyError = onDismissReplyError,
            onOpenProfile = onOpenProfile,
          )
        }
      }
    }

    TopicChipStrip(
      sister = selectedSister,
      resolvedSeason = resolvedSeason,
      isDark = isDark,
      enabled = canUseAi && !isReplying,
      onSelectTopic = onSelectTopic,
    )
    NaturalInputBar(
      sister = selectedSister,
      inputText = inputText,
      hasApiKey = canUseAi,
      isSending = isReplying,
      onInputChanged = onInputChanged,
      onSend = onSend,
      onOpenApiKey = onOpenApiKey,
    )
  }
}

@Composable
private fun WideAdaptiveStage(
  sisters: List<NakanoSister>,
  selectedSister: NakanoSister,
  sisterState: SisterProgressState,
  seasonPreference: SeasonPreference,
  resolvedSeason: SeasonEdition,
  bookmarkedQuotes: Set<String>,
  isDark: Boolean,
  isDemoMode: Boolean,
  hasApiKey: Boolean,
  canUseAi: Boolean,
  activeProfileLabel: String?,
  welcomeState: WelcomeStreamState,
  userPrompt: String?,
  sisterReply: String?,
  streamState: ResponseStreamState,
  inputText: String,
  isReplying: Boolean,
  onSelectSister: (SisterId) -> Unit,
  onSelectScene: (CanonScene) -> Unit,
  onToggleBookmark: (String) -> Unit,
  onOpenSeason: () -> Unit,
  onOpenApiKey: () -> Unit,
  onOpenHistory: () -> Unit,
  onOpenProfile: () -> Unit,
  onRefreshWelcome: () -> Unit,
  onRetryReply: () -> Unit,
  onDismissReplyError: () -> Unit,
  onSelectTopic: (String) -> Unit,
  onInputChanged: (String) -> Unit,
  onSend: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 24.dp, vertical = 14.dp),
    horizontalArrangement = Arrangement.spacedBy(22.dp),
  ) {
    Column(
      modifier = Modifier
        .width(276.dp)
        .fillMaxHeight()
        .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
        Text(
          text = stringResource(R.string.studio_title),
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = stringResource(R.string.studio_subtitle),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      sisters.forEach { item ->
        val isSelected = item.id == selectedSister.id
        Surface(
          onClick = { onSelectSister(item.id) },
          color = if (isSelected) {
            item.containerColor(isDark).copy(alpha = 0.65f)
          } else {
            MaterialTheme.colorScheme.surface
          },
          shape = RoundedCornerShape(20.dp),
          border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) item.accentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
          ),
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("sister_rail_${item.id.name.lowercase()}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            NakanoAvatar(
              sister = item,
              size = 50.dp,
              isSelected = isSelected,
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = item.fullName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isSelected) item.accentColor else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = item.archetype,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    Box(
      modifier = Modifier
        .weight(1f)
        .fillMaxHeight(),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = 760.dp)
          .fillMaxSize(),
      ) {
        StudioTopBar(
          isDemoMode = isDemoMode,
          hasApiKey = hasApiKey,
          activeProfileLabel = activeProfileLabel,
          seasonPreference = seasonPreference,
          resolvedSeason = resolvedSeason,
          accentColor = selectedSister.accentColor,
          isDark = isDark,
          onOpenSeason = onOpenSeason,
          onOpenApiKey = onOpenApiKey,
          onOpenHistory = onOpenHistory,
          onOpenProfile = onOpenProfile,
          showTitle = false,
        )

        Spacer(modifier = Modifier.height(10.dp))

        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        ) {
          AnimatedContent(
            targetState = selectedSister.id,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
            label = "sister_stage_transition_wide",
          ) { targetId ->
            CharacterStageCard(
              sister = NakanoRoster.findById(targetId),
              sisterState = sisterState,
              resolvedSeason = resolvedSeason,
              bookmarkedQuotes = bookmarkedQuotes,
              isDark = isDark,
              welcomeState = welcomeState,
              userPrompt = userPrompt,
              sisterReply = sisterReply,
              streamState = streamState,
              isReplying = isReplying,
              onSelectScene = onSelectScene,
              onToggleBookmark = onToggleBookmark,
              onOpenApiKey = onOpenApiKey,
              onRefreshWelcome = onRefreshWelcome,
              onRetryReply = onRetryReply,
              onDismissReplyError = onDismissReplyError,
              onOpenProfile = onOpenProfile,
            )
          }
        }

        TopicChipStrip(
          sister = selectedSister,
          resolvedSeason = resolvedSeason,
          isDark = isDark,
          enabled = canUseAi && !isReplying,
          onSelectTopic = onSelectTopic,
        )
        NaturalInputBar(
          sister = selectedSister,
          inputText = inputText,
          hasApiKey = canUseAi,
          isSending = isReplying,
          onInputChanged = onInputChanged,
          onSend = onSend,
          onOpenApiKey = onOpenApiKey,
        )
      }
    }
  }
}

@Composable
private fun StudioTopBar(
  isDemoMode: Boolean,
  hasApiKey: Boolean,
  activeProfileLabel: String?,
  seasonPreference: SeasonPreference,
  resolvedSeason: SeasonEdition,
  accentColor: Color,
  isDark: Boolean,
  onOpenSeason: () -> Unit,
  onOpenApiKey: () -> Unit,
  onOpenHistory: () -> Unit,
  onOpenProfile: () -> Unit,
  showTitle: Boolean,
) {
  val seasonAccent = seasonAccentFor(resolvedSeason)
  val seasonLabel = if (seasonPreference == SeasonPreference.AUTO) {
    "${resolvedSeason.label} • ${stringResource(R.string.season_auto_prefix)}"
  } else {
    resolvedSeason.label
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = 6.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = if (showTitle) Arrangement.SpaceBetween else Arrangement.End,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (showTitle) {
        Column {
          Text(
            text = stringResource(R.string.studio_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = stringResource(R.string.studio_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (!showTitle) {
          SeasonBadgePill(
            seasonLabel = seasonLabel,
            resolvedSeason = resolvedSeason,
            seasonAccent = seasonAccent,
            isDark = isDark,
            onClick = onOpenSeason,
          )
          if (isDemoMode) {
            DemoBadgePill(
              accentColor = accentColor,
              isDark = isDark,
              onClick = onOpenApiKey,
            )
          } else {
            ApiKeyBadgePill(
              hasApiKey = hasApiKey,
              activeProfileLabel = activeProfileLabel,
              accentColor = accentColor,
              isDark = isDark,
              onClick = onOpenApiKey,
            )
          }
        }

        IconButton(
          onClick = onOpenHistory,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("history_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.History,
            contentDescription = stringResource(R.string.studio_history_cd),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        IconButton(
          onClick = onOpenProfile,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("profile_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.PersonOutline,
            contentDescription = stringResource(R.string.studio_profile_cd),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    if (showTitle) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        SeasonBadgePill(
          seasonLabel = seasonLabel,
          resolvedSeason = resolvedSeason,
          seasonAccent = seasonAccent,
          isDark = isDark,
          onClick = onOpenSeason,
        )
        if (isDemoMode) {
          DemoBadgePill(
            accentColor = accentColor,
            isDark = isDark,
            onClick = onOpenApiKey,
          )
        } else {
          ApiKeyBadgePill(
            hasApiKey = hasApiKey,
            activeProfileLabel = activeProfileLabel,
            accentColor = accentColor,
            isDark = isDark,
            onClick = onOpenApiKey,
          )
        }
      }
    }
  }
}

@Composable
private fun DemoBadgePill(
  accentColor: Color,
  isDark: Boolean,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = CircleShape,
    color = accentColor.copy(alpha = if (isDark) 0.18f else 0.11f),
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
    modifier = Modifier
      .minimumInteractiveComponentSize()
      .testTag("demo_badge_button"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.AutoAwesome,
        contentDescription = stringResource(R.string.studio_demo_badge_cd),
        tint = accentColor,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = stringResource(R.string.studio_demo_badge),
        style = MaterialTheme.typography.labelMedium,
        color = accentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun SeasonBadgePill(
  seasonLabel: String,
  resolvedSeason: SeasonEdition,
  seasonAccent: Color,
  isDark: Boolean,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = CircleShape,
    color = seasonAccent.copy(alpha = if (isDark) 0.18f else 0.11f),
    border = BorderStroke(1.dp, seasonAccent.copy(alpha = 0.35f)),
    modifier = Modifier
      .minimumInteractiveComponentSize()
      .testTag("season_button"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = seasonIconFor(resolvedSeason),
        contentDescription = stringResource(R.string.season_button_cd),
        tint = seasonAccent,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = seasonLabel,
        style = MaterialTheme.typography.labelMedium,
        color = seasonAccent,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun ApiKeyBadgePill(
  hasApiKey: Boolean,
  activeProfileLabel: String?,
  accentColor: Color,
  isDark: Boolean,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = CircleShape,
    color = if (hasApiKey) {
      accentColor.copy(alpha = if (isDark) 0.18f else 0.11f)
    } else {
      MaterialTheme.colorScheme.surfaceContainerLow
    },
    border = BorderStroke(
      1.dp,
      if (hasApiKey) accentColor.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
    ),
    modifier = Modifier
      .minimumInteractiveComponentSize()
      .testTag("api_key_button"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Key,
        contentDescription = stringResource(R.string.studio_api_key_cd),
        tint = if (hasApiKey) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = activeProfileLabel?.takeIf { it.isNotBlank() }
          ?: stringResource(R.string.studio_api_key_cd).substringBefore(" "),
        style = MaterialTheme.typography.labelMedium,
        color = if (hasApiKey) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.widthIn(max = 120.dp),
      )
    }
  }
}

@Composable
private fun SisterPortraitStrip(
  sisters: List<NakanoSister>,
  selectedId: SisterId,
  onSelectSister: (SisterId) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    sisters.forEach { sister ->
      val isSelected = sister.id == selectedId
      val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.05f else 0.94f,
        animationSpec = spring(dampingRatio = 0.7f),
        label = "pfp_scale_${sister.id.name}",
      )
      val interactionSource = remember { MutableInteractionSource() }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .clip(RoundedCornerShape(16.dp))
          .clickable(
            interactionSource = interactionSource,
            indication = ripple(bounded = true),
            onClick = { onSelectSister(sister.id) },
          )
          .padding(horizontal = 4.dp, vertical = 4.dp)
          .scale(scale)
          .testTag("sister_tab_${sister.id.name.lowercase()}"),
      ) {
        NakanoAvatar(
          sister = sister,
          size = 54.dp,
          isSelected = isSelected,
          modifier = Modifier.alpha(if (isSelected) 1f else 0.72f),
        )
        Text(
          text = sister.firstName,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
          color = if (isSelected) sister.accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun CharacterStageCard(
  sister: NakanoSister,
  sisterState: SisterProgressState,
  resolvedSeason: SeasonEdition,
  bookmarkedQuotes: Set<String>,
  isDark: Boolean,
  welcomeState: WelcomeStreamState,
  userPrompt: String?,
  sisterReply: String?,
  streamState: ResponseStreamState,
  isReplying: Boolean,
  onSelectScene: (CanonScene) -> Unit,
  onToggleBookmark: (String) -> Unit,
  onOpenApiKey: () -> Unit,
  onRefreshWelcome: () -> Unit,
  onRetryReply: () -> Unit,
  onDismissReplyError: () -> Unit,
  onOpenProfile: () -> Unit,
) {
  val orderedScenes = remember(resolvedSeason) { CanonScene.orderedFor(resolvedSeason) }

  Surface(
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(28.dp),
    border = BorderStroke(1.dp, sister.containerColor(isDark)),
    tonalElevation = 1.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(22.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        NakanoAvatar(
          sister = sister,
          size = 86.dp,
          isSelected = true,
          shape = RoundedCornerShape(22.dp),
          modifier = Modifier.clickable(onClick = onOpenProfile),
        )

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Text(
            text = sister.fullName,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = sister.japaneseName,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              color = sister.containerColor(isDark),
              shape = CircleShape,
            ) {
              Text(
                text = sister.archetype,
                style = MaterialTheme.typography.labelSmall,
                color = sister.onContainerColor(isDark),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
          Surface(
            onClick = onOpenProfile,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = CircleShape,
            border = BorderStroke(1.dp, sister.accentColor.copy(alpha = 0.25f)),
            modifier = Modifier.testTag("trust_arc_pill"),
          ) {
            Text(
              text = "${stringResource(R.string.affinity_label, sisterState.clampedAffinity)} • ${sisterState.resolvedArcStage.label}",
              style = MaterialTheme.typography.labelSmall,
              color = sister.accentColor,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
      }

      // Canon & Seasonal Scene Preset Strip
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        items(orderedScenes) { scene ->
          val isCurrentScene = sisterState.resolvedScene == scene
          FilterChip(
            selected = isCurrentScene,
            onClick = { onSelectScene(scene) },
            label = { Text(scene.shortLabel) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = sister.accentColor.copy(alpha = 0.16f),
              selectedLabelColor = sister.accentColor,
            ),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("scene_chip_${scene.name.lowercase()}"),
          )
        }
      }

      Surface(
        color = sister.containerColor(isDark).copy(alpha = 0.42f),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, sister.accentColor.copy(alpha = 0.16f)),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("welcome_card"),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 14.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "${stringResource(R.string.studio_welcome_label)} • ${sisterState.resolvedScene.shortLabel.uppercase()}",
              style = MaterialTheme.typography.labelSmall,
              color = sister.accentColor,
              fontWeight = FontWeight.Bold,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
              if (welcomeState is WelcomeStreamState.Ready && welcomeState.text.isNotBlank()) {
                val isBookmarked = bookmarkedQuotes.contains(welcomeState.text.trim())
                IconButton(
                  onClick = { onToggleBookmark(welcomeState.text) },
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("bookmark_welcome_button"),
                ) {
                  Icon(
                    imageVector = if (isBookmarked) {
                      Icons.Rounded.Bookmark
                    } else {
                      Icons.Rounded.BookmarkBorder
                    },
                    contentDescription = if (isBookmarked) {
                      stringResource(R.string.studio_unbookmark_cd)
                    } else {
                      stringResource(R.string.studio_bookmark_cd)
                    },
                    tint = sister.accentColor,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
              if (welcomeState !is WelcomeStreamState.NeedsApiKey &&
                welcomeState !is WelcomeStreamState.LoadingConfig
              ) {
                IconButton(
                  onClick = onRefreshWelcome,
                  enabled = welcomeState !is WelcomeStreamState.Loading &&
                    welcomeState !is WelcomeStreamState.Streaming,
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("refresh_welcome_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.studio_refresh_welcome_cd),
                    tint = sister.accentColor,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }

          when (welcomeState) {
            is WelcomeStreamState.LoadingConfig,
            is WelcomeStreamState.Loading -> {
              PulsingStatusRow(
                sister = sister,
                label = stringResource(R.string.studio_welcome_loading),
              )
            }
            is WelcomeStreamState.NeedsApiKey -> {
              Column(
                modifier = Modifier.padding(end = 8.dp, top = 2.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text(
                  text = stringResource(R.string.studio_needs_key_body, sister.firstName),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                  onClick = onOpenApiKey,
                  colors = ButtonDefaults.buttonColors(
                    containerColor = sister.accentColor,
                    contentColor = Color.White,
                  ),
                  shape = CircleShape,
                  modifier = Modifier
                    .height(48.dp)
                    .testTag("open_api_key_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Key,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(stringResource(R.string.studio_add_key_button))
                }
              }
            }
            is WelcomeStreamState.Streaming -> {
              Text(
                text = welcomeState.partialText,
                style = MaterialTheme.typography.bodyLarge.copy(
                  fontSize = 15.5.sp,
                  lineHeight = 24.sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                  .padding(end = 8.dp)
                  .testTag("welcome_text"),
              )
            }
            is WelcomeStreamState.Ready -> {
              Text(
                text = welcomeState.text,
                style = MaterialTheme.typography.bodyLarge.copy(
                  fontSize = 15.5.sp,
                  lineHeight = 24.sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                  .padding(end = 8.dp)
                  .testTag("welcome_text"),
              )
            }
            is WelcomeStreamState.Error -> {
              StageErrorCard(
                message = welcomeState.message,
                accentColor = sister.accentColor,
                onRetry = onRefreshWelcome,
                onDismiss = null,
              )
            }
          }
        }
      }

      val hasDialogueSection = !userPrompt.isNullOrBlank() ||
        streamState is ResponseStreamState.WaitingFirstToken ||
        streamState is ResponseStreamState.Error ||
        !sisterReply.isNullOrBlank()

      if (hasDialogueSection) {
        HorizontalDivider(
          thickness = 1.dp,
          color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
        )

        if (!userPrompt.isNullOrBlank()) {
          Text(
            text = "${stringResource(R.string.studio_you_prefix)}: $userPrompt",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        when {
          streamState is ResponseStreamState.WaitingFirstToken -> {
            PulsingStatusRow(
              sister = sister,
              label = stringResource(R.string.studio_status_thinking),
            )
          }
          streamState is ResponseStreamState.Error -> {
            StageErrorCard(
              message = streamState.message,
              accentColor = sister.accentColor,
              onRetry = onRetryReply,
              onDismiss = onDismissReplyError,
            )
          }
          !sisterReply.isNullOrBlank() -> {
            val isReplyBookmarked = bookmarkedQuotes.contains(sisterReply.trim())
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.Top,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = sisterReply,
                style = MaterialTheme.typography.bodyLarge.copy(
                  fontSize = 16.sp,
                  lineHeight = 26.sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                  .weight(1f)
                  .testTag("stage_reply_text"),
              )
              if (!isReplying) {
                IconButton(
                  onClick = { onToggleBookmark(sisterReply) },
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("bookmark_reply_button"),
                ) {
                  Icon(
                    imageVector = if (isReplyBookmarked) {
                      Icons.Rounded.Bookmark
                    } else {
                      Icons.Rounded.BookmarkBorder
                    },
                    contentDescription = if (isReplyBookmarked) {
                      stringResource(R.string.studio_unbookmark_cd)
                    } else {
                      stringResource(R.string.studio_bookmark_cd)
                    },
                    tint = sister.accentColor,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PulsingStatusRow(
  sister: NakanoSister,
  label: String,
) {
  val transition = rememberInfiniteTransition(label = "pulsing_dots")
  val dot1 by transition.animateFloat(
    initialValue = 0.25f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse),
    label = "dot1",
  )
  val dot2 by transition.animateFloat(
    initialValue = 0.25f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(500, delayMillis = 150), RepeatMode.Reverse),
    label = "dot2",
  )
  val dot3 by transition.animateFloat(
    initialValue = 0.25f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(500, delayMillis = 300), RepeatMode.Reverse),
    label = "dot3",
  )

  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    modifier = Modifier.padding(vertical = 6.dp),
  ) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
      listOf(dot1, dot2, dot3).forEach { alphaValue ->
        Box(
          modifier = Modifier
            .size(7.dp)
            .alpha(alphaValue)
            .clip(CircleShape)
            .background(sister.accentColor)
        )
      }
    }
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = sister.accentColor,
    )
  }
}

@Composable
private fun StageErrorCard(
  message: String,
  accentColor: Color,
  onRetry: () -> Unit,
  onDismiss: (() -> Unit)?,
) {
  Surface(
    color = MaterialTheme.colorScheme.errorContainer,
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("error_banner"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.ErrorOutline,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onErrorContainer,
        )
        Text(
          text = message,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onErrorContainer,
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
      ) {
        if (onDismiss != null) {
          TextButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("dismiss_error_button"),
          ) {
            Text(
              text = stringResource(R.string.studio_dismiss),
              color = MaterialTheme.colorScheme.onErrorContainer,
            )
          }
          Spacer(modifier = Modifier.width(6.dp))
        }
        Button(
          onClick = onRetry,
          colors = ButtonDefaults.buttonColors(containerColor = accentColor),
          modifier = Modifier.testTag("retry_button"),
        ) {
          Text(stringResource(R.string.studio_retry))
        }
      }
    }
  }
}

@Composable
private fun TopicChipStrip(
  sister: NakanoSister,
  resolvedSeason: SeasonEdition,
  isDark: Boolean,
  enabled: Boolean,
  onSelectTopic: (String) -> Unit,
) {
  val topics = remember(sister.id, resolvedSeason) {
    SeasonalTopicPack.topicsFor(sister, resolvedSeason)
  }

  LazyRow(
    modifier = Modifier
      .widthIn(max = 760.dp)
      .fillMaxWidth(),
    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    itemsIndexed(
      items = topics,
      key = { idx, _ -> "${sister.id.name}_${resolvedSeason.name}_topic_$idx" },
    ) { index, topic ->
      Surface(
        onClick = { if (enabled) onSelectTopic(topic) },
        enabled = enabled,
        shape = CircleShape,
        color = sister.containerColor(isDark).copy(alpha = if (enabled) 0.72f else 0.35f),
        border = BorderStroke(1.dp, sister.accentColor.copy(alpha = 0.20f)),
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("starter_chip_$index"),
      ) {
        Text(
          text = topic,
          style = MaterialTheme.typography.labelMedium,
          color = sister.onContainerColor(isDark).copy(alpha = if (enabled) 1f else 0.55f),
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        )
      }
    }
  }
}

@Composable
private fun NaturalInputBar(
  sister: NakanoSister,
  inputText: String,
  hasApiKey: Boolean,
  isSending: Boolean,
  onInputChanged: (String) -> Unit,
  onSend: () -> Unit,
  onOpenApiKey: () -> Unit,
) {
  val canSend = hasApiKey && inputText.isNotBlank() && !isSending

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 18.dp, vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      modifier = Modifier
        .widthIn(max = 760.dp)
        .fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedTextField(
        value = inputText,
        onValueChange = onInputChanged,
        enabled = hasApiKey,
        placeholder = {
          Text(
            text = if (hasApiKey) {
              stringResource(R.string.studio_input_placeholder, sister.firstName)
            } else {
              stringResource(R.string.studio_input_locked_placeholder, sister.firstName)
            },
            style = MaterialTheme.typography.bodyMedium,
          )
        },
        maxLines = 3,
        shape = RoundedCornerShape(28.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = sister.accentColor,
          unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
          focusedContainerColor = MaterialTheme.colorScheme.surface,
          unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        ),
        keyboardOptions = KeyboardOptions(
          capitalization = KeyboardCapitalization.Sentences,
          imeAction = ImeAction.Send,
        ),
        keyboardActions = KeyboardActions(
          onSend = { if (canSend) onSend() },
        ),
        modifier = Modifier
          .weight(1f)
          .clickable(enabled = !hasApiKey, onClick = onOpenApiKey)
          .testTag("natural_input"),
      )

      FilledIconButton(
        onClick = { if (hasApiKey) onSend() else onOpenApiKey() },
        enabled = if (hasApiKey) canSend else true,
        colors = IconButtonDefaults.filledIconButtonColors(
          containerColor = sister.accentColor,
          contentColor = Color.White,
        ),
        modifier = Modifier
          .size(48.dp)
          .testTag("send_button"),
      ) {
        Icon(
          imageVector = if (hasApiKey) Icons.Rounded.ArrowUpward else Icons.Rounded.Key,
          contentDescription = stringResource(R.string.studio_send_cd, sister.firstName),
        )
      }
    }
  }
}

private fun extractLatestExchange(history: List<SisterMessage>): Pair<String, String>? {
  var currentPrompt: String? = null
  var latest: Pair<String, String>? = null
  for (msg in history) {
    if (msg.isFromUser) {
      currentPrompt = msg.text
    } else if (currentPrompt != null) {
      latest = currentPrompt to msg.text
      currentPrompt = null
    }
  }
  return latest
}
