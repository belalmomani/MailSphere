package com.mailsphere.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import com.mailsphere.app.ads.AdsConfig
import com.mailsphere.app.data.AccountStore
import com.mailsphere.app.data.MailDb
import com.mailsphere.app.notify.NotifyManager

private const val PRIVACY_URL = "https://belalmomani.github.io/GitHubPages/privacy.html"

@Composable
fun SettingsScreen(
    themeMode: Int,
    onThemeMode: (Int) -> Unit,
    onAddAccount: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenOrganize: () -> Unit,
    onOpenImportant: () -> Unit,
    onOpenSubscriptions: () -> Unit
) {
    val isAr = LocalConfiguration.current.locales[0].language == "ar"
    val ctx = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val version = try { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "?" } catch (e: Exception) { "?" }

    val adsText = when {
        !AdsConfig.ADS_ENABLED -> tr("غير مفعّلة", "Disabled")
        AdsConfig.TEST_MODE -> tr("مفعّلة — إعلانات تجريبية (حد ${AdsConfig.MAX_IMPRESSIONS_PER_DAY} يوميًا)", "Enabled — TEST ads (max ${AdsConfig.MAX_IMPRESSIONS_PER_DAY}/day)")
        else -> tr("مفعّلة — حد ${AdsConfig.MAX_IMPRESSIONS_PER_DAY} يوميًا", "Enabled — max ${AdsConfig.MAX_IMPRESSIONS_PER_DAY}/day")
    }

    var accounts by remember { mutableStateOf(AccountStore.list(ctx)) }
    var toRemove by remember { mutableStateOf<String?>(null) }
    var notify by remember { mutableStateOf(NotifyManager.isEnabled(ctx)) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            NotifyManager.enable(ctx)
            notify = true
        } else {
            notify = false
        }
    }

    Column(Modifier.fillMaxSize().screenInsets().verticalScroll(rememberScrollState())) {
        ScreenHeader(tr("الإعدادات", "Settings"))

        SectionLabel(tr("الحسابات والأدوات", "Accounts & tools"))
        SettingRow(Icons.Filled.Add, tr("إضافة حساب بريد", "Add email account"), tr("Gmail وYahoo وiCloud أو أي خادم IMAP", "Gmail, Yahoo, iCloud or any IMAP server"), onAddAccount)
        accounts.forEach { a ->
            SettingRow(Icons.Filled.Email, a.email, tr("حساب متصل — اضغط لتسجيل الخروج", "Connected — tap to sign out")) { toRemove = a.email }
        }
        SettingRow(Icons.Filled.Search, tr("البحث المتقدم", "Advanced search"), null, onOpenSearch)
        SettingRow(Icons.Filled.AutoAwesome, tr("رتّب بريدي بالكامل", "Organize my whole mail"), null, onOpenOrganize)
        SettingRow(Icons.Filled.Star, tr("المرسلون المهمون", "Important senders"), tr("قواعد: مرسلون تُعدّ رسائلهم مهمة دائمًا", "Rules: senders whose messages are always important"), onOpenImportant)

        SettingRow(Icons.Filled.NotificationsOff, tr("النشرات والجهات المكتومة", "Newsletters & muted senders"), tr("اكتم إشعارات جهة أو نشرة بريدية", "Mute notifications for a sender or newsletter"), onOpenSubscriptions)

        SectionLabel(tr("اللغة", "Language"))
        Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = isAr, onClick = { AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("ar")) }, label = { Text("العربية") })
            FilterChip(selected = !isAr, onClick = { AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("en")) }, label = { Text("English") })
        }

        SectionLabel(tr("المظهر", "Appearance"))
        Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(tr("النظام", "System"), tr("فاتح", "Light"), tr("داكن", "Dark")).forEachIndexed { i, label ->
                FilterChip(selected = themeMode == i, onClick = { onThemeMode(i) }, label = { Text(label) })
            }
        }

        SectionLabel(tr("الإشعارات", "Notifications"))
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(tr("إشعارات البريد الجديد", "New-mail notifications"), fontWeight = FontWeight.SemiBold)
                Text(
                    tr("فحص دوري كل 15 دقيقة تقريبًا عند توفر الإنترنت. ليس فوريًا وقد يتأخر مع توفير البطارية.",
                        "Periodic check about every 15 minutes when online. Not instant, and may be delayed by battery saving."),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = notify, onCheckedChange = { on ->
                if (on) {
                    if (Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) {
                        permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        NotifyManager.enable(ctx)
                        notify = true
                    }
                } else {
                    NotifyManager.disable(ctx)
                    notify = false
                }
            })
        }

        SectionLabel(tr("الخصوصية والإعلانات", "Privacy & ads"))
        SettingRow(Icons.Filled.Lock, tr("الخصوصية", "Privacy"),
            tr("بيانات الدخول مشفّرة على جهازك فقط. حزمة الإعلانات (Start.io) قد تستخدم معرّف الإعلانات.", "Credentials are encrypted on your device only. The ads SDK (Start.io) may use the advertising ID."), null)
        SettingRow(Icons.Filled.Lock, tr("سياسة الخصوصية", "Privacy policy"), "belalmomani.github.io/GitHubPages/privacy.html") {
            uriHandler.openUri(PRIVACY_URL)
        }
        SettingRow(Icons.Filled.Campaign, tr("الإعلانات", "Ads"), adsText, null)

        SectionLabel(tr("حول", "About"))
        SettingRow(Icons.Filled.Info, "MailSphere / ميل سفير", tr("الإصدار $version", "Version $version"), null)
        Spacer(Modifier.height(16.dp))
    }

    toRemove?.let { email ->
        AlertDialog(
            onDismissRequest = { toRemove = null },
            title = { Text(tr("تسجيل الخروج من الحساب؟", "Sign out of this account?")) },
            text = {
                Column {
                    Text(
                        email + "\n" + tr(
                            "يُحذف تسجيل دخولك من هذا الجهاز فقط. يبقى ترتيب بريدك محفوظًا، فإذا سجّلت الدخول بالحساب نفسه رجع كل شيء كما كان. لا يُحذف أي شيء من خادم بريدك.",
                            "Your sign-in is removed from this device only. Your organized mail stays saved, so signing in again with the same account restores everything. Nothing is deleted from your mail server."
                        )
                    )
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = {
                        AccountStore.remove(ctx, email)
                        MailDb.get(ctx).deleteAccount(email)
                        accounts = AccountStore.list(ctx)
                        toRemove = null
                    }) {
                        Text(
                            tr("حذف بيانات هذا الحساب من الجهاز أيضًا", "Also delete this account's data from this device"),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    AccountStore.remove(ctx, email)
                    accounts = AccountStore.list(ctx)
                    toRemove = null
                }) { Text(tr("تسجيل الخروج", "Sign out")) }
            },
            dismissButton = { TextButton(onClick = { toRemove = null }) { Text(tr("إلغاء", "Cancel")) } }
        )
    }
}

@Composable
private fun SettingRow(icon: ImageVector, title: String, subtitle: String?, onClick: (() -> Unit)?) {
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
