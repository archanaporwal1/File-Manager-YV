package `in`.filemanager.yourview.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import `in`.filemanager.yourview.ui.components.FileUtils

enum class LegalDocType {
    PRIVACY_POLICY,
    TERMS_OF_SERVICE
}

private data class PolicySection(
    val title: String,
    val body: String
)

private const val DEVELOPER_NAME = "YourView"
private const val SUPPORT_EMAIL = "yourview.in@gmail.com"
private const val EFFECTIVE_DATE = "December 12, 2026"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalDocumentScreen(
    docType: LegalDocType,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val isPrivacy = docType == LegalDocType.PRIVACY_POLICY
    val title = if (isPrivacy) "Privacy Policy" else "Terms of Service"
    val sections = if (isPrivacy) privacyPolicySections() else termsOfServiceSections()

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("legal_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                title = { Text(title) }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isPrivacy) Icons.Rounded.Policy else Icons.Rounded.Gavel,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "FileManager-YV ($DEVELOPER_NAME)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Effective Date: $EFFECTIVE_DATE • Package: ${BuildConfig.APPLICATION_ID}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                items(sections) { section ->
                    SectionCard(title = section.title, body = section.body)
                }

                item {
                    ContactDeveloperCard(
                        onEmailClick = { launchSupportEmail(context, subject = "$title Inquiry — FileManager-YV") },
                        onCopyEmail = { copyEmailToClipboard(context) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpAndFeedbackScreen(
    onNavigateBack: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTermsOfService: () -> Unit
) {
    val context = LocalContext.current
    val hasAllFiles = FileUtils.hasAllFilesAccess(context)

    val guideSections = listOf(
        PolicySection(
            title = "1. Unlocking Android/data & Android/obb (Android 11–15+)",
            body = "Modern Android versions restrict direct file-system listing inside Android/data and Android/obb. Open either shortcut from the Home screen and tap \"Grant Folder Access\" (or \"App Subfolder\" on Android 14+ for a specific package such as com.whatsapp) to grant built-in Storage Access Framework permission — no third-party bridge apps required."
        ),
        PolicySection(
            title = "2. Hidden Dot-Files & Folders",
            body = "Toggle the eye icon in Explorer or enable \"Show hidden dot-files\" in Settings to inspect .nomedia, .thumbnails, and hidden configuration files across internal and removable storage."
        ),
        PolicySection(
            title = "3. Safe Folder (Biometric Vault) & Trash",
            body = "Long-press files in Explorer to move them into Safe Folder (isolated in private app storage protected by fingerprint, face, or device PIN) or into Trash. Items in Trash stay recoverable until you restore them or tap Empty Trash."
        ),
        PolicySection(
            title = "4. Storage Analyzer, Text Viewer & File Hashes",
            body = "Use Clean / Storage Analyzer from the drawer or bottom dock to find large files (>=10 MB) and identical SHA-256 duplicates. Tap text/code files to edit in JetBrains Mono, tap images for pinch-to-zoom preview, or long-press a file and tap Inspect to compute MD5 & SHA-256 checksums."
        ),
        PolicySection(
            title = "5. Light / Dark Mode & Preferences",
            body = "Tap the sun/moon icon in the top search bar, use the Dark Mode switch in the navigation drawer, or open Settings to switch between System, Light, and Dark themes. Your theme, layout, hidden-files visibility, and Trash behavior preferences are saved locally."
        ),
        PolicySection(
            title = "6. Opening & Sharing Files",
            body = "Files tapped outside the built-in image/text/ZIP viewers are handed off via read-only FileProvider URIs to your chosen installed app using Android's Open With or Share chooser."
        )
    )

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("help_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                title = { Text("Help & Feedback") }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "App & Diagnostics Summary",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "App: FileManager-YV v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\n" +
                                    "Package: ${BuildConfig.APPLICATION_ID}\n" +
                                    "Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, API ${Build.VERSION.SDK_INT})\n" +
                                    "All Files Access: ${if (hasAllFiles) "Granted" else "Not granted"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                items(guideSections) { section ->
                    SectionCard(title = section.title, body = section.body)
                }

                item {
                    ContactDeveloperCard(
                        onEmailClick = {
                            val diagnostics = "Device: ${Build.MANUFACTURER} ${Build.MODEL} | Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) | App v${BuildConfig.VERSION_NAME}"
                            launchSupportEmail(
                                context = context,
                                subject = "FileManager-YV Feedback / Support",
                                body = "\n\n---\n$diagnostics"
                            )
                        },
                        onCopyEmail = { copyEmailToClipboard(context) }
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenPrivacyPolicy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Policy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Privacy Policy")
                        }
                        OutlinedButton(
                            onClick = onOpenTermsOfService,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Terms of Service")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    body: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ContactDeveloperCard(
    onEmailClick: () -> Unit,
    onCopyEmail: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Developer Support ($DEVELOPER_NAME)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "Questions, data safety inquiries, or feedback? Reach us at $SUPPORT_EMAIL.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onEmailClick,
                    modifier = Modifier.weight(1f).testTag("support_email_button")
                ) {
                    Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Email Support")
                }
                OutlinedButton(
                    onClick = onCopyEmail,
                    modifier = Modifier.testTag("copy_support_email_button")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy")
                }
            }
        }
    }
}

private fun launchSupportEmail(
    context: Context,
    subject: String,
    body: String = ""
) {
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:$SUPPORT_EMAIL")
        putExtra(Intent.EXTRA_SUBJECT, subject)
        if (body.isNotBlank()) {
            putExtra(Intent.EXTRA_TEXT, body)
        }
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(Intent.createChooser(intent, "Contact $DEVELOPER_NAME"))
    } catch (_: Throwable) {
        Toast.makeText(context, "No email app found. Copy $SUPPORT_EMAIL instead.", Toast.LENGTH_SHORT).show()
    }
}

private fun copyEmailToClipboard(context: Context) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText("Support Email", SUPPORT_EMAIL))
    Toast.makeText(context, "$SUPPORT_EMAIL copied", Toast.LENGTH_SHORT).show()
}

