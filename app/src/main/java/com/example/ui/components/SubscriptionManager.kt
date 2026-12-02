package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.NakanoSister

@Composable
fun SubscriptionManager(
  userEmail: String?,
  selectedModelId: String,
  sister: NakanoSister,
  isDark: Boolean,
  onUpgradeToPro: (String) -> Unit,
) {
  val isOwner = userEmail?.lowercase()?.trim() == "pedroraccoon213@gmail.com"
  val isFreeTier = !isOwner && selectedModelId == "gemini-2.0-flash-lite"
  val isSupporterTier = !isOwner && selectedModelId == "gemini-2.5-flash"
  val currentTierLabel = when {
    isOwner || selectedModelId == "gemini-2.5-pro" -> "Legendary VIP Pro Tier"
    selectedModelId == "gemini-2.5-flash" -> "Supporter Pro Tier"
    else -> "Free Tier (Flash-Lite)"
  }
  val tierAccent = when {
    isOwner || selectedModelId == "gemini-2.5-pro" -> Color(0xFFF59E0B)
    selectedModelId == "gemini-2.5-flash" -> sister.accentColor
    else -> MaterialTheme.colorScheme.onSurfaceVariant
  }

  Surface(
    color = sister.containerColor(isDark).copy(alpha = 0.52f),
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(1.dp, tierAccent.copy(alpha = 0.38f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("subscription_manager_card"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = "Cloud Subscription Status",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            if (isOwner || selectedModelId == "gemini-2.5-pro") {
              Icon(
                imageVector = Icons.Rounded.WorkspacePremium,
                contentDescription = null,
                tint = tierAccent,
                modifier = Modifier.size(18.dp),
              )
            }
            Text(
              text = currentTierLabel,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = tierAccent,
            )
          }
        }
        if (isFreeTier) {
          Button(
            onClick = { onUpgradeToPro("gemini-2.5-flash") },
            colors = ButtonDefaults.buttonColors(
              containerColor = sister.accentColor,
              contentColor = Color.White,
            ),
            shape = CircleShape,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("go_pro_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.AutoAwesome,
              contentDescription = null,
              modifier = Modifier.size(16.dp).padding(end = 4.dp),
            )
            Text("Go Pro")
          }
        } else if (isSupporterTier) {
          Button(
            onClick = { onUpgradeToPro("gemini-2.5-pro") },
            colors = ButtonDefaults.buttonColors(
              containerColor = Color(0xFFF59E0B),
              contentColor = Color.Black,
            ),
            shape = CircleShape,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("upgrade_vip_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.WorkspacePremium,
              contentDescription = null,
              modifier = Modifier.size(16.dp).padding(end = 4.dp),
            )
            Text("Go VIP")
          }
        }
      }
      Text(
        text = when {
          isOwner -> "Owner Account: Full unrestricted access to all Gemini models and VIP features."
          isFreeTier -> "You are currently on the free tier (Gemini 2.0 Flash-Lite). Tap Go Pro to unlock Gemini 2.5 Flash."
          isSupporterTier -> "Supporter Pro active (Gemini 2.5 Flash). Upgrade to VIP to unlock Gemini 2.5 Pro."
          else -> "Legendary VIP Pro active. Enjoy priority streaming and Gemini 2.5 Pro."
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
