package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Ayah
import com.example.data.model.ThematicTopic
import com.example.data.model.TopicSubCategory
import com.example.ui.theme.*
import com.example.ui.viewmodel.StudyViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicsScreen(
    studyViewModel: StudyViewModel,
    onNavigateToSurah: (Int, Int) -> Unit,
    onNavigateBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val allTopics = studyViewModel.thematicTopics
    val selectedTopic by studyViewModel.selectedTopic.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryFilter by remember { mutableStateOf<String?>(null) }
    var highlightedTopicId by remember { mutableStateOf<String?>("etiquette") }
    var viewMode by remember { mutableStateOf("list") } // "list" (matches screenshot) or "grid"

    val categories = remember(allTopics) {
        listOf("All") + allTopics.map { it.category }.distinct()
    }

    val filteredTopics = remember(searchQuery, selectedCategoryFilter, allTopics) {
        allTopics.filter { topic ->
            val matchesQuery = searchQuery.isBlank() ||
                    topic.title.contains(searchQuery, ignoreCase = true) ||
                    topic.subtitle.contains(searchQuery, ignoreCase = true) ||
                    topic.description.contains(searchQuery, ignoreCase = true) ||
                    topic.subtopics.any { it.contains(searchQuery, ignoreCase = true) }
            val matchesCat = selectedCategoryFilter == null || selectedCategoryFilter == "All" || topic.category == selectedCategoryFilter
            matchesQuery && matchesCat
        }
    }

    if (selectedTopic != null) {
        TopicDetailView(
            topic = selectedTopic!!,
            onBack = { studyViewModel.clearSelectedTopic() },
            onNavigateToSurah = onNavigateToSurah,
            modifier = modifier
        )
        return
    }

    if (onNavigateBack != null) {
        BackHandler(onBack = onNavigateBack)
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                expandedHeight = 52.dp,
                navigationIcon = {
                    if (onNavigateBack != null) {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.testTag("topics_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF507E47).copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GridView,
                                contentDescription = null,
                                tint = Color(0xFF436F3A),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Quranic Topics",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Explore by Theme & Life Guidance",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewMode = if (viewMode == "list") "grid" else "list" }
                    ) {
                        Icon(
                            imageVector = if (viewMode == "list") Icons.Outlined.GridView else Icons.Outlined.ViewList,
                            contentDescription = "Toggle View Mode"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search topics (e.g. Allah, Akhirah, Ibadah)...") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Filled.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(imageVector = Icons.Filled.Clear, contentDescription = "Clear")
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("topics_search_field"),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true
                )

                if (viewMode == "list") {
                    // Screenshot matching List View
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("topics_list_view"),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(filteredTopics) { topic ->
                            val isHighlighted = highlightedTopicId == topic.id
                            TopicScreenshotRowItem(
                                topic = topic,
                                isHighlighted = isHighlighted,
                                onClick = {
                                    highlightedTopicId = topic.id
                                    studyViewModel.selectTopic(topic)
                                }
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                                thickness = 0.8.dp,
                                modifier = Modifier.padding(start = 76.dp)
                            )
                        }
                    }
                } else {
                    // Category Chips (available in grid mode)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            val isSelected = (selectedCategoryFilter == null && cat == "All") || selectedCategoryFilter == cat
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedCategoryFilter = if (cat == "All") null else cat
                                },
                                label = { Text(cat, fontSize = 12.sp) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Topics Grid (4-square grid style)
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(filteredTopics) { topic ->
                            TopicGridCard(
                                topic = topic,
                                onClick = {
                                    highlightedTopicId = topic.id
                                    studyViewModel.selectTopic(topic)
                                }
                            )
                        }
                    }
                }
            }
        }
}

/**
 * Clean List Row Item identical to user's screenshot:
 * Rounded light icon box on left + Title in medium-bold typography.
 */
@Composable
private fun TopicScreenshotRowItem(
    topic: ThematicTopic,
    isHighlighted: Boolean,
    onClick: () -> Unit
) {
    val backgroundColor = if (isHighlighted) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    } else {
        Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(backgroundColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("topic_row_${topic.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Rounded Light Box for Icon
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFF1F3F5)),
            contentAlignment = Alignment.Center
        ) {
            TopicSpecificIcon(topic = topic)
        }

        Spacer(modifier = Modifier.width(16.dp))

        // Title matching user screenshot
        Text(
            text = topic.title,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Medium
            ),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Renders the accurate icon matching the user screenshot:
 * 1. Allah ﷻ -> Arabic calligraphy "آللّه"
 * 2. Aqidah (Belief) -> Sparkles / star
 * 3. Ibadah (worship of Allah) -> Dual loops
 * 4. Akhirah (Afterlife) -> Sun horizon & pillars
 * 5. Etiquette and manners -> Clock / watch
 * 6. History & Biographies -> Hourglass
 * 7. Mu'amalat (dealings) -> Scales of justice
 */
