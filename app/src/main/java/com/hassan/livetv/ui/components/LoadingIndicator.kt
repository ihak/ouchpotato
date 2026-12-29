package com.hassan.livetv.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.hassan.livetv.ui.theme.OnBackground
import com.hassan.livetv.ui.theme.PrimaryBlue

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun LoadingIndicator(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(color = PrimaryBlue)
        Spacer(modifier = Modifier.height(16.dp))
        Text("Loading channels…", color = OnBackground)
    }
}
