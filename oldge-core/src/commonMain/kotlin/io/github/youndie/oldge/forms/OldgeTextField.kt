package io.github.youndie.oldge.forms

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.youndie.oldge.actions.OldgeOrbButton
import io.github.youndie.oldge.actions.OldgeOrbSize
import io.github.youndie.oldge.actions.OldgeOrbTone
import io.github.youndie.oldge.icons.OldgeIcon
import io.github.youndie.oldge.icons.OldgeIcons
import io.github.youndie.oldge.material.CssBackground
import io.github.youndie.oldge.material.cssBox
import io.github.youndie.oldge.press.drawOldgeFocusRing
import io.github.youndie.oldge.theme.OldgeDensity
import io.github.youndie.oldge.theme.OldgeTheme
import io.github.youndie.oldge.theme.POINTER_MEDIUM
import io.github.youndie.oldge.tokens.OldgeRadii
import io.github.youndie.oldge.type.OldgeText

/**
 * A text field — the design system's `TextField`: the [label] above, a sunken well (white in Crystal,
 * black in the dark skins), and under it a [help] line or an [error].
 *
 * Its README's rules, and where they are kept:
 * - an error is the `danger` border and text **plus an icon** — never colour alone; it also marks the
 *   field invalid for a screen reader, with the message;
 * - the [placeholder] is an example of an answer, not a label;
 * - [reveal] makes it a password field with a round show/hide button inside, which says which it
 *   will do («Показать пароль» / «Скрыть пароль»);
 * - [lines] above 1 is the multiline field (`rows`);
 * - the height is a minimum, never a fixed one: at a large system font the text grows the field and
 *   nothing is cut.
 *
 * Focused, the well carries the focus ring whatever the input mode, as `:focus-within` does for an
 * input. Disabled, the whole field is drawn at 75 % and does not take input.
 *
 * [readOnly] is a value that is current and in use but not typed into — a folder chosen through
 * *Browse…*: drawn as an enabled field, it takes focus, its text can be selected and copied, and it
 * shows no caret and takes no typing. A screen reader hears it as enabled (B-72).
 *
 * [overflow] is how a single-line read-only value too long for the field is cut while the field is
 * not focused (B-89): a path keeps its end with [TextOverflow.MiddleEllipsis] or
 * [TextOverflow.StartEllipsis]. Focused, the field shows the whole value to select and copy, and a
 * screen reader hears the whole value either way. [TextOverflow.Clip], the default, is the input's own
 * cut at the end. An editable, multiline or password field ignores it.
 *
 * [highlighted] rings the well in `accent-ink` in place of `edge` — a value set apart from the rest,
 * such as one changed from its default on a settings screen (B-85). The design system has no such
 * state; it is `accent-ink`'s own use, an accent line on the page. An [error] wins over it.
 *
 * The [label] is the field's accessible name and is heard once, as the field's: the visible label
 * above the well is drawn but left out of the semantics tree. With [showLabel] false it is not drawn
 * at all, for a row that shows its own label beside the field; it still names the field.
 */
