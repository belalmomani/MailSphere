package com.mailsphere.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mailsphere.app.data.MailDb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class SubRow(val key: String, val label: String, val count: Int, val muted: Boolean)

/**
 * Newsletter senders (from the on-device "newsletters" category) plus every muted sender, with a switch to
 * mute/unmute new-mail notifications. Muting only stops the notification; mail still arrives normally.
 * This does NOT unsubscribe you from a newsletter.
 */
@Composable
fun SubscriptionsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var rows by remember { mutableStateOf<List<SubRow>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    var version by remember { mutableIntStateOf(0) }

    LaunchedEffect(version) {
        rows = withContext(Dispatchers.IO) {
            val db = MailDb.get(ctx)
            val muted = db.mutedList().toMap()
            val news = db.groupsInCategory("newsletters")
            val out = LinkedHashMap<String, SubRow>()
            news.forEach { g -> out[g.key] = SubRow(g.key, g.label.ifBlank { g.key }, g.count, g.key in muted) }
            muted.forEach { (k, label) -> if (k !in out) out[k] = SubRow(k, label.ifBlank { k }, 0, true) }
            out.values.sortedWith(compareByDescending<SubRow> { it.muted }.thenByDescending { it.count })
        }
        loaded = true
    }

    Column(Modifier.fillMaxSize().screenInsets(bottom = true)) {
        ScreenHeader(
            tr("النشرات والجهات المكتومة", "Newsletters & muted senders"),
            tr("كتم الإشعارات فقط — الرسائل تصل كالمعتاد", "Mutes notifications only — mail still arrives"),
            onBack
        )
        if (loaded && rows.isEmpty()) {
            EmptyState(
                Icons.Filled.NotificationsOff, tr("لا توجد جهات بعد", "Nothing here yet"),
                tr("بعد ترتيب بريدك تظهر هنا جهات النشرات. ويمكنك كتم أي مرسل من داخل رسالته.",
                    "After your mail is organized, newsletter senders appear here. You can also mute any sender from inside a message.")
            )
        }
        LazyColumn {
            items(rows, key = { it.key }) { r ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(r.label.firstOrNull()?.uppercase() ?: "?", Color(0xFFEAB308), 40.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(r.label, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (r.muted) tr("الإشعارات مكتومة", "Notifications muted")
                            else tr("${r.count} رسالة", "${r.count} messages"),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = r.muted, onCheckedChange = { on ->
                        scope.launch {
                            withContext(Dispatchers.IO) { MailDb.get(ctx).setMuted(r.key, r.label, on) }
                            version++
                        }
                    })
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            }
        }
    }
}