@Composable
private fun TopicSpecificIcon(topic: ThematicTopic) {
    val iconColor = Color(0xFF6B7280)

    when (topic.id) {
        "allah" -> {
            Text(
                text = "آللّه",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF4B5563),
                fontFamily = FontFamily.Serif
            )
        }
        "aqidah" -> {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(24.dp)
            )
        }
        "ibadah" -> {
            // Dual loops matching the user's screenshot
            Canvas(modifier = Modifier.size(24.dp)) {
                val stroke = 2.dp.toPx()
                // Left loop
                drawRoundRect(
                    color = iconColor,
                    topLeft = Offset(2.5.dp.toPx(), 6.dp.toPx()),
                    size = Size(9.5.dp.toPx(), 12.dp.toPx()),
                    cornerRadius = CornerRadius(4.5.dp.toPx()),
                    style = Stroke(stroke)
                )
                // Right loop
                drawRoundRect(
                    color = iconColor,
                    topLeft = Offset(12.dp.toPx(), 6.dp.toPx()),
                    size = Size(9.5.dp.toPx(), 12.dp.toPx()),
                    cornerRadius = CornerRadius(4.5.dp.toPx()),
                    style = Stroke(stroke)
                )
            }
        }
        "akhirah" -> {
            // Sun horizon and vertical pillars matching the screenshot
            Canvas(modifier = Modifier.size(24.dp)) {
                val stroke = 1.8.dp.toPx()
                // Small sun circle
                drawCircle(
                    color = iconColor,
                    radius = 2.8.dp.toPx(),
                    center = Offset(6.dp.toPx(), 7.dp.toPx()),
                    style = Stroke(stroke)
                )
                // Horizontal horizon line
                drawLine(
                    color = iconColor,
                    start = Offset(3.dp.toPx(), 13.5.dp.toPx()),
                    end = Offset(21.dp.toPx(), 13.5.dp.toPx()),
                    strokeWidth = stroke
                )
                // Three vertical pillars / rays
                drawLine(
                    color = iconColor,
                    start = Offset(7.5.dp.toPx(), 13.5.dp.toPx()),
                    end = Offset(7.5.dp.toPx(), 20.dp.toPx()),
                    strokeWidth = stroke
                )
                drawLine(
                    color = iconColor,
                    start = Offset(12.dp.toPx(), 13.5.dp.toPx()),
                    end = Offset(12.dp.toPx(), 20.dp.toPx()),
                    strokeWidth = stroke
                )
                drawLine(
                    color = iconColor,
                    start = Offset(16.5.dp.toPx(), 13.5.dp.toPx()),
                    end = Offset(16.5.dp.toPx(), 20.dp.toPx()),
                    strokeWidth = stroke
                )
            }
        }
        "etiquette" -> {
            Icon(
                imageVector = Icons.Outlined.Schedule,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(23.dp)
            )
        }
        "history" -> {
            Icon(
                imageVector = Icons.Outlined.HourglassEmpty,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(23.dp)
            )
        }
        "muamalat" -> {
            Icon(
                imageVector = Icons.Outlined.Balance,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(23.dp)
            )
        }
        else -> {
            Icon(
                imageVector = getTopicIcon(topic.iconName),
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun TopicGridCard(
    topic: ThematicTopic,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("topic_card_${topic.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFF1F3F5)),
                    contentAlignment = Alignment.Center
                ) {
                    TopicSpecificIcon(topic = topic)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${topic.ayahs.size} verses",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = topic.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = topic.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopicDetailView(
    topic: ThematicTopic,
    onBack: () -> Unit,
    onNavigateToSurah: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSubCategory by remember { mutableStateOf<TopicSubCategory?>(null) }

    BackHandler(enabled = true) {
        if (selectedSubCategory != null) {
            selectedSubCategory = null
        } else {
            onBack()
        }
    }

    val currentTitle = selectedSubCategory?.title ?: topic.title

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                expandedHeight = 52.dp,
                title = {
                    Text(
                        text = currentTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp
                        ),
                        maxLines = 1
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (selectedSubCategory != null) {
                            selectedSubCategory = null
                        } else {
                            onBack()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF558B54),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        },
        modifier = modifier
    ) { innerPadding ->
        if (selectedSubCategory != null) {
            // Detailed Verses View for the selected SubCategory
            val subCat = selectedSubCategory!!
            val ayahsToShow = if (subCat.ayahs.isNotEmpty()) subCat.ayahs else topic.ayahs
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(vertical = 16.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Verses & Lessons (${subCat.count})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF558B54)
                        )
                        Text(
                            text = topic.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(ayahsToShow) { ayah ->
                    AyahCard(ayah = ayah, onNavigateToSurah = onNavigateToSurah)
                }
            }
        } else if (topic.subCategories.isNotEmpty()) {
            // Identical to user's screenshot
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(innerPadding)
                    .testTag("subcategories_list"),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(topic.subCategories) { subCat ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedSubCategory = subCat }
                            .padding(horizontal = 16.dp, vertical = 18.dp)
                            .testTag("subcat_${subCat.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = subCat.title,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Normal
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "${subCat.count}",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 15.sp,
                                color = Color(0xFF6B7280)
                            )
                        )
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                        thickness = 0.8.dp
                    )
                }
            }
        } else {
            // General topic verses if subCategories is empty
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                item {
                    Text(
                        text = topic.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                items(topic.ayahs) { ayah ->
                    AyahCard(ayah = ayah, onNavigateToSurah = onNavigateToSurah)
                }
            }
        }
    }
}

