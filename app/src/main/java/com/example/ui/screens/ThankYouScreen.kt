package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.StatusPill
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.MutedParchment
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.VermilionContainer
import com.example.ui.theme.VermilionPrimary

@Composable
fun ThankYouScreen(
  completedSteps: Int,
  onEnterLauncherClick: () -> Unit,
  onBackClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBackClick)
  val strings = LocalAppStrings.current
  val allDone = completedSteps >= 3

  Row(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianBg)
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .padding(horizontal = 28.dp, vertical = 18.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(24.dp),
  ) {
    Column(
      modifier = Modifier
        .weight(1.05f)
        .fillMaxHeight(),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.Start,
    ) {
      StatusPill(
        text = strings.readyCount(completedSteps),
        dotColor = VermilionPrimary,
        backgroundColor = VermilionContainer,
        contentColor = ParchmentText,
      )

      Spacer(Modifier.height(14.dp))

      Text(
        text = strings.thankYouTitle,
        style = MaterialTheme.typography.headlineMedium.copy(
          fontWeight = FontWeight.Bold,
          lineHeight = 36.sp,
        ),
        color = ParchmentText,
      )

      Spacer(Modifier.height(12.dp))

      Text(
        text = if (allDone) strings.thankYouBodyDone else strings.thankYouBodyPartial,
        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 23.sp),
        color = MutedParchment,
        modifier = Modifier.widthIn(max = 420.dp),
      )

      Spacer(Modifier.height(22.dp))

      Button(
        onClick = onEnterLauncherClick,
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(
          containerColor = VermilionPrimary,
          contentColor = Color.White,
        ),
        modifier = Modifier
          .height(48.dp)
          .widthIn(min = 210.dp)
          .testTag("thankyou_continue_button"),
      ) {
        Text(
          text = strings.enterHome,
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        )
        Spacer(Modifier.width(8.dp))
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowForward,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
      }
    }

    Box(
      modifier = Modifier
        .weight(0.95f)
        .fillMaxHeight(),
      contentAlignment = Alignment.Center,
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.radialGradient(
              colors = listOf(
                VermilionPrimary.copy(alpha = 0.16f),
                Color.Transparent,
              )
            )
          )
      )
      Image(
        painter = painterResource(id = R.drawable.img_palico_thanks),
        contentDescription = "Palico agradeciendo",
        contentScale = ContentScale.Fit,
        modifier = Modifier
          .fillMaxSize()
          .padding(vertical = 8.dp),
      )
    }
  }
}
