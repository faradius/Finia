package com.devmastercrack.finia.presentation.finia.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devmastercrack.finia.core.theme.FiniaColors
import com.devmastercrack.finia.core.theme.FiniaText

/**
 * The one empty-state card used across Finia (Inicio, Mis cuentas…): a centered white card with
 * a Finia icon in a soft accent circle, a short title, one line of help and a primary button.
 * [compact] shrinks it for inline use inside a list section.
 */
@Composable
fun FiniaEmptyCard(
    icon: ImageVector,
    title: String,
    body: String,
    buttonLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(FiniaColors.White)
                .border(1.dp, FiniaColors.BorderSubtle, RoundedCornerShape(24.dp))
                .padding(horizontal = 24.dp, vertical = if (compact) 24.dp else 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val circle = if (compact) 52.dp else 64.dp
            Box(
                Modifier.size(circle).clip(CircleShape).background(FiniaColors.AccentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = FiniaColors.Accent, modifier = Modifier.size(circle * 0.47f))
            }
            Text(
                title, style = FiniaText.ScreenTitle.copy(fontSize = if (compact) 17.sp else 19.sp),
                color = FiniaColors.TextPrimary, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = if (compact) 14.dp else 18.dp),
            )
            Text(
                body,
                style = FiniaText.Secondary.copy(fontSize = 14.sp, lineHeight = 20.sp),
                color = FiniaColors.TextSecondary, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = FiniaColors.Accent, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(top = if (compact) 18.dp else 24.dp).height(50.dp),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Text(buttonLabel, style = FiniaText.Button, modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}
