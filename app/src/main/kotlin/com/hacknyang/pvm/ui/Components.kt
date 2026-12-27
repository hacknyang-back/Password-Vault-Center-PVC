package com.hacknyang.pvm.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hacknyang.pvm.R
import com.hacknyang.pvm.policy.RecoveryCode

private val Light = lightColorScheme(
    primary = Brand.AccentDeep,
    onPrimary = Color.White,
    primaryContainer = Brand.AccentMist,
    onPrimaryContainer = Brand.Ink,
    secondaryContainer = Color(0xFFEEF0F5),
    onSecondaryContainer = Brand.Ink,
    background = Brand.Page,
    onBackground = Brand.Ink,
    surface = Brand.Card,
    onSurface = Brand.Ink,
    surfaceVariant = Brand.Page,
    onSurfaceVariant = Brand.Slate,
    surfaceContainerHigh = Brand.Card,
    outline = Color(0xFFC8CDD8),
    outlineVariant = Brand.Line,
    error = Brand.Danger,
    errorContainer = Brand.DangerMist,
    onErrorContainer = Color(0xFF6B1515),
)

private val Dark = darkColorScheme(
    primary = Brand.Accent,
    onPrimary = Brand.Night,
    primaryContainer = Color(0xFF16284A),
    onPrimaryContainer = Color(0xFFD6E4FF),
    secondaryContainer = Color(0xFF232C40),
    onSecondaryContainer = Color(0xFFE8EBF2),
    background = Color(0xFF0C111C),
    onBackground = Color(0xFFE8EBF2),
    surface = Color(0xFF161D2C),
    onSurface = Color(0xFFE8EBF2),
    surfaceVariant = Color(0xFF1F2738),
    onSurfaceVariant = Color(0xFFA6AEC0),
    surfaceContainerHigh = Color(0xFF1C2435),
    outline = Color(0xFF3A4459),
    outlineVariant = Color(0xFF2A3345),
    error = Color(0xFFFF8A80),
    errorContainer = Color(0xFF3D1616),
    onErrorContainer = Color(0xFFFFDAD6),
)

@Composable
fun PvmTheme(content: @Composable () -> Unit) {
    val base = Typography()
    // Sizes measured on well-made password apps (ADR-027). People who need larger letters get them
    // from the phone's own font setting, which every page follows up to 200 %.
    // Korean reads badly when a line breaks inside a word: break between phrases where the system can.
    val korean = LineBreak.Paragraph.copy(wordBreak = LineBreak.WordBreak.Phrase)
    val type = base.copy(
        bodyLarge = base.bodyLarge.copy(fontSize = 15.sp, lineHeight = 23.sp, letterSpacing = 0.sp, lineBreak = korean),
        bodyMedium = base.bodyMedium.copy(fontSize = 13.5.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineBreak = korean),
        bodySmall = base.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineBreak = korean),
        labelLarge = base.labelLarge.copy(fontSize = 15.sp, letterSpacing = 0.sp, fontWeight = FontWeight.SemiBold),
        labelMedium = base.labelMedium.copy(fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, fontWeight = FontWeight.SemiBold),
        titleMedium = base.titleMedium.copy(fontSize = 15.5.sp, lineHeight = 21.sp, letterSpacing = 0.sp, fontWeight = FontWeight.Medium, lineBreak = korean),
        titleLarge = base.titleLarge.copy(fontSize = 21.sp, lineHeight = 28.sp, letterSpacing = (-0.3).sp, fontWeight = FontWeight.Bold, lineBreak = korean),
        headlineSmall = base.headlineSmall.copy(fontSize = 22.sp, lineHeight = 29.sp, letterSpacing = (-0.3).sp, fontWeight = FontWeight.Bold, lineBreak = korean),
    )
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, typography = type, content = content)
}

/** The top of every page: white, against the pale page below, so no line is needed between them. */
@Composable
fun HeaderBand(content: @Composable ColumnScope.() -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface, modifier = Modifier.fillMaxWidth()) {
        // Icon buttons carry their own 14 dp of air at the right; other rows add it with [HeaderEnd].
        Column(Modifier.statusBarsPadding().padding(start = 16.dp, end = 16.dp - HeaderEnd, top = 4.dp, bottom = 8.dp), content = content)
    }
}

/** What a full-width row of the header adds at its right to end where the cards below end. */
internal val HeaderEnd = 14.dp

/** The title row of a tab or page: one size everywhere, actions at the right. */
@Composable
fun TitleRow(title: String, actions: @Composable () -> Unit = {}) {
    Row(Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f).padding(end = 8.dp).semantics { heading() })
        actions()
    }
}

