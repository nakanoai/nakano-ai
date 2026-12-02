package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CanonScene
import com.example.model.NakanoSister
import com.example.model.SeasonEdition
import com.example.model.SeasonalTopicPack
import com.example.model.SisterProgressState
import com.example.ui.screens.seasonAccentFor
import com.example.ui.screens.seasonIconFor
import com.example.ui.viewmodel.ResponseStreamState
import com.example.ui.viewmodel.WelcomeStreamState

/**
 * Single-row floating header bar with the Drawer-Only sister switcher pill on the left.
 */
@Composable
fun SleekStudioHeader(
  selectedSister: NakanoSister,
  isDemoMode: Boolean,
  hasApiKey: Boolean,
  activeProfileLabel: String?,
  resolvedSeason: SeasonEdition,
  isDark: Boolean,
  isTypingFocused: Boolean,
  onOpenSisterDrawer: () -> Unit,
  onOpenSeason: () -> Unit,
  onOpenApiKey: () -> Unit,
  onOpenHistory: () -> Unit,
  onOpenProfile: () -> Unit,
) {
  val seasonAccent = seasonAccentFor(resolvedSeason)

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 8.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    ActiveSisterDrawerTrigger(
      sister = selectedSister,
      isDark = isDark,
      showName = true,
      onClick = onOpenSisterDrawer,
    )

    Row(
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        onClick = onOpenSeason,
        shape = CircleShape,
        color = seasonAccent.copy(alpha = if (isDark) 0.16f else 0.10f),
        border = BorderStroke(1.dp, seasonAccent.copy(alpha = 0.30f)),
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("season_button"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Icon(
            imageVector = seasonIconFor(resolvedSeason),
            contentDescription = stringResource(R.string.season_button_cd),
            tint = seasonAccent,
            modifier = Modifier.size(15.dp),
          )
          AnimatedVisibility(visible = !isTypingFocused) {
            Text(
              text = resolvedSeason.label,
              style = MaterialTheme.typography.labelSmall,
              color = seasonAccent,
              maxLines = 1,
            )
          }
        }
      }

      if (isDemoMode) {
        Surface(
          onClick = onOpenApiKey,
          shape = CircleShape,
          color = selectedSister.accentColor.copy(alpha = if (isDark) 0.16f else 0.10f),
          border = BorderStroke(1.dp, selectedSister.accentColor.copy(alpha = 0.32f)),
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("demo_badge_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.AutoAwesome,
              contentDescription = stringResource(R.string.studio_demo_badge_cd),
              tint = selectedSister.accentColor,
              modifier = Modifier.size(15.dp),
            )
            AnimatedVisibility(visible = !isTypingFocused) {
              Text(
                text = "Demo",
                style = MaterialTheme.typography.labelSmall,
                color = selectedSister.accentColor,
                maxLines = 1,
              )
            }
          }
        }
      } else {
        Surface(
          onClick = onOpenApiKey,
          shape = CircleShape,
          color = if (hasApiKey) {
            selectedSister.accentColor.copy(alpha = if (isDark) 0.16f else 0.10f)
          } else {
            MaterialTheme.colorScheme.surfaceContainerLow
          },
          border = BorderStroke(
            1.dp,
            if (hasApiKey) selectedSister.accentColor.copy(alpha = 0.32f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
          ),
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("api_key_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Key,
              contentDescription = stringResource(R.string.studio_api_key_cd),
              tint = if (hasApiKey) selectedSister.accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(15.dp),
            )
            if (!activeProfileLabel.isNullOrBlank() && !isTypingFocused) {
              Text(
                text = activeProfileLabel,
                style = MaterialTheme.typography.labelSmall,
                color = selectedSister.accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 72.dp),
              )
            }
          }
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
          modifier = Modifier.size(21.dp),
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
          modifier = Modifier.size(21.dp),
        )
      }
    }
  }
}

/**
 * Floating pill notification shown on sister switch with rotating micro-lore and tap-to-open-dossier.
 */
