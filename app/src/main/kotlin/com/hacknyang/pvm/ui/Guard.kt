package com.hacknyang.pvm.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hacknyang.pvm.R
import com.hacknyang.pvm.domain.VaultItem
import com.hacknyang.pvm.keys.KeystoreDeviceKey
import com.hacknyang.pvm.policy.PasswordHealth
import org.json.JSONObject

/**
 * The public verification record, built from TEST_MATRIX by scripts/make-security-status.ps1 and
 * shipped as an asset. The screen only reads it: nothing here checks or scores anything.
 */
class GuardRecord(
    val version: String,
    val commit: String,
    val checkedOn: String,
    val unitTests: Int,
    val claims: Map<String, String>,
    val areas: List<GuardArea>,
    val fixed: List<String>,
) {
    /** A promise or card that depends on a check is shown only once that check passed. */
    fun verified(claim: String) = claims[claim] == OK

    companion object {
        const val OK = "ok"

        /** Null when the file is missing or unreadable; the screen then says the record is missing. */
        fun load(context: Context): GuardRecord? = try {
            val o = JSONObject(context.assets.open("security_status.json").bufferedReader(Charsets.UTF_8).use { it.readText() })
            val claims = o.getJSONObject("claims").let { c -> c.keys().asSequence().associateWith { c.getString(it) } }
            val areas = o.getJSONArray("areas").let { a ->
                (0 until a.length()).map { i ->
                    val x = a.getJSONObject(i)
                    GuardArea(x.getString("title"), x.getString("status"), x.optString("what"), x.optString("how"), x.optString("pending"))
                }
            }
            val fixed = o.getJSONArray("fixed").let { a -> (0 until a.length()).map { a.getString(it) } }
            GuardRecord(o.getString("version"), o.getString("commit"), o.getString("checked_on"), o.getInt("unit_tests"), claims, areas, fixed)
        } catch (e: Exception) {
            null
        }
    }
}

class GuardArea(val title: String, val status: String, val what: String, val how: String, val pending: String)

/** How each state of the record looks: a shape and a colour, never colour alone. */
private enum class Mark(val key: String, val label: Int) {
    OK("ok", R.string.guard_mark_ok),
    FAIL("fail", R.string.guard_mark_fail),
    PENDING("pending", R.string.guard_mark_pending),
    BLOCKED("blocked", R.string.guard_mark_blocked),
    RISK("risk", R.string.guard_mark_risk),
    NA("na", R.string.guard_mark_na);

    companion object {
        fun of(key: String) = entries.firstOrNull { it.key == key } ?: PENDING
    }
}

@Composable
private fun markLook(mark: Mark): Pair<ImageVector, Color> = when (mark) {
    Mark.OK -> LineIcons.Check to Brand.Good
    Mark.FAIL -> LineIcons.Alert to MaterialTheme.colorScheme.error
    Mark.PENDING -> LineIcons.Clock to MaterialTheme.colorScheme.onSurfaceVariant
    Mark.BLOCKED -> LineIcons.Lock to MaterialTheme.colorScheme.onSurfaceVariant
    Mark.RISK -> LineIcons.Alert to MaterialTheme.colorScheme.primary
    Mark.NA -> LineIcons.Info to MaterialTheme.colorScheme.onSurfaceVariant
}

/** A section heading on the pale page, larger than a card title: the page reads in parts. */
@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(start = 4.dp, top = 12.dp).semantics { heading() },
    )
}

/**
 * A row that opens in place: plain words first, the technical names or the details only when asked.
 * The chevron turns to show that it opened.
 */
@Composable
internal fun OpenRow(icon: ImageVector, tint: Color, title: String, line: String?, first: Boolean, more: @Composable () -> Unit) {
    var open by rememberSaveable(title) { mutableStateOf(false) }
    Column {
        if (!first) RowLine(RowTextStart)
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.Button) { open = !open }.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size(20.dp), tint = tint) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                if (line != null) Text(line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(LineIcons.ChevronRight, null, Modifier.padding(start = 8.dp).size(18.dp).rotate(if (open) 90f else 0f), tint = Faint)
        }
        if (open) Column(Modifier.padding(start = RowTextStart, end = 14.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { more() }
    }
}

