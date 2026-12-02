package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NoFood
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CanonArcStage
import com.example.model.NakanoRoster
import com.example.model.NakanoSister
import com.example.model.QuoteBookmark
import com.example.model.SisterId
import com.example.model.SisterMessage
import com.example.model.SisterProgressState
import com.example.ui.components.NakanoAvatar
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterProfileSheet(
  sister: NakanoSister,
  sisterState: SisterProgressState,
  isDark: Boolean,
  onSelectArcStage: (CanonArcStage) -> Unit,
  onResetToCanon: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val currentArc = sisterState.resolvedArcStage
  val affinity = sisterState.clampedAffinity
  var activeDossierTab by remember { mutableIntStateOf(0) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 32.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Sleek Magazine Dossier Hero Spread
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(24.dp))
          .background(
            Brush.verticalGradient(
              colors = listOf(
                sister.containerColor(isDark).copy(alpha = if (isDark) 0.72f else 0.88f),
                MaterialTheme.colorScheme.surfaceContainerLow,
              ),
            ),
          ),
      ) {
        Text(
          text = sister.japaneseName.takeLast(2),
          style = MaterialTheme.typography.displaySmall.copy(
            fontSize = 86.sp,
            fontWeight = FontWeight.Bold,
          ),
          color = sister.accentColor.copy(alpha = if (isDark) 0.10f else 0.08f),
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(end = 14.dp, top = 8.dp),
        )

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Surface(
            color = sister.accentColor.copy(alpha = if (isDark) 0.25f else 0.14f),
            shape = CircleShape,
          ) {
            Text(
              text = stringResource(R.string.profile_dossier_badge, sister.orderNumber, sister.japaneseName),
              style = MaterialTheme.typography.labelSmall,
              color = sister.accentColor,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
          }

          NakanoAvatar(
            sister = sister,
            size = 98.dp,
            isSelected = true,
            showHalo = true,
            shape = CircleShape,
          )

          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = sister.fullName,
              style = MaterialTheme.typography.headlineSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = sister.archetype,
              style = MaterialTheme.typography.labelLarge,
              color = sister.accentColor,
              fontWeight = FontWeight.SemiBold,
            )
          }

          // 3-Column Bento Vitals Row
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            VitalPillCard("BIRTHDAY", sister.birthday, sister.accentColor, Modifier.weight(1f))
            VitalPillCard("HEIGHT", sister.heightCm, sister.accentColor, Modifier.weight(1f))
            VitalPillCard("BLOOD", sister.bloodType, sister.accentColor, Modifier.weight(1f))
          }

          Text(
            text = sister.tagline,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )
        }
      }

      SecondaryTabRow(
        selectedTabIndex = activeDossierTab,
        containerColor = Color.Transparent,
        divider = { HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)) },
      ) {
        Tab(
          selected = activeDossierTab == 0,
          onClick = { activeDossierTab = 0 },
          text = { Text("Canon Dossier") },
          modifier = Modifier.testTag("dossier_tab_lore"),
        )
        Tab(
          selected = activeDossierTab == 1,
          onClick = { activeDossierTab = 1 },
          text = { Text("Arc & Trust ($affinity%)") },
          modifier = Modifier.testTag("dossier_tab_arc"),
        )
      }

      if (activeDossierTab == 0) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          ProfileStatTile(
            icon = Icons.Rounded.MenuBook,
            label = stringResource(R.string.profile_study_label),
            value = sister.studySpecialty,
            accent = sister.accentColor,
            isDark = isDark,
            modifier = Modifier.weight(1f),
          )
          ProfileStatTile(
            icon = Icons.Rounded.School,
            label = stringResource(R.string.profile_weakness_label),
            value = sister.weakSubject,
            accent = sister.accentColor,
            isDark = isDark,
            modifier = Modifier.weight(1f),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          ProfileStatTile(
            icon = Icons.Rounded.LocalCafe,
            label = stringResource(R.string.profile_food_label),
            value = "${sister.favoriteFood} • ${sister.favoriteDrink}",
            accent = sister.accentColor,
            isDark = isDark,
            modifier = Modifier.weight(1f),
          )
          ProfileStatTile(
            icon = Icons.Rounded.NoFood,
            label = stringResource(R.string.profile_dislike_label),
            value = sister.dislikedFood,
            accent = sister.accentColor,
            isDark = isDark,
            modifier = Modifier.weight(1f),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          ProfileStatTile(
            icon = Icons.Rounded.Pets,
            label = stringResource(R.string.profile_animal_label),
            value = sister.spiritAnimal,
            accent = sister.accentColor,
            isDark = isDark,
            modifier = Modifier.weight(1f),
          )
          ProfileStatTile(
            icon = Icons.Rounded.WorkOutline,
            label = stringResource(R.string.profile_career_label),
            value = sister.futureCareer,
            accent = sister.accentColor,
            isDark = isDark,
            modifier = Modifier.weight(1f),
          )
        }

        ProfileFactRow(
          icon = Icons.Rounded.Style,
          label = stringResource(R.string.profile_motif_label),
          value = sister.signatureMotif,
          accent = sister.accentColor,
          isDark = isDark,
        )
        ProfileFactRow(
          icon = Icons.Rounded.StarOutline,
          label = stringResource(R.string.profile_hobbies_label),
          value = sister.hobbies,
          accent = sister.accentColor,
          isDark = isDark,
        )
        ProfileFactRow(
          icon = Icons.Rounded.RecordVoiceOver,
          label = stringResource(R.string.profile_voice_label),
          value = "${sister.speechStyle}\n\n${sister.personalityNote}",
          accent = sister.accentColor,
          isDark = isDark,
        )
      } else {
        Surface(
          color = sister.containerColor(isDark).copy(alpha = 0.42f),
          shape = RoundedCornerShape(20.dp),
          border = BorderStroke(1.dp, sister.accentColor.copy(alpha = 0.24f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = stringResource(R.string.arc_section_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = stringResource(R.string.affinity_label, affinity),
                style = MaterialTheme.typography.labelMedium,
                color = sister.accentColor,
                fontWeight = FontWeight.Bold,
              )
            }

            LinearProgressIndicator(
              progress = { affinity / 100f },
              color = sister.accentColor,
              trackColor = sister.containerColor(isDark),
              strokeCap = StrokeCap.Round,
              modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape),
            )

            Text(
              text = currentArc.promptGuidance,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(CanonArcStage.entries) { stage ->
                val selected = currentArc == stage
                FilterChip(
                  selected = selected,
                  onClick = { onSelectArcStage(stage) },
                  label = { Text(stage.label) },
                  colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = sister.accentColor.copy(alpha = 0.18f),
                    selectedLabelColor = sister.accentColor,
                  ),
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("arc_chip_${stage.name.lowercase()}"),
                )
              }
            }

            OutlinedButton(
              onClick = onResetToCanon,
              shape = CircleShape,
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("reset_canon_arc_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.RestartAlt,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(stringResource(R.string.arc_reset_button))
            }
          }
        }
      }
    }
  }
}