@Composable
fun FloatingLorePill(
  sister: NakanoSister,
  factText: String,
  isDark: Boolean,
  onTapDossier: () -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onTapDossier,
    shape = RoundedCornerShape(28.dp),
    color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.94f else 0.97f),
    border = BorderStroke(1.2.dp, sister.accentColor.copy(alpha = 0.45f)),
    tonalElevation = 8.dp,
    shadowElevation = 8.dp,
    modifier = modifier
      .widthIn(max = 540.dp)
      .fillMaxWidth()
      .padding(horizontal = 16.dp)
      .minimumInteractiveComponentSize()
      .testTag("lore_notification_pill"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      NakanoAvatar(
        sister = sister,
        size = 34.dp,
        isSelected = true,
        showHalo = true,
        shape = CircleShape,
      )

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(1.dp),
      ) {
        Text(
          text = stringResource(R.string.lore_pill_header, sister.orderNumber, sister.firstName),
          style = MaterialTheme.typography.labelSmall,
          color = sister.accentColor,
          maxLines = 1,
        )
        Text(
          text = factText,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Surface(
        color = sister.containerColor(isDark).copy(alpha = if (isDark) 0.72f else 0.85f),
        shape = CircleShape,
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = stringResource(R.string.lore_pill_dossier_cta),
            style = MaterialTheme.typography.labelSmall,
            color = sister.accentColor,
          )
          Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = sister.accentColor,
            modifier = Modifier.size(14.dp),
          )
        }
      }

      IconButton(
        onClick = onDismiss,
        modifier = Modifier
          .size(32.dp)
          .testTag("dismiss_lore_pill_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Close,
          contentDescription = stringResource(R.string.studio_dismiss),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(16.dp),
        )
      }
    }
  }
}

/**
 * Editorial Spotlight Banner with Japanese watermark, deep lore chips, swipe cue, and scene selector.
 */
@Composable
fun EditorialSisterSpotlight(
  sister: NakanoSister,
  sisterState: SisterProgressState,
  resolvedSeason: SeasonEdition,
  isDark: Boolean,
  isTypingFocused: Boolean,
  onSelectScene: (CanonScene) -> Unit,
  onOpenProfile: () -> Unit,
) {
  val orderedScenes = remember(resolvedSeason) { CanonScene.orderedFor(resolvedSeason) }
  val avatarSize by animateDpAsState(
    targetValue = if (isTypingFocused) 40.dp else 72.dp,
    animationSpec = tween(200),
    label = "spotlight_avatar_size",
  )

  val loreTags = remember(sister.id) {
    listOf(
      "${sister.heightCm} • ${sister.birthday}",
      sister.studySpecialty,
      sister.favoriteFood,
      sister.futureCareer.substringBefore("(").trim(),
    )
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(24.dp))
        .background(
          Brush.horizontalGradient(
            colors = listOf(
              sister.containerColor(isDark).copy(alpha = if (isDark) 0.58f else 0.78f),
              sister.containerColor(isDark).copy(alpha = if (isDark) 0.16f else 0.25f),
            ),
          ),
        )
        .clickable(onClick = onOpenProfile),
    ) {
      if (!isTypingFocused) {
        Text(
          text = sister.japaneseName.takeLast(2),
          style = MaterialTheme.typography.displaySmall.copy(
            fontSize = 68.sp,
            fontWeight = FontWeight.Bold,
          ),
          color = sister.accentColor.copy(alpha = if (isDark) 0.10f else 0.08f),
          modifier = Modifier
            .align(Alignment.CenterEnd)
            .padding(end = 16.dp),
        )
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = if (isTypingFocused) 10.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        NakanoAvatar(
          sister = sister,
          size = avatarSize,
          isSelected = true,
          showHalo = !isTypingFocused,
          shape = CircleShape,
        )

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = sister.fullName,
              style = if (isTypingFocused) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Surface(
              color = sister.accentColor.copy(alpha = if (isDark) 0.24f else 0.14f),
              shape = CircleShape,
              modifier = Modifier.testTag("trust_arc_pill"),
            ) {
              Text(
                text = "${sisterState.clampedAffinity}%",
                style = MaterialTheme.typography.labelSmall,
                color = sister.accentColor,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
          }

          AnimatedVisibility(visible = !isTypingFocused) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
              Text(
                text = "${sister.archetype} • ${sisterState.resolvedArcStage.label}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )

              Text(
                text = loreTags.joinToString("  ·  "),
                style = MaterialTheme.typography.labelSmall,
                color = sister.accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )

              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Swipe,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                  modifier = Modifier.size(12.dp),
                )
                Text(
                  text = stringResource(R.string.studio_swipe_hint),
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                  color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }

        Icon(
          imageVector = Icons.Rounded.ChevronRight,
          contentDescription = stringResource(R.string.studio_profile_cd),
          tint = sister.accentColor,
          modifier = Modifier.size(20.dp),
        )
      }
    }

    AnimatedVisibility(
      visible = !isTypingFocused,
      enter = fadeIn(tween(180)) + expandVertically(tween(220)),
      exit = fadeOut(tween(140)) + shrinkVertically(tween(200)),
    ) {
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        items(orderedScenes) { scene ->
          val isCurrentScene = sisterState.resolvedScene == scene
          Surface(
            onClick = { onSelectScene(scene) },
            shape = CircleShape,
            color = if (isCurrentScene) {
              sister.accentColor
            } else {
              MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.65f else 0.85f)
            },
            border = BorderStroke(
              1.dp,
              if (isCurrentScene) sister.accentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
            ),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("scene_chip_${scene.name.lowercase()}"),
          ) {
            Text(
              text = scene.shortLabel,
              style = MaterialTheme.typography.labelMedium,
              color = if (isCurrentScene) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            )
          }
        }
      }
    }
  }
}