/** The header of a page another app has opened: Volt, what is being asked and for which site. */
@Composable
fun AskedByHeader(title: String, where: String) {
    Row(Modifier.padding(top = 4.dp, end = HeaderEnd).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Mascot(40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
            if (where.isNotEmpty()) Text(where, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * One page: the white header with the title (or [header] instead), scrolling content on the pale
 * page, and a fixed area at the bottom for the keypad and buttons so that they stay reachable at
 * large font sizes.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Page(
    title: String,
    busy: Boolean,
    bottom: (@Composable ColumnScope.() -> Unit)?,
    actions: @Composable () -> Unit = {},
    header: (@Composable ColumnScope.() -> Unit)? = null,
    /** The tab bar of an open vault, under everything else. */
    tabs: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val keyboardUp = WindowInsets.isImeVisible
    // Only the sides here: whatever is lowest on the page pads itself, so the white tab bar reaches the edge.
    Scaffold(contentWindowInsets = WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal)) { insets ->
        Column(Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets).imePadding()) {
            HeaderBand {
                if (header != null) header() else TitleRow(title, actions)
            }
            Box(Modifier.fillMaxWidth().height(3.dp)) {
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary, trackColor = Color.Transparent)
            }
            val pinned = !keyboardUp && (bottom != null || tabs != null)
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).then(if (pinned) Modifier else Modifier.navigationBarsPadding()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Spacer(Modifier.height(1.dp))
                content()
                if (busy) Text(stringResource(R.string.busy_working), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                // With the keyboard up there is too little room to pin the buttons: they scroll with the page.
                if (keyboardUp && bottom != null) Column(Modifier.padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp), content = bottom)
            }
            if (!keyboardUp && bottom != null) {
                Column(
                    Modifier.then(if (tabs == null) Modifier.navigationBarsPadding() else Modifier).padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    content = bottom,
                )
            }
            if (!keyboardUp && tabs != null) tabs()
        }
    }
}

/**
 * The two pages without a list: welcome and lock. A picture and a few words in the middle of the
 * page, and the ways in on a white sheet below, where the thumb is.
 */
@Composable
fun HeroPage(busy: Boolean, sheet: @Composable ColumnScope.() -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().statusBarsPadding()) {
                val room = maxHeight
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = room).padding(horizontal = 16.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    content = content,
                )
            }
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp), modifier = Modifier.fillMaxWidth()) {
                Column {
                    Box(Modifier.fillMaxWidth().height(3.dp)) {
                        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary, trackColor = Color.Transparent)
                    }
                    Column(
                        Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        content = sheet,
                    )
                }
            }
        }
    }
}

/** An icon of the header: adding, locking. [label] is what a screen reader says. */
@Composable
fun HeaderIcon(icon: ImageVector, label: String, enabled: Boolean = true, tint: Color = MaterialTheme.colorScheme.onSurfaceVariant, onClick: () -> Unit) {
    IconButton(onClick, Modifier.size(48.dp), enabled = enabled) { Icon(icon, label, Modifier.size(20.dp), tint = if (enabled) tint else tint.copy(alpha = 0.4f)) }
}

/** A word of the header that does something, such as "edit". */
@Composable
fun HeaderText(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    TextButton(onClick, enabled = enabled, contentPadding = PaddingValues(horizontal = HeaderEnd)) { Text(text) }
}

/** Rows that belong together on one white card with hairlines between them, never one card per row. */
@Composable
fun SeriesCard(modifier: Modifier = Modifier, title: String? = null, titleEnd: @Composable () -> Unit = {}, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth()) {
        if (title != null) GroupTitle(title, titleEnd)
        Surface(shape = CardShape, color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Column(content = content)
        }
    }
}

internal val CardShape = RoundedCornerShape(10.dp)

/** The small grey heading over a card, with an optional control at its right end. */
@Composable
internal fun GroupTitle(text: String, end: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(start = 4.dp).heightIn(min = 30.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f).semantics { heading() })
        end()
    }
}

