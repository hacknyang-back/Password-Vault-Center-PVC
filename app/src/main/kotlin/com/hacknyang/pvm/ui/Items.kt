package com.hacknyang.pvm.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hacknyang.pvm.R
import com.hacknyang.pvm.domain.ItemKind
import com.hacknyang.pvm.domain.ItemTemplates
import com.hacknyang.pvm.domain.VaultItem
import com.hacknyang.pvm.policy.KoreanSearch
import com.hacknyang.pvm.policy.SiteNames
import com.hacknyang.pvm.policy.Totp
import java.text.DateFormat
import java.time.Instant
import java.util.Date
import java.util.UUID
import kotlinx.coroutines.delay

private fun kindLabel(kind: ItemKind): Int = when (kind) {
    ItemKind.LOGIN -> R.string.home_kind_login
    ItemKind.LIFE -> R.string.home_kind_life
    ItemKind.DEVICE -> R.string.home_kind_device
    ItemKind.NOTE -> R.string.home_kind_note
    ItemKind.CARD -> R.string.home_kind_card
    ItemKind.IDENTITY -> R.string.home_kind_identity
    ItemKind.WIFI -> R.string.home_kind_wifi
}

private fun kindHint(kind: ItemKind): Int = when (kind) {
    ItemKind.LOGIN -> R.string.home_kind_login_hint
    ItemKind.LIFE -> R.string.home_kind_life_hint
    ItemKind.DEVICE -> R.string.home_kind_device_hint
    ItemKind.NOTE -> R.string.home_kind_note_hint
    ItemKind.CARD -> R.string.home_kind_card_hint
    ItemKind.IDENTITY -> R.string.home_kind_identity_hint
    ItemKind.WIFI -> R.string.home_kind_wifi_hint
}

/** What the password field is called for each kind: a card's PIN, a Wi-Fi password. */
private fun passwordLabel(kind: ItemKind): Int = when (kind) {
    ItemKind.CARD -> R.string.item_card_pin
    ItemKind.WIFI -> R.string.item_wifi_password
    else -> R.string.item_password
}

/** Two-step codes belong to accounts that sign in. */
private val ItemKind.hasTotp get() = this == ItemKind.LOGIN

private val ItemKind.hasUsername get() = this == ItemKind.LOGIN || this == ItemKind.DEVICE
private val ItemKind.hasPassword get() = this != ItemKind.NOTE && this != ItemKind.IDENTITY
private val ItemKind.hasUrl get() = this == ItemKind.LOGIN

private fun HomeFilter.accepts(item: VaultItem): Boolean = when (this) {
    HomeFilter.ALL -> true
    HomeFilter.FAVORITE -> item.favorite
    HomeFilter.LOGIN -> item.kind == ItemKind.LOGIN
    HomeFilter.LIFE -> item.kind == ItemKind.LIFE
    HomeFilter.DEVICE -> item.kind == ItemKind.DEVICE
    HomeFilter.NOTE -> item.kind == ItemKind.NOTE
    HomeFilter.CARD -> item.kind == ItemKind.CARD
    HomeFilter.IDENTITY -> item.kind == ItemKind.IDENTITY
    HomeFilter.WIFI -> item.kind == ItemKind.WIFI
}

/**
 * Search looks at the name, the id and the address only. Passwords and notes are never searched.
 * Korean initial consonants work ("ㄴㅇㅂ" finds 네이버).
 */
private fun VaultItem.matches(query: String): Boolean =
    query.isBlank() || KoreanSearch.matches(title, query) || KoreanSearch.matches(username, query) || KoreanSearch.matches(url, query) ||
        fields.any { !it.secret && KoreanSearch.matches(it.value, query) }

/** One line at the top of home about something left to do. Tapping it goes to the fix. */
@Composable
private fun TodoStrip(text: String, enabled: Boolean, onClick: () -> Unit) {
    SeriesCard {
        SeriesRow(LineIcons.Alert, text, first = true, tint = MaterialTheme.colorScheme.primary, enabled = enabled, chevron = true, onClick = onClick)
    }
}

/** The line shown after a copy, at the bottom of the page where the thumb is. */
@Composable
internal fun CopiedLine(model: AppModel) {
    when (model.copied) {
        CopyWhat.PASSWORD -> Info(stringResource(R.string.copied_password))
        CopyWhat.USERNAME -> Info(stringResource(R.string.copied_username))
        CopyWhat.OTHER -> Info(stringResource(R.string.copied_other))
        null -> {}
    }
}

