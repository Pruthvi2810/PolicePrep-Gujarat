package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.AppFeatureCatalog
import com.example.model.FirestoreSubscriptionPack
import com.example.model.SubscriptionPlan
import com.example.model.UserProfile
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.SaffronPrimary

@Composable
fun AdminSubscriptionManagerScreen(
    packs: List<FirestoreSubscriptionPack>,
    users: List<UserProfile>,
    availablePlans: List<SubscriptionPlan>,
    onSavePack: (FirestoreSubscriptionPack) -> Unit,
    onDeletePack: (String) -> Unit,
    onImportDefaultPacks: () -> Unit,
    onUpdateUserAccess: (
        targetUser: UserProfile,
        subscriptionTier: String,
        manualPaidAccess: Boolean,
        grantedTestIds: List<String>,
        accountStatus: String,
        blockedUntilMs: Long,
        blockReason: String
    ) -> Unit
) {
    var editingId by remember { mutableStateOf("") }
    var packName by remember { mutableStateOf("") }
    var priceInr by remember { mutableStateOf("299") }
    var originalPriceInr by remember { mutableStateOf("599") }
    var durationDays by remember { mutableStateOf("30") }
    var badge by remember { mutableStateOf("") }
    var playProductId by remember { mutableStateOf("") }
    var active by remember { mutableStateOf(true) }
    var selectedFeatures by remember { mutableStateOf(AppFeatureCatalog.allFeatureKeys) }
    var customPerk by remember { mutableStateOf("") }
    var packToDelete by remember { mutableStateOf<FirestoreSubscriptionPack?>(null) }

    // Manual User Paid Access Assignment State
    var userSearch by remember { mutableStateOf("") }
    var selectedUserId by remember { mutableStateOf("") }
    var selectedAssignPlanId by remember { mutableStateOf("monthly") }

    val selectedUser = remember(users, selectedUserId) {
        users.firstOrNull { (it.userId.ifBlank { it.id }) == selectedUserId }
    }
    val matchingUsers = remember(users, userSearch) {
        val q = userSearch.trim()
        val list = if (q.isBlank()) users else users.filter {
            it.username.contains(q, ignoreCase = true) ||
                it.district.contains(q, ignoreCase = true) ||
                it.targetExam.contains(q, ignoreCase = true)
        }
        list.take(12)
    }

    fun resetForm() {
        editingId = ""
        packName = ""
        priceInr = "299"
        originalPriceInr = "599"
        durationDays = "30"
        badge = ""
        playProductId = ""
        active = true
        selectedFeatures = AppFeatureCatalog.allFeatureKeys
        customPerk = ""
    }

    packToDelete?.let { pack ->
        AlertDialog(
            onDismissRequest = { packToDelete = null },
            title = { Text("Delete Subscription Pack?") },
            text = { Text("Remove '${pack.nameEn}' from the Storefront? Existing subscribers keep access until their tier changes.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePack(pack.id)
                        if (editingId == pack.id) resetForm()
                        packToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError, contentColor = Color.White)
                ) { Text("Delete Pack") }
            },
            dismissButton = {
                TextButton(onClick = { packToDelete = null }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_subscription_manager_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Create / Edit Pack with Feature Flags
        item {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (editingId.isBlank()) "Create Subscription Pack" else "Edit Pack ($editingId)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (editingId.isNotBlank()) {
                            OutlinedButton(onClick = { resetForm() }) { Text("New Pack") }
                        }
                    }

                    OutlinedTextField(
                        value = packName,
                        onValueChange = { if (it.length <= 80) packName = it },
                        label = { Text("Pack Name (e.g., PSI Khaki Sprint)*") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_pack_name_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = priceInr,
                            onValueChange = { priceInr = it.filter { ch -> ch.isDigit() }.take(5) },
                            label = { Text("Price ₹*") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = originalPriceInr,
                            onValueChange = { originalPriceInr = it.filter { ch -> ch.isDigit() }.take(5) },
                            label = { Text("MRP ₹") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = durationDays,
                            onValueChange = { durationDays = it.filter { ch -> ch.isDigit() }.take(4) },
                            label = { Text("Days") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = badge,
                            onValueChange = { if (it.length <= 30) badge = it },
                            label = { Text("Badge (e.g. POPULAR)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = playProductId,
                            onValueChange = { if (it.length <= 80) playProductId = it },
                            label = { Text("Play Product ID (opt)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        text = "Features Unlocked Across App for Subscribers",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    AppFeatureCatalog.allFeatures.forEach { feat ->
                        val checked = feat.key in selectedFeatures
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedFeatures = if (checked) selectedFeatures - feat.key else selectedFeatures + feat.key
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    selectedFeatures = if (isChecked) selectedFeatures + feat.key else selectedFeatures - feat.key
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(feat.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(feat.shortSummary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = customPerk,
                        onValueChange = { if (it.length <= 120) customPerk = it },
                        label = { Text("Extra Highlight Perk (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Active on User Storefront", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = active, onCheckedChange = { active = it })
                    }

                    Button(
                        onClick = {
                            val parsedPrice = priceInr.toIntOrNull() ?: 199
                            val parsedOriginal = (originalPriceInr.toIntOrNull() ?: parsedPrice).coerceAtLeast(parsedPrice)
                            val parsedDays = (durationDays.toIntOrNull() ?: 30).coerceIn(1, 3650)
                            val pack = FirestoreSubscriptionPack(
                                id = editingId,
                                nameEn = packName.trim(),
                                nameGu = packName.trim(),
                                priceInr = parsedPrice,
                                originalPriceInr = parsedOriginal,
                                durationDays = parsedDays,
                                durationLabel = "$parsedDays Days",
                                badge = badge.trim(),
                                featureKeys = selectedFeatures.toList(),
                                customFeatures = listOfNotNull(customPerk.trim().takeIf { it.isNotBlank() }),
                                active = active,
                                playProductId = playProductId.trim()
                            )
                            onSavePack(pack)
                            resetForm()
                        },
                        enabled = packName.trim().length >= 2 && selectedFeatures.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("admin_save_pack_button")
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (editingId.isBlank()) "Create & Apply Pack App-Wide" else "Save Pack Changes")
                    }

                    if (packs.isEmpty()) {
                        OutlinedButton(
                            onClick = onImportDefaultPacks,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("admin_import_default_packs_button")
                        ) {
                            Text("Import Default Academy Packs to Edit")
                        }
                    }
                }
            }
        }

        // 2. Live Packs List
        item {
            Text(
                text = "Live Subscription Packs (${packs.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (packs.isEmpty()) {
            item {
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No custom packs in Firestore yet. Users currently see default academy plans.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(packs, key = { it.id }) { pack ->
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${pack.nameEn} • ₹${pack.priceInr} (${pack.durationLabel})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    color = if (pack.active) EmeraldSuccess.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = if (pack.active) "LIVE" else "HIDDEN",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (pack.active) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Features (${pack.featureKeys.size}): " +
                                    pack.featureKeys.joinToString { AppFeatureCatalog.labelForKey(it) },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = pack.active,
                            onCheckedChange = { nextActive ->
                                onSavePack(pack.copy(active = nextActive))
                            }
                        )
                        IconButton(onClick = {
                            editingId = pack.id
                            packName = pack.nameEn
                            priceInr = pack.priceInr.toString()
                            originalPriceInr = pack.originalPriceInr.toString()
                            durationDays = pack.durationDays.toString()
                            badge = pack.badge
                            playProductId = pack.playProductId
                            active = pack.active
                            selectedFeatures = pack.featureKeys.toSet().ifEmpty { AppFeatureCatalog.allFeatureKeys }
                            customPerk = pack.customFeatures.firstOrNull().orEmpty()
                        }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit pack", tint = SaffronPrimary)
                        }
                        IconButton(onClick = { packToDelete = pack }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete pack", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        // 3. Quick Manual Paid Access Assignment for Specific Users
        item {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Manually Grant Paid Pack to User",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Assign any pack's features directly to a user without requiring payment.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = userSearch,
                        onValueChange = { userSearch = it },
                        placeholder = { Text("Search user by name, district or exam...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_pack_grant_user_search")
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(matchingUsers, key = { it.userId.ifBlank { it.id } }) { u ->
                            val uid = u.userId.ifBlank { u.id }
                            val isPaid = u.isPaidSubscriber()
                            FilterChip(
                                selected = selectedUserId == uid,
                                onClick = {
                                    selectedUserId = uid
                                    selectedAssignPlanId = if (u.subscriptionTier.isNotBlank() && u.subscriptionTier != "free") {
                                        u.subscriptionTier
                                    } else {
                                        availablePlans.firstOrNull { it.priceInr > 0 }?.id ?: "monthly"
                                    }
                                },
                                label = { Text("@${u.username} (${if (isPaid) "PAID" else "FREE"})") }
                            )
                        }
                    }

                    selectedUser?.let { target ->
                        Text(
                            text = "Assign Pack for @${target.username}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(availablePlans, key = { it.id }) { plan ->
                                FilterChip(
                                    selected = selectedAssignPlanId.equals(plan.id, ignoreCase = true),
                                    onClick = { selectedAssignPlanId = plan.id },
                                    label = { Text("${plan.nameEn} (₹${plan.priceInr})") }
                                )
                            }
                        }
                        val chosenPlan = availablePlans.firstOrNull { it.id.equals(selectedAssignPlanId, ignoreCase = true) }
                        val grantPaid = (chosenPlan?.priceInr ?: 1) > 0
                        Button(
                            onClick = {
                                onUpdateUserAccess(
                                    target,
                                    selectedAssignPlanId,
                                    grantPaid,
                                    target.grantedTestIds,
                                    target.accountStatus.ifBlank { "active" },
                                    target.blockedUntilMs,
                                    target.blockReason
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("admin_grant_pack_to_user_button")
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (grantPaid) {
                                    "Grant '${chosenPlan?.nameEn ?: selectedAssignPlanId}' to @${target.username}"
                                } else {
                                    "Revert @${target.username} to Free"
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
