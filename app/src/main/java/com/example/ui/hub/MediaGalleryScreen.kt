package com.example.ui.hub

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PermMedia
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.AstraUiState
import com.example.data.MediaAssetRecord
import com.example.data.MediaPurpose
import com.example.data.MediaResourceType
import com.example.ui.AstraViewModel
import com.example.ui.components.AstraGlowButton
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.PurpleGlow
import com.example.ui.theme.RoseAlert

private enum class MediaFilter(val label: String) {
    ALL("All"),
    IMAGES("Images"),
    VIDEOS("Videos"),
    PROFILE("Profile"),
    AVATARS("Avatars"),
    GENERATED("AI Generated"),
}

@Composable
fun MediaGalleryScreen(
    viewModel: AstraViewModel,
    onBack: () -> Unit,
    onOpenCloudSettings: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val mediaState by viewModel.mediaAssetsState.collectAsStateWithLifecycle()
    val isUploading by viewModel.isUploadingMedia.collectAsStateWithLifecycle()
    val uploadProgress by viewModel.uploadProgress.collectAsStateWithLifecycle()
    val uploadError by viewModel.uploadError.collectAsStateWithLifecycle()

    val config = remember(prefs.cloudinaryCloudName, prefs.cloudinaryUploadPreset, prefs.cloudinarySigningEndpoint) {
        viewModel.cloudinaryService.resolveConfig(prefs)
    }

    var selectedPurpose by remember { mutableStateOf(MediaPurpose.GALLERY) }
    var titleDraft by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(MediaFilter.ALL) }
    var previewAsset by remember { mutableStateOf<MediaAssetRecord?>(null) }
    var renameAsset by remember { mutableStateOf<MediaAssetRecord?>(null) }
    var deleteAsset by remember { mutableStateOf<MediaAssetRecord?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            val label = titleDraft.trim()
            viewModel.uploadMedia(uri, MediaResourceType.IMAGE, selectedPurpose, label)
            titleDraft = ""
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            val label = titleDraft.trim()
            val videoPurpose = if (selectedPurpose == MediaPurpose.PROFILE || selectedPurpose == MediaPurpose.AVATAR) {
                MediaPurpose.GALLERY
            } else {
                selectedPurpose
            }
            viewModel.uploadMedia(uri, MediaResourceType.VIDEO, videoPurpose, label)
            titleDraft = ""
        }
    }

    val allAssets = (mediaState as? AstraUiState.Success)?.data.orEmpty()
    val filteredAssets = remember(allAssets, activeFilter) {
        when (activeFilter) {
            MediaFilter.ALL -> allAssets
            MediaFilter.IMAGES -> allAssets.filter { it.resolvedResourceType() == MediaResourceType.IMAGE }
            MediaFilter.VIDEOS -> allAssets.filter { it.resolvedResourceType() == MediaResourceType.VIDEO }
            MediaFilter.PROFILE -> allAssets.filter { it.resolvedPurpose() == MediaPurpose.PROFILE }
            MediaFilter.AVATARS -> allAssets.filter { it.resolvedPurpose() == MediaPurpose.AVATAR }
            MediaFilter.GENERATED -> allAssets.filter {
                it.resolvedPurpose() == MediaPurpose.GENERATED_IMAGE || it.resolvedPurpose() == MediaPurpose.GENERATED_VIDEO
            }
        }
    }

    val statusTint = when {
        config.isSignedReady -> EmeraldLive
        config.isUnsignedReady -> CyanNeon
        else -> AmberWarn
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("media_back_button")) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                        }
                        Column {
                            Text("Cloud Media Gallery", style = MaterialTheme.typography.headlineSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Cloudinary CDN • Firestore Metadata", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                    }
                    StatusPill(label = config.modeLabel, color = statusTint)
                }
            }

            // Connection notice if unconfigured
            if (!config.isConfigured) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = AmberWarn.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, AmberWarn.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Outlined.Info, contentDescription = null, tint = AmberWarn)
                                Text("Cloudinary Setup Required", style = MaterialTheme.typography.titleSmall)
                            }
                            Text(
                                "Add your Cloudinary Cloud Name plus either an HTTPS Signing Endpoint (recommended for production & remote delete) or an Unsigned Upload Preset (for dev uploads) in Cloud settings.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                            OutlinedButton(
                                onClick = onOpenCloudSettings,
                                modifier = Modifier.fillMaxWidth().testTag("media_open_cloud_settings"),
                            ) {
                                Text("Configure Cloudinary Settings")
                            }
                        }
                    }
                }
            }

            // Upload Panel
            item {
                GlassCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.CloudUpload, contentDescription = null, tint = cs.primary)
                        Text("Upload to Cloudinary", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = titleDraft,
                        onValueChange = { titleDraft = it },
                        placeholder = { Text("Optional asset title (e.g., Nova Neon Avatar)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("media_title_input"),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("Asset Purpose", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MediaPurpose.entries.forEach { purpose ->
                            FilterChip(
                                selected = selectedPurpose == purpose,
                                onClick = { selectedPurpose = purpose },
                                label = { Text(purpose.label, maxLines = 1) },
                                modifier = Modifier.testTag("media_purpose_${purpose.name.lowercase()}"),
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AstraGlowButton(
                            text = "Upload Image",
                            icon = Icons.Outlined.Image,
                            enabled = !isUploading && config.isConfigured,
                            onClick = {
                                imagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            modifier = Modifier.weight(1f).testTag("media_upload_image_button"),
                        )
                        OutlinedButton(
                            enabled = !isUploading && config.isConfigured,
                            onClick = {
                                videoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
                                )
                            },
                            modifier = Modifier.weight(1f).height(52.dp).testTag("media_upload_video_button"),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Icon(Icons.Outlined.Videocam, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Video", maxLines = 1)
                        }
                    }

                    // Upload Progress
                    if (isUploading) {
                        Spacer(Modifier.height(12.dp))
                        val pct = ((uploadProgress ?: 0f) * 100).toInt().coerceIn(0, 100)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Uploading to Cloudinary...", style = MaterialTheme.typography.labelMedium, color = cs.primary)
                            Text("$pct%", style = MaterialTheme.typography.labelSmall, color = cs.primary, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { uploadProgress ?: 0f },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                            color = cs.primary,
                            trackColor = cs.surfaceContainerHighest,
                        )
                    }

                    // Upload Error Banner
                    if (!uploadError.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = RoseAlert.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, RoseAlert.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(uploadError!!, style = MaterialTheme.typography.bodySmall, color = RoseAlert, modifier = Modifier.weight(1f))
                                TextButton(onClick = { viewModel.clearUploadError() }) {
                                    Text("Dismiss", color = RoseAlert)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Uses zero-permission Android Photo Picker. Never stores CLOUDINARY_API_SECRET on device.",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }

            // Filter Strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(
                        title = "Stored Assets",
                        subtitle = "${allAssets.size} synced via Firestore",
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MediaFilter.entries.forEach { f ->
                            FilterChip(
                                selected = activeFilter == f,
                                onClick = { activeFilter = f },
                                label = { Text(f.label, maxLines = 1) },
                            )
                        }
                    }
                }
            }

            // States
            when (mediaState) {
                is AstraUiState.Loading -> {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is AstraUiState.Error -> {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                (mediaState as AstraUiState.Error).message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.error,
                            )
                        }
                    }
                }
                is AstraUiState.Success -> {
                    if (filteredAssets.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Outlined.PermMedia,
                                title = "No media assets yet",
                                subtitle = if (activeFilter == MediaFilter.ALL) {
                                    "Upload profile photos, AI avatars, images, or videos to Cloudinary above."
                                } else {
                                    "No items match '${activeFilter.label}'."
                                },
                            )
                        }
                    } else {
                        items(filteredAssets, key = { it.id }) { asset ->
                            MediaAssetCard(
                                asset = asset,
                                isActiveProfile = prefs.customProfileImageUrl == asset.secureUrl,
                                isActiveAvatar = prefs.customAvatarUrl == asset.secureUrl,
                                onPreview = { previewAsset = asset },
                                onRename = { renameAsset = asset },
                                onDelete = { deleteAsset = asset },
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    // Preview Modal
    previewAsset?.let { asset ->
        val isVideo = asset.resolvedResourceType() == MediaResourceType.VIDEO
        AlertDialog(
            onDismissRequest = { previewAsset = null },
            title = { Text(asset.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 10f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(cs.surfaceContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        AsyncImage(
                            model = asset.thumbnailUrl.ifBlank { asset.secureUrl },
                            contentDescription = asset.title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                        if (isVideo) {
                            Icon(
                                Icons.Outlined.PlayCircleOutline,
                                contentDescription = "Video asset",
                                tint = Color.White,
                                modifier = Modifier.size(48.dp),
                            )
                        }
                    }
                    Text("Public ID: ${asset.publicId}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    Text(
                        "${asset.format.uppercase().ifBlank { asset.resolvedResourceType().label }} • ${formatBytes(asset.bytes)}" +
                            if (asset.width > 0 && asset.height > 0) " • ${asset.width}x${asset.height}" else "" +
                            if (isVideo && asset.durationSec > 0) " • ${"%.1f".format(asset.durationSec)}s" else "",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(label = asset.resolvedPurpose().label.uppercase(), color = PurpleGlow, showDot = false)
                        StatusPill(
                            label = asset.uploadMode,
                            color = if (asset.uploadMode == "SIGNED") EmeraldLive else CyanNeon,
                            showDot = false,
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { copyToClipboard(context, asset.secureUrl, viewModel) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy URL", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(asset.secureUrl)))
                                }.onFailure { viewModel.showBanner("No app available to open URL.") }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Open", maxLines = 1)
                        }
                    }
                    if (!isVideo) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    viewModel.setAsProfileImage(asset)
                                    previewAsset = null
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Profile", maxLines = 1)
                            }
                            Button(
                                onClick = {
                                    viewModel.setAsCustomAvatar(asset)
                                    previewAsset = null
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.Face, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("AI Avatar", maxLines = 1)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { previewAsset = null }) { Text("Close") }
            },
        )
    }

    // Rename Dialog
    renameAsset?.let { asset ->
        var newTitle by remember(asset.id) { mutableStateOf(asset.title) }
        var newPurpose by remember(asset.id) { mutableStateOf(asset.resolvedPurpose()) }
        AlertDialog(
            onDismissRequest = { renameAsset = null },
            title = { Text("Edit Media Details") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        MediaPurpose.entries.forEach { p ->
                            FilterChip(
                                selected = newPurpose == p,
                                onClick = { newPurpose = p },
                                label = { Text(p.label, maxLines = 1) },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.renameMediaAsset(asset, newTitle, newPurpose)
                    renameAsset = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameAsset = null }) { Text("Cancel") }
            },
        )
    }

    // Delete Confirmation Dialog
    deleteAsset?.let { asset ->
        val canRemoteDelete = config.isSignedReady
        AlertDialog(
            onDismissRequest = { deleteAsset = null },
            title = { Text("Remove Media Asset?") },
            text = {
                Text(
                    if (canRemoteDelete) {
                        "Your HTTPS signing endpoint is configured. You can delete '${asset.title}' from both Cloudinary CDN and your Firestore library, or remove only the Firestore record."
                    } else {
                        "Remote Cloudinary deletion requires a signed backend endpoint (CLOUDINARY_API_SECRET cannot live in the app). Removing this entry will delete its metadata record from Firestore only."
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = cs.error),
                    onClick = {
                        viewModel.deleteMediaAsset(asset, attemptRemoteDelete = canRemoteDelete)
                        deleteAsset = null
                    },
                ) {
                    Text(if (canRemoteDelete) "Delete Everywhere" else "Remove Metadata")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (canRemoteDelete) {
                        TextButton(onClick = {
                            viewModel.deleteMediaAsset(asset, attemptRemoteDelete = false)
                            deleteAsset = null
                        }) { Text("Metadata Only") }
                    }
                    TextButton(onClick = { deleteAsset = null }) { Text("Cancel") }
                }
            },
        )
    }
}

@Composable
private fun MediaAssetCard(
    asset: MediaAssetRecord,
    isActiveProfile: Boolean,
    isActiveAvatar: Boolean,
    onPreview: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val isVideo = asset.resolvedResourceType() == MediaResourceType.VIDEO
    GlassCard(
        highlighted = isActiveProfile || isActiveAvatar,
        onClick = onPreview,
        modifier = Modifier.fillMaxWidth().testTag("media_asset_card_${asset.id}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(cs.surfaceContainer)
                    .border(1.dp, cs.outline.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = asset.thumbnailUrl.ifBlank { asset.secureUrl },
                    contentDescription = asset.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
                if (isVideo) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Outlined.PlayCircleOutline,
                            contentDescription = "Video",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    asset.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${asset.format.uppercase().ifBlank { asset.resolvedResourceType().label }} • ${formatBytes(asset.bytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    StatusPill(label = asset.resolvedPurpose().label.uppercase(), color = PurpleGlow, showDot = false)
                    StatusPill(
                        label = asset.uploadMode,
                        color = if (asset.uploadMode == "SIGNED") EmeraldLive else CyanNeon,
                        showDot = false,
                    )
                    if (isActiveProfile) {
                        StatusPill(label = "ACTIVE PROFILE", color = EmeraldLive, showDot = false)
                    }
                    if (isActiveAvatar) {
                        StatusPill(label = "ACTIVE AVATAR", color = EmeraldLive, showDot = false)
                    }
                }
            }

            Column {
                IconButton(onClick = onRename) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Edit asset details", tint = cs.onSurfaceVariant)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete asset", tint = cs.error)
                }
            }
        }
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1_048_576L -> "${"%.1f".format(bytes / 1_048_576.0)} MB"
    bytes >= 1024L -> "${bytes / 1024L} KB"
    else -> "$bytes B"
}

private fun copyToClipboard(context: Context, text: String, viewModel: AstraViewModel) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("Cloudinary CDN URL", text))
    viewModel.showBanner("Cloudinary URL copied to clipboard.")
}
