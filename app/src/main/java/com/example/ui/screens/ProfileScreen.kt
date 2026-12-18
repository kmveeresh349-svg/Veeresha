package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.UserProfile
import com.example.localization.AppLanguage
import com.example.localization.AppStrings
import com.example.ui.theme.BorderBlueTint
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.MistSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftIceBlue
import com.example.ui.theme.WarmGold

@Composable
fun ProfileScreen(
    userProfile: UserProfile?,
    userEmail: String,
    isAdmin: Boolean,
    language: AppLanguage,
    strings: AppStrings,
    onSaveProfile: (String, String, AppLanguage) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onOpenSupport: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var displayName by remember(userProfile?.displayName) {
        mutableStateOf(userProfile?.displayName?.ifBlank { "Reader" } ?: "Reader")
    }
    var phone by remember(userProfile?.phoneNumber) {
        mutableStateOf(userProfile?.phoneNumber.orEmpty())
    }

    LaunchedEffect(userProfile) {
        userProfile?.let {
            if (it.displayName.isNotBlank()) displayName = it.displayName
            phone = it.phoneNumber.orEmpty()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MistSurface)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Account Hero Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = DeepNavy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = WarmGold,
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = displayName.firstOrNull()?.uppercase() ?: "R",
                            style = MaterialTheme.typography.headlineSmall,
                            color = DeepNavy,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = userEmail.ifBlank { userProfile?.email.orEmpty() },
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite.copy(alpha = 0.8f)
                    )
                    if (isAdmin) {
                        Spacer(Modifier.height(6.dp))
                        Surface(shape = RoundedCornerShape(50), color = WarmGold) {
                            Text(
                                text = "ADMIN",
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepNavy,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        // Admin Dashboard Entry (strictly visible to Admin users)
        if (isAdmin) {
            Surface(
                onClick = onOpenAdminDashboard,
                shape = RoundedCornerShape(18.dp),
                color = SoftIceBlue,
                border = BorderStroke(1.5.dp, CobaltBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_admin_dashboard_button")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = DeepNavy, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.openAdminDashboard,
                            style = MaterialTheme.typography.titleMedium,
                            color = DeepNavy,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Upload eBooks, verify UPI orders & manage support",
                            style = MaterialTheme.typography.bodySmall,
                            color = CobaltBlue
                        )
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = DeepNavy)
                }
            }
        }

        // Language Switcher Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = PureWhite,
            border = BorderStroke(1.dp, BorderBlueTint),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Translate, contentDescription = null, tint = CobaltBlue)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.preferredLanguage,
                        style = MaterialTheme.typography.titleMedium,
                        color = DeepNavy,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppLanguage.entries.forEach { langOption ->
                        FilterChip(
                            selected = language == langOption,
                            onClick = { onSetLanguage(langOption) },
                            label = { Text(if (langOption == AppLanguage.EN) "English" else "ಕನ್ನಡ (Kannada)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DeepNavy,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }
            }
        }

        // Quick Links: Orders & Customer Support
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = PureWhite,
            border = BorderStroke(1.dp, BorderBlueTint),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Surface(onClick = onOpenOrders, color = PureWhite) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = CobaltBlue)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = strings.orderHistoryTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = DeepNavy,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = DeepNavy)
                    }
                }
                Surface(
                    onClick = onOpenSupport,
                    color = PureWhite,
                    modifier = Modifier.testTag("profile_support_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = CobaltBlue)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = strings.openSupport,
                            style = MaterialTheme.typography.titleSmall,
                            color = DeepNavy,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = DeepNavy)
                    }
                }
            }
        }

        // Edit Profile Form
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = PureWhite,
            border = BorderStroke(1.dp, BorderBlueTint),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.editProfile,
                    style = MaterialTheme.typography.titleMedium,
                    color = DeepNavy,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text(strings.fullName) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(strings.phoneOptional) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onSaveProfile(displayName, phone, language) },
                    enabled = displayName.trim().isNotEmpty(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(strings.saveProfile, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Sign Out
        OutlinedButton(
            onClick = onSignOut,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, CrimsonError),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("sign_out_button")
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = CrimsonError)
            Spacer(Modifier.width(8.dp))
            Text(strings.signOut, color = CrimsonError, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(12.dp))
    }
}