@Composable
public fun OldgeTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    help: String? = null,
    error: String? = null,
    icon: ImageVector? = null,
    reveal: Boolean = false,
    lines: Int = 1,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    showLabel: Boolean = true,
    highlighted: Boolean = false,
    overflow: TextOverflow = TextOverflow.Clip,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    interactionSource: MutableInteractionSource? = null,
) {
    require(lines >= 1) { "lines must be at least 1, got $lines" }
    val c = OldgeTheme.colors
    val type = OldgeTheme.type
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    var shown by remember { mutableStateOf(false) }
    val field = rememberControlledText(value, onValueChange)
    val multiline = lines > 1
    val shape = RoundedCornerShape(OldgeRadii.xs)
    val textStyle = type.body.copy(color = c.ink)
    // B-83: for a pointer the box is the search bar's 32 dp, the input's line centred in it.
    val pointer = OldgeTheme.density == OldgeDensity.Pointer
    // B-89: at rest, a read-only value is drawn as text with the caller's cut, over the hidden input.
    val cut = readOnly && !focused && !multiline && !reveal && overflow != TextOverflow.Clip
    Column(
        modifier.graphicsLayer { alpha = if (enabled) 1f else DISABLED_ALPHA },
        verticalArrangement = Arrangement.spacedBy(FIELD_GAP),
    ) {
        // The field's own node says the label (below); the visible one would say it a second time.
        if (showLabel) FieldLabel(label, Modifier.clearAndSetSemantics {})
        Row(
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = if (pointer) POINTER_MEDIUM else OldgeTheme.spacing.hitMin)
                .cssBox(
                    OldgeRadii.xs,
                    CssBackground.Solid(c.well),
                    BORDER,
                    when {
                        error != null -> c.danger
                        highlighted -> c.accentInk
                        else -> c.edge
                    },
                    OldgeTheme.shadows.sunken,
                ).drawWithContent {
                    drawContent()
                    if (focused) drawOldgeFocusRing(shape, c.focus)
                }
                // Inside the border on all four sides, as CSS lays a box's content out: a 44 dp reveal
                // orb then makes the field 46 dp, as Chrome's flex box does (B-53), where over the
                // border it had left it 44.
                .padding(
                    start = BORDER + OldgeTheme.spacing.space3,
                    end =
                        BORDER + if (reveal) REVEAL_END else OldgeTheme.spacing.space3,
                    top = BORDER,
                    bottom = BORDER,
                ),
            horizontalArrangement = Arrangement.spacedBy(OldgeTheme.spacing.space2),
            verticalAlignment = if (multiline) Alignment.Top else Alignment.CenterVertically,
        ) {
            if (icon != null) {
                // The box's colour is `ink-muted`, which the icon inherits; in a multiline field the
                // box aligns to `flex-start`, so the icon sits at its top.
                OldgeIcon(icon, contentDescription = null, size = ICON, tint = c.inkMuted)
            }
            val fieldModifier =
                Modifier
                    .weight(1f)
                    .semantics {
                        contentDescription = label
                        if (error != null) error(error)
                    }
            val fieldKeyboard =
                if (reveal && keyboardOptions == KeyboardOptions.Default) {
                    KeyboardOptions(keyboardType = KeyboardType.Password)
                } else {
                    keyboardOptions
                }
            val decorator =
                TextFieldDecorator { inner ->
                    // `.og-field__input { padding: 11px 0; min-height: 42px }`.
                    val line = with(LocalDensity.current) { textStyle.lineHeight.toDp() }
                    val padY =
                        if (pointer) {
                            ((POINTER_MEDIUM - BORDER * 2 - line) / 2).coerceAtLeast(
                                0.dp,
                            )
                        } else {
                            INPUT_PADDING
                        }
                    Box(Modifier.padding(vertical = padY)) {
                        if (value.isEmpty() && placeholder != null) {
                            OldgeText(placeholder, style = type.body.copy(color = c.inkMuted), maxLines = lines)
                        }
                        // A single line is exactly `line-height` tall, as the input's content box is.
                        // Compose's single-line field measured 19 px for a 20 px line with a value
                        // (B-17, «Павел»), and 21 empty, which inside the border grew every empty
                        // field a pixel (B-53). Several lines are `minLines`' own.
                        Box(if (multiline) Modifier else Modifier.height(line)) {
                            Box(if (cut) Modifier.graphicsLayer { alpha = 0f } else Modifier) { inner() }
                            if (cut) {
                                // The input's node says the whole value; this is only its drawing.
                                CutValue(value, overflow, textStyle, Modifier.clearAndSetSemantics {})
                            }
                        }
                    }
                }
            if (reveal) {
                // A password: masked with the bullet the old visual transformation drew, all of it
                // hidden at once rather than the last letter typed shown for a moment.
                BasicSecureTextField(
                    state = field.state,
                    modifier = fieldModifier,
                    enabled = enabled,
                    inputTransformation = field.input,
                    textStyle = textStyle,
                    keyboardOptions = fieldKeyboard,
                    onKeyboardAction = keyboardActionHandler(keyboardActions, fieldKeyboard.imeAction),
                    interactionSource = source,
                    cursorBrush = SolidColor(c.ink),
                    decorator = decorator,
                    textObfuscationMode = if (shown) TextObfuscationMode.Visible else TextObfuscationMode.Hidden,
                )
            } else {
                BasicTextField(
                    state = field.state,
                    modifier = fieldModifier,
                    enabled = enabled,
                    readOnly = readOnly,
                    inputTransformation = field.input,
                    textStyle = textStyle,
                    keyboardOptions = fieldKeyboard,
                    onKeyboardAction = keyboardActionHandler(keyboardActions, fieldKeyboard.imeAction),
                    lineLimits =
                        if (multiline) {
                            TextFieldLineLimits.MultiLine(minHeightInLines = lines, maxHeightInLines = lines)
                        } else {
                            TextFieldLineLimits.SingleLine
                        },
                    interactionSource = source,
                    cursorBrush = SolidColor(c.ink),
                    decorator = decorator,
                )
            }
            if (reveal) {
                OldgeOrbButton(
                    if (shown) OldgeIcons.EyeOff else OldgeIcons.Eye,
                    if (shown) OldgeTheme.strings.hidePassword else OldgeTheme.strings.showPassword,
                    { shown = !shown },
                    size = OldgeOrbSize.Small,
                    tone = OldgeOrbTone.Chrome,
                    enabled = enabled,
                )
            }
        }
        FieldHelp(help, error)
    }
}

