package com.tnblogspud.com.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedFilterChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tnblogspud.com.data.api.JobFilterItem

@Composable
fun SearchBarWithFilters(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    placeholderText: String = "Search...",
    modifier: Modifier = Modifier
) {
    SearchBarWithFilters(
        searchQuery = query,
        onSearchQueryChange = onQueryChange,
        onSearchTriggered = onSearch,
        placeholderText = placeholderText,
        categories = emptyList(),
        selectedCategory = "",
        onCategorySelected = {},
        modifier = modifier
    )
}

@Composable
fun SearchBarWithFilters(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSearchTriggered: () -> Unit,
    placeholderText: String = "Search jobs, roles, companies...",
    categories: List<String> = emptyList(),
    selectedCategory: String = "",
    onCategorySelected: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 0.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("search_input_field"),
            placeholder = {
                Text(
                    text = placeholderText,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            onSearchQueryChange("")
                            onSearchTriggered()
                        },
                        modifier = Modifier.testTag("clear_search_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Clear search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(0.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    focusManager.clearFocus()
                    onSearchTriggered()
                }
            )
        )

        // Categories chip row if categories are provided
        if (categories.isNotEmpty()) {
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                categories.forEach { category ->
                    val isSelected = category == selectedCategory
                    FilterChip(
                        selected = isSelected,
                        onClick = { onCategorySelected(category) },
                        modifier = Modifier.height(36.dp),
                        label = {
                            Text(
                                text = category,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 11.5.sp
                                )
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                            selectedBorderColor = MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            }
        }
    }
}

/**
 * Rich Search & WordPress Category / Job-Type Filtering Bar for the Job List screen.
 * Supports:
 * - Instant title & multi-keyword search input (52.dp height)
 * - Filter sheet trigger with active filter count badge
 * - One-tap WordPress Job Type chips (Full Time, Part Time, Remote, Internship, Freelance, etc.)
 * - One-tap WordPress Categories chips populated from /wp-json/wp/v2/job_listing_category
 * - Location dropdown trigger and Clear All action
 */