/**
 * A row of the home list. Tapping the row opens the item; the grey icon on the right copies the
 * password straight away, the thing people open the app for. A long press offers the other copies.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ItemRow(model: AppModel, item: VaultItem, first: Boolean, star: Boolean = item.favorite) {
    val favorite = stringResource(R.string.home_favorite_mark)
    val kind = stringResource(kindLabel(item.kind))
    var menu by remember { mutableStateOf(false) }
    val canCopyPassword = item.kind.hasPassword && item.password.isNotEmpty()
    val canCopyUsername = item.kind.hasUsername && item.username.isNotEmpty()
    Column {
        if (!first) RowLine(RowTextStart)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 66.dp)
                        .combinedClickable(
                            role = Role.Button,
                            onClick = { model.openItem(item) },
                            onLongClick = { if (canCopyPassword || canCopyUsername) menu = true },
                        )
                        .semantics(mergeDescendants = true) {
                            contentDescription = listOfNotNull(item.title, item.username.ifEmpty { null }, kind, favorite.takeIf { item.favorite }).joinToString(", ")
                        }
                        .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Monogram(item)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                            if (star) {
                                Spacer(Modifier.width(6.dp))
                                Icon(LineIcons.Star, null, Modifier.size(14.dp), tint = Faint)
                            }
                        }
                        Text(
                            ItemTemplates.subtitle(item).ifEmpty { kind },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    if (canCopyUsername) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.home_menu_copy_username)) }, onClick = {
                            menu = false
                            model.copy(item, CopyWhat.USERNAME)
                        })
                    }
                    if (canCopyPassword) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.home_menu_copy_password)) }, onClick = {
                            menu = false
                            model.copy(item, CopyWhat.PASSWORD)
                        })
                    }
                    DropdownMenuItem(text = { Text(stringResource(R.string.home_menu_open)) }, onClick = {
                        menu = false
                        model.openItem(item)
                    })
                }
            }
            if (canCopyPassword) {
                val label = stringResource(R.string.home_copy_password_label, item.title)
                IconButton({ model.copy(item, CopyWhat.PASSWORD) }, Modifier.padding(end = 2.dp).size(48.dp)) {
                    Icon(LineIcons.Copy, label, Modifier.size(18.dp), tint = Faint)
                }
            }
        }
    }
}

@Composable
internal fun HomeScreen(model: AppModel, summary: HomeSummary) {
    var showFailures by remember(summary) { mutableStateOf(summary.failures != null) }
    var showPrevious by remember(summary) { mutableStateOf(summary.usedPreviousFile) }
    var choosingKind by remember { mutableStateOf(false) }
    var backupIntro by remember { mutableStateOf(false) }
    var askImport by remember { mutableStateOf(false) }
    BackHandler { model.lock(byOwner = true) }
    val lastBackup = summary.lastBackup?.savedAt?.let { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it.toEpochMilli())) }
    Page(
        stringResource(R.string.home_title),
        busy = model.busy,
        header = {
            // Adding and locking sit at the top; settings moved to the tab bar.
            TitleRow(stringResource(R.string.home_title)) {
                // The empty vault has its own large add button in the middle of the page.
                if (summary.items.isNotEmpty()) {
                    HeaderIcon(LineIcons.Plus, stringResource(R.string.home_add), enabled = !model.busy, tint = MaterialTheme.colorScheme.primary) { choosingKind = true }
                }
                HeaderIcon(LineIcons.Lock, stringResource(R.string.home_lock)) { model.lock(byOwner = true) }
            }
            if (summary.items.isNotEmpty()) {
                Box(Modifier.padding(end = HeaderEnd)) {
                    SearchBox(stringResource(R.string.home_search), stringResource(R.string.home_search_hint), model.query) { model.query = it }
                }
                FilterRow(model, summary)
            }
        },
        bottom = if (model.copied != null) { { CopiedLine(model) } } else null,
        tabs = { TabBar(model, Tab.VAULT) },
    ) {
        // One line at most, the most important one. The full state is on the settings page.
        when {
            !summary.cardConfirmed -> TodoStrip(stringResource(R.string.home_strip_card), !model.busy) { model.openCardIntro() }
            lastBackup == null -> TodoStrip(stringResource(R.string.home_strip_backup_none), !model.busy) { backupIntro = true }
            summary.changedSinceBackup -> TodoStrip(stringResource(R.string.home_strip_backup_changed), !model.busy) { backupIntro = true }
        }
        if (summary.items.isEmpty()) {
            EmptyHome(enabled = !model.busy, onAdd = { choosingKind = true }, onImport = { askImport = true })
        } else {
            // Favourites stay on top either way; below them, what was used last, or the name order.
            val ordered = if (model.byName) summary.items else summary.items.sortedWith(
                compareBy<VaultItem>({ !it.favorite }, { -(summary.lastUsed[it.id]?.toEpochMilli() ?: Long.MIN_VALUE + 1) }, { it.title.lowercase() }),
            )
            val shown = ordered.filter { model.filter.accepts(it) && it.matches(model.query) }
            if (shown.isEmpty()) {
                Body(stringResource(R.string.home_no_match))
            } else if (model.byName || model.query.isNotBlank()) {
                SeriesCard(title = stringResource(R.string.home_group_all, shown.size), titleEnd = { SortSwitch(model) }) {
                    shown.forEachIndexed { i, item -> ItemRow(model, item, first = i == 0) }
                }
            } else {
                // Grouped: favourites, then what was used in the last week, then the rest by name.
                val weekAgo = Instant.now().minusSeconds(7 * 24 * 3600L)
                val (favorites, others) = shown.partition { it.favorite }
                val (recent, rest) = others.partition { (summary.lastUsed[it.id] ?: Instant.EPOCH).isAfter(weekAgo) }
                listOf(
                    favorites to R.string.home_group_favorite,
                    recent to R.string.home_group_recent,
                    rest.sortedBy { it.title.lowercase() } to R.string.home_group_rest,
                ).filter { it.first.isNotEmpty() }.forEachIndexed { at, (group, title) ->
                    // The order switch belongs to the whole list, so it sits by the first heading only.
                    SeriesCard(title = stringResource(title, group.size), titleEnd = { if (at == 0) SortSwitch(model) }) {
                        // The heading over the group already says that these are favourites.
                        group.forEachIndexed { i, item -> ItemRow(model, item, first = i == 0, star = false) }
                    }
                }
            }
        }
        if (summary.trashCount > 0) {
            LinkButton(stringResource(R.string.home_trash, summary.trashCount), enabled = !model.busy) { model.openTrash() }
        }
        NoticeBox(model)
    }
    val failures = summary.failures
    if (showFailures && failures != null) {
        val last = failures.timesMs.lastOrNull()?.let { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it)) } ?: "-"
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.home_failures_title)) },
            text = { Text(stringResource(R.string.home_failures_body, failures.count, last)) },
            confirmButton = {
                TextButton({
                    showFailures = false
                    model.failuresSeen()
                }) { Text(stringResource(R.string.action_ok)) }
            },
        )
    } else if (showPrevious) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.home_previous_title)) },
            text = { Text(stringResource(R.string.home_previous_body)) },
            confirmButton = {
                TextButton({
                    showPrevious = false
                    model.previousFileSeen()
                }) { Text(stringResource(R.string.action_ok)) }
            },
        )
    } else if (backupIntro) {
        AlertDialog(
            onDismissRequest = { backupIntro = false },
            title = { Text(stringResource(R.string.backup_intro_title)) },
            text = { Text(stringResource(R.string.backup_intro_body)) },
            confirmButton = {
                TextButton({
                    backupIntro = false
                    model.startBackup()
                }) { Text(stringResource(R.string.backup_intro_go)) }
            },
            dismissButton = { TextButton({ backupIntro = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    } else if (askImport) {
        ImportIntro(model) { askImport = false }
    } else if (choosingKind) {
        AlertDialog(
            onDismissRequest = { choosingKind = false },
            title = { Text(stringResource(R.string.home_add_title)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    for (kind in ItemKind.entries) {
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(CardShape).clickable(role = Role.Button) {
                                choosingKind = false
                                model.newItem(kind)
                            }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(kindIcon(kind) ?: LineIcons.Key, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(16.dp))
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(kindLabel(kind)), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text(stringResource(kindHint(kind)), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton({ choosingKind = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

/** The kinds of item this vault holds, as one row of choices under the search box. */
@Composable
private fun FilterRow(model: AppModel, summary: HomeSummary) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(end = HeaderEnd), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        for ((filter, label) in listOf(
            HomeFilter.ALL to R.string.home_filter_all,
            HomeFilter.FAVORITE to R.string.home_filter_favorite,
            HomeFilter.LOGIN to R.string.home_kind_login,
            HomeFilter.LIFE to R.string.home_kind_life,
            HomeFilter.DEVICE to R.string.home_kind_device,
            HomeFilter.NOTE to R.string.home_kind_note,
            HomeFilter.CARD to R.string.home_kind_card,
            HomeFilter.IDENTITY to R.string.home_kind_identity,
            HomeFilter.WIFI to R.string.home_kind_wifi,
            // Only the kinds this vault holds, so the row stays short.
        ).filter { (f, _) -> f == HomeFilter.ALL || f == model.filter || summary.items.any { f.accepts(it) } }) {
            ChoiceChip(stringResource(label), model.filter == filter) { model.filter = filter }
        }
    }
}