@Composable
private fun AyahCard(
    ayah: Ayah,
    onNavigateToSurah: (Int, Int) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Surah ${ayah.surahNumber}:${ayah.ayahNumber}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF558B54)
                )
                OutlinedButton(
                    onClick = { onNavigateToSurah(ayah.surahNumber, ayah.ayahNumber) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Read in Surah", fontSize = 11.sp)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = ayah.textArabic,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = UthmanicHafsFontFamily,
                    fontSize = 21.sp,
                    lineHeight = 36.sp
                ),
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.onSurface
            )

            val context = androidx.compose.ui.platform.LocalContext.current
            val settingsManager = remember { com.example.data.preferences.AppSettingsManager(context) }
            val appSettings by settingsManager.settings.collectAsState()
            val resolvedUrdu by produceState(
                initialValue = com.example.data.local.QuranOfflineDataLoader.peekUrduTranslation(
                    surahNumber = ayah.surahNumber,
                    ayahNumber = ayah.ayahNumber,
                    translator = appSettings.urduTranslator,
                    fallback = ayah.translationUrdu
                ),
                ayah.surahNumber,
                ayah.ayahNumber,
                appSettings.urduTranslator
            ) {
                val loaded = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    com.example.data.local.QuranOfflineDataLoader.getUrduTranslation(
                        surahNumber = ayah.surahNumber,
                        ayahNumber = ayah.ayahNumber,
                        translator = appSettings.urduTranslator
                    ).ifBlank { ayah.translationUrdu }
                }
                if (loaded.isNotBlank()) value = loaded
            }
            if (resolvedUrdu.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = resolvedUrdu,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = JameelNooriNastaleeqFontFamily,
                        fontSize = 15.sp,
                        lineHeight = (15f * 1.6f).sp,
                        textAlign = TextAlign.End,
                        textDirection = androidx.compose.ui.text.style.TextDirection.Rtl
                    ),
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFF1B5E20)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = ayah.translation,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (ayah.keyLesson.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Gold100.copy(alpha = 0.5f))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "💡 ${ayah.keyLesson}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Gold900
                    )
                }
            }
        }
    }
}

private fun getTopicIcon(iconName: String): ImageVector {
    return when (iconName.lowercase()) {
        "shield", "security" -> Icons.Filled.Shield
        "favorite", "heart" -> Icons.Filled.Favorite
        "light", "wb_sunny" -> Icons.Filled.WbSunny
        "group", "people" -> Icons.Filled.People
        "menu_book", "book" -> Icons.Filled.MenuBook
        "psychology", "brain" -> Icons.Filled.Psychology
        "star", "grade" -> Icons.Filled.Star
        else -> Icons.Filled.AutoStories
    }
}