@Composable
private fun SmallGrey(text: String) = Text(text, Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun Labeled(label: String, text: String) {
    if (text.isBlank()) return
    Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** A count of one state: the mark, its word and the number. No score, no percentage, no ring. */
@Composable
private fun CountChip(mark: Mark, count: Int) {
    val (icon, tint) = markLook(mark)
    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surface) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(16.dp), tint = tint)
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.guard_count, stringResource(mark.label), count), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

private class TechCard(val icon: ImageVector, val title: Int, val line: Int, val names: Int, val claim: String? = null)

private val techCards = listOf(
    TechCard(LineIcons.Lock, R.string.tech_aes_title, R.string.tech_aes_line, R.string.tech_aes_names),
    TechCard(LineIcons.Clock, R.string.tech_kdf_title, R.string.tech_kdf_line, R.string.tech_kdf_names),
    TechCard(LineIcons.Key, R.string.tech_hkdf_title, R.string.tech_hkdf_line, R.string.tech_hkdf_names),
    TechCard(LineIcons.Shield, R.string.tech_chip_title, R.string.tech_chip_line, R.string.tech_chip_names, "device_binding_strongbox"),
    TechCard(LineIcons.Fingerprint, R.string.tech_bio_title, R.string.tech_bio_line, R.string.tech_bio_names, "fingerprint_strong"),
    TechCard(LineIcons.EyeOff, R.string.tech_screen_title, R.string.tech_screen_line, R.string.tech_screen_names, "screen_capture_block"),
    TechCard(LineIcons.Copy, R.string.tech_clip_title, R.string.tech_clip_line, R.string.tech_clip_names),
    TechCard(LineIcons.Download, R.string.tech_backup_title, R.string.tech_backup_line, R.string.tech_backup_names),
    TechCard(LineIcons.Wand, R.string.tech_gen_title, R.string.tech_gen_line, R.string.tech_gen_names),
    TechCard(LineIcons.Box, R.string.tech_libs_title, R.string.tech_libs_line, R.string.tech_libs_names),
)

