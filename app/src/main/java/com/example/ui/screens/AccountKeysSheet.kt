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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ApiKeyProfile
import com.example.model.GeminiModels
import com.example.model.NakanoSister
import com.example.model.SubscriptionTier
import com.example.ui.viewmodel.AccountCloudState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountKeysSheet(
  sister: NakanoSister,
  isDark: Boolean,
  userEmail: String?,
  userDisplayName: String?,
  accountState: AccountCloudState,
  mutationBusy: Boolean,
  mutationError: String?,
  onDismiss: () -> Unit,
  onSaveProfile: (existingProfileId: String?, label: String, apiKey: String, modelId: String) -> Unit,
  onSwitchProfile: (profileId: String) -> Unit,
  onDeleteProfile: (profileId: String) -> Unit,
  onSelectModel: (modelId: String) -> Unit,
  onOpenPayPage: (SubscriptionTier) -> Unit,
  onOpenTryModels: (String?) -> Unit,
  onDismissError: () -> Unit,
  onSignOut: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var editingProfileId by remember { mutableStateOf<String?>(null) }
  var labelDraft by remember { mutableStateOf("") }
  var keyDraft by remember { mutableStateOf("") }
  var showKeyText by remember { mutableStateOf(false) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 22.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = stringResource(R.string.key_sheet_title),
        style = MaterialTheme.typography.titleLarge,
      )
      Text(
        text = stringResource(R.string.key_sheet_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      // Signed-in Google account card
      Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.AccountCircle,
            contentDescription = null,
            tint = sister.accentColor,
            modifier = Modifier.size(30.dp),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.key_signed_in_label),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = userDisplayName?.takeIf { it.isNotBlank() } ?: userEmail.orEmpty(),
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (!userEmail.isNullOrBlank() && !userDisplayName.isNullOrBlank()) {
              Text(
                text = userEmail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          OutlinedButton(
            onClick = {
              onDismiss()
              onSignOut()
            },
            shape = CircleShape,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("sign_out_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.Logout,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.key_sign_out_button))
          }
        }
      }

      // Monetization Tier & Upgrade Status Card
      com.example.ui.components.SubscriptionManager(
        userEmail = userEmail,
        entitledTier = accountState.entitledTier,
        trialTurnsRemaining = accountState.trialTurnsRemaining,
        sister = sister,
        isDark = isDark,
        onOpenPayPage = { targetTier ->
          onDismiss()
          onOpenPayPage(targetTier)
        },
        onOpenTryModels = {
          onDismiss()
          onOpenTryModels(null)
        },
      )

      val activeError = mutationError ?: accountState.syncError
      if (!activeError.isNullOrBlank()) {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("account_error_banner"),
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
              text = activeError,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.weight(1f),
            )
            if (mutationError != null) {
              TextButton(onClick = onDismissError) {
                Text(stringResource(R.string.studio_dismiss))
              }
            }
          }
        }
      }

      // Saved API Key Profiles list
      Text(
        text = stringResource(R.string.key_profiles_section_title),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )

      if (accountState.profiles.isEmpty()) {
        Surface(
          color = sister.containerColor(isDark).copy(alpha = 0.35f),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, sister.accentColor.copy(alpha = 0.18f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Key,
              contentDescription = null,
              tint = sister.accentColor,
            )
            Text(
              text = stringResource(R.string.key_profiles_empty),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          accountState.profiles.forEach { profile ->
            val isActive = accountState.activeProfile?.id == profile.id
            SavedKeyProfileRow(
              profile = profile,
              isActive = isActive,
              isDark = isDark,
              sister = sister,
              enabled = !mutationBusy,
              onSelect = { onSwitchProfile(profile.id) },
              onEdit = {
                editingProfileId = profile.id
                labelDraft = profile.label
                keyDraft = profile.apiKey
              },
              onDelete = {
                if (editingProfileId == profile.id) {
                  editingProfileId = null
                  labelDraft = ""
                  keyDraft = ""
                }
                onDeleteProfile(profile.id)
              },
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

      // Add or edit a named profile
      Text(
        text = if (editingProfileId == null) {
          stringResource(R.string.key_add_section_title)
        } else {
          stringResource(R.string.key_edit_section_title)
        },
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )

      OutlinedTextField(
        value = labelDraft,
        onValueChange = { if (it.length <= 60) labelDraft = it },
        label = { Text(stringResource(R.string.key_profile_name_label)) },
        placeholder = { Text(stringResource(R.string.key_profile_name_placeholder)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
          capitalization = KeyboardCapitalization.Words,
          imeAction = ImeAction.Next,
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("profile_name_input"),
      )

      OutlinedTextField(
        value = keyDraft,
        onValueChange = { if (it.length <= 256) keyDraft = it },
        label = { Text(stringResource(R.string.key_input_label)) },
        placeholder = { Text(stringResource(R.string.key_input_placeholder)) },
        singleLine = true,
        visualTransformation = if (showKeyText) {
          VisualTransformation.None
        } else {
          PasswordVisualTransformation()
        },
        keyboardOptions = KeyboardOptions(
          keyboardType = KeyboardType.Password,
          imeAction = ImeAction.Done,
        ),
        trailingIcon = {
          IconButton(
            onClick = { showKeyText = !showKeyText },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("toggle_key_visibility"),
          ) {
            Icon(
              imageVector = if (showKeyText) {
                Icons.Outlined.VisibilityOff
              } else {
                Icons.Outlined.Visibility
              },
              contentDescription = stringResource(R.string.key_toggle_visibility_cd),
            )
          }
        },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("api_key_input"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (editingProfileId != null) {
          OutlinedButton(
            onClick = {
              editingProfileId = null
              labelDraft = ""
              keyDraft = ""
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("cancel_edit_profile_button"),
          ) {
            Text(stringResource(R.string.key_cancel_edit_button))
          }
        }
        Button(
          onClick = {
            val targetId = editingProfileId
            onSaveProfile(
              targetId,
              labelDraft,
              keyDraft,
              accountState.selectedModelId,
            )
            editingProfileId = null
            labelDraft = ""
            keyDraft = ""
          },
          enabled = !mutationBusy &&
            labelDraft.isNotBlank() &&
            keyDraft.trim().length >= 10,
          colors = ButtonDefaults.buttonColors(
            containerColor = sister.accentColor,
            contentColor = Color.White,
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("save_api_key_button"),
        ) {
          Text(
            text = if (editingProfileId == null) {
              stringResource(R.string.key_save_button)
            } else {
              stringResource(R.string.key_update_button)
            }
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

      // Synced Gemini model selector (enforces entitlement gates)
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = stringResource(R.string.key_model_label),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(GeminiModels.available) { (id, label) ->
            val unlocked = accountState.entitledTier.unlocksModel(id)
            val selected = unlocked && accountState.selectedModelId == id
            FilterChip(
              selected = selected,
              enabled = !mutationBusy,
              onClick = {
                if (unlocked) {
                  onSelectModel(id)
                } else {
                  val requiredTier = GeminiModels.requiredTierFor(id)
                  onDismiss()
                  onOpenPayPage(requiredTier)
                }
              },
              leadingIcon = if (!unlocked) {
                {
                  Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Locked",
                    modifier = Modifier.size(15.dp),
                  )
                }
              } else null,
              label = { Text(label) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = sister.accentColor.copy(alpha = 0.16f),
                selectedLabelColor = sister.accentColor,
              ),
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("model_chip_$id"),
            )
          }
        }
        if (accountState.entitledTier != SubscriptionTier.VIP) {
          Text(
            text = stringResource(R.string.pay_locked_note),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Text(
        text = stringResource(R.string.key_helper_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun SavedKeyProfileRow(
  profile: ApiKeyProfile,
  isActive: Boolean,
  isDark: Boolean,
  sister: NakanoSister,
  enabled: Boolean,
  onSelect: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  Surface(
    onClick = { if (enabled && !isActive) onSelect() },
    enabled = enabled,
    color = if (isActive) {
      sister.containerColor(isDark).copy(alpha = 0.5f)
    } else {
      MaterialTheme.colorScheme.surfaceContainerLow
    },
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(
      width = if (isActive) 1.5.dp else 1.dp,
      color = if (isActive) {
        sister.accentColor
      } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
      },
    ),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("key_profile_card_${profile.id}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = profile.label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (isActive) {
            Surface(
              color = sister.accentColor,
              shape = CircleShape,
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(12.dp),
                )
                Text(
                  text = stringResource(R.string.key_active_badge),
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }
        Text(
          text = profile.maskedKeyPreview,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (!isActive) {
        TextButton(
          onClick = onSelect,
          enabled = enabled,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("use_profile_${profile.id}"),
        ) {
          Text(
            text = stringResource(R.string.key_use_action),
            color = sister.accentColor,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      IconButton(
        onClick = onEdit,
        enabled = enabled,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("edit_profile_${profile.id}"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Edit,
          contentDescription = stringResource(R.string.key_edit_cd),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      IconButton(
        onClick = onDelete,
        enabled = enabled,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("delete_profile_${profile.id}"),
      ) {
        Icon(
          imageVector = Icons.Rounded.DeleteOutline,
          contentDescription = stringResource(R.string.key_delete_cd),
          tint = MaterialTheme.colorScheme.error,
        )
      }
    }
  }
}
