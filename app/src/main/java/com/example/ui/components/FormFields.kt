package com.example.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.LightBorder
import com.example.ui.theme.LightBorderStrong
import com.example.ui.theme.LightSurface
import com.example.ui.theme.StatusRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.KadeText
import com.example.ui.theme.Shapes
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Shared text fields.
 *
 * Two problems these solve once, for every screen that asks the shopkeeper to
 * type something:
 *
 *  1. **The keyboard must never cover the field.** The activity resizes
 *     (`adjustResize`), and [FocusRiser] scrolls the focused field to the
 *     middle of what is left of the screen once the keyboard has settled.
 *  2. **Secrets must be checkable.** Every password, PIN or access code gets an
 *     eye button so a four digit code typed in a hurry can be read back.
 */

/**
 * Wraps a field so it stays visible when it takes focus.
 *
 * [scrollState] is the state of the scrolling container around the field; pass
 * null for a field that lives on a non-scrolling screen.
 *
 * The first version of this measured the field's position with
 * [androidx.compose.ui.layout.onGloballyPositioned] + `positionInRoot()` and
 * hand-scrolled the container. That measurement is in *screen* coordinates,
 * while the scrollable usually sits below a header inside a dialog — so the
 * offset was wrong by the height of that header, and tapping a field scrolled
 * the whole form back to the top instead of holding the field steady. Asking
 * Compose to [androidx.compose.foundation.relocation.BringIntoViewRequester]
 * instead lets the framework work out the right amount for whichever container
 * actually scrolls.
 */
@Composable
@OptIn(ExperimentalFoundationApi::class)
fun FocusRiser(
    scrollState: ScrollState?,
    content: @Composable (Modifier) -> Unit
) {
    if (scrollState == null) {
        content(Modifier)
        return
    }
    val scope = rememberCoroutineScope()
    val requester = remember { BringIntoViewRequester() }
    val running = remember { mutableStateOf<Job?>(null) }

    content(
        Modifier
            .bringIntoViewRequester(requester)
            .onFocusEvent { state ->
                running.value?.cancel()
                if (!state.isFocused) return@onFocusEvent
                running.value = scope.launch {
                    // Wait for the keyboard to finish resizing the window
                    // (adjustResize), then let Compose scroll the minimum
                    // amount needed to keep the field on screen.
                    delay(220)
                    requester.bringIntoView()
                }
            }
    )
}

/**
 * The standard field used across the app.
 *
 * Set [isSecret] for anything the shopkeeper should be able to reveal — the eye
 * button is added automatically.
 */
@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    scrollState: ScrollState? = null,
    placeholder: String = "",
    error: String? = null,
    helper: String? = null,
    leadingIcon: ImageVector? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    minLines: Int = 1,
    isSecret: Boolean = false,
    enabled: Boolean = true,
    testTag: String? = null,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    var revealed by remember { mutableStateOf(false) }
    FocusRiser(scrollState = scrollState) { focusModifier ->
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier
                .then(focusModifier)
                .then(if (testTag == null) Modifier else Modifier.testTag(testTag)),
            label = { Text(label, style = KadeText.rowSubtitle) },
            placeholder = if (placeholder.isBlank()) {
                null
            } else {
                { Text(placeholder, color = TextMuted, style = KadeText.body) }
            },
            leadingIcon = if (leadingIcon == null) {
                null
            } else {
                { Icon(leadingIcon, contentDescription = null, tint = BrandPrimary) }
            },
            trailingIcon = when {
                isSecret -> {
                    {
                        IconButton(onClick = { revealed = !revealed }) {
                            Icon(
                                imageVector = if (revealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (revealed) "Hide" else "Show",
                                tint = TextSecondary
                            )
                        }
                    }
                }
                trailingIcon != null -> trailingIcon
                else -> null
            },
            visualTransformation = if (isSecret && !revealed) {
                PasswordVisualTransformation()
            } else {
                VisualTransformation.None
            },
            isError = error != null,
            supportingText = when {
                error != null -> ({ Text(error, color = StatusRed, style = KadeText.caption) })
                helper != null -> ({ Text(helper, color = TextSecondary, style = KadeText.caption) })
                else -> null
            },
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            textStyle = KadeText.rowTitle.copy(color = TextPrimary),
            // v2 forms: a field is a 16dp-rounded white box with a 1.5dp hairline
            // that turns indigo on focus. It is deliberately NOT the Material
            // "outlined" look (4dp corners, 1dp border, label notched into the
            // border) which reads as a form from 2018.
            shape = Shapes.input,
            singleLine = singleLine,
            minLines = if (singleLine) 1 else minLines,
            enabled = enabled,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedBorderColor = BrandPrimary,
                unfocusedBorderColor = LightBorderStrong,
                errorBorderColor = StatusRed,
                focusedContainerColor = LightSurface,
                unfocusedContainerColor = LightSurface,
                errorBorderColor = StatusRed,
                cursorColor = BrandPrimary
            )
        )
    }
}

/**
 * A field that only accepts a number, used for prices and counts. Anything that
 * is not a digit, a dot or a minus is dropped, so a stray letter can never turn
 * into an invalid price.
 */
@Composable
fun NumberTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    scrollState: ScrollState? = null,
    placeholder: String = "0",
    allowDecimal: Boolean = true,
    error: String? = null,
    helper: String? = null,
    testTag: String? = null
) {
    AppTextField(
        value = value,
        onValueChange = { input ->
            val allowed = input.filter { it.isDigit() || (allowDecimal && it == '.') }
            // One decimal point only: "12..5" is not a price.
            val cleaned = if (allowDecimal) {
                val first = allowed.indexOf('.')
                if (first < 0) {
                    allowed
                } else {
                    allowed.substring(0, first + 1) + allowed.substring(first + 1).replace(".", "")
                }
            } else {
                allowed
            }
            onValueChange(cleaned)
        },
        label = label,
        modifier = modifier,
        scrollState = scrollState,
        placeholder = placeholder,
        error = error,
        helper = helper,
        keyboardType = if (allowDecimal) KeyboardType.Decimal else KeyboardType.Number,
        singleLine = true,
        testTag = testTag
    )
}

/**
 * Padding that keeps the bottom of a form clear of the keyboard. Use it on the
 * scrolling container of any dialog or screen that asks for a password.
 */
@OptIn(ExperimentalLayoutApi::class)
fun Modifier.keyboardPadding(): Modifier = this.imePadding()