@Composable
fun JobSearchBarWithFilters(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSearchTriggered: () -> Unit,
    selectedLocation: JobFilterItem?,
    selectedIndustry: JobFilterItem?,
    selectedJobType: JobFilterItem?,
    activeFilterCount: Int,
    onOpenFilterSheet: (initialTab: Int) -> Unit,
    onClearLocation: () -> Unit,
    onClearIndustry: () -> Unit,
    onClearJobType: () -> Unit,
    onClearAllFilters: () -> Unit,
    placeholderText: String = "Search jobs by title, keyword, company...",
    availableCategories: List<JobFilterItem> = emptyList(),
    availableJobTypes: List<JobFilterItem> = emptyList(),
    isLoadingFilters: Boolean = false,
    onSelectCategoryItem: (JobFilterItem?) -> Unit = {},
    onSelectJobTypeItem: (JobFilterItem?) -> Unit = {},
    quickCategories: List<String> = emptyList(),
    selectedCategory: String = "",
    onCategorySelected: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val chipShape = RoundedCornerShape(10.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        // 1. Search Input Field + Filter Sheet Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("job_search_input_field"),
                placeholder = {
                    Text(
                        text = placeholderText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search jobs",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                onSearchQueryChange("")
                                onSearchTriggered()
                            },
                            modifier = Modifier.testTag("clear_job_search_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        focusManager.clearFocus()
                        onSearchTriggered()
                    }
                )
            )

            Spacer(modifier = Modifier.width(8.dp))

            // Filter Sheet Button
            Surface(
                onClick = { onOpenFilterSheet(1) },
                shape = RoundedCornerShape(14.dp),
                color = if (activeFilterCount > 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .size(52.dp)
                    .testTag("open_filters_sheet_btn")
            ) {
                Box(
                    modifier = Modifier.size(52.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (activeFilterCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ) {
                                    Text("$activeFilterCount")
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Open filters ($activeFilterCount active)",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Open filters",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // 2. Quick Work-Type & Location Row (WordPress Job Types: Full Time, Remote, Internship, Part Time, etc.)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Location selector chip
            FilterChip(
                selected = selectedLocation != null,
                onClick = {
                    if (selectedLocation != null) onClearLocation()
                    else onOpenFilterSheet(0)
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                },
                label = {
                    Text(
                        text = selectedLocation?.name ?: "Location",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    )
                },
                trailingIcon = if (selectedLocation != null) {
                    {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear location",
                            modifier = Modifier.size(14.dp)
                        )
                    }
                } else null,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                shape = chipShape,
                modifier = Modifier
                    .height(36.dp)
                    .testTag("quick_filter_location_chip")
            )

            // Direct one-tap WordPress Job Type chips (Full Time, Part Time, Remote, Internship, Freelance, etc.)
            if (availableJobTypes.isNotEmpty()) {
                availableJobTypes.forEach { jobType ->
                    val isSelected = selectedJobType != null &&
                        ((jobType.id > 0 && selectedJobType.id == jobType.id) ||
                            selectedJobType.name.equals(jobType.name, ignoreCase = true))
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            if (isSelected) onClearJobType() else onSelectJobTypeItem(jobType)
                        },
                        leadingIcon = if (isSelected) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        } else null,
                        label = {
                            Text(
                                text = jobType.name,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.sp
                                )
                            )
                        },
                        trailingIcon = if (isSelected) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear ${jobType.name}",
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onTertiaryContainer
                        ),
                        shape = chipShape,
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("quick_filter_job_type_${jobType.slug.ifBlank { jobType.name.lowercase().replace(" ", "_") }}")
                    )
                }
            } else {
                // Fallback Job Type sheet pill while loading
                FilterChip(
                    selected = selectedJobType != null,
                    onClick = {
                        if (selectedJobType != null) onClearJobType()
                        else onOpenFilterSheet(2)
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = {
                        Text(
                            text = selectedJobType?.name ?: "Job Type",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                    ),
                    shape = chipShape,
                    modifier = Modifier
                        .height(36.dp)
                        .testTag("quick_filter_job_type_chip")
                )
            }

            // Reset chip when any filter is active
            if (activeFilterCount > 0) {
                FilterChip(
                    selected = true,
                    onClick = onClearAllFilters,
                    modifier = Modifier
                        .height(36.dp)
                        .testTag("quick_filter_clear_all_chip"),
                    label = {
                        Text(
                            text = "Reset ($activeFilterCount)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        )
                    },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Reset all filters",
                            modifier = Modifier.size(13.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer,
                        selectedTrailingIconColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    shape = chipShape
                )
            }
        }

        Spacer(modifier = Modifier.height(5.dp))

        // 3. WordPress Categories Row (populated live from /wp-json/wp/v2/job_listing_category)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // "All Categories" chip
            val isAllSelected = selectedIndustry == null
            FilterChip(
                selected = isAllSelected,
                onClick = { onClearIndustry() },
                modifier = Modifier
                    .height(34.dp)
                    .testTag("quick_filter_category_All"),
                label = {
                    Text(
                        text = "All Categories",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isAllSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 11.5.sp
                        )
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isAllSelected,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                    selectedBorderColor = MaterialTheme.colorScheme.primary
                ),
                shape = chipShape
            )

            // Selected category pinned first if it isn't in the top preview list
            val topCategories = availableCategories.take(14)
            val orderedCategories = if (selectedIndustry != null &&
                topCategories.none { it.id == selectedIndustry.id && it.name.equals(selectedIndustry.name, ignoreCase = true) }
            ) {
                listOf(selectedIndustry) + topCategories
            } else {
                topCategories
            }

            if (orderedCategories.isNotEmpty()) {
                orderedCategories.forEach { categoryItem ->
                    val isSelected = selectedIndustry != null &&
                        ((categoryItem.id > 0 && selectedIndustry.id == categoryItem.id) ||
                            selectedIndustry.name.equals(categoryItem.name, ignoreCase = true))
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            if (isSelected) onClearIndustry() else onSelectCategoryItem(categoryItem)
                        },
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("quick_filter_wp_category_${categoryItem.id}"),
                        label = {
                            val labelText = if (categoryItem.count > 0) {
                                "${categoryItem.name} (${categoryItem.count})"
                            } else {
                                categoryItem.name
                            }
                            Text(
                                text = labelText,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 11.5.sp
                                )
                            )
                        },
                        trailingIcon = if (isSelected) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear ${categoryItem.name}",
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedTrailingIconColor = MaterialTheme.colorScheme.onPrimary,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                            selectedBorderColor = MaterialTheme.colorScheme.primary
                        ),
                        shape = chipShape
                    )
                }

                // "More Categories" chip opening the full searchable WordPress Categories tab
                if (availableCategories.size > 14) {
                    FilterChip(
                        selected = false,
                        onClick = { onOpenFilterSheet(1) },
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("quick_filter_more_categories_chip"),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Work,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        label = {
                            Text(
                                text = "All (${availableCategories.size})",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp
                                )
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            iconColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        shape = chipShape
                    )
                }
            } else if (!isLoadingFilters && quickCategories.size > 1) {
                quickCategories.filterNot { it.equals("All", ignoreCase = true) }.forEach { category ->
                    val isSelected = category.equals(selectedCategory, ignoreCase = true)
                    FilterChip(
                        selected = isSelected,
                        onClick = { onCategorySelected(category) },
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("quick_filter_category_${category.replace(" ", "_")}"),
                        label = {
                            Text(
                                text = category,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 11.5.sp
                                )
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = chipShape
                    )
                }
            }
        }
    }
}


