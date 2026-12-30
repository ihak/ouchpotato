package com.hassan.livetv.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Button
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.hassan.livetv.R
import com.hassan.livetv.ui.theme.OnBackground

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TopBar(
    onSearchQueryChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onSettingsClicked: () -> Unit,
    onMoviesClicked: () -> Unit,
    isRefreshing: Boolean,
    watchTime: String? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.ouch_potato_mascot),
                contentDescription = null,
                modifier = Modifier.size(36.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text("Ouch Potato", color = OnBackground)
            if (watchTime != null) {
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "$watchTime watched",
                    color = OnBackground.copy(alpha = 0.55f),
                    fontSize = 13.sp,
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onMoviesClicked) { Text("Movies") }
            Button(onClick = onRefresh) {
                Text(if (isRefreshing) "Refreshing…" else "Refresh")
            }
            Button(onClick = onSettingsClicked) { Text("Settings") }
        }
    }
}
