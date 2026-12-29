package com.hassan.livetv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.ListItem
import androidx.tv.material3.ListItemDefaults
import androidx.tv.material3.Text
import com.hassan.livetv.data.model.ChannelCategory
import com.hassan.livetv.ui.theme.CardBackground
import com.hassan.livetv.ui.theme.CardBackgroundFocused
import com.hassan.livetv.ui.theme.OnSurface
import com.hassan.livetv.ui.theme.PrimaryBlue

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun CategoryNavigation(
    selectedCategory: ChannelCategory,
    favoriteCount: Int,
    onCategorySelected: (ChannelCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .background(CardBackground)
            .padding(vertical = 8.dp),
    ) {
        items(ChannelCategory.entries) { category ->
            val label = when (category) {
                ChannelCategory.FAVORITES -> "Favorites ($favoriteCount)"
                else -> category.displayName
            }
            ListItem(
                selected = category == selectedCategory,
                onClick = { onCategorySelected(category) },
                headlineContent = {
                    Text(
                        text = label,
                        color = if (category == selectedCategory) PrimaryBlue else OnSurface,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ListItemDefaults.colors(
                    containerColor = CardBackground,
                    focusedContainerColor = CardBackgroundFocused,
                    selectedContainerColor = CardBackground,
                ),
            )
        }
    }
}
