package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Style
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CanonArcStage
import com.example.model.NakanoRoster
import com.example.model.NakanoSister
import com.example.model.QuoteBookmark
import com.example.model.SisterMessage
import com.example.model.SisterProgressState
import com.example.ui.components.NakanoAvatar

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

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp)
        .padding(bottom = 28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      NakanoAvatar(
        sister = sister,
        size = 98.dp,
        isSelected = true,
        shape = RoundedCornerShape(24.dp),
      )

      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = sister.fullName,
          style = MaterialTheme.typography.headlineSmall,
        )
        Text(
          text = "${sister.japaneseName} • ${sister.archetype}",
          style = MaterialTheme.typography.bodyMedium,
          color = sister.accentColor,
          fontWeight = FontWeight.SemiBold,
        )
      }

      Text(
        text = sister.tagline,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      // Canon Arc & Trust control card
      Surface(
        color = sister.containerColor(isDark).copy(alpha = 0.42f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, sister.accentColor.copy(alpha = 0.22f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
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

      ProfileFactRow(
        icon = Icons.Rounded.Style,
        label = stringResource(R.string.profile_motif_label),
        value = sister.signatureMotif,
        accent = sister.accentColor,
        container = sister.containerColor(isDark),
      )
      ProfileFactRow(
        icon = Icons.Rounded.Restaurant,
        label = stringResource(R.string.profile_food_label),
        value = sister.favoriteFood,
        accent = sister.accentColor,
        container = sister.containerColor(isDark),
      )
      ProfileFactRow(
        icon = Icons.Rounded.MenuBook,
        label = stringResource(R.string.profile_study_label),
        value = sister.studySpecialty,
        accent = sister.accentColor,
        container = sister.containerColor(isDark),
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationHistorySheet(
  sister: NakanoSister,
  history: List<SisterMessage>,
  bookmarks: List<QuoteBookmark>,
  isDark: Boolean,
  onDismiss: () -> Unit,
  onRequestClearHistory: () -> Unit,
  onDeleteBookmark: (String) -> Unit,
) {
  val entries = remember(history) { history.reversed() }
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedTab by remember { mutableIntStateOf(0) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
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
        if (selectedTab == 0 && entries.isNotEmpty()) {
          OutlinedButton(
            onClick = onRequestClearHistory,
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
          text = { Text("${stringResource(R.string.history_tab_dialogue)} (${entries.size})") },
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
        if (entries.isEmpty()) {
          Text(
            text = stringResource(R.string.history_empty, sister.firstName),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 16.dp),
          )
        } else {
          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .height(340.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(entries, key = { it.id }) { entry ->
              Surface(
                color = if (entry.isFromUser) {
                  MaterialTheme.colorScheme.surfaceContainerLow
                } else {
                  sister.containerColor(isDark).copy(alpha = 0.45f)
                },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, sister.containerColor(isDark)),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.padding(14.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Text(
                    text = if (entry.isFromUser) {
                      stringResource(R.string.studio_you_prefix)
                    } else {
                      sister.firstName
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (entry.isFromUser) {
                      MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                      sister.accentColor
                    },
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = entry.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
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
              .height(340.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(bookmarks, key = { it.id }) { bookmark ->
              val quotedSister = NakanoRoster.findById(bookmark.resolvedSisterId)
              Surface(
                color = quotedSister.containerColor(isDark).copy(alpha = 0.42f),
                shape = RoundedCornerShape(14.dp),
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

@Composable
private fun ProfileFactRow(
  icon: ImageVector,
  label: String,
  value: String,
  accent: Color,
  container: Color,
) {
  Surface(
    color = container.copy(alpha = 0.65f),
    shape = RoundedCornerShape(14.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = accent,
      )
      Column {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = value,
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.Medium,
        )
      }
    }
  }
}