/** A row of a card: line icon, name, one grey line. Hairline above unless [first]. */
@Composable
fun SeriesRow(
    icon: ImageVector?,
    title: String,
    detail: String? = null,
    first: Boolean = false,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    detailColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    enabled: Boolean = true,
    chevron: Boolean = false,
    trailing: @Composable () -> Unit = {},
    onClick: (() -> Unit)? = null,
) {
    Column {
        if (!first) RowLine(if (icon != null) RowTextStart else 16.dp)
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .then(if (onClick != null) Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick) else Modifier)
                .padding(start = if (icon != null) 14.dp else 16.dp, end = 14.dp, top = 11.dp, bottom = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                // As wide as the letter circle of the item list, so every list of the app starts its words at one line.
                Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                    Icon(icon, null, Modifier.size(20.dp), tint = if (enabled) tint else tint.copy(alpha = 0.4f))
                }
                Spacer(Modifier.width(14.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = if (enabled) titleColor else titleColor.copy(alpha = 0.4f))
                if (detail != null) Text(detail, style = MaterialTheme.typography.bodyMedium, color = detailColor)
            }
            trailing()
            if (chevron) Icon(LineIcons.ChevronRight, null, Modifier.padding(start = 8.dp).size(18.dp), tint = Faint)
        }
    }
}

/** Where the words of a row with an icon begin: 14 + 28 + 14. */
internal val RowTextStart = 56.dp

/** Quiet marks that say "you can tap here": the copy icon of a row, a chevron. 3:1 on white. */
internal val Faint: Color
    @Composable get() = if (isSystemInDarkTheme()) Color(0xFF8590A6) else Color(0xFF76819A)

@Composable
internal fun RowLine(start: Dp) = HorizontalDivider(Modifier.padding(start = start), thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

/**
 * One choice of a few in a row: the chosen one in a pale pill, the others plain words. The pill is
 * 30 high as drawn; the part that takes a touch is 48.
 */
@Composable
internal fun ChoiceChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(50)).selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            Modifier.background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent, RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 5.dp),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
fun Body(text: String) = Text(text, style = MaterialTheme.typography.bodyLarge)

@Composable
private fun Note(text: String, icon: ImageVector, fill: Color, mark: Color) {
    Surface(color = fill, shape = CardShape) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
            Icon(icon, null, Modifier.padding(top = 1.dp).size(18.dp), tint = mark)
            Spacer(Modifier.width(10.dp))
            Text(text, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Good to know before going on. Nothing is wrong, so it has no colour: red is kept for [Warning]. */
@Composable
fun Caution(text: String) = Note(text, LineIcons.Alert, MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.onSurfaceVariant)

/** Something went wrong. The triangle and the words say so; the ground stays pale. */
@Composable
fun Warning(text: String) = Note(text, LineIcons.Alert, MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.error)

@Composable
fun Info(text: String) = Note(text, LineIcons.Info, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary)

/** The one filled button of a page. */
@Composable
fun BigButton(text: String, enabled: Boolean = true, icon: ImageVector? = null, onClick: () -> Unit) {
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 46.dp), enabled = enabled, shape = RoundedCornerShape(50), elevation = null) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(19.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, textAlign = TextAlign.Center)
    }
}

/** The second way on a page: blue words without a box. */
@Composable
fun QuietButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    TextButton(onClick, Modifier.fillMaxWidth().heightIn(min = 48.dp), enabled = enabled) { Text(text, textAlign = TextAlign.Center) }
}

/** The third way, for the few who need it: small grey words. */
@Composable
fun LinkButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    TextButton(
        onClick, Modifier.fillMaxWidth().heightIn(min = 48.dp), enabled = enabled,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
    ) { Text(text, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium) }
}

/** Keeps the screen on while a page that takes minutes of handwriting is showing. */
@Composable
fun KeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}

/**
 * The app's own number pad. Digits never pass through a keyboard app, so there is nothing for a
 * keyboard to learn or suggest.
 */
@Composable
fun NumberPad(enabled: Boolean, onDigit: (Char) -> Unit, onDelete: () -> Unit) {
    val deleteLabel = stringResource(R.string.keypad_delete_label)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (row in listOf("123", "456", "789")) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (digit in row) PadKey(digit.toString(), enabled, Modifier.weight(1f)) { onDigit(digit) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Spacer(Modifier.weight(1f))
            PadKey("0", enabled, Modifier.weight(1f)) { onDigit('0') }
            Surface(
                onClick = onDelete,
                modifier = Modifier.weight(1f).height(PadKeyHeight).semantics { contentDescription = deleteLabel },
                enabled = enabled,
                shape = CardShape,
                color = Color.Transparent,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    // Shrinks instead of being cut off at large system font sizes.
                    Text(stringResource(R.string.keypad_delete), maxLines = 1, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant, autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 15.sp))
                }
            }
        }
    }
}

private val PadKeyHeight = 50.dp

@Composable
private fun PadKey(label: String, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(PadKeyHeight),
        enabled = enabled,
        shape = CardShape,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, fontSize = 21.sp, fontWeight = FontWeight.Medium, color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f))
        }
    }
}