private fun privacyPolicySections(): List<PolicySection> = listOf(
    PolicySection(
        title = "1. Overview & Zero Data Collection (Google Play Data Safety)",
        body = "YourView (\"we\", \"our\", \"us\") provides FileManager-YV (package: in.filemanager.yourview) as an offline-first Android file management utility. We do NOT collect, upload, store on external servers, sell, or share personal information, file names, file contents, directory listings, checksums, device identifiers, advertising IDs, or usage telemetry. FileManager-YV does not request INTERNET permission."
    ),
    PolicySection(
        title = "2. Prominent Disclosure: Permissions & System APIs Used",
        body = "• All Files Access (MANAGE_EXTERNAL_STORAGE, Android 11+): Used strictly for core file management—browsing internal & SD storage, viewing hidden dot-folders, copying/moving/renaming/deleting files, creating/extracting ZIP archives, and scanning storage for large files or duplicates.\n" +
            "• Legacy Storage (READ_EXTERNAL_STORAGE on Android 8–12 / WRITE_EXTERNAL_STORAGE on Android 8–10): Used solely for local file operations on older Android releases.\n" +
            "• Storage Access Framework (OpenDocumentTree): Used only when you explicitly grant folder access to protected Android/data or Android/obb directories.\n" +
            "• Biometrics & Device Lock (BiometricPrompt): Used exclusively by the Android OS to gate access to your Safe Folder. FileManager-YV never accesses or stores raw fingerprint, face, or PIN credentials."
    ),
    PolicySection(
        title = "3. Local Storage, Safe Folder, Trash & Retention",
        body = "Files moved to Safe Folder or Trash remain strictly on your device inside app-private storage (filesDir). Cloud auto-backup is disabled (allowBackup=false), so Safe Folder files and Trash items are never uploaded to cloud backup. Starred bookmark paths and UI preferences (Dark/Light/System theme, view mode, hidden-files toggle, Trash preference) are stored locally in Android SharedPreferences. You can delete Safe Folder or Trash items anytime inside the app, or clear all app data / uninstall FileManager-YV via Android Settings to erase them immediately."
    ),
    PolicySection(
        title = "4. Third-Party SDKs, Ads & Sharing",
        body = "FileManager-YV contains zero third-party advertising SDKs, zero analytics trackers, and zero cloud sync SDKs. Files are only shared externally via scoped read-only FileProvider URIs when you explicitly tap Open With or Share."
    ),
    PolicySection(
        title = "5. Children's Privacy & Policy Updates",
        body = "FileManager-YV does not knowingly collect personal data from anyone, including children under 13 (or the applicable age in your jurisdiction), as no user data leaves your device. Material updates to this Privacy Policy will be reflected in-app with an updated Effective Date."
    )
)

private fun termsOfServiceSections(): List<PolicySection> = listOf(
    PolicySection(
        title = "1. Acceptance of Terms",
        body = "By downloading, installing, or using FileManager-YV (\"the App\") developed by YourView, you agree to be bound by these Terms of Service. If you do not agree, please discontinue use and uninstall the App."
    ),
    PolicySection(
        title = "2. Permitted Use & License",
        body = "YourView grants you a personal, non-exclusive, non-transferable, revocable license to use FileManager-YV on compatible Android devices for lawful personal or organizational file management. You may not reverse-engineer, redistribute, or repackage the App for unlawful purposes."
    ),
    PolicySection(
        title = "3. User Responsibility & Data Backups",
        body = "FileManager-YV performs direct operations on your device storage (including permanent deletion, batch renaming, text editing, emptying Trash, and modifying protected app directories via Android SAF). Because cloud backup is disabled to protect your privacy, you are solely responsible for maintaining backups of critical files before modifying or permanently deleting them."
    ),
    PolicySection(
        title = "4. Intellectual Property",
        body = "All rights, title, and interest in FileManager-YV, including its golden YV branding, user interface, and source code, belong to YourView, excluding open-source AndroidX/Jetpack libraries governed by their respective Apache 2.0 / open-source licenses."
    ),
    PolicySection(
        title = "5. Disclaimer of Warranties & Limitation of Liability",
        body = "To the maximum extent permitted by applicable law, FileManager-YV is provided \"AS IS\" and \"AS AVAILABLE\" without warranties of any kind. YourView shall not be liable for any indirect, incidental, or consequential damages, including data loss resulting from permanent deletion, emptying Trash, device failure, or user modifications."
    ),
    PolicySection(
        title = "6. Termination & Governing Principles",
        body = "You may terminate these Terms at any time by uninstalling FileManager-YV. YourView may update or discontinue features in future releases. For support or legal notices, contact $SUPPORT_EMAIL."
    )
)
