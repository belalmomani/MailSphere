package com.mailsphere.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mailsphere.app.data.Deleter
import com.mailsphere.app.data.MailDb
import com.mailsphere.app.data.Organizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Sender rules: every message from these senders (in that account) counts as important. */
@Composable
fun ImportantSendersScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var rules by remember { mutableStateOf<List<Triple<String, String, String>>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    var version by remember { mutableIntStateOf(0) }
    LaunchedEffect(version) {
        rules = withContext(Dispatchers.IO) { MailDb.get(ctx).importantRules() }
        loaded = true
    }
    Column(Modifier.fillMaxSize().screenInsets(bottom = true)) {
        ScreenHeader(
            tr("المرسلون المهمون", "Important senders"),
            tr("كل رسائل هؤلاء المرسلين تُعدّ مهمة", "All messages from these senders count as important"),
            onBack
        )
        if (loaded && rules.isEmpty()) {
            EmptyState(
                Icons.Filled.Star, tr("لا توجد قواعد بعد", "No rules yet"),
                tr("افتح رسالة واضغط «كل رسائل المرسل مهمة» لإضافة مرسل هنا. ويمكنك استثناء رسالة واحدة بزر «ليست مهمة» داخلها.",
                    "Open a message and tap “Sender is always important” to add a sender here. You can exclude a single message with “Not important” inside it.")
            )
        }
        LazyColumn {
            items(rules) { (account, skey, label) ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(label.firstOrNull()?.uppercase() ?: "?", Color(0xFFF59E0B), 40.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(label.ifBlank { skey }, fontWeight = FontWeight.SemiBold)
                        Text(account, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = {
                        scope.launch {
                            withContext(Dispatchers.IO) { MailDb.get(ctx).setRule(account, skey, label, false); Deleter.touch() }
                            version++
                        }
                    }) { Icon(Icons.Filled.Delete, tr("إزالة", "Remove"), tint = MaterialTheme.colorScheme.error) }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            }
        }
    }
}

/** Choose another category for a sender (existing or a new custom one). Moves its past and future messages. */
@Composable
fun MoveSenderDialog(skey: String, onDismiss: () -> Unit, onMoved: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var newName by remember { mutableStateOf("") }
    val cats = remember { Organizer.allCategories() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("نقل الجهة إلى تصنيف", "Move sender to a category")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                cats.forEach { c ->
                    TextButton(onClick = {
                        scope.launch {
                            withContext(Dispatchers.IO) { MailDb.get(ctx).moveSender(skey, c.key); Deleter.touch() }
                            onMoved()
                        }
                    }) { Text(c.title.t()) }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = newName, onValueChange = { newName = it }, singleLine = true,
                    label = { Text(tr("تصنيف جديد", "New category")) }
                )
                TextButton(
                    enabled = newName.isNotBlank(),
                    onClick = {
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                val db = MailDb.get(ctx)
                                val key = db.addCustomCategory(newName.trim())
                                db.moveSender(skey, key)
                                Deleter.touch()
                            }
                            onMoved()
                        }
                    }
                ) { Text(tr("إنشاء ونقل", "Create and move")) }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("إلغاء", "Cancel")) } }
    )
}
