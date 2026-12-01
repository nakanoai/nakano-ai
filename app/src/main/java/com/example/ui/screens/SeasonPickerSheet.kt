package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.SeasonEdition
import com.example.model.SeasonPreference
import com.example.ui.theme.SeasonAutumnAccent
import com.example.ui.theme.SeasonChristmasAccent
import com.example.ui.theme.SeasonSpringAccent
import com.example.ui.theme.SeasonSummerAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeasonPickerSheet(
  currentPreference: SeasonPreference,
  resolvedSeason: SeasonEdition,
  sisterAccent: Color,
  isDark: Boolean,
  onSelectPreference: (SeasonPreference) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val detectedEdition = SeasonEdition.detectCurrent()

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = stringResource(R.string.season_sheet_title),
        style = MaterialTheme.typography.titleLarge,
      )
      Text(
        text = stringResource(R.string.season_sheet_subtitle),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      SeasonPreference.entries.forEach { pref ->
        val isSelected = pref == currentPreference
        val accent = when (pref) {
          SeasonPreference.AUTO -> sisterAccent
          SeasonPreference.SPRING -> SeasonSpringAccent
          SeasonPreference.SUMMER -> SeasonSummerAccent
          SeasonPreference.AUTUMN -> SeasonAutumnAccent
          SeasonPreference.CHRISTMAS -> SeasonChristmasAccent
        }
        val icon = when (pref) {
          SeasonPreference.AUTO -> Icons.Rounded.AutoAwesome
          SeasonPreference.SPRING -> Icons.Rounded.LocalFlorist
          SeasonPreference.SUMMER -> Icons.Rounded.WbSunny
          SeasonPreference.AUTUMN -> Icons.Rounded.Eco
          SeasonPreference.CHRISTMAS -> Icons.Rounded.AcUnit
        }
        val title = when (pref) {
          SeasonPreference.AUTO -> stringResource(R.string.season_pref_auto)
          SeasonPreference.SPRING -> stringResource(R.string.season_spring)
          SeasonPreference.SUMMER -> stringResource(R.string.season_summer)
          SeasonPreference.AUTUMN -> stringResource(R.string.season_autumn)
          SeasonPreference.CHRISTMAS -> stringResource(R.string.season_christmas)
        }
        val description = when (pref) {
          SeasonPreference.AUTO -> stringResource(R.string.season_pref_auto_desc, detectedEdition.label)
          SeasonPreference.SPRING -> stringResource(R.string.season_spring_desc)
          SeasonPreference.SUMMER -> stringResource(R.string.season_summer_desc)
          SeasonPreference.AUTUMN -> stringResource(R.string.season_autumn_desc)
          SeasonPreference.CHRISTMAS -> stringResource(R.string.season_christmas_desc)
        }

        Surface(
          onClick = {
            onSelectPreference(pref)
            onDismiss()
          },
          color = if (isSelected) {
            accent.copy(alpha = if (isDark) 0.18f else 0.11f)
          } else {
            MaterialTheme.colorScheme.surfaceContainerLow
          },
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
          ),
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("season_option_${pref.name.lowercase()}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = icon,
              contentDescription = null,
              tint = accent,
              modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isSelected) accent else MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            if (isSelected) {
              Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }
    }
  }
}

fun seasonIconFor(edition: SeasonEdition): ImageVector {
  return when (edition) {
    SeasonEdition.SPRING -> Icons.Rounded.LocalFlorist
    SeasonEdition.SUMMER -> Icons.Rounded.WbSunny
    SeasonEdition.AUTUMN -> Icons.Rounded.Eco
    SeasonEdition.CHRISTMAS -> Icons.Rounded.AcUnit
  }
}

fun seasonAccentFor(edition: SeasonEdition): Color {
  return when (edition) {
    SeasonEdition.SPRING -> SeasonSpringAccent
    SeasonEdition.SUMMER -> SeasonSummerAccent
    SeasonEdition.AUTUMN -> SeasonAutumnAccent
    SeasonEdition.CHRISTMAS -> SeasonChristmasAccent
  }
}
