package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.NakanoSister
import com.example.model.SeasonEdition
import com.example.model.SisterId

@Composable
fun SisterDrawerSheet(
  sisters: List<NakanoSister>,
  selectedSister: NakanoSister,
  messageCounts: Map<SisterId, Int> = emptyMap(),
  resolvedSeason: SeasonEdition,
  seasonIcon: ImageVector,
  seasonAccent: Color,
  isDemoMode: Boolean,
  isDark: Boolean,
  trialTurnsRemaining: Int = 3,
  onSelectSister: (SisterId) -> Unit,
  onOpenHistory: () -> Unit,
  onOpenTryModels: () -> Unit,
  onOpenPayPage: () -> Unit,
  onOpenSeason: () -> Unit,
  onOpenAccount: () -> Unit,
) {
  ModalDrawerSheet(
    drawerContainerColor = MaterialTheme.colorScheme.surface,
    modifier = Modifier.widthIn(max = 336.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxHeight()
        .verticalScroll(rememberScrollState())
        .padding(bottom = 22.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Sleek Penthouse Hero Header
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(132.dp)
          .padding(horizontal = 14.dp, vertical = 10.dp)
          .clip(RoundedCornerShape(22.dp)),
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_nakano_hero_1796143410792),
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(
                  Color.Black.copy(alpha = 0.15f),
                  Color.Black.copy(alpha = 0.78f),
                ),
              ),
            ),
        )
        Column(
          modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = stringResource(R.string.sister_drawer_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
          Text(
            text = stringResource(R.string.sister_drawer_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.82f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Column(
        modifier = Modifier.padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        sisters.forEach { sister ->
          val isSelected = sister.id == selectedSister.id
          Surface(
            onClick = { onSelectSister(sister.id) },
            color = if (isSelected) {
              sister.containerColor(isDark).copy(alpha = if (isDark) 0.72f else 0.85f)
            } else {
              MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.75f)
            },
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(
              width = if (isSelected) 1.5.dp else 1.dp,
              color = if (isSelected) {
                sister.accentColor
              } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
              },
            ),
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("drawer_sister_${sister.id.name.lowercase()}"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              NakanoAvatar(
                sister = sister,
                size = 48.dp,
                isSelected = isSelected,
                showHalo = isSelected,
              )
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Surface(
                    color = sister.accentColor.copy(alpha = if (isDark) 0.24f else 0.14f),
                    shape = CircleShape,
                  ) {
                    Text(
                      text = sister.orderNumber,
                      style = MaterialTheme.typography.labelSmall,
                      color = sister.accentColor,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                    )
                  }
                  Text(
                    text = sister.fullName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isSelected) sister.accentColor else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Text(
                  text = "${sister.japaneseName} • ${sister.studySpecialty}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              val msgCount = messageCounts[sister.id] ?: 0
              if (msgCount > 0) {
                Surface(
                  color = sister.accentColor.copy(alpha = if (isDark) 0.22f else 0.12f),
                  shape = CircleShape,
                ) {
                  Text(
                    text = msgCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = sister.accentColor,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                  )
                }
              }
              if (isSelected) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = stringResource(R.string.sister_drawer_active_badge),
                  tint = sister.accentColor,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(4.dp))

        HorizontalDivider(
          thickness = 1.dp,
          color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
        )

        DrawerActionRow(
          icon = Icons.Rounded.History,
          label = stringResource(R.string.history_sheet_title),
          tint = selectedSister.accentColor,
          isDark = isDark,
          testTag = "drawer_history_action",
          onClick = onOpenHistory,
        )

        DrawerActionRow(
          icon = Icons.Rounded.Science,
          label = stringResource(R.string.drawer_try_model_action, trialTurnsRemaining),
          tint = selectedSister.accentColor,
          isDark = isDark,
          testTag = "drawer_try_model_action",
          onClick = onOpenTryModels,
        )

        DrawerActionRow(
          icon = Icons.Rounded.WorkspacePremium,
          label = stringResource(R.string.drawer_pay_action),
          tint = Color(0xFFD97706),
          isDark = isDark,
          testTag = "drawer_pay_action",
          onClick = onOpenPayPage,
        )

        DrawerActionRow(
          icon = seasonIcon,
          label = stringResource(R.string.sister_drawer_season_action, resolvedSeason.label),
          tint = seasonAccent,
          isDark = isDark,
          testTag = "drawer_season_action",
          onClick = onOpenSeason,
        )

        DrawerActionRow(
          icon = if (isDemoMode) Icons.Rounded.AutoAwesome else Icons.Rounded.Key,
          label = if (isDemoMode) {
            stringResource(R.string.sister_drawer_demo_action)
          } else {
            stringResource(R.string.sister_drawer_account_action)
          },
          tint = selectedSister.accentColor,
          isDark = isDark,
          testTag = "drawer_account_action",
          onClick = onOpenAccount,
        )
      }
    }
  }
}

@Composable
private fun DrawerActionRow(
  icon: ImageVector,
  label: String,
  tint: Color,
  isDark: Boolean,
  testTag: String,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    color = tint.copy(alpha = if (isDark) 0.14f else 0.08f),
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, tint.copy(alpha = 0.28f)),
    modifier = Modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize()
      .testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = tint,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun ActiveSisterDrawerTrigger(
  sister: NakanoSister,
  isDark: Boolean,
  showName: Boolean = false,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = CircleShape,
    color = sister.containerColor(isDark).copy(alpha = if (isDark) 0.7f else 0.85f),
    border = BorderStroke(1.dp, sister.accentColor.copy(alpha = 0.45f)),
    modifier = modifier
      .minimumInteractiveComponentSize()
      .testTag("open_sister_drawer_button"),
  ) {
    Row(
      modifier = Modifier.padding(
        start = 10.dp,
        end = if (showName) 12.dp else 10.dp,
        top = 5.dp,
        bottom = 5.dp,
      ),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Menu,
        contentDescription = stringResource(R.string.sister_drawer_open_cd),
        tint = sister.accentColor,
        modifier = Modifier.size(17.dp),
      )
      NakanoAvatar(
        sister = sister,
        size = 26.dp,
        isSelected = true,
      )
      if (showName) {
        Text(
          text = "${sister.orderNumber} • ${sister.firstName}",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          color = sister.accentColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Icon(
          imageVector = Icons.Rounded.KeyboardArrowDown,
          contentDescription = null,
          tint = sister.accentColor,
          modifier = Modifier.size(16.dp),
        )
      }
    }
  }
}