/**
 * Editorial Opening Quote Block with vertical accent stripe.
 */
@Composable
fun EditorialWelcomeBlock(
  sister: NakanoSister,
  sisterState: SisterProgressState,
  bookmarkedQuotes: Set<String>,
  welcomeState: WelcomeStreamState,
  onToggleBookmark: (String) -> Unit,
  onOpenApiKey: () -> Unit,
  onRefreshWelcome: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 6.dp)
      .testTag("welcome_card"),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier = Modifier
        .width(3.5.dp)
        .height(92.dp)
        .clip(CircleShape)
        .background(
          Brush.verticalGradient(
            colors = listOf(
              sister.accentColor,
              sister.accentColor.copy(alpha = 0.25f),
            ),
          ),
        ),
    )

    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "${sisterState.resolvedScene.shortLabel.uppercase()} • ${sister.firstName.uppercase()}",
          style = MaterialTheme.typography.labelSmall,
          color = sister.accentColor,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          if (welcomeState is WelcomeStreamState.Ready && welcomeState.text.isNotBlank()) {
            val isBookmarked = bookmarkedQuotes.contains(welcomeState.text.trim())
            IconButton(
              onClick = { onToggleBookmark(welcomeState.text) },
              modifier = Modifier
                .size(36.dp)
                .testTag("bookmark_welcome_button"),
            ) {
              Icon(
                imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                contentDescription = if (isBookmarked) {
                  stringResource(R.string.studio_unbookmark_cd)
                } else {
                  stringResource(R.string.studio_bookmark_cd)
                },
                tint = sister.accentColor,
                modifier = Modifier.size(17.dp),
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
                .size(36.dp)
                .testTag("refresh_welcome_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = stringResource(R.string.studio_refresh_welcome_cd),
                tint = sister.accentColor,
                modifier = Modifier.size(17.dp),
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
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
              fontSize = 16.sp,
              lineHeight = 25.sp,
            ),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.testTag("welcome_text"),
          )
        }
        is WelcomeStreamState.Ready -> {
          Text(
            text = welcomeState.text,
            style = MaterialTheme.typography.bodyLarge.copy(
              fontSize = 16.sp,
              lineHeight = 25.sp,
            ),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.testTag("welcome_text"),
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
}

@Composable
fun UserChatBubble(
  text: String,
  accentColor: Color,
) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp),
    contentAlignment = Alignment.CenterEnd,
  ) {
    Surface(
      color = accentColor,
      shape = RoundedCornerShape(22.dp, 22.dp, 6.dp, 22.dp),
      modifier = Modifier.widthIn(max = 520.dp),
    ) {
      Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium.copy(
          fontSize = 15.sp,
          lineHeight = 22.sp,
        ),
        color = Color.White,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
      )
    }
  }
}

