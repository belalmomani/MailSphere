package com.mailsphere.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mailsphere.app.data.AccountStore
import com.mailsphere.app.data.DemoMail
import com.mailsphere.app.data.ImapClient
import com.mailsphere.app.data.OAuth
import com.mailsphere.app.data.toDemoMail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun roleTitle(role: String, fullName: String): String = when (role) {
    "inbox" -> tr("صندوق الوارد", "Inbox")
    "sent" -> tr("المرسلة", "Sent")
    "drafts" -> tr("المسودات", "Drafts")
    "archive" -> tr("الأرشيف", "Archive")
    "all" -> tr("كل البريد", "All Mail")
    "junk" -> tr("البريد المزعج", "Spam")
    "trash" -> tr("المهملات", "Trash")
    "important" -> tr("المهمة", "Important")
    "flagged" -> tr("المميّزة بنجمة", "Starred")
    else -> fullName
}

/** Lists the real server mailboxes of every connected account (live, read-only). */
@Composable
fun MailboxesList(onOpenBox: (String, String) -> Unit) {
    val ctx = LocalContext.current
    val accounts = remember { AccountStore.list(ctx) }
    var folders by remember { mutableStateOf<Map<String, List<ImapClient.FolderInfo>>>(emptyMap()) }
    var errors by remember { mutableStateOf<List<String>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var retry by remember { mutableIntStateOf(0) }
    LaunchedEffect(retry) {
        loading = true
        val map = mutableMapOf<String, List<ImapClient.FolderInfo>>()
        val errs = mutableListOf<String>()
        withContext(Dispatchers.IO) {
            for (acc in accounts) {
                try {
                    val token = if (acc.authState != null) OAuth.accessToken(ctx, acc) else null
                    map[acc.email] = ImapClient.listFolders(acc, token)
                } catch (e: Exception) {
                    errs.add(acc.email + ": " + (e.message ?: e.javaClass.simpleName))
                }
            }
        }
        folders = map
        errors = errs
        loading = false
    }
    when {
        loading -> LoadingState()
        folders.isEmpty() && errors.isNotEmpty() -> ErrorState(errors.first()) { retry++ }
        else -> LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
            item {
                Text(
                    tr("صناديق بريدك كما هي على الخادم (قراءة فقط). تُجلب الرسائل عند الفتح ولا تدخل في الترتيب التلقائي.",
                        "Your mailboxes as they are on the server (read-only). Messages are loaded when opened and are not part of the automatic organizing."),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
            accounts.forEach { acc ->
                item { SectionLabel(acc.email) }
                items(folders[acc.email] ?: emptyList()) { f ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onOpenBox(acc.email, f.fullName) }.padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Folder, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(14.dp))
                        Text(roleTitle(f.role, f.fullName), fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/** Messages of one server mailbox, newest first, 50 at a time. Read-only. */
@Composable
fun MailboxScreen(email: String, folder: String, onBack: () -> Unit, onOpenMessage: (String, Long, String) -> Unit) {
    val ctx = LocalContext.current
    var list by remember { mutableStateOf<List<DemoMail>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var more by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var page by remember { mutableIntStateOf(0) }
    var retry by remember { mutableIntStateOf(0) }
    val pageSize = 50

    LaunchedEffect(page, retry) {
        loading = true
        error = null
        try {
            val acc = AccountStore.list(ctx).firstOrNull { it.email == email } ?: throw IllegalStateException("Account not found")
            val result = withContext(Dispatchers.IO) {
                val token = if (acc.authState != null) OAuth.accessToken(ctx, acc) else null
                ImapClient.fetchFolderPage(acc, token, folder, page * pageSize, pageSize)
            }
            val newItems = result.first.map { it.toDemoMail() }
            list = if (page == 0) newItems else list + newItems
            more = result.second
        } catch (e: Exception) {
            error = e.message ?: e.javaClass.simpleName
        }
        loading = false
    }

    val role = ImapClient.roleOfName(folder)
    Column(Modifier.fillMaxSize().screenInsets(bottom = true)) {
        ScreenHeader(roleTitle(role, folder), email, onBack)
        when {
            error != null && list.isEmpty() -> ErrorState(error ?: "") { retry++ }
            loading && list.isEmpty() -> LoadingState()
            list.isEmpty() -> EmptyState(Icons.Filled.Folder, tr("المجلد فارغ", "This folder is empty"), tr("لا توجد رسائل هنا.", "No messages here."))
            else -> LazyColumn {
                items(list) { mail ->
                    MailRow(mail, dotOnly = true, onClick = { onOpenMessage(email, mail.uid, folder) })
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                }
                item {
                    if (loading) {
                        LoadingState()
                    } else if (more) {
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            OutlinedButton(onClick = { page++ }) { Text(tr("تحميل المزيد", "Load more")) }
                        }
                    }
                }
            }
        }
    }
}