const val MAX_PASSWORD_DIGITS = 32

private const val PIN_SLOTS = 8

/**
 * Hidden digits with the number pad. What was typed lives only in this composable's memory and is
 * gone when [resetKey] changes or the page leaves the screen.
 */
@Composable
fun PinPad(resetKey: Any?, enabled: Boolean, actionLabel: String, minLength: Int, onSubmit: (String) -> Unit) {
    var pin by remember(resetKey) { mutableStateOf("") }
    var shown by remember(resetKey) { mutableStateOf(false) }
    val count = stringResource(R.string.keypad_entered_count, pin.length)
    // Typed digits as filled dots, the rest of the usual eight as empty ones: how far along, never what.
    val filled = MaterialTheme.colorScheme.primary
    val empty = MaterialTheme.colorScheme.outline
    val dots = buildAnnotatedString {
        withStyle(SpanStyle(color = filled)) { append("●".repeat(pin.length)) }
        withStyle(SpanStyle(color = empty)) { append("○".repeat(maxOf(0, PIN_SLOTS - pin.length))) }
    }
    Surface(
        shape = CardShape,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = count },
    ) {
        Row(Modifier.padding(start = 18.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (shown && pin.isNotEmpty()) {
                Text(pin, Modifier.weight(1f), fontSize = if (pin.length > 14) 16.sp else 21.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium, letterSpacing = 2.sp, maxLines = 2)
            } else {
                Text(dots, Modifier.weight(1f), fontSize = if (pin.length > 12) 11.sp else 14.sp, letterSpacing = 6.sp, maxLines = 2)
            }
            IconButton({ shown = !shown }, Modifier.size(48.dp)) {
                Icon(
                    if (shown) LineIcons.EyeOff else LineIcons.Eye,
                    stringResource(if (shown) R.string.keypad_hide else R.string.keypad_show),
                    Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    NumberPad(
        enabled = enabled,
        onDigit = { if (pin.length < MAX_PASSWORD_DIGITS) pin += it },
        onDelete = { pin = pin.dropLast(1) },
    )
    BigButton(actionLabel, enabled = enabled && pin.length >= minLength) { onSubmit(pin) }
}

/** The eleven groups of a recovery code while they are being typed. */
class CodeInput {
    val groups: SnapshotStateList<String> = SnapshotStateList<String>().apply { repeat(RecoveryCode.GROUPS) { add("") } }
    var current by mutableIntStateOf(0)

    val text: String get() = groups.joinToString("")
    val complete: Boolean get() = groups.all { it.length == RecoveryCode.GROUP_SIZE }

    fun digit(d: Char) {
        if (groups[current].length == RecoveryCode.GROUP_SIZE) {
            val next = (0 until RecoveryCode.GROUPS).firstOrNull { groups[it].length < RecoveryCode.GROUP_SIZE } ?: return
            current = next
        }
        groups[current] = groups[current] + d
        if (groups[current].length == RecoveryCode.GROUP_SIZE) {
            (current + 1 until RecoveryCode.GROUPS).firstOrNull { groups[it].length < RecoveryCode.GROUP_SIZE }?.let { current = it }
        }
    }

    fun delete() {
        if (groups[current].isEmpty() && current > 0) current--
        groups[current] = groups[current].dropLast(1)
    }

    /** Tapping a group empties it so it can be typed again. */
    fun select(index: Int) {
        current = index
        groups[index] = ""
    }
}

/**
 * Typing back a card that the app has just shown (first run, or a new card from home). The app knows
 * the answer here, so each group is marked right or wrong as soon as its four digits are in
 * (ADR-024). Only the groups in [indices] are asked: all eleven for a handwritten card, three for a
 * printed one. Never used when unlocking or restoring: then the app does not know the answer.
 */
class CardCheckInput(private val expected: List<String>, val indices: List<Int>) {
    enum class State { EMPTY, TYPING, RIGHT, WRONG }

    val groups: SnapshotStateList<String> = SnapshotStateList<String>().apply { repeat(expected.size) { add("") } }

    /** Position in [indices], not a group number. */
    var position by mutableIntStateOf(0)
        private set

    val current: Int get() = indices[position]

    fun state(index: Int): State {
        val value = groups[index]
        return when {
            value.isEmpty() -> State.EMPTY
            value.length < RecoveryCode.GROUP_SIZE -> State.TYPING
            value == expected[index] -> State.RIGHT
            else -> State.WRONG
        }
    }

    val allRight: Boolean get() = indices.all { state(it) == State.RIGHT }
    val wrong: List<Int> get() = indices.filter { state(it) == State.WRONG }

    /** The right digits of a group typed wrong, for "show the numbers again". Wrong groups only. */
    fun answer(index: Int): String? = if (state(index) == State.WRONG) expected[index] else null

    fun digit(d: Char) {
        // A wrong group starts over with the next digit; a finished right group moves on.
        when (state(current)) {
            State.WRONG -> groups[current] = ""
            State.RIGHT -> position = indices.indices.firstOrNull { state(indices[it]) != State.RIGHT } ?: return
            else -> {}
        }
        groups[current] = groups[current] + d
        if (state(current) == State.RIGHT) {
            val next = (indices.indices.drop(position + 1) + indices.indices.take(position)).firstOrNull { state(indices[it]) != State.RIGHT }
            if (next != null) position = next
        }
    }

    fun delete() {
        if (groups[current].isEmpty() && position > 0) position--
        groups[current] = groups[current].dropLast(1)
    }

    /** Tapping a group empties it so it can be typed again. */
    fun select(index: Int) {
        val at = indices.indexOf(index)
        if (at < 0) return
        position = at
        groups[index] = ""
    }
}

/** The groups being checked, each marked right or wrong once complete. */
@Composable
fun CardCheckGrid(input: CardCheckInput) {
    val columns = if (LocalDensity.current.fontScale > 1.3f) 2 else 3
    val empty = stringResource(R.string.card_group_empty)
    val rightLabel = stringResource(R.string.card_group_right)
    val wrongLabel = stringResource(R.string.card_group_wrong)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (row in input.indices.chunked(columns)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (index in row) {
                    val label = stringResource(R.string.card_group_label, index + 1)
                    val value = input.groups[index]
                    val state = input.state(index)
                    val selected = input.current == index
                    val bring = remember { BringIntoViewRequester() }
                    if (selected) LaunchedEffect(index) { bring.bringIntoView() }
                    val (fill, mark) = when (state) {
                        CardCheckInput.State.RIGHT -> MaterialTheme.colorScheme.primaryContainer to "✓"
                        CardCheckInput.State.WRONG -> MaterialTheme.colorScheme.errorContainer to "✗"
                        else -> MaterialTheme.colorScheme.surface to ""
                    }
                    val spoken = when (state) {
                        CardCheckInput.State.RIGHT -> ", $rightLabel"
                        CardCheckInput.State.WRONG -> ", $wrongLabel"
                        else -> ""
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .bringIntoViewRequester(bring)
                            .clickable { input.select(index) }
                            .clearAndSetSemantics { contentDescription = "$label, " + value.ifEmpty { empty }.toList().joinToString(" ") + spoken },
                        shape = CardShape,
                        color = fill,
                        border = when {
                            selected -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                            state == CardCheckInput.State.WRONG -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.error)
                            else -> null
                        },
                    ) {
                        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${index + 1}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                value.padEnd(RecoveryCode.GROUP_SIZE, '·'),
                                Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 17.sp,
                                maxLines = 1,
                            )
                            Text(mark, fontWeight = FontWeight.Bold, color = if (state == CardCheckInput.State.WRONG) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Groups in a grid. [input] null shows a finished code to copy onto paper. */
@Composable
fun CodeGrid(groups: List<String>, input: CodeInput?, large: Boolean) {
    val columns = if (large || LocalDensity.current.fontScale > 1.3f) 2 else 3
    val empty = stringResource(R.string.card_group_empty)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (row in groups.indices.chunked(columns)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (index in row) {
                    val label = stringResource(R.string.card_group_label, index + 1)
                    val value = groups[index]
                    val selected = input != null && input.current == index
                    val bring = remember { BringIntoViewRequester() }
                    // With large fonts only a row or two fits above the keypad: follow the group being typed.
                    if (selected) LaunchedEffect(index) { bring.bringIntoView() }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .bringIntoViewRequester(bring)
                            .then(if (input != null) Modifier.clickable { input.select(index) } else Modifier)
                            // Read out as "group 3, 4821": digit by digit would be useless on a card.
                            .clearAndSetSemantics { contentDescription = "$label, " + value.ifEmpty { empty }.toList().joinToString(" ") },
                        shape = CardShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                    ) {
                        Row(Modifier.padding(horizontal = 10.dp, vertical = if (large) 12.dp else 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${index + 1}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                value.padEnd(RecoveryCode.GROUP_SIZE, '·'),
                                Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = if (large) 24.sp else 17.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