@Composable
fun SisterChatBubble(
  sister: NakanoSister,
  text: String,
  isDark: Boolean,
  isBookmarked: Boolean,
  isLatest: Boolean,
  isReplying: Boolean,
  onToggleBookmark: (String) -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp),
    verticalAlignment = Alignment.Top,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    NakanoAvatar(
      sister = sister,
      size = 34.dp,
      isSelected = true,
      shape = CircleShape,
      modifier = Modifier.padding(top = 2.dp),
    )

    Surface(
      color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.84f else 0.94f),
      shape = RoundedCornerShape(6.dp, 22.dp, 22.dp, 22.dp),
      border = BorderStroke(1.dp, sister.accentColor.copy(alpha = 0.24f)),
      modifier = Modifier.weight(1f, fill = false),
    ) {
      Row(
        modifier = Modifier.padding(start = 15.dp, end = 6.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = text,
          style = MaterialTheme.typography.bodyLarge.copy(
            fontSize = 15.5.sp,
            lineHeight = 24.sp,
          ),
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier
            .weight(1f, fill = false)
            .then(if (isLatest) Modifier.testTag("stage_reply_text") else Modifier),
        )
        if (!isReplying || !isLatest) {
          IconButton(
            onClick = { onToggleBookmark(text) },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .then(if (isLatest) Modifier.testTag("bookmark_reply_button") else Modifier),
          ) {
            Icon(
              imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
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
      }
    }
  }
}

@Composable
fun SisterThinkingBubble(
  sister: NakanoSister,
  isDark: Boolean,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    NakanoAvatar(
      sister = sister,
      size = 34.dp,
      isSelected = true,
      shape = CircleShape,
    )
    Surface(
      color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.84f else 0.94f),
      shape = CircleShape,
      border = BorderStroke(1.dp, sister.accentColor.copy(alpha = 0.24f)),
    ) {
      Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        PulsingStatusRow(
          sister = sister,
          label = stringResource(R.string.studio_status_thinking),
        )
      }
    }
  }
}

@Composable
fun PulsingStatusRow(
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
    modifier = Modifier.padding(vertical = 2.dp),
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
fun StageErrorCard(
  message: String,
  accentColor: Color,
  onRetry: () -> Unit,
  onDismiss: (() -> Unit)?,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.errorContainer,
    shape = RoundedCornerShape(18.dp),
    modifier = modifier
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
fun TopicChipStrip(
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
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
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
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.72f else 0.90f),
        border = BorderStroke(1.dp, sister.accentColor.copy(alpha = if (enabled) 0.30f else 0.12f)),
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("starter_chip_$index"),
      ) {
        Text(
          text = topic,
          style = MaterialTheme.typography.labelMedium,
          color = if (enabled) sister.accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
        )
      }
    }
  }
}

@Composable
fun NaturalInputBar(
  sister: NakanoSister,
  inputText: String,
  hasApiKey: Boolean,
  isSending: Boolean,
  isDark: Boolean,
  onInputChanged: (String) -> Unit,
  onFocusChanged: (Boolean) -> Unit,
  onSend: () -> Unit,
  onOpenApiKey: () -> Unit,
) {
  val canSend = hasApiKey && inputText.isNotBlank() && !isSending

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.88f else 0.96f),
      shape = RoundedCornerShape(30.dp),
      border = BorderStroke(1.2.dp, sister.accentColor.copy(alpha = if (hasApiKey) 0.34f else 0.18f)),
      tonalElevation = 4.dp,
      modifier = Modifier
        .widthIn(max = 760.dp)
        .fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier = Modifier
            .weight(1f)
            .clickable(enabled = !hasApiKey, onClick = onOpenApiKey)
            .padding(vertical = 8.dp),
        ) {
          if (inputText.isEmpty()) {
            Text(
              text = if (hasApiKey) {
                stringResource(R.string.studio_input_placeholder, sister.firstName)
              } else {
                stringResource(R.string.studio_input_locked_placeholder, sister.firstName)
              },
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          BasicTextField(
            value = inputText,
            onValueChange = onInputChanged,
            enabled = hasApiKey,
            maxLines = 4,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
              color = MaterialTheme.colorScheme.onSurface,
            ),
            cursorBrush = SolidColor(sister.accentColor),
            keyboardOptions = KeyboardOptions(
              capitalization = KeyboardCapitalization.Sentences,
              imeAction = ImeAction.Send,
            ),
            keyboardActions = KeyboardActions(
              onSend = { if (canSend) onSend() },
            ),
            modifier = Modifier
              .fillMaxWidth()
              .onFocusChanged { state -> onFocusChanged(state.isFocused) }
              .testTag("natural_input"),
          )
        }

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
}