/** "By last use" or "by name", at the right end of the first heading. */
@Composable
private fun SortSwitch(model: AppModel) {
    val sortLabel = stringResource(R.string.home_sort_label)
    Row(
        Modifier.heightIn(min = 40.dp).clip(RoundedCornerShape(50)).clickable(role = Role.Button, onClickLabel = sortLabel) { model.byName = !model.byName }.padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(LineIcons.Sort, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(4.dp))
        Text(
            stringResource(if (model.byName) R.string.home_sort_name else R.string.home_sort_recent),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SmallButton(text: String, modifier: Modifier = Modifier, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, onClick: () -> Unit) {
    // A pale pill with blue words: a small action that belongs to the field above it.
    FilledTonalButton(
        onClick,
        modifier.heightIn(min = 40.dp),
        shape = RoundedCornerShape(50),
        contentPadding = PaddingValues(horizontal = 16.dp),
        colors = ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.primary),
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

/**
 * A field of the item as a row of the card: its name small and grey, the value in ink, and a hint
 * that tapping copies it. [onCopy] null makes it a plain line (address, notes).
 */
@Composable
private fun FieldRow(
    label: String,
    value: String,
    first: Boolean,
    hidden: Boolean = false,
    spokenWhenHidden: String = "",
    onCopy: (() -> Unit)?,
    trailing: @Composable () -> Unit = {},
) {
    val hint = stringResource(R.string.item_tap_to_copy)
    Column {
        if (!first) RowLine(16.dp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                Modifier
                    .weight(1f)
                    .heightIn(min = 62.dp)
                    .then(if (onCopy != null) Modifier.clickable(role = Role.Button, onClickLabel = hint, onClick = onCopy) else Modifier)
                    .semantics(mergeDescendants = true) { if (hidden) contentDescription = "$label, $spokenWhenHidden" }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    if (hidden) "●●●●●●●●" else value,
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = if (hidden) 11.sp else 15.5.sp,
                    fontFamily = if (hidden || label.isEmpty()) FontFamily.Monospace else null,
                    letterSpacing = if (hidden) 2.sp else 0.sp,
                )
            }
            trailing()
            if (onCopy != null) {
                IconButton(onCopy, Modifier.padding(end = 2.dp).size(48.dp)) {
                    Icon(LineIcons.Copy, hint, Modifier.size(18.dp), tint = Faint)
                }
            }
        }
    }
}

@Composable
internal fun ItemViewScreen(model: AppModel, item: VaultItem) {
    var shown by remember(item) { mutableStateOf(false) }
    BackHandler { model.goHome() }
    Page(
        item.title,
        busy = model.busy,
        header = {
            Row(Modifier.padding(top = 4.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Monogram(item, 40.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(item.title, style = MaterialTheme.typography.titleLarge, fontSize = 18.sp, lineHeight = 24.sp, modifier = Modifier.semantics { heading() })
                    Text(stringResource(kindLabel(item.kind)), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                // Editing sits at the top right, away from the copy buttons people use every day.
                HeaderText(stringResource(R.string.item_edit), enabled = !model.busy) { model.editItem(item) }
            }
        },
        bottom = {
            CopiedLine(model)
            QuietButton(stringResource(R.string.action_back), enabled = !model.busy) { model.goHome() }
        },
    ) {
        // A card's number and a Wi-Fi's name come before its PIN or password; other kinds after.
        val fieldsFirst = item.kind == ItemKind.CARD || item.kind == ItemKind.WIFI
        val extraCard: @Composable () -> Unit = {
            val extra = ItemTemplates.merged(item.kind, item.fields).filter { it.value.isNotEmpty() && it.name !in com.hacknyang.pvm.policy.WebAuthn.FIELD_NAMES }
            if (extra.isNotEmpty()) {
                SeriesCard {
                    extra.forEachIndexed { i, field ->
                        if (field.secret) {
                            var open by remember(item, field.name) { mutableStateOf(false) }
                            FieldRow(
                                field.name, field.value, first = i == 0,
                                hidden = !open, spokenWhenHidden = stringResource(R.string.item_hidden_password),
                                onCopy = { model.copyText(item, field.value) },
                            ) {
                                IconButton({ open = !open }, Modifier.size(48.dp)) {
                                    Icon(
                                        if (open) LineIcons.EyeOff else LineIcons.Eye,
                                        stringResource(if (open) R.string.item_hide else R.string.item_show),
                                        Modifier.size(18.dp),
                                        tint = Faint,
                                    )
                                }
                            }
                        } else {
                            FieldRow(field.name, field.value, first = i == 0, onCopy = { model.copyText(item, field.value) })
                        }
                    }
                }
            }
        }
        if (model.justSaved) Info(stringResource(R.string.item_saved))
        if (fieldsFirst) extraCard()
        val hasUser = item.kind.hasUsername && item.username.isNotEmpty()
        val hasPassword = item.kind.hasPassword && item.password.isNotEmpty()
        val hasUrl = item.kind.hasUrl && item.url.isNotEmpty()
        if (hasUser || hasPassword || hasUrl) {
            SeriesCard {
                if (hasUser) FieldRow(stringResource(R.string.item_username), item.username, first = true, onCopy = { model.copy(item, CopyWhat.USERNAME) })
                if (hasPassword) {
                    FieldRow(
                        stringResource(passwordLabel(item.kind)), item.password, first = !hasUser,
                        hidden = !shown, spokenWhenHidden = stringResource(R.string.item_hidden_password),
                        onCopy = { model.copy(item, CopyWhat.PASSWORD) },
                    ) {
                        IconButton({ shown = !shown }, Modifier.size(48.dp)) {
                            Icon(
                                if (shown) LineIcons.EyeOff else LineIcons.Eye,
                                stringResource(if (shown) R.string.item_hide else R.string.item_show),
                                Modifier.size(18.dp),
                                tint = Faint,
                            )
                        }
                    }
                }
                if (hasUrl) FieldRow(stringResource(R.string.item_url), item.url, first = !hasUser && !hasPassword, onCopy = null)
            }
            Text(stringResource(R.string.item_tap_to_copy), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 6.dp))
        }
        if (item.totp.isNotEmpty()) TotpCard(model, item)
        // The site's own "change password" page, by the standard /.well-known/change-password address.
        val site = if (item.kind == ItemKind.LOGIN && item.password.isNotEmpty()) com.hacknyang.pvm.policy.SiteMatch.domainOf(item)?.let { com.hacknyang.pvm.policy.SiteMatch.host(it) }?.takeIf { it.contains('.') } else null
        if (site != null) {
            val context = androidx.compose.ui.platform.LocalContext.current
            SeriesCard {
                SeriesRow(LineIcons.Key, stringResource(R.string.change_at_site), detail = stringResource(R.string.change_at_site_detail, site), first = true, chevron = true) {
                    runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse("https://$site/.well-known/change-password"))) }
                }
            }
        }
        com.hacknyang.pvm.policy.WebAuthn.Passkey.from(item.fields)?.let { pk ->
            SeriesCard { FieldRow(stringResource(R.string.item_passkey), stringResource(R.string.item_passkey_value, pk.rpId), first = true, onCopy = null) }
        }
        if (!fieldsFirst) extraCard()
        if (item.notes.isNotEmpty()) {
            SeriesCard { FieldRow(stringResource(R.string.item_notes), item.notes, first = true, onCopy = null) }
        }
        if (item.history.isNotEmpty()) {
            Text(stringResource(R.string.item_history, item.history.size), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        NoticeBox(model)
        SeriesCard {
            if (item.kind.hasUsername) {
                SeriesRow(LineIcons.Plus, stringResource(R.string.item_add_account), first = true, enabled = !model.busy) { model.newItemLike(item) }
            }
            SeriesRow(LineIcons.Star, stringResource(if (item.favorite) R.string.item_favorite_off else R.string.item_favorite_on), first = !item.kind.hasUsername, enabled = !model.busy) {
                model.setFavorite(item, !item.favorite)
            }
        }
    }
}

/**
 * The current two-step code, computed here from the stored key, with the seconds left. The code
 * changes every period; tapping copies it.
 */
@Composable
private fun TotpCard(model: AppModel, item: VaultItem) {
    val totp = remember(item.totp) { runCatching { Totp.parse(item.totp) }.getOrNull() }
    var now by remember { mutableLongStateOf(System.currentTimeMillis() / 1000) }
    LaunchedEffect(item.totp) {
        while (true) {
            now = System.currentTimeMillis() / 1000
            delay(1000L - System.currentTimeMillis() % 1000)
        }
    }
    SeriesCard {
        if (totp == null) {
            FieldRow(stringResource(R.string.item_totp), stringResource(R.string.item_totp_bad), first = true, onCopy = null)
        } else {
            val code = totp.code(now)
            val left = totp.secondsLeft(now)
            FieldRow(
                stringResource(R.string.item_totp),
                code.chunked(if (code.length == 8) 4 else 3).joinToString(" "),
                first = true,
                onCopy = { model.copyText(item, code) },
            ) {
                Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { left / totp.period.toFloat() },
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 2.dp,
                        color = if (left <= 5) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.outlineVariant,
                    )
                    Text("$left", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

/** Picks a generated password. What it shows lives only in this dialog. */
@Composable
private fun GeneratorDialog(onUse: (String) -> Unit, onClose: () -> Unit) {
    val state = remember { GeneratorState() }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.gen_title)) },
        text = { Column(Modifier.verticalScroll(rememberScrollState())) { GeneratorPanel(state) } },
        confirmButton = { TextButton({ onUse(state.made) }) { Text(stringResource(R.string.gen_use)) } },
        dismissButton = { TextButton(onClose) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
internal fun ItemEditScreen(model: AppModel, screen: Screen.ItemEdit) {
    val draft = screen.draft
    val original = screen.original
    val kind = screen.kind
    var shown by remember(screen) { mutableStateOf(original == null) }
    var needTitle by remember(screen) { mutableStateOf(false) }
    var askDiscard by remember(screen) { mutableStateOf(false) }
    var askTrash by remember(screen) { mutableStateOf(false) }
    var generating by remember(screen) { mutableStateOf(false) }
    var badTotp by remember(screen) { mutableStateOf(false) }
    var scanning by remember(screen) { mutableStateOf(false) }
    var qrMessage by remember(screen) { mutableStateOf<Int?>(null) }
    if (scanning) {
        QrScanner(
            onCode = { text ->
                scanning = false
                when {
                    text.startsWith("otpauth-migration:") -> qrMessage = R.string.qr_migration
                    runCatching { Totp.parse(text, issuer = draft.title.trim(), account = draft.username.trim()) }.isSuccess -> {
                        draft.totp = text
                        badTotp = false
                        if (draft.title.isBlank()) draft.title = Uri.parse(text).getQueryParameter("issuer").orEmpty()
                        qrMessage = R.string.qr_done
                    }
                    else -> qrMessage = R.string.qr_not_otp
                }
            },
            onClose = { scanning = false },
        )
        return
    }
    // A new item asks only for the essentials; address, notes and the two-step key open on request.
    var more by remember(screen) { mutableStateOf(original != null || draft.url.isNotEmpty() || draft.notes.isNotEmpty()) }
    val leave = { if (original != null) model.openItem(original) else model.goHome() }
    val back = { if (draft.differsFrom(original)) askDiscard = true else leave() }
    BackHandler(onBack = back)
    Page(
        stringResource(if (original == null) R.string.item_new_title else R.string.item_edit_title) + " · " + stringResource(kindLabel(kind)),
        busy = model.busy,
        bottom = {
            BigButton(stringResource(R.string.item_save), enabled = !model.busy) {
                if (draft.title.isBlank()) {
                    needTitle = true
                } else if (draft.totp.isNotBlank() && !Totp.isValid(draft.totp)) {
                    badTotp = true
                } else {
                    model.saveItem(
                        VaultItem(
                            id = original?.id ?: UUID.randomUUID(),
                            kind = kind,
                            title = draft.title.trim(),
                            username = if (kind.hasUsername) draft.username.trim() else "",
                            password = if (kind.hasPassword) draft.password else "",
                            url = if (kind.hasUrl) draft.url.trim() else "",
                            notes = draft.notes,
                            favorite = original?.favorite ?: false,
                            // Replaced with the real times when the item is saved.
                            createdAt = original?.createdAt ?: Instant.EPOCH,
                            modifiedAt = original?.modifiedAt ?: Instant.EPOCH,
                            fields = draft.storedFields(),
                            // A bare setup key is kept as the standard URI, named after the item.
                            totp = if (!kind.hasTotp || draft.totp.isBlank()) "" else Totp.parse(draft.totp, issuer = draft.title.trim(), account = draft.username.trim()).toUri(),
                        ),
                    )
                }
            }
            QuietButton(stringResource(R.string.action_cancel), enabled = !model.busy, onClick = back)
        },
    ) {
        Caution(stringResource(R.string.item_synthetic_warning))
        SecretField(stringResource(R.string.item_title), draft.title, FieldKind.PLAIN) {
            draft.title = it
            needTitle = false
        }
        if (needTitle) Warning(stringResource(R.string.item_need_title))
        // Name suggestions for a new login: the name only, never an address (no wrong site offered).
        if (original == null && kind == ItemKind.LOGIN) {
            val names = SiteNames.suggest(draft.title)
            if (names.isNotEmpty()) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (name in names) {
                        SuggestionChip(
                            onClick = {
                                draft.title = name
                                needTitle = false
                            },
                            label = { Text(name, style = MaterialTheme.typography.bodyMedium) },
                            shape = RoundedCornerShape(50),
                            border = null,
                            colors = SuggestionChipDefaults.suggestionChipColors(containerColor = MaterialTheme.colorScheme.primaryContainer, labelColor = MaterialTheme.colorScheme.primary),
                        )
                    }
                }
            }
        }
        if (kind.hasUsername) SecretField(stringResource(R.string.item_username), draft.username, FieldKind.PLAIN) { draft.username = it }
        draft.fields.forEachIndexed { i, field ->
            // A passkey's parts are kept as they are; they are not typed by hand.
            if (field.name in com.hacknyang.pvm.policy.WebAuthn.FIELD_NAMES) return@forEachIndexed
            SecretField(field.name, field.value, if (field.secret) FieldKind.PASSWORD_SHOWN else FieldKind.PLAIN) { draft.setField(i, it) }
        }
        if (kind.hasPassword) {
            SecretField(
                stringResource(passwordLabel(kind)),
                draft.password,
                if (shown) FieldKind.PASSWORD_SHOWN else FieldKind.PASSWORD_HIDDEN,
            ) { draft.password = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallButton(stringResource(if (shown) R.string.item_hide else R.string.item_show), Modifier.weight(1f), if (shown) LineIcons.EyeOff else LineIcons.Eye) { shown = !shown }
                SmallButton(stringResource(R.string.gen_action), Modifier.weight(1f), LineIcons.Wand) { generating = true }
            }
        }
        if (more) {
            if (kind.hasUrl) SecretField(stringResource(R.string.item_url), draft.url, FieldKind.PLAIN) { draft.url = it }
            if (kind.hasTotp) {
                SecretField(stringResource(R.string.item_totp_key), draft.totp, FieldKind.PLAIN) {
                    draft.totp = it
                    badTotp = false
                }
                Text(stringResource(R.string.item_totp_key_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                SmallButton(stringResource(R.string.qr_action), Modifier.fillMaxWidth(), LineIcons.Qr) { scanning = true }
                qrMessage?.let { if (it == R.string.qr_done) Info(stringResource(it)) else Warning(stringResource(it)) }
                if (badTotp) Warning(stringResource(R.string.item_totp_key_bad))
            }
            SecretField(stringResource(R.string.item_notes), draft.notes, FieldKind.MULTILINE) { draft.notes = it }
        } else {
            QuietButton("+ " + stringResource(R.string.item_more_fields)) { more = true }
        }
        NoticeBox(model)
        // Moving to the trash is kept at the far end of the edit page, never next to copy or edit.
        if (original != null) {
            Spacer(Modifier.heightIn(min = 24.dp))
            TextButton({ askTrash = true }, Modifier.fillMaxWidth().heightIn(min = 48.dp), enabled = !model.busy) {
                Text(stringResource(R.string.item_to_trash), color = MaterialTheme.colorScheme.error)
            }
        }
    }
    if (generating) {
        GeneratorDialog(
            onUse = {
                draft.password = it
                generating = false
            },
            onClose = { generating = false },
        )
    }
    if (askTrash && original != null) {
        AlertDialog(
            onDismissRequest = { askTrash = false },
            title = { Text(stringResource(R.string.item_trash_title)) },
            text = { Text(stringResource(R.string.item_trash_body, original.title)) },
            confirmButton = {
                TextButton({
                    askTrash = false
                    model.moveToTrash(original)
                }) { Text(stringResource(R.string.item_to_trash)) }
            },
            dismissButton = { TextButton({ askTrash = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
    if (askDiscard) {
        AlertDialog(
            onDismissRequest = { askDiscard = false },
            title = { Text(stringResource(R.string.item_discard_title)) },
            text = { Text(stringResource(R.string.item_discard_body)) },
            confirmButton = {
                TextButton({
                    askDiscard = false
                    leave()
                }) { Text(stringResource(R.string.item_discard_confirm)) }
            },
            dismissButton = { TextButton({ askDiscard = false }) { Text(stringResource(R.string.item_discard_stay)) } },
        )
    }
}

@Composable
internal fun TrashScreen(model: AppModel, items: List<VaultItem>) {
    BackHandler { model.goHome() }
    Page(
        stringResource(R.string.trash_title),
        busy = model.busy,
        bottom = { QuietButton(stringResource(R.string.action_back), enabled = !model.busy) { model.goHome() } },
    ) {
        Body(stringResource(if (items.isEmpty()) R.string.trash_empty else R.string.trash_body))
        if (items.isNotEmpty()) {
            SeriesCard {
                items.forEachIndexed { i, item ->
                    if (i > 0) RowLine(RowTextStart)
                    Row(Modifier.heightIn(min = 66.dp).padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Monogram(item)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(kindLabel(item.kind)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        SmallButton(stringResource(R.string.trash_restore)) { model.restoreFromTrash(item) }
                    }
                }
            }
        }
        NoticeBox(model)
    }
}

/** A picture for the kinds that are not a site or an app; null means "show the first letter". */
private fun kindIcon(kind: ItemKind): ImageVector? = when (kind) {
    ItemKind.LOGIN -> null
    ItemKind.LIFE -> LineIcons.Door
    ItemKind.DEVICE -> LineIcons.Phone
    ItemKind.NOTE -> LineIcons.Note
    ItemKind.CARD -> LineIcons.Card
    ItemKind.IDENTITY -> LineIcons.Id
    ItemKind.WIFI -> LineIcons.Wifi
}

/**
 * The site's icon, the kind's icon or the first letter in a small pale circle. One tint for all:
 * the only colours of the list are the sites' own icons, when they are turned on.
 */
@Composable
internal fun Monogram(item: VaultItem, size: Dp = 28.dp) {
    val domain = if (SiteIcons.enabled.value && item.kind == ItemKind.LOGIN) com.hacknyang.pvm.policy.SiteMatch.domainOf(item) else null
    LaunchedEffect(domain) { SiteIcons.request(domain) }
    val icon = domain?.let { SiteIcons.icons[it.lowercase()] }
    if (icon != null) {
        Box(Modifier.size(size).background(Color.White, RoundedCornerShape(size * 0.22f)), contentAlignment = Alignment.Center) {
            Image(icon, null, Modifier.size(size * 0.86f))
        }
        return
    }
    Box(Modifier.size(size).background(MaterialTheme.colorScheme.primaryContainer, CircleShape), contentAlignment = Alignment.Center) {
        val picture = kindIcon(item.kind)
        if (picture != null) {
            Icon(picture, null, Modifier.size(size * 0.57f), tint = MaterialTheme.colorScheme.primary)
        } else {
            // Drawn to the circle, not to the reading size: at 200 % letters it would no longer fit.
            val letter = item.title.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
            val fit = with(LocalDensity.current) { (size * 0.45f).toSp() }
            Text(letter, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, fontSize = fit, lineHeight = fit)
        }
    }
}

/** No items yet: Volt at his desk, one line, and the two ways to begin. */
@Composable
private fun EmptyHome(enabled: Boolean, onAdd: () -> Unit, onImport: () -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        MascotScene(Modifier.fillMaxWidth())
        Spacer(Modifier.height(26.dp))
        Text(stringResource(R.string.home_empty_title), style = MaterialTheme.typography.titleLarge, fontSize = 18.sp, lineHeight = 24.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(5.dp))
        Text(stringResource(R.string.home_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        Button(onAdd, Modifier.heightIn(min = 44.dp), enabled = enabled, shape = RoundedCornerShape(50), contentPadding = PaddingValues(start = 18.dp, end = 22.dp)) {
            Icon(LineIcons.Plus, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.home_empty_add))
        }
        TextButton(onImport, Modifier.heightIn(min = 48.dp), enabled = enabled) { Text(stringResource(R.string.import_action)) }
    }
}
