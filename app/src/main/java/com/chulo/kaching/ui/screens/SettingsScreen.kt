package com.chulo.kaching.ui.screens

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.chulo.kaching.KachingApplication
import com.chulo.kaching.R
import com.chulo.kaching.util.LocaleHelper
import com.chulo.kaching.util.NotificationPermissionHelper
import com.chulo.kaching.util.UserPreferences
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.chulo.kaching.data.AuthRepository
import kotlinx.coroutines.launch
import kotlinx.serialization.json.jsonPrimitive

@Composable
fun SettingsScreen(onLogout: () -> Unit = {}) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    // Notification Status State
    var isNotificationEnabled by remember { 
        mutableStateOf(NotificationPermissionHelper.isNotificationListenerEnabled(context)) 
    }
    
    // AI Status State
    var aiStatusText by remember { mutableStateOf("Loading...") }
    val app = context.applicationContext as KachingApplication
    
    // Auth callback handled by parent
    var showLogoutDialog by remember { mutableStateOf(false) }

    // User profile from preferences
    val displayName by UserPreferences.displayName.collectAsState()
    val userAvatarUrl by UserPreferences.avatarUrl.collectAsState()
    val userEmailState by UserPreferences.email.collectAsState()
    // Show "Not set" for empty/blank emails OR virtual @kaching.app emails
    val userEmail = when {
        userEmailState.isNullOrBlank() -> "Not set"
        userEmailState!!.endsWith("@kaching.app", ignoreCase = true) -> "Not set"
        else -> userEmailState!!
    }

    // Edit Profile Dialog State
    var showEditProfileDialog by remember { mutableStateOf(false) }
    
    // Manage Categories Screen State
    var showManageCategories by remember { mutableStateOf(false) }

    // Google Account Linking State
    val isGoogleLinked by UserPreferences.isGoogleLinked.collectAsState()
    val googleEmail by UserPreferences.googleEmail.collectAsState()
    val googlePhotoUrl by UserPreferences.googlePhotoUrl.collectAsState()

    // AuthRepository for checking Gmail conflicts
    val authRepository = app.authRepository

    // Dialog states
    var showGmailConflictDialog by remember { mutableStateOf(false) }
    var conflictLinkedUsername by remember { mutableStateOf("") }

    // Gmail Conflict Dialog - Shows centered message
    if (showGmailConflictDialog) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showGmailConflictDialog = false }
        ) {
            androidx.compose.material3.Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "⚠️",
                        fontSize = 48.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Gmail Account Already In Use",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color(0xFFE53935),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (conflictLinkedUsername.isNotEmpty())
                            "This Gmail is already linked to account '$conflictLinkedUsername'. Please use that account or unlink it first."
                        else
                            "This Gmail is already linked to another account.",
                        fontSize = 14.sp,
                        color = Color.Gray,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = { showGmailConflictDialog = false },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                    ) {
                        Text("OK")
                    }
                }
            }
        }
    }

    // Google Sign-In Launcher - handles result from Google OAuth
    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                val account = task.getResult(ApiException::class.java)
                val email = account.email ?: ""
                val photoUrl = account.photoUrl?.toString()
                val idToken = account.idToken

                // Check if there's a pending link request
                val pendingUserId = UserPreferences.getPendingGoogleLink(context)

                scope.launch {
                    try {
                        if (pendingUserId != null && idToken != null) {
                            // Pending link flow: link Google to the original user
                            android.util.Log.d("SettingsScreen", "Processing pending Google link for user: $pendingUserId")
                            
                            val success = authRepository.completePendingGoogleLink(
                                googleEmail = email,
                                pendingUserId = pendingUserId,
                                currentAuthUserId = authRepository.currentUserId ?: pendingUserId,
                                avatarUrl = photoUrl
                            )

                            if (success) {
                                // Save to local preferences
                                UserPreferences.linkGoogleAccount(
                                    context = context,
                                    googleId = account.id ?: "",
                                    email = email,
                                    displayName = account.displayName,
                                    photoUrl = photoUrl
                                )
                                Toast.makeText(context, "Google account linked successfully!", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Failed to link Google account", Toast.LENGTH_LONG).show()
                            }
                        } else {
                            // No pending link - just save metadata (fallback)
                            val linkResult = authRepository.linkGoogleEmail(email, photoUrl)
                            if (linkResult.success) {
                                UserPreferences.linkGoogleAccount(
                                    context = context,
                                    googleId = account.id ?: "",
                                    email = email,
                                    displayName = account.displayName,
                                    photoUrl = photoUrl
                                )
                                Toast.makeText(context, "Google account linked successfully!", Toast.LENGTH_SHORT).show()
                            } else if (linkResult.errorCode == "GOOGLE_EMAIL_ALREADY_LINKED") {
                                conflictLinkedUsername = linkResult.linkedUsername ?: ""
                                showGmailConflictDialog = true
                            } else {
                                Toast.makeText(context, linkResult.error ?: "Failed to link", Toast.LENGTH_LONG).show()
                            }
                        }
                    } catch (e: com.chulo.kaching.data.AuthRepository.GmailAlreadyLinkedException) {
                        conflictLinkedUsername = e.linkedUsername
                        showGmailConflictDialog = true
                    } catch (e: Exception) {
                        android.util.Log.e("SettingsScreen", "Link failed: ${e.message}", e)
                        Toast.makeText(context, "Failed to link: ${e.message}", Toast.LENGTH_LONG).show()
                    } finally {
                        // Always clear pending state
                        UserPreferences.clearPendingGoogleLink(context)
                    }
                }
            } catch (e: ApiException) {
                UserPreferences.clearPendingGoogleLink(context)
                val errorMessage = when (e.statusCode) {
                    12500 -> "Google Sign-In failed: Update Google Play Services"
                    12501 -> "Sign-in was cancelled"
                    12502 -> "Sign-in is in progress"
                    7 -> "Network error - check your connection"
                    else -> "Sign-in failed (Error: ${e.statusCode})"
                }
                Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show()
                android.util.Log.e("GoogleSignIn", "Sign-in failed with code: ${e.statusCode}", e)
            }
        } else {
            // User cancelled or other issue
            UserPreferences.clearPendingGoogleLink(context)
            if (result.resultCode == Activity.RESULT_CANCELED) {
                Toast.makeText(context, "Sign-in cancelled", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Sign-in failed (result: ${result.resultCode})", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Function to start Google Link flow
    // This saves the current user ID, signs out, and triggers Google OAuth
    // After Google sign-in completes, the pending link is processed in LoginScreen
    fun linkGoogleAccount() {
        val currentUserId = authRepository.currentUserId
        if (currentUserId == null) {
            Toast.makeText(context, "Not logged in", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            // Step 1: Save pending link state (will be processed after Google OAuth)
            UserPreferences.setPendingGoogleLink(context, currentUserId)
            android.util.Log.d("SettingsScreen", "Saved pending Google link for user: $currentUserId")

            // Step 2: Start Google Sign-In flow
            // We'll sign out of Supabase AFTER Google returns, 
            // so we can complete the link in the same flow
            val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(context.getString(R.string.default_web_client_id))
                .requestEmail()
                .requestProfile()
                .build()
            val googleSignInClient = GoogleSignIn.getClient(context, gso)
            
            // Sign out of Google first to allow account selection
            googleSignInClient.signOut().addOnCompleteListener {
                googleSignInLauncher.launch(googleSignInClient.signInIntent)
            }
        } catch (e: Exception) {
            UserPreferences.clearPendingGoogleLink(context)
            Toast.makeText(context, "Failed to start sign-in: ${e.message}", Toast.LENGTH_LONG).show()
            android.util.Log.e("GoogleSignIn", "Error starting sign-in", e)
        }
    }

    // Function to unlink Google Account
    fun unlinkGoogleAccount() {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN).build()
        val googleSignInClient = GoogleSignIn.getClient(context, gso)
        googleSignInClient.signOut().addOnCompleteListener {
            scope.launch {
                // Unlink from Supabase
                authRepository.unlinkGoogleEmail()
                // Clear local preferences
                UserPreferences.unlinkGoogleAccount(context)
                Toast.makeText(context, "Google account unlinked", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(Unit) {
        val classifier = app.categoryClassifier
        val isGemini = classifier.isGeminiConfigured()
        val isTFLite = classifier.isTFLiteModelReady()
        
        aiStatusText = when {
            isTFLite -> "🚀 On-device model ready"
            isGemini -> "☁️ Gemini configured"
            else -> "⚠️ Not configured"
        }
        
        // Refresh notification status
        isNotificationEnabled = NotificationPermissionHelper.isNotificationListenerEnabled(context)

        // Initialize user preferences
        UserPreferences.init(context)

        // Auto-link Google if signed in via Google (User Request)
        val currentUser = authRepository.currentUserOrNull
        if (currentUser != null) {
            val appMetadata = currentUser.appMetadata
            val provider = appMetadata?.get("provider")?.jsonPrimitive?.content
            if (provider == "google" && !isGoogleLinked) {
                val email = authRepository.currentSession?.user?.email
                if (email != null) {
                    UserPreferences.linkGoogleAccount(
                        context = context,
                        googleId = currentUser.id,
                        email = email,
                        displayName = currentUser.userMetadata?.get("full_name")?.jsonPrimitive?.content,
                        photoUrl = currentUser.userMetadata?.get("avatar_url")?.jsonPrimitive?.content
                    )
                }
            }
        }
    }

    // Show ManageCategoriesScreen if active
    if (showManageCategories) {
        ManageCategoriesScreen(
            onBack = { showManageCategories = false }
        )
        return
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFAFAFA))
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Header
        Text(
            text = "Settings",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Profile Picture State
        var profileImageBitmap by remember { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
        
        // Load initial image
        LaunchedEffect(Unit) {
            profileImageBitmap = com.chulo.kaching.util.ImageUtils.loadProfileImage(context)
        }
        
        // Image Picker
        val photoPickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
            contract = androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()
        ) { uri: android.net.Uri? ->
            if (uri != null) {
                // Save and update
                scope.launch {
                    val savedPath = com.chulo.kaching.util.ImageUtils.saveImageToInternalStorage(context, uri)
                    if (savedPath != null) {
                        profileImageBitmap = com.chulo.kaching.util.ImageUtils.loadBitmapFromUri(context, uri)
                        Toast.makeText(context, "Profile updated!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Failed to save image", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        // Profile Card - Centered Avatar
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Large Centered Avatar with Camera Overlay
                Box(contentAlignment = Alignment.BottomEnd) {
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE8E8E8)),
                        contentAlignment = Alignment.Center
                    ) {
                        // Priority: Google Photo > Supabase Avatar > Local Photo > Default
                        when {
                            isGoogleLinked && googlePhotoUrl != null -> {
                                AsyncImage(
                                    model = googlePhotoUrl,
                                    contentDescription = "Google Profile",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            userAvatarUrl != null -> {
                                AsyncImage(
                                    model = userAvatarUrl,
                                    contentDescription = "Profile",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            profileImageBitmap != null -> {
                                Image(
                                    bitmap = profileImageBitmap!!,
                                    contentDescription = "Profile",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            else -> {
                                Text("👤", fontSize = 48.sp)
                            }
                        }
                    }
                    // Camera Icon for changing avatar
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF4CAF9D))
                            .clickable {
                                photoPickerLauncher.launch(
                                    androidx.activity.result.PickVisualMediaRequest(
                                        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly
                                    )
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CameraAlt,
                            contentDescription = "Change Avatar",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Username
                Text(
                    text = displayName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = Color.Black
                )
                
                Spacer(modifier = Modifier.height(4.dp))
                
                // Email - Show Google email if linked, otherwise local email
                Text(
                    text = if (isGoogleLinked && googleEmail != null) googleEmail!! else userEmail,
                    color = Color.Gray,
                    fontSize = 14.sp
                )
                
                // Google Linked Badge
                if (isGoogleLinked) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(
                                color = Color(0xFFE8F5E9),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Link,
                            contentDescription = null,
                            tint = Color(0xFF4CAF50),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Google Linked",
                            color = Color(0xFF4CAF50),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                
                // Edit Profile Button
                OutlinedButton(
                    onClick = { showEditProfileDialog = true },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF4CAF9D))
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Edit",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edit Profile", fontSize = 13.sp)
                }
            }
        }


        // Edit Profile Dialog
        if (showEditProfileDialog) {
            EditProfileDialog(
                currentName = displayName,
                // currentEmail removed as per request
                onDismiss = { showEditProfileDialog = false },
                onSave = { name ->
                    // Update local preferences
                    UserPreferences.setDisplayName(context, name)
                    // email update removed
                    showEditProfileDialog = false
                    
                    // Sync nickname
                    scope.launch {
                        authRepository.updateNickname(name)
                        Toast.makeText(context, "Profile updated!", Toast.LENGTH_SHORT).show()
                    }
                },
                onChangePhoto = {
                    photoPickerLauncher.launch(
                        androidx.activity.result.PickVisualMediaRequest(
                            androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly
                        )
                    )
                },
                isGoogleLinked = isGoogleLinked,
                googleEmail = googleEmail,
                onLinkGoogle = { linkGoogleAccount() }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
        
        // Account Linking Section
        Text(
            text = "Account Linking",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Gray,
            modifier = Modifier.padding(start = 8.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column {
                // Google Account Linking
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (!isGoogleLinked) {
                                Modifier.clickable { linkGoogleAccount() }
                            } else {
                                Modifier // Disabled when already linked
                            }
                        )
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Google Icon
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (isGoogleLinked) Color(0xFFE8F5E9) else Color(0xFFF5F5F5)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "G",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isGoogleLinked) Color(0xFF4CAF50) else Color(0xFF4285F4)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Google Account",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (isGoogleLinked && googleEmail != null) googleEmail!! else "Link your Google account",
                            fontSize = 12.sp,
                            color = if (isGoogleLinked) Color(0xFF4CAF50) else Color.Gray
                        )
                    }

                    // Show linked status or link button
                    if (isGoogleLinked) {
                        // Show "Linked" badge when already linked (disabled, no button)
                        Box(
                            modifier = Modifier
                                .background(
                                    color = Color(0xFFE8F5E9),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Link,
                                    contentDescription = null,
                                    tint = Color(0xFF4CAF50),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Linked",
                                    color = Color(0xFF4CAF50),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    } else {
                        TextButton(
                            onClick = { linkGoogleAccount() },
                            colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF4285F4))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Link,
                                contentDescription = "Link",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Link", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Preferences",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Gray,
            modifier = Modifier.padding(start = 8.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        
        // Settings List
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column {
                SettingsItem(
                    icon = Icons.Outlined.Notifications,
                    title = "Bank Notifications",
                    subtitle = if (isNotificationEnabled) "✅ Active" else "⚠️ Action Required",
                    onClick = {
                        NotificationPermissionHelper.openNotificationListenerSettings(context)
                        Toast.makeText(context, "Find 'Kaching' and enable it", Toast.LENGTH_LONG).show()
                    }
                )
                HorizontalDivider(color = Color.Gray.copy(alpha = 0.1f))
                
                SettingsItem(
                    icon = Icons.Outlined.Category,
                    title = "Manage Categories",
                    subtitle = "View and delete custom categories",
                    onClick = {
                        showManageCategories = true
                    }
                )
                HorizontalDivider(color = Color.Gray.copy(alpha = 0.1f))
                
                SettingsItem(
                    icon = Icons.Outlined.Language,
                    title = "Language",
                    subtitle = "English", // Hardcoded as per request
                    onClick = {
                        // For simplicity, just toggle or show toast as recreate is needed
                        Toast.makeText(context, "Language switch requires restart (Not fully impl in Compose demo)", Toast.LENGTH_SHORT).show()
                    }
                )
                HorizontalDivider(color = Color.Gray.copy(alpha = 0.1f))
                
                SettingsItem(
                    icon = Icons.Outlined.SmartToy,
                    title = "AI Settings",
                    subtitle = aiStatusText,
                    onClick = {
                        Toast.makeText(context, "AI Config: $aiStatusText", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // About
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column {
                SettingsItem(
                    icon = Icons.Outlined.Info,
                    title = "About Kaching",
                    subtitle = "Version 1.0.0",
                    onClick = {}
                )
                HorizontalDivider(color = Color.Gray.copy(alpha = 0.1f))
                SettingsItem(
                    icon = Icons.Outlined.Policy,
                    title = "Privacy Policy",
                    subtitle = null,
                    onClick = {}
                )
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // Logout Button
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    showLogoutDialog = true
                },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF5F5)),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Logout,
                    contentDescription = "Logout",
                    tint = Color(0xFFE53935),
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Log Out",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFE53935)
                )
            }
        }
        
        // Logout Confirmation Dialog
        if (showLogoutDialog) {
            AlertDialog(
                onDismissRequest = { showLogoutDialog = false },
                title = {
                    Text(
                        text = "Log Out",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text("Are you sure you want to log out of your account?")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            scope.launch {
                                showLogoutDialog = false
                                // Delegate logout to parent (MainActivity)
                                onLogout()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFE53935)
                        )
                    ) {
                        Text("Log Out")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showLogoutDialog = false }) {
                        Text("Cancel", color = Color.Gray)
                    }
                }
            )
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // App version footer
        Text(
            text = "Kaching v1.0.0 • Made with 💚",
            fontSize = 12.sp,
            color = Color.Gray,
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
fun SettingsItem(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color(0xFF5C6BC0),
            modifier = Modifier.size(24.dp)
        )
        
        Spacer(modifier = Modifier.width(16.dp))
        
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
        }
        
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = Color.Gray
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onSave: (name: String) -> Unit,
    onChangePhoto: () -> Unit,
    isGoogleLinked: Boolean = false,
    googleEmail: String? = null,
    onLinkGoogle: (() -> Unit)? = null
) {
    var nameText by remember { mutableStateOf(currentName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Edit Profile",
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Change Photo Button
                OutlinedButton(
                    onClick = onChangePhoto,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CameraAlt,
                        contentDescription = "Change Photo",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Change Photo")
                }

                // Google Account Linking Button
                if (onLinkGoogle != null) {
                    if (isGoogleLinked) {
                        // Show linked status (disabled) when already linked
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFE8F5E9),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF4CAF50))
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Link,
                                    contentDescription = null,
                                    tint = Color(0xFF4CAF50),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = googleEmail ?: "Google Linked",
                                    color = Color(0xFF4CAF50),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = onLinkGoogle,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color(0xFF4285F4)
                            ),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF4285F4))
                        ) {
                            Text("G", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Link Google Account")
                        }
                    }
                }

                // Username Field
                OutlinedTextField(
                    value = nameText,
                    onValueChange = { nameText = it },
                    label = { Text("Display Name") },
                    placeholder = { Text("Enter your name") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = null
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (nameText.isNotBlank()) {
                        onSave(nameText.trim())
                    }
                },
                enabled = nameText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF9D))
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color.Gray)
            }
        }
    )
}

