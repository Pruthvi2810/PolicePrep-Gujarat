package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.localized
import com.example.model.TopperStanding
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.KhakiGold
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SaffronPrimary
import com.example.viewmodel.UiState
import java.util.Locale

private val GoldMedal = Color(0xFFF59E0B)
private val SilverMedal = Color(0xFF94A3B8)
private val BronzeMedal = Color(0xFFCD7F32)

fun formatPointsLabel(points: Double): String {
    return if (points % 1.0 == 0.0) {
        points.toInt().toString()
    } else {
        String.format(Locale.US, "%.2f", points).trimEnd('0').trimEnd('.')
    }
}

@Composable
fun ToppersLeaderboardScreen(
    language: AppLanguage,
    standingsState: UiState<List<TopperStanding>>,
    selectedExamFilter: String,
    currentUserId: String?,
    currentUserDistrict: String,
    isGuestMode: Boolean,
    hasFullAnalytics: Boolean = true,
    onSelectExamFilter: (String) -> Unit,
    onStartMockTest: () -> Unit,
    onSignInClick: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var districtOnly by remember { mutableStateOf(false) }

    val examFilters = listOf("ALL", "PSI", "LRD", "JAIL_SEPOY", "GPSC", "GSSSB")
    val allStandings = (standingsState as? UiState.Success)?.data.orEmpty()

    val myGlobalRankIndex = remember(allStandings, currentUserId) {
        if (currentUserId.isNullOrBlank()) -1
        else allStandings.indexOfFirst { it.userId == currentUserId }
    }
    val myStanding = if (myGlobalRankIndex >= 0) allStandings[myGlobalRankIndex] else null

    val filteredStandings = remember(allStandings, searchQuery, districtOnly, currentUserDistrict) {
        allStandings.filter { entry ->
            val matchesDistrict = !districtOnly ||
                currentUserDistrict.isBlank() ||
                entry.district.equals(currentUserDistrict, ignoreCase = true)
            val q = searchQuery.trim()
            val matchesQuery = q.isBlank() ||
                entry.username.contains(q, ignoreCase = true) ||
                entry.district.contains(q, ignoreCase = true)
            matchesDistrict && matchesQuery
        }
    }

    val isDefaultUnfilteredView = !districtOnly && searchQuery.isBlank()
    val showPodium = isDefaultUnfilteredView && filteredStandings.size >= 2
    val podiumEntries = if (showPodium) filteredStandings.take(3) else emptyList()
    val listStartIndex = if (showPodium) 3 else 0
    val remainingEntries = if (showPodium) filteredStandings.drop(3) else filteredStandings

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("toppers_leaderboard_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Tactical Hero Banner + Personal Standing Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("toppers_hero_card")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(NavyDeep, NavyPrimary, Color(0xFF1E3F7A))
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    color = KhakiGold.copy(alpha = 0.22f),
                                    shape = CircleShape,
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.EmojiEvents,
                                            contentDescription = null,
                                            tint = KhakiGold,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = localized(language, "Toppers Leaderboard", "ટોપર્સ લીડરબોર્ડ"),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = localized(
                                            language,
                                            "Cumulative mock test score rankings",
                                            "કુલ મોક ટેસ્ટ સ્કોર આધારિત રેન્કિંગ"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.8f)
                                    )
                                }
                            }
                            Surface(
                                color = SaffronPrimary.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "${allStandings.size} Cadets",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = SaffronPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        // Personal Standing Motivator Box
                        Surface(
                            color = Color.White.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("toppers_personal_standing_box")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (myStanding != null) {
                                    val myRank = myGlobalRankIndex + 1
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = localized(language, "YOUR CUMULATIVE STANDING", "તમારું કુલ રેન્કિંગ"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = KhakiGold,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Rank #$myRank • ${formatPointsLabel(myStanding.cumulativeScore)} pts",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontFamily = MonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "${myStanding.testsCompleted} mock tests",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White
                                            )
                                            Text(
                                                text = "${myStanding.avgAccuracyPercent.toInt()}% avg accuracy",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.78f)
                                            )
                                        }
                                    }
                                    val motivatorText = when {
                                        myRank == 1 -> localized(
                                            language,
                                            "Leading the academy standings! Keep solving tests to hold #1.",
                                            "તમે એકેડેમીમાં #1 પર છો! તમારો ક્રમ જાળવી રાખવા ટેસ્ટ આપતા રહો."
                                        )
                                        myGlobalRankIndex > 0 -> {
                                            val ahead = allStandings[myGlobalRankIndex - 1]
                                            val gap = (ahead.cumulativeScore - myStanding.cumulativeScore).coerceAtLeast(0.0)
                                            localized(
                                                language,
                                                "${formatPointsLabel(gap)} pts behind #${myRank - 1} (@${ahead.username}). Take another mock test to climb!",
                                                "#${myRank - 1} થી માત્ર ${formatPointsLabel(gap)} પોઈન્ટ પાછળ! આગળ વધવા નવી મોક ટેસ્ટ આપો."
                                            )
                                        }
                                        else -> ""
                                    }
                                    if (motivatorText.isNotBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.TrendingUp,
                                                contentDescription = null,
                                                tint = EmeraldSuccess,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = motivatorText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.9f)
                                            )
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = localized(language, "Join the Toppers Board", "ટોપર્સ બોર્ડમાં જોડાઓ"),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                            Text(
                                                text = localized(
                                                    language,
                                                    "Complete mock tests to build your cumulative score and compete fairly with peers.",
                                                    "મોક ટેસ્ટ પૂર્ણ કરી તમારો કુલ સ્કોર બનાવો અને સાથીઓ સાથે સ્પર્ધા કરો."
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.8f)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Button(
                                            onClick = onStartMockTest,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = SaffronPrimary,
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier.testTag("toppers_take_test_button")
                                        ) {
                                            Text(localized(language, "Take Test", "ટેસ્ટ આપો"))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isGuestMode) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = localized(language, "Guest Preview Mode", "ગેસ્ટ પ્રીવ્યૂ મોડ"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = localized(
                                    language,
                                    "Sign in with Google to publish your cumulative mock test scores to the live academy leaderboard.",
                                    "લાઇવ લીડરબોર્ડમાં તમારો સ્કોર ઉમેરવા Google વડે સાઇન ઇન કરો."
                                ),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        TextButton(onClick = onSignInClick) {
                            Text(localized(language, "Sign In", "સાઇન ઇન"))
                        }
                    }
                }
            }
        }

        // 2. Exam Filter Chips & District Filter / Search
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(examFilters) { exam ->
                        val label = if (exam == "ALL") localized(language, "All Exams", "બધી પરીક્ષા") else exam
                        FilterChip(
                            selected = selectedExamFilter == exam,
                            onClick = { onSelectExamFilter(exam) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("toppers_exam_chip_$exam")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(localized(language, "Search @cadet or district", "@નામ અથવા જિલ્લો શોધો"))
                        },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("toppers_search_input")
                    )

                    if (currentUserDistrict.isNotBlank()) {
                        FilterChip(
                            selected = districtOnly,
                            onClick = { if (hasFullAnalytics) districtOnly = !districtOnly },
                            enabled = hasFullAnalytics,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = if (hasFullAnalytics) currentUserDistrict else "$currentUserDistrict (Pro)",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.testTag("toppers_district_filter_chip")
                        )
                    }
                }
            }
        }

        // 3. Loading / Error / Standings Content
        when (standingsState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            is UiState.Error -> {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = CrimsonError.copy(alpha = 0.08f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Unable to load Toppers Leaderboard",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = CrimsonError
                            )
                            Text(
                                text = standingsState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            is UiState.Success -> {
                if (filteredStandings.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FilterList,
                                    contentDescription = null,
                                    tint = SaffronPrimary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = localized(
                                        language,
                                        "No Toppers Match This Filter",
                                        "આ ફિલ્ટર માટે કોઈ સ્કોર મળ્યો નથી"
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = localized(
                                        language,
                                        "Complete a mock test in $selectedExamFilter or clear your filters to see cumulative standings.",
                                        "કુલ રેન્કિંગ જોવા માટે મોક ટેસ્ટ આપો અથવા ફિલ્ટર દૂર કરો."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (districtOnly || searchQuery.isNotBlank()) {
                                        OutlinedButton(onClick = {
                                            districtOnly = false
                                            searchQuery = ""
                                        }) {
                                            Text("Clear Filters")
                                        }
                                    }
                                    Button(onClick = onStartMockTest) {
                                        Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(localized(language, "Take Mock Test", "મોક ટેસ્ટ આપો"))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (showPodium) {
                        item {
                            ToppersPodiumShowcase(
                                podiumEntries = podiumEntries,
                                currentUserId = currentUserId,
                                language = language
                            )
                        }
                    }

                    if (remainingEntries.isNotEmpty()) {
                        item {
                            Text(
                                text = if (showPodium) {
                                    localized(language, "Full Cumulative Standings", "સંપૂર્ણ કુલ રેન્કિંગ")
                                } else {
                                    localized(language, "Filtered Standings (${filteredStandings.size})", "ફિલ્ટર કરેલ રેન્કિંગ (${filteredStandings.size})")
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }

                        itemsIndexed(
                            items = remainingEntries,
                            key = { _, item -> item.userId }
                        ) { idx, entry ->
                            val rank = if (isDefaultUnfilteredView) {
                                listStartIndex + idx + 1
                            } else {
                                (allStandings.indexOfFirst { it.userId == entry.userId }.takeIf { it >= 0 } ?: idx) + 1
                            }
                            TopperStandingRowCard(
                                rank = rank,
                                standing = entry,
                                isCurrentUser = !currentUserId.isNullOrBlank() && entry.userId == currentUserId,
                                language = language
                            )
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WorkspacePremium,
                                    contentDescription = null,
                                    tint = KhakiGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = localized(
                                        language,
                                        "Cumulative practice standings sum your verified mock test scores (ties broken by accuracy & speed). Distinct from official GPRB/GPSC merit lists.",
                                        "આ પ્રેક્ટિસ મોક ટેસ્ટના કુલ સ્કોર પર આધારિત રેન્કિંગ છે (સમાન સ્કોર પર ચોકસાઈ અને ઝડપ મુજબ ક્રમ)."
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToppersPodiumShowcase(
    podiumEntries: List<TopperStanding>,
    currentUserId: String?,
    language: AppLanguage
) {
    val first = podiumEntries.getOrNull(0)
    val second = podiumEntries.getOrNull(1)
    val third = podiumEntries.getOrNull(2)

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("toppers_podium_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.MilitaryTech,
                    contentDescription = null,
                    tint = GoldMedal,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = localized(language, "Top Performers Podium", "ટોચના પર્ફોર્મર્સ પોડિયમ"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                if (second != null) {
                    PodiumColumnCard(
                        rank = 2,
                        standing = second,
                        medalColor = SilverMedal,
                        pedestalHeightDp = 128,
                        isCurrentUser = !currentUserId.isNullOrBlank() && second.userId == currentUserId,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (first != null) {
                    PodiumColumnCard(
                        rank = 1,
                        standing = first,
                        medalColor = GoldMedal,
                        pedestalHeightDp = 152,
                        isCurrentUser = !currentUserId.isNullOrBlank() && first.userId == currentUserId,
                        modifier = Modifier.weight(1.1f)
                    )
                }
                if (third != null) {
                    PodiumColumnCard(
                        rank = 3,
                        standing = third,
                        medalColor = BronzeMedal,
                        pedestalHeightDp = 114,
                        isCurrentUser = !currentUserId.isNullOrBlank() && third.userId == currentUserId,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PodiumColumnCard(
    rank: Int,
    standing: TopperStanding,
    medalColor: Color,
    pedestalHeightDp: Int,
    isCurrentUser: Boolean,
    modifier: Modifier = Modifier
) {
    val initials = standing.username
        .replace("_", " ")
        .trim()
        .take(2)
        .uppercase()
        .ifBlank { "C" }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.testTag("toppers_podium_rank_$rank")
    ) {
        Box(contentAlignment = Alignment.BottomCenter) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(if (rank == 1) 54.dp else 46.dp)
                    .clip(CircleShape)
                    .background(medalColor.copy(alpha = 0.16f))
                    .border(2.dp, medalColor, CircleShape)
            ) {
                Text(
                    text = initials,
                    style = if (rank == 1) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = medalColor
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "@${standing.username}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = standing.district,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(6.dp))

        Surface(
            shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 10.dp, bottomEnd = 10.dp),
            color = if (isCurrentUser) SaffronPrimary.copy(alpha = 0.14f) else medalColor.copy(alpha = 0.12f),
            border = BorderStroke(if (isCurrentUser) 1.5.dp else 1.dp, if (isCurrentUser) SaffronPrimary else medalColor.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(pedestalHeightDp.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = medalColor
                ) {
                    Text(
                        text = "#$rank",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${formatPointsLabel(standing.cumulativeScore)}",
                    style = if (rank == 1) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldSuccess
                )
                Text(
                    text = "pts",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${standing.testsCompleted} tests • ${standing.avgAccuracyPercent.toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isCurrentUser) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "YOU",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = SaffronPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun TopperStandingRowCard(
    rank: Int,
    standing: TopperStanding,
    isCurrentUser: Boolean,
    language: AppLanguage
) {
    val rankColor = when (rank) {
        1 -> GoldMedal
        2 -> SilverMedal
        3 -> BronzeMedal
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrentUser) {
                SaffronPrimary.copy(alpha = 0.08f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = if (isCurrentUser) {
            BorderStroke(1.5.dp, SaffronPrimary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("topper_row_${standing.userId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    color = if (rank <= 3) rankColor else rankColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "#$rank",
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = if (rank <= 3) Color.White else rankColor
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "@${standing.username}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isCurrentUser) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = SaffronPrimary.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = SaffronPrimary,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = "YOU",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = SaffronPrimary
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "${standing.district} • ${standing.primaryExamType}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = localized(
                            language,
                            "${standing.testsCompleted} tests • Best: ${formatPointsLabel(standing.bestScore)} pts",
                            "${standing.testsCompleted} ટેસ્ટ • શ્રેષ્ઠ: ${formatPointsLabel(standing.bestScore)} પોઈન્ટ"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${formatPointsLabel(standing.cumulativeScore)} pts",
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldSuccess
                )
                Text(
                    text = "${standing.avgAccuracyPercent.toInt()}% avg acc",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
