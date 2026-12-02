package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.model.NakanoRoster
import com.example.model.SeasonEdition
import com.example.ui.components.NakanoAvatar
import com.example.ui.components.SeasonalBackdrop
import com.example.ui.theme.MikuAccent

@Composable
fun AuthScreen(
  onAuthSuccess: () -> Unit,
  onEnterDemo: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val isDark = isSystemInDarkTheme()
  val currentSeason = remember { SeasonEdition.detectCurrent() }
  val seasonAccent = seasonAccentFor(currentSeason)

  var isCheckingAutoSignIn by remember { mutableStateOf(true) }
  var isSigningIn by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(Unit) {
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = {
        isCheckingAutoSignIn = false
        onAuthSuccess()
      },
      onUnauthenticated = {
        isCheckingAutoSignIn = false
      },
      scope = scope,
    )
  }

  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    containerColor = MaterialTheme.colorScheme.background,
  ) { innerPadding ->
    Box(modifier = Modifier.fillMaxSize()) {
      SeasonalBackdrop(
        season = currentSeason,
        isDark = isDark,
        sisterAccent = MikuAccent,
      )

      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        // Full-bleed Hero Visual Stage with overlapping portrait cascade
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(320.dp),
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
                    Color.Black.copy(alpha = 0.25f),
                    MaterialTheme.colorScheme.background.copy(alpha = 0.45f),
                    MaterialTheme.colorScheme.background,
                  ),
                ),
              ),
          )

          // Top seasonal pill inside safe area
          Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.72f else 0.88f),
            shape = CircleShape,
            border = BorderStroke(1.dp, seasonAccent.copy(alpha = 0.45f)),
            modifier = Modifier
              .align(Alignment.TopCenter)
              .padding(top = innerPadding.calculateTopPadding() + 14.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = seasonIconFor(currentSeason),
                contentDescription = null,
                tint = seasonAccent,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = "${currentSeason.label.uppercase()} EDITION • QUINTUPLETS 01–05",
                style = MaterialTheme.typography.labelSmall,
                color = seasonAccent,
              )
            }
          }

          // Staggered Portrait Cascade overlapping the hero bottom edge
          Row(
            modifier = Modifier
              .align(Alignment.BottomCenter)
              .widthIn(max = 460.dp)
              .fillMaxWidth()
              .padding(horizontal = 24.dp)
              .offset(y = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            NakanoRoster.all.forEachIndexed { idx, sister ->
              val yOffset = when (idx) {
                0, 4 -> 10.dp
                1, 3 -> 4.dp
                else -> (-4).dp
              }
              val portraitSize = when (idx) {
                2 -> 68.dp
                1, 3 -> 56.dp
                else -> 48.dp
              }
              NakanoAvatar(
                sister = sister,
                size = portraitSize,
                isSelected = true,
                showHalo = idx == 2,
                shape = CircleShape,
                modifier = Modifier.offset(y = yOffset),
              )
            }
          }
        }

        // Borderless Editorial Lower Section
        Column(
          modifier = Modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(top = 28.dp, bottom = innerPadding.calculateBottomPadding() + 24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = stringResource(R.string.auth_title),
              style = MaterialTheme.typography.displaySmall.copy(fontSize = 34.sp),
              color = MaterialTheme.colorScheme.onBackground,
              textAlign = TextAlign.Center,
            )
            Text(
              text = stringResource(R.string.auth_subtitle),
              style = MaterialTheme.typography.labelLarge,
              color = MikuAccent,
              fontWeight = FontWeight.SemiBold,
              textAlign = TextAlign.Center,
            )
          }

          Text(
            text = stringResource(R.string.auth_description),
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )

          if (!errorMessage.isNullOrBlank()) {
            Surface(
              color = MaterialTheme.colorScheme.errorContainer,
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("auth_error_banner"),
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.ErrorOutline,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onErrorContainer,
                )
                Text(
                  text = errorMessage.orEmpty(),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                )
              }
            }
          }

          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = {
                errorMessage = null
                isSigningIn = true
                onGoogleSignInClicked(
                  context = context,
                  credentialManager = credentialManager,
                  onAuthSuccess = {
                    isSigningIn = false
                    onAuthSuccess()
                  },
                  onAuthError = { msg ->
                    isSigningIn = false
                    errorMessage = msg
                  },
                  scope = scope,
                  onAuthCancelled = {
                    isSigningIn = false
                  },
                )
              },
              enabled = !isSigningIn && !isCheckingAutoSignIn,
              shape = RoundedCornerShape(18.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = MikuAccent,
                contentColor = Color.White,
              ),
              modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("google_sign_in_button"),
            ) {
              if (isSigningIn || isCheckingAutoSignIn) {
                CircularProgressIndicator(
                  modifier = Modifier.size(22.dp),
                  color = Color.White,
                  strokeWidth = 2.dp,
                )
              } else {
                Icon(
                  imageVector = Icons.Rounded.AccountCircle,
                  contentDescription = null,
                  modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                  text = stringResource(R.string.auth_google_button),
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }

            OutlinedButton(
              onClick = onEnterDemo,
              enabled = !isSigningIn,
              shape = RoundedCornerShape(18.dp),
              border = BorderStroke(1.2.dp, MikuAccent.copy(alpha = 0.45f)),
              modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("try_live_demo_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = MikuAccent,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = stringResource(R.string.auth_demo_button),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MikuAccent,
              )
            }
          }

          Text(
            text = "${stringResource(R.string.auth_demo_hint)} ${stringResource(R.string.auth_privacy_note)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            textAlign = TextAlign.Center,
          )
        }
      }
    }
  }
}
