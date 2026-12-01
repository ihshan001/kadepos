package com.example.ui.components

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BrandSurface
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.BrandOnPrimary
import com.example.ui.theme.LightBorder
import com.example.ui.theme.LightSurface
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusBlueBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.KadeText
import com.example.ui.theme.Shapes
import com.example.ui.theme.Spacing
import com.example.ui.design.pressable

/**
 * A big, obvious choice card. Used everywhere the app asks the shopkeeper a
 * plain yes/no or either/or question.
 */
@Composable
fun ChoiceCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = Shapes.input,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) BrandSurface else LightSurface
        ),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) BrandPrimary else LightBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .pressable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(Shapes.chip)
                    .background(if (isSelected) BrandPrimary else BrandSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isSelected) BrandOnPrimary else BrandPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = TextPrimary,
                    style = KadeText.button,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        color = TextSecondary,
                        modifier = Modifier.padding(top = 2.dp),
                        style = KadeText.rowSubtitle,
                    )
                }
            }
            if (isSelected) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = "Chosen",
                    tint = BrandPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

/** The single big action button at the bottom of a screen. */
@Composable
fun PrimaryActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = Shapes.input,
        colors = ButtonDefaults.buttonColors(
            containerColor = BrandPrimary,
            disabledContainerColor = LightBorder,
            disabledContentColor = TextMuted
        ),
        contentPadding = PaddingValues(horizontal = 20.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
    ) {
        Text(text, style = KadeText.button)
        if (icon != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(icon, contentDescription = null)
        }
    }
}

/** A soft, friendly hint box — never alarming, always explains the next step. */
@Composable
fun HintCard(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Default.Info,
    tone: HintTone = HintTone.INFO
) {
    val (bg, fg) = when (tone) {
        HintTone.INFO -> StatusBlueBg to StatusBlue
        HintTone.WARN -> StatusAmberBg to StatusAmber
        HintTone.BRAND -> BrandSurface to BrandPrimary
    }
    Card(
        shape = Shapes.sm,
        colors = CardDefaults.cardColors(containerColor = bg),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(text, color = fg, lineHeight = 18.sp, style = KadeText.rowSubtitle)
        }
    }
}

enum class HintTone { INFO, WARN, BRAND }

/**
 * Shown in place of a screen a cashier is not allowed to open. Explains the
 * situation in shop language rather than showing an error.
 */
@Composable
fun LockedScreenNotice(
    message: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(StatusAmberBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(30.dp))
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            "Not available to you",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            message,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            style = KadeText.body,
        )
        if (onBack != null) {
            Spacer(modifier = Modifier.height(20.dp))
            OutlinedButton(onClick = onBack, shape = Shapes.chip) {
                Text("Go back")
            }
        }
    }
}

/**
 * Section heading used across settings and management screens.
 *
 * v2 measured values: 11sp, BOLD, uppercase, `TextMuted` grey, 1.1sp tracking.
 * The old version was 0.8sp tracking in `TextSecondary`, which is too close to
 * body colour — the headings vanished into the list. Grey + wider tracking is
 * what makes the grouped cards read as separate groups.
 */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        letterSpacing = 1.1.sp,
        color = TextMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier.padding(start = 4.dp, bottom = 8.dp),
    )
}

/** Empty state with a suggestion for what to do next. */
@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(BrandSurface),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = BrandPrimary, modifier = Modifier.size(30.dp))
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(title, color = TextPrimary, style = KadeText.button)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            message,
            color = TextSecondary,
            lineHeight = 19.sp,
            modifier = Modifier.padding(horizontal = Spacing.sm),
            style = KadeText.rowSubtitle,
        )
        if (actionText != null && onAction != null) {
            Spacer(modifier = Modifier.height(16.dp))
            PrimaryActionButton(text = actionText, onClick = onAction)
        }
    }
}
