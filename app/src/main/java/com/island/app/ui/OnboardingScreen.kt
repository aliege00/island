package com.island.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Erişilebilirlik izni verilmeden önce gösterilen yönlendirme ekranı.
 */
@Composable
fun OnboardingScreen(
    onOpenAccessibilitySettings: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(IslandColors.Black)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 18.dp, bottom = 28.dp),
        ) {
            BrandHeader()

            Spacer(Modifier.height(26.dp))

            OnboardingArt()

            Spacer(Modifier.height(28.dp))

            Text(
                text = "Ekranın tepesinde\nküçük bir ada.",
                color = IslandColors.LightGray,
                fontSize = 36.sp,
                lineHeight = 41.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-1).sp,
            )

            Spacer(Modifier.height(14.dp))

            Text(
                text = "Dokununca aşağı açılır. Nerede, Ekranı oku ve Ayarlar elinin altında olur. Ada cihazında çalışır; hiçbir veri dışarı gitmez.",
                color = IslandColors.Gray,
                fontSize = 16.sp,
                lineHeight = 24.sp,
            )

            Spacer(Modifier.height(26.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(IslandColors.Panel)
                    .padding(18.dp),
            ) {
                StepRow(number = "1", text = "Erişilebilirlik ayarlarını aç.")
                Spacer(Modifier.height(14.dp))
                StepRow(number = "2", text = "Listede “Ada adası”nı bul ve aç.")
                Spacer(Modifier.height(14.dp))
                StepRow(number = "3", text = "Bu ekrana dön; ada ekranın üstünde belirir.")
            }

            Spacer(Modifier.height(26.dp))

            FlatButton(
                text = "Erişilebilirlik ayarını aç",
                onClick = onOpenAccessibilitySettings,
                modifier = Modifier.fillMaxWidth(),
                primary = true,
            )

            Spacer(Modifier.height(12.dp))

            Text(
                text = "Ayarlar'da “Ada adası” adıyla görünür. İzni açtıktan sonra bu ekrana geri dön.",
                color = IslandColors.Gray,
                fontSize = 13.sp,
                lineHeight = 19.sp,
            )
        }
    }
}

@Composable
private fun OnboardingArt() {
    val phoneShape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    val pillShape = RoundedCornerShape(14.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(204.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(IslandColors.Panel),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 22.dp)
                .width(136.dp)
                .height(210.dp)
                .clip(phoneShape)
                .background(IslandColors.Black)
                .border(1.dp, IslandColors.Border, phoneShape),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .width(96.dp)
                        .height(28.dp)
                        .clip(pillShape)
                        .background(IslandColors.Black)
                        .border(1.5.dp, IslandColors.Blue, pillShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(IslandColors.Blue),
                    )
                }

                Spacer(Modifier.height(10.dp))
                ArtActionRow()
                Spacer(Modifier.height(6.dp))
                ArtActionRow()
                Spacer(Modifier.height(6.dp))
                ArtActionRow()
            }
        }
    }
}

@Composable
private fun ArtActionRow() {
    Row(
        modifier = Modifier
            .width(108.dp)
            .height(20.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(IslandColors.DarkBlue)
            .padding(horizontal = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(IslandColors.Blue),
        )
        Spacer(Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .width(56.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(IslandColors.Gray),
        )
    }
}

@Composable
private fun StepRow(
    number: String,
    text: String,
) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(IslandColors.DarkBlue),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = number,
                color = IslandColors.Blue,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = text,
            color = IslandColors.LightGray,
            fontSize = 15.sp,
            lineHeight = 21.sp,
            modifier = Modifier
                .weight(1f)
                .padding(top = 3.dp),
        )
    }
}