/**
 * The security tab. First the passwords themselves, one card per problem, as on the watch pages of
 * other password apps (ADR-027). Below them how the app protects the vault: what this phone reports
 * now, five plain promises, the techniques, the verification record and the honest limits. A promise
 * that rests on a check is shown only when the shipped record says that check passed.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GuardScreen(model: AppModel, status: SecurityStatus, record: GuardRecord?, appVersion: String, health: PasswordHealth.Report) {
    var showNames by remember { mutableStateOf(false) }
    BackHandler { model.goHome() }
    Page(
        stringResource(R.string.tab_guard),
        busy = model.busy,
        header = {
            TitleRow(stringResource(R.string.tab_guard))
            if (health.checked > 0) {
                Text(
                    stringResource(R.string.health_looked, health.checked),
                    Modifier.padding(bottom = 4.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        bottom = null,
        tabs = { TabBar(model, Tab.GUARD) },
    ) {
        // 0. The passwords themselves, checked on the phone.
        HealthSection(model, health)

        SectionTitle(stringResource(R.string.guard_title))
        SmallGrey(stringResource(R.string.guard_lead))

        // 1. This phone, now.
        StatusCard(status, showNames)
        SmallGrey(stringResource(R.string.guard_now_body))
        QuietButton(stringResource(if (showNames) R.string.status_detail_hide else R.string.status_detail_show)) { showNames = !showNames }

        // 2. Promises.
        SectionTitle(stringResource(R.string.guard_promise_title))
        val strongbox = status.keyLevel == KeystoreDeviceKey.Level.STRONGBOX
        val promises = buildList {
            add(Triple(LineIcons.Globe, R.string.promise_offline_title, stringResource(R.string.promise_offline_body)))
            add(Triple(LineIcons.Lock, R.string.promise_locked_title, stringResource(R.string.promise_locked_body)))
            if (record?.verified("device_binding_strongbox") == true && strongbox) {
                add(Triple(LineIcons.Shield, R.string.promise_device_title, stringResource(R.string.promise_device_body)))
            }
            if (record?.verified("screen_capture_block") == true) {
                val lock = if (record.verified("lock_on_leave")) " " + stringResource(R.string.promise_screen_lock) else ""
                add(Triple(LineIcons.EyeOff, R.string.promise_screen_title, stringResource(R.string.promise_screen_body) + lock))
            }
            val apps = stringResource(if (record?.verified("keepassdx_opens_backup") == true) R.string.promise_backup_apps_both else R.string.promise_backup_apps_pc)
            add(Triple(LineIcons.Download, R.string.promise_backup_title, stringResource(R.string.promise_backup_body, apps)))
        }
        SeriesCard {
            promises.forEachIndexed { i, (icon, title, body) -> SeriesRow(icon, stringResource(title), body, first = i == 0) }
        }

        // 3. Techniques: plain title, one line, the real names when opened.
        SectionTitle(stringResource(R.string.guard_tech_title))
        SmallGrey(stringResource(R.string.guard_tech_body))
        SeriesCard {
            techCards.filter { (it.claim == null || record?.verified(it.claim) == true) && (it.claim != "device_binding_strongbox" || strongbox) }.forEachIndexed { i, card ->
                OpenRow(card.icon, MaterialTheme.colorScheme.primary, stringResource(card.title), stringResource(card.line), first = i == 0) {
                    Text(stringResource(card.names), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // 4. The verification record.
        SectionTitle(stringResource(R.string.guard_record_title))
        if (record == null) {
            Caution(stringResource(R.string.guard_record_missing))
        } else {
            if (record.version != appVersion) Caution(stringResource(R.string.guard_record_old, record.version))
            SmallGrey(stringResource(R.string.guard_record_summary, record.version, record.checkedOn, record.unitTests))
            val counts = record.areas.groupingBy { Mark.of(it.status) }.eachCount()
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Mark.entries.forEach { m -> counts[m]?.let { CountChip(m, it) } }
            }
            SeriesCard {
                record.areas.forEachIndexed { i, area ->
                    val mark = Mark.of(area.status)
                    val (icon, tint) = markLook(mark)
                    OpenRow(icon, tint, area.title, stringResource(mark.label), first = i == 0) {
                        Labeled(stringResource(R.string.guard_area_what), area.what)
                        Labeled(stringResource(R.string.guard_area_how), area.how)
                        Labeled(stringResource(R.string.guard_area_pending), area.pending)
                    }
                }
            }
            if (record.fixed.isNotEmpty()) {
                SeriesCard(title = stringResource(R.string.guard_fixed_title)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        record.fixed.forEach { line ->
                            Row {
                                Icon(LineIcons.Check, null, Modifier.padding(top = 2.dp).size(16.dp), tint = Brand.Good)
                                Spacer(Modifier.width(10.dp))
                                Text(line, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
        // Not hidden and not small: the record is AI cross-review and automatic tools, not an audit.
        Text(stringResource(R.string.guard_no_audit), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 4.dp))

        // 5. Honest limits, as plainly as the promises.
        SectionTitle(stringResource(R.string.guard_limits_title))
        SeriesCard {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(R.string.limit_digits, R.string.limit_card, R.string.limit_backup, R.string.limit_rooted, R.string.limit_keyboard).forEach {
                    Row {
                        Text("•", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(it), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
        SmallGrey(stringResource(R.string.guard_footer, appVersion, record?.commit ?: "-"))
    }
}

/** The four lines of section 1, read from the system each time the page opens. */
@Composable
private fun StatusCard(status: SecurityStatus, showNames: Boolean) {
    val home = status.home
    SeriesCard(title = stringResource(R.string.guard_now_title)) {
        StatusRow(
            status.internet != null,
            stringResource(when (status.internet) { false -> R.string.guard_now_internet_ok; true -> R.string.status_internet_present; null -> R.string.status_internet_unknown }),
            "android.permission.INTERNET",
            showNames,
            first = true,
        )
        val (keyOk, keyText, keyDetail) = when (status.keyLevel) {
            null -> Triple(false, stringResource(R.string.guard_now_key_unbound), null)
            KeystoreDeviceKey.Level.STRONGBOX -> Triple(true, stringResource(R.string.status_key_chip), "StrongBox")
            KeystoreDeviceKey.Level.TEE -> Triple(true, stringResource(R.string.status_key_area), "TEE (Trusted Execution Environment)")
            KeystoreDeviceKey.Level.SOFTWARE -> Triple(false, stringResource(R.string.status_key_software), "Software")
            KeystoreDeviceKey.Level.UNKNOWN -> Triple(null, stringResource(R.string.status_key_unknown), null)
        }
        StatusRow(keyOk, keyText, keyDetail, showNames)
        StatusRow(home.cardConfirmed, stringResource(if (home.cardConfirmed) R.string.home_status_card_ok else R.string.home_status_card_missing), null, showNames)
        val last = home.lastBackup?.savedAt?.let { java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT).format(java.util.Date(it.toEpochMilli())) }
        when {
            !home.cardConfirmed -> StatusRow(false, stringResource(R.string.backup_status_need_card), null, showNames)
            last == null -> StatusRow(false, stringResource(R.string.backup_status_none), null, showNames)
            home.changedSinceBackup -> StatusRow(false, stringResource(R.string.backup_status_changed, last), null, showNames)
            else -> StatusRow(true, stringResource(R.string.backup_status_ok, last), null, showNames)
        }
    }
}