/**
 * [value] on one line, cut as [overflow] says when it is wider than the field (B-89). Compose Desktop
 * 1.12 draws [TextOverflow.StartEllipsis] and [TextOverflow.MiddleEllipsis] as a plain end ellipsis
 * (Skia's paragraph has only that one), so those two are cut here: the most characters that fit
 * with an ellipsis, kept from the end, or from both ends with the end taking the odd one.
 */
@Composable
private fun CutValue(
    value: String,
    overflow: TextOverflow,
    style: TextStyle,
    modifier: Modifier,
) {
    if (overflow != TextOverflow.StartEllipsis && overflow != TextOverflow.MiddleEllipsis) {
        OldgeText(value, modifier, style = style, maxLines = 1, overflow = overflow)
        return
    }
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier) {
        val room = constraints.maxWidth
        val shown =
            remember(value, overflow, style, room) {
                fun cut(kept: Int): String {
                    val tail = if (overflow == TextOverflow.StartEllipsis) kept else kept - kept / 2
                    val head = kept - tail
                    return value.take(head).trimDanglingHigh() + ELLIPSIS + value.takeLast(tail).trimDanglingLow()
                }

                fun fits(text: String) =
                    measurer.measure(text, style, maxLines = 1, softWrap = false).size.width <= room
                if (fits(value)) {
                    value
                } else {
                    var lo = 0
                    var hi = value.length - 1
                    while (lo < hi) {
                        val mid = (lo + hi + 1) / 2
                        if (fits(cut(mid))) lo = mid else hi = mid - 1
                    }
                    cut(lo)
                }
            }
        OldgeText(shown, style = style, maxLines = 1)
    }
}

/** Drops a high surrogate left alone at the end, so that a cut never splits a character in two. */
private fun String.trimDanglingHigh() = if (isNotEmpty() && last().isHighSurrogate()) dropLast(1) else this

/** Drops a low surrogate left alone at the start. */
private fun String.trimDanglingLow() = if (isNotEmpty() && first().isLowSurrogate()) drop(1) else this

private const val ELLIPSIS = "\u2026"

private const val DISABLED_ALPHA = 0.75f
private val BORDER = 1.dp
private val ICON = 20.dp // css literal: bundle.js `TextField`, `Icon size: 20`
private val INPUT_PADDING = 11.dp // css literal: bundle.css `.og-field__input { padding: 11px 0 }`
private val REVEAL_END = 2.dp // css literal: bundle.css `.og-field__reveal { margin-right: -10px }` off `space-3`
