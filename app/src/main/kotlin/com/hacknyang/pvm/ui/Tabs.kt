package com.hacknyang.pvm.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hacknyang.pvm.R

/** The four places of an open vault. Lock stays at the top of the vault tab, never down here. */
enum class Tab { VAULT, MAKE, GUARD, SETTINGS }

/**
 * A slim white bar of four tabs, down to the edge of the screen. The current one is blue and
 * bolder, and the selection is also announced, so colour is never the only signal.
 */
@Composable
internal fun TabBar(model: AppModel, current: Tab) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(Modifier.fillMaxWidth().navigationBarsPadding().heightIn(min = 56.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                for ((tab, icon, label) in listOf(
                    Triple(Tab.VAULT, LineIcons.Key, R.string.tab_vault),
                    Triple(Tab.MAKE, LineIcons.Wand, R.string.tab_make),
                    Triple(Tab.GUARD, LineIcons.Shield, R.string.tab_guard),
                    Triple(Tab.SETTINGS, LineIcons.Gear, R.string.tab_settings),
                )) {
                    TabItem(icon, stringResource(label), tab == current, enabled = !model.busy, modifier = Modifier.weight(1f)) {
                        if (tab != current) {
                            when (tab) {
                                Tab.VAULT -> model.goHome()
                                Tab.MAKE -> model.openGenerator()
                                Tab.GUARD -> model.openGuard()
                                Tab.SETTINGS -> model.openSettings()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabItem(icon: ImageVector, label: String, selected: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier
            .clickable(enabled = enabled, role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(icon, null, Modifier.size(22.dp), tint = tint)
        Text(label, fontSize = 11.5.sp, lineHeight = 16.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, color = tint, maxLines = 1)
    }
}