@Composable
private fun VitalPillCard(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.18f)),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
        color = accent,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun ProfileStatTile(
  icon: ImageVector,
  label: String,
  value: String,
  accent: Color,
  isDark: Boolean,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, accent.copy(alpha = if (isDark) 0.22f else 0.16f)),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accent,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Text(
        text = value,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationHistorySheet(
  activeSister: NakanoSister,
  allHistories: Map<SisterId, List<SisterMessage>>,
  bookmarks: List<QuoteBookmark>,
  isDark: Boolean,
  onDismiss: () -> Unit,
  onSelectSisterChat: (SisterId) -> Unit,
  onRequestClearHistory: (SisterId) -> Unit,
  onDeleteBookmark: (String) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedTab by remember { mutableIntStateOf(0) }
  var inspectedSisterId by remember { mutableStateOf<SisterId?>(null) }

  val totalMessageCount = remember(allHistories) {
    allHistories.values.sumOf { it.size }
  }

  val sortedChats = remember(allHistories, activeSister.id) {
    NakanoRoster.all.sortedWith(
      compareByDescending<NakanoSister> { sister ->
        val msgs = allHistories[sister.id].orEmpty()
        if (msgs.isNotEmpty()) 1 else 0
      }.thenByDescending { sister ->
        allHistories[sister.id]?.lastOrNull()?.createdAt?.seconds ?: 0L
      }.thenByDescending { sister ->
        if (sister.id == activeSister.id) 1 else 0
      }.thenBy { sister ->
        sister.orderNumber
      }
    )
  }

  BackHandler(enabled = selectedTab == 0 && inspectedSisterId != null) {
    inspectedSisterId = null
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.history_sheet_title),
          style = MaterialTheme.typography.titleLarge,
        )
        val inspectedSister = inspectedSisterId?.let { NakanoRoster.findById(it) }
        val inspectedMessages = inspectedSister?.let { allHistories[it.id].orEmpty() }.orEmpty()
        if (selectedTab == 0 && inspectedSister != null && inspectedMessages.isNotEmpty()) {
          OutlinedButton(
            onClick = { onRequestClearHistory(inspectedSister.id) },
            shape = CircleShape,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("sheet_clear_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.history_clear_button))
          }
        }
      }

      SecondaryTabRow(
        selectedTabIndex = selectedTab,
        containerColor = Color.Transparent,
        divider = { HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)) },
      ) {
        Tab(
          selected = selectedTab == 0,
          onClick = { selectedTab = 0 },
          text = { Text("${stringResource(R.string.history_tab_dialogue)} ($totalMessageCount)") },
          modifier = Modifier.testTag("tab_dialogue"),
        )
        Tab(
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          text = { Text("${stringResource(R.string.history_tab_bookmarks)} (${bookmarks.size})") },
          modifier = Modifier.testTag("tab_bookmarks"),
        )
      }

      if (selectedTab == 0) {
        val currentInspectedId = inspectedSisterId
        if (currentInspectedId == null) {
          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .height(360.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(sortedChats, key = { it.id.name }) { item ->
              val msgs = allHistories[item.id].orEmpty()
              val lastMsg = msgs.lastOrNull()
              val isCurrent = item.id == activeSister.id
              Surface(
                onClick = { inspectedSisterId = item.id },
                color = if (isCurrent) {
                  item.containerColor(isDark).copy(alpha = if (isDark) 0.56f else 0.72f)
                } else {
                  MaterialTheme.colorScheme.surfaceContainerLow
                },
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(
                  width = if (isCurrent) 1.4.dp else 1.dp,
                  color = item.accentColor.copy(alpha = if (isCurrent) 0.45f else 0.20f),
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .testTag("history_chat_card_${item.id.name.lowercase()}"),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  NakanoAvatar(
                    sister = item,
                    size = 48.dp,
                    isSelected = isCurrent || msgs.isNotEmpty(),
                    showHalo = isCurrent,
                    shape = CircleShape,
                  )

                  Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Surface(
                        color = item.accentColor.copy(alpha = if (isDark) 0.22f else 0.14f),
                        shape = CircleShape,
                      ) {
                        Text(
                          text = item.orderNumber,
                          style = MaterialTheme.typography.labelSmall,
                          color = item.accentColor,
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                      }
                      Text(
                        text = item.fullName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (isCurrent || msgs.isNotEmpty()) FontWeight.Bold else FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                      )
                      if (isCurrent) {
                        Surface(
                          color = item.accentColor,
                          shape = CircleShape,
                        ) {
                          Text(
                            text = stringResource(R.string.history_chat_active_badge),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                          )
                        }
                      }
                      Spacer(modifier = Modifier.weight(1f))
                      Text(
                        text = formatHistoryTimestamp(lastMsg?.createdAt) ?: "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }

                    Text(
                      text = if (lastMsg != null) {
                        val speaker = if (lastMsg.isFromUser) {
                          stringResource(R.string.studio_you_prefix)
                        } else {
                          item.firstName
                        }
                        "$speaker: ${lastMsg.text}"
                      } else {
                        stringResource(R.string.history_chat_preview_empty)
                      },
                      style = MaterialTheme.typography.bodySmall,
                      fontStyle = if (lastMsg == null) FontStyle.Italic else FontStyle.Normal,
                      color = if (lastMsg != null) {
                        MaterialTheme.colorScheme.onSurface
                      } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                      },
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )

                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                      ) {
                        Icon(
                          imageVector = Icons.Rounded.ChatBubbleOutline,
                          contentDescription = null,
                          tint = item.accentColor,
                          modifier = Modifier.size(13.dp),
                        )
                        Text(
                          text = stringResource(R.string.history_chat_count, msgs.size),
                          style = MaterialTheme.typography.labelSmall,
                          color = item.accentColor,
                        )
                      }

                      Surface(
                        onClick = {
                          onSelectSisterChat(item.id)
                          onDismiss()
                        },
                        color = item.accentColor.copy(alpha = if (isDark) 0.18f else 0.12f),
                        shape = CircleShape,
                        modifier = Modifier.testTag("history_quick_open_${item.id.name.lowercase()}"),
                      ) {
                        Row(
                          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                          Text(
                            text = stringResource(R.string.history_open_chat_cta),
                            style = MaterialTheme.typography.labelSmall,
                            color = item.accentColor,
                          )
                          Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = item.accentColor,
                            modifier = Modifier.size(14.dp),
                          )
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        } else {
          val inspectedSister = NakanoRoster.findById(currentInspectedId)
          val threadEntries = allHistories[currentInspectedId].orEmpty()
          val threadListState = rememberLazyListState()

          LaunchedEffect(currentInspectedId, threadEntries.size) {
            if (threadEntries.isNotEmpty()) {
              threadListState.scrollToItem(threadEntries.lastIndex)
            }
          }

          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
              color = inspectedSister.containerColor(isDark).copy(alpha = if (isDark) 0.45f else 0.60f),
              shape = RoundedCornerShape(16.dp),
              border = BorderStroke(1.dp, inspectedSister.accentColor.copy(alpha = 0.28f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(start = 4.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                IconButton(
                  onClick = { inspectedSisterId = null },
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("history_back_to_chats"),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.history_back_cd),
                    tint = inspectedSister.accentColor,
                  )
                }

                NakanoAvatar(
                  sister = inspectedSister,
                  size = 34.dp,
                  isSelected = true,
                  shape = CircleShape,
                )

                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = inspectedSister.fullName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = stringResource(R.string.history_chat_count, threadEntries.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = inspectedSister.accentColor,
                  )
                }

                Button(
                  onClick = {
                    onSelectSisterChat(inspectedSister.id)
                    onDismiss()
                  },
                  colors = ButtonDefaults.buttonColors(
                    containerColor = inspectedSister.accentColor,
                    contentColor = Color.White,
                  ),
                  shape = CircleShape,
                  modifier = Modifier
                    .height(38.dp)
                    .testTag("history_open_live_chat"),
                ) {
                  Text(
                    text = stringResource(R.string.history_open_chat_cta),
                    style = MaterialTheme.typography.labelMedium,
                  )
                }
              }
            }

            if (threadEntries.isEmpty()) {
              Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(290.dp),
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.Center,
                ) {
                  NakanoAvatar(
                    sister = inspectedSister,
                    size = 64.dp,
                    isSelected = true,
                    showHalo = true,
                    shape = CircleShape,
                  )
                  Spacer(modifier = Modifier.height(12.dp))
                  Text(
                    text = stringResource(R.string.history_empty, inspectedSister.firstName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                  )
                  Spacer(modifier = Modifier.height(14.dp))
                  Button(
                    onClick = {
                      onSelectSisterChat(inspectedSister.id)
                      onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                      containerColor = inspectedSister.accentColor,
                      contentColor = Color.White,
                    ),
                    shape = CircleShape,
                    modifier = Modifier.height(48.dp),
                  ) {
                    Text(stringResource(R.string.history_start_chat_cta, inspectedSister.firstName))
                  }
                }
              }
            } else {
              LazyColumn(
                state = threadListState,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(290.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                items(threadEntries, key = { it.id }) { entry ->
                  val timeLabel = formatHistoryTimestamp(entry.createdAt)
                  if (entry.isFromUser) {
                    Column(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalAlignment = Alignment.End,
                      verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                      Surface(
                        color = inspectedSister.accentColor,
                        shape = RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp),
                        modifier = Modifier.widthIn(max = 300.dp),
                      ) {
                        Text(
                          text = entry.text,
                          style = MaterialTheme.typography.bodyMedium,
                          color = Color.White,
                          modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                      }
                      if (timeLabel != null) {
                        Text(
                          text = timeLabel,
                          style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          modifier = Modifier.padding(end = 4.dp),
                        )
                      }
                    }
                  } else {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.Top,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      NakanoAvatar(
                        sister = inspectedSister,
                        size = 28.dp,
                        isSelected = true,
                        shape = CircleShape,
                        modifier = Modifier.padding(top = 2.dp),
                      )
                      Column(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                      ) {
                        Surface(
                          color = inspectedSister.containerColor(isDark).copy(alpha = 0.48f),
                          shape = RoundedCornerShape(4.dp, 18.dp, 18.dp, 18.dp),
                          border = BorderStroke(1.dp, inspectedSister.accentColor.copy(alpha = 0.22f)),
                        ) {
                          Text(
                            text = entry.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                          )
                        }
                        if (timeLabel != null) {
                          Text(
                            text = "${inspectedSister.firstName} • $timeLabel",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp),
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
      } else {
        if (bookmarks.isEmpty()) {
          Text(
            text = stringResource(R.string.bookmarks_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 16.dp),
          )
        } else {
          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .height(360.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(bookmarks, key = { it.id }) { bookmark ->
              val quotedSister = NakanoRoster.findById(bookmark.resolvedSisterId)
              Surface(
                color = quotedSister.containerColor(isDark).copy(alpha = 0.44f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, quotedSister.accentColor.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                  verticalAlignment = Alignment.Top,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Bookmark,
                        contentDescription = null,
                        tint = quotedSister.accentColor,
                        modifier = Modifier.size(14.dp),
                      )
                      Text(
                        text = "${quotedSister.firstName} • ${bookmark.resolvedScene.shortLabel} • ${bookmark.resolvedArcStage.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = quotedSister.accentColor,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                    Text(
                      text = bookmark.quoteText,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                  }
                  IconButton(
                    onClick = { onDeleteBookmark(bookmark.id) },
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .testTag("delete_bookmark_${bookmark.id}"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.DeleteOutline,
                      contentDescription = stringResource(R.string.studio_unbookmark_cd),
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
}

private fun formatHistoryTimestamp(timestamp: Timestamp?): String? {
  val date = timestamp?.toDate() ?: return null
  val now = Calendar.getInstance()
  val msgCal = Calendar.getInstance().apply { time = date }
  val sameDay = now.get(Calendar.YEAR) == msgCal.get(Calendar.YEAR) &&
    now.get(Calendar.DAY_OF_YEAR) == msgCal.get(Calendar.DAY_OF_YEAR)
  val pattern = if (sameDay) "h:mm a" else "MMM d, h:mm a"
  return SimpleDateFormat(pattern, Locale.getDefault()).format(date)
}

@Composable
private fun ProfileFactRow(
  icon: ImageVector,
  label: String,
  value: String,
  accent: Color,
  isDark: Boolean,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, accent.copy(alpha = if (isDark) 0.22f else 0.16f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = accent,
        modifier = Modifier.padding(top = 2.dp),
      )
      Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = value,
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.Medium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    }
  }
}
