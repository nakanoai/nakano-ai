package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GeminiModels
import com.example.model.NakanoRoster
import com.example.model.SisterId
import com.example.model.SubscriptionTier
import com.example.ui.components.NakanoAvatar
import com.example.ui.viewmodel.TryModelPlaygroundState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TryModelSheet(
  playgroundState: TryModelPlaygroundState,
  entitledTier: SubscriptionTier,
  trialTurnsRemaining: Int,
  isDark: Boolean,
  onSelectSister: (SisterId) -> Unit,
  onSelectModel: (String) -> Unit,
  onPromptChanged: (String) -> Unit,
  onSendTestPrompt: (String?) -> Unit,
  onClearError: () -> Unit,
  onOpenPayPage: (SubscriptionTier) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val selectedSister = NakanoRoster.findById(playgroundState.selectedSisterId)
  val targetModel = playgroundState.targetModelId
  val modelUnlocked = entitledTier.unlocksModel(targetModel)
  val turnsExhausted = !modelUnlocked && trialTurnsRemaining <= 0

  BackHandler(onBack = onDismiss)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp)
        .testTag("try_model_sheet"),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Rounded.Science,
            contentDescription = null,
            tint = selectedSister.accentColor,
          )
          Text(
            text = stringResource(R.string.try_sheet_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
        }

        Surface(
          color = if (modelUnlocked) {
            Color(0xFF1CA35A).copy(alpha = 0.16f)
          } else if (trialTurnsRemaining > 0) {
            selectedSister.accentColor.copy(alpha = 0.16f)
          } else {
            MaterialTheme.colorScheme.errorContainer
          },
          shape = CircleShape,
        ) {
          Text(
            text = if (modelUnlocked) {
              "Unlimited (${entitledTier.badgeLabel})"
            } else {
              stringResource(R.string.try_turns_badge, trialTurnsRemaining)
            },
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (modelUnlocked) {
              Color(0xFF1CA35A)
            } else if (trialTurnsRemaining > 0) {
              selectedSister.accentColor
            } else {
              MaterialTheme.colorScheme.onErrorContainer
            },
            modifier = Modifier
              .padding(horizontal = 10.dp, vertical = 5.dp)
              .testTag("try_turns_badge"),
          )
        }
      }

      Text(
        text = stringResource(R.string.try_sheet_subtitle),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      // Pick a Sister
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(NakanoRoster.all) { item ->
          val active = item.id == selectedSister.id
          FilterChip(
            selected = active,
            onClick = { onSelectSister(item.id) },
            leadingIcon = {
              NakanoAvatar(sister = item, size = 22.dp, isSelected = active)
            },
            label = { Text(item.firstName) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = item.accentColor.copy(alpha = 0.16f),
              selectedLabelColor = item.accentColor,
            ),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("try_sister_chip_${item.id.name.lowercase()}"),
          )
        }
      }

      // Pick Pro or VIP Model
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Select Model to Preview",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          GeminiModels.playgroundModels.forEach { (id, label) ->
            val selected = targetModel == id
            FilterChip(
              selected = selected,
              onClick = { onSelectModel(id) },
              label = { Text(label, maxLines = 1) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = selectedSister.accentColor.copy(alpha = 0.16f),
                selectedLabelColor = selectedSister.accentColor,
              ),
              modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("try_model_chip_$id"),
            )
          }
        }
      }

      // Showcase Prompts
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        selectedSister.starterPrompts.forEach { starter ->
          AssistChip(
            onClick = { onSendTestPrompt(starter) },
            enabled = !playgroundState.isStreaming && !turnsExhausted,
            label = { Text(starter) },
            modifier = Modifier.minimumInteractiveComponentSize(),
          )
        }
      }

      if (turnsExhausted) {
        Surface(
          color = selectedSister.containerColor(isDark).copy(alpha = 0.6f),
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, selectedSister.accentColor.copy(alpha = 0.5f)),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("try_exhausted_card"),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = selectedSister.accentColor,
              )
              Text(
                text = stringResource(R.string.try_turns_exhausted_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
            }
            Text(
              text = stringResource(R.string.try_turns_exhausted_body),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
              onClick = {
                val targetTier = GeminiModels.requiredTierFor(targetModel)
                onDismiss()
                onOpenPayPage(targetTier)
              },
              colors = ButtonDefaults.buttonColors(
                containerColor = selectedSister.accentColor,
                contentColor = Color.White,
              ),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("try_exhausted_upgrade_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(stringResource(R.string.try_open_pay_button))
            }
          }
        }
      } else {
        OutlinedTextField(
          value = playgroundState.promptInput,
          onValueChange = onPromptChanged,
          placeholder = {
            Text(stringResource(R.string.try_prompt_placeholder, selectedSister.firstName, targetModel))
          },
          maxLines = 3,
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("try_prompt_input"),
        )

        Button(
          onClick = { onSendTestPrompt(null) },
          enabled = !playgroundState.isStreaming && playgroundState.promptInput.isNotBlank(),
          colors = ButtonDefaults.buttonColors(
            containerColor = selectedSister.accentColor,
            contentColor = Color.White,
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("try_send_button"),
        ) {
          if (playgroundState.isStreaming) {
            CircularProgressIndicator(
              color = Color.White,
              strokeWidth = 2.dp,
              modifier = Modifier.size(18.dp),
            )
          } else {
            Icon(
              imageVector = Icons.Rounded.Send,
              contentDescription = null,
              modifier = Modifier.size(17.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.try_send_button))
          }
        }
      }

      if (!playgroundState.errorMessage.isNullOrBlank()) {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.ErrorOutline,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onErrorContainer,
            )
            Text(
              text = playgroundState.errorMessage,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onClearError) {
              Text(stringResource(R.string.studio_dismiss))
            }
          }
        }
      }

      if (playgroundState.activePrompt.isNotBlank() || playgroundState.responseText.isNotBlank()) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, selectedSister.accentColor.copy(alpha = 0.35f)),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("try_response_card"),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "${selectedSister.firstName} • ${targetModel}",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = selectedSister.accentColor,
            )
            if (playgroundState.activePrompt.isNotBlank()) {
              Text(
                text = "You: ${playgroundState.activePrompt}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Text(
              text = playgroundState.responseText.ifBlank { "Generating preview reply…" },
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }
    }
  }
}