/**
 * One kind of problem: how many, what it is, why it matters, and the items themselves once asked
 * for. [alarm] turns the card red and is for passwords found in a leak, nothing else.
 */
@Composable
private fun WatchCard(count: Int, title: String, why: String, hint: String?, icon: ImageVector, alarm: Boolean = false, rows: @Composable ColumnScope.() -> Unit) {
    var open by rememberSaveable(title) { mutableStateOf(false) }
    val ground = if (alarm) Brand.Danger else MaterialTheme.colorScheme.surface
    val ink = if (alarm) Color.White else MaterialTheme.colorScheme.onSurface
    val quiet = if (alarm) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
    val act = if (alarm) Color.White else MaterialTheme.colorScheme.primary
    Surface(shape = CardShape, color = ground, modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 13.dp)) {
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) { heading() }) {
                    Text("$count", fontSize = 30.sp, lineHeight = 35.sp, fontWeight = FontWeight.Bold, color = ink)
                    Spacer(Modifier.height(6.dp))
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = ink)
                    Text(why, style = MaterialTheme.typography.bodyMedium, color = quiet)
                }
                // Drawn large and thin, so pale that it reads as a picture and not as a second signal.
                Icon(icon, null, Modifier.padding(start = 12.dp).size(44.dp), tint = act.copy(alpha = if (alarm) 0.5f else 0.28f))
            }
            HorizontalDivider(color = if (alarm) Color.White.copy(alpha = 0.2f) else MaterialTheme.colorScheme.outlineVariant)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) { open = !open }.padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(if (open) R.string.health_items_hide else R.string.health_items_show),
                    style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = act,
                )
            }
            if (open) {
                Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    rows()
                    if (hint != null) {
                        RowLine(0.dp)
                        Text(hint, Modifier.padding(horizontal = 18.dp, vertical = 12.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/** The items of a watch card; tapping one opens it, where its password can be changed. */
@Composable
private fun WatchItem(model: AppModel, item: VaultItem, detail: String?, first: Boolean) {
    Column {
        if (!first) RowLine(RowTextStart)
        Row(
            Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(role = Role.Button) { model.openItem(item) }.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Monogram(item)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(item.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                if (!detail.isNullOrEmpty()) Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(LineIcons.ChevronRight, null, Modifier.padding(start = 8.dp).size(18.dp), tint = Faint)
        }
    }
}

/**
 * The passwords of this vault: a card for each problem found, the worst first, then one card with
 * what was checked and is fine, then the two checks that use the internet and so wait for a tap.
 */
@Composable
private fun HealthSection(model: AppModel, health: PasswordHealth.Report) {
    if (health.checked == 0) {
        SmallGrey(stringResource(R.string.health_none))
        return
    }
    val breach = model.breach
    val news = model.news
    val leaked = (breach as? AppModel.Breach.Done)?.result
    if (leaked != null && leaked.found.isNotEmpty()) {
        WatchCard(leaked.found.size, stringResource(R.string.breach_card), stringResource(R.string.breach_card_line), stringResource(R.string.breach_found_hint), LineIcons.LockOpen, alarm = true) {
            leaked.found.forEachIndexed { i, (item, times) -> WatchItem(model, item, stringResource(R.string.breach_times, times), first = i == 0) }
        }
    }
    val compared = (news as? AppModel.News.Done)?.compared
    if (compared != null && compared.unchanged.isNotEmpty()) {
        WatchCard(compared.unchanged.size, stringResource(R.string.news_card), stringResource(R.string.news_card_line), stringResource(R.string.news_breached_hint), LineIcons.Globe) {
            BreachedItems(model, compared.unchanged)
        }
    }
    if (compared != null && compared.unknown.isNotEmpty()) {
        WatchCard(compared.unknown.size, stringResource(R.string.news_unknown_card), stringResource(R.string.news_unknown_line), stringResource(R.string.news_unknown_hint), LineIcons.Globe) {
            BreachedItems(model, compared.unknown)
        }
    }
    val local = listOf(
        LocalCheck(health.reused.flatten(), R.string.health_reused, R.string.health_reused_line, R.string.health_reused_hint, LineIcons.Copy),
        LocalCheck(health.weak, R.string.health_weak, R.string.health_weak_line, R.string.health_weak_hint, LineIcons.Gauge),
        LocalCheck(health.old, R.string.health_old, R.string.health_old_line, R.string.health_old_hint, LineIcons.History),
    )
    for (check in local) {
        if (check.items.isEmpty()) continue
        WatchCard(check.items.size, stringResource(check.title), stringResource(check.why), stringResource(check.hint), check.icon) {
            check.items.forEachIndexed { i, item -> WatchItem(model, item, item.username, first = i == 0) }
        }
    }
    // Checked and fine: a tick and words, one quiet row each. A check that has not run is not in here.
    val passed = buildList {
        if (local.all { it.items.isEmpty() }) add(stringResource(R.string.health_summary_ok) to stringResource(R.string.health_summary_detail))
        else local.filter { it.items.isEmpty() }.forEach { add(stringResource(it.title) to stringResource(R.string.health_zero)) }
        if (leaked != null && leaked.found.isEmpty() && leaked.complete) add(stringResource(R.string.breach_card) to stringResource(R.string.breach_none, leaked.checked))
        if (compared != null && compared.compared > 0 && compared.unchanged.isEmpty() && compared.unknown.isEmpty()) add(stringResource(R.string.news_card) to stringResource(R.string.news_no_breach, compared.compared))
    }
    if (passed.isNotEmpty()) {
        SeriesCard { passed.forEachIndexed { i, (title, line) -> SeriesRow(LineIcons.Check, title, line, first = i == 0, tint = Brand.Good) } }
    }
    if (news is AppModel.News.Done && news.canAddCodes.isNotEmpty()) {
        WatchCard(news.canAddCodes.size, stringResource(R.string.news_codes_card), stringResource(R.string.news_codes_line), stringResource(R.string.news_codes_hint), LineIcons.Shield) {
            news.canAddCodes.forEachIndexed { i, item -> WatchItem(model, item, item.username, first = i == 0) }
        }
    }
    if (compared != null && compared.compared == 0) SmallGrey(stringResource(R.string.news_nothing_to_compare))
    if (breach == AppModel.Breach.Failed || news == AppModel.News.Failed) Warning(stringResource(R.string.breach_failed))
    // Both run only on a tap, and each says exactly what leaves the phone.
    val askBreach = breach == null || leaked?.complete == false || breach == AppModel.Breach.Failed || breach == AppModel.Breach.Checking
    val askNews = news == null || news == AppModel.News.Failed || news == AppModel.News.Loading
    if (askBreach || askNews) {
        SeriesCard(title = stringResource(R.string.health_online)) {
            if (askBreach) {
                val running = breach == AppModel.Breach.Checking
                SeriesRow(LineIcons.LockOpen, stringResource(R.string.breach_action), stringResource(if (running) R.string.breach_checking else R.string.breach_what_leaves), first = true, enabled = !model.busy && !running, chevron = !running) { model.checkBreaches() }
            }
            if (askNews) {
                val running = news == AppModel.News.Loading
                SeriesRow(LineIcons.Globe, stringResource(R.string.news_action), stringResource(if (running) R.string.news_loading else R.string.news_what), first = !askBreach, enabled = !model.busy && !running, chevron = !running) { model.loadSiteNews() }
            }
        }
    }
    SmallGrey(stringResource(R.string.health_body))
    if (news is AppModel.News.Done) SmallGrey(stringResource(R.string.news_sources))
}

@Composable
private fun BreachedItems(model: AppModel, items: List<Pair<VaultItem, com.hacknyang.pvm.policy.SiteNews.Breach>>) {
    items.forEachIndexed { i, (item, b) ->
        val date = java.time.format.DateTimeFormatter.ofPattern("yyyy년 M월").withZone(java.time.ZoneId.systemDefault()).format(b.added)
        WatchItem(model, item, stringResource(R.string.news_breached_line, b.title, date), first = i == 0)
    }
}

private class LocalCheck(val items: List<VaultItem>, val title: Int, val why: Int, val hint: Int, val icon: ImageVector)
