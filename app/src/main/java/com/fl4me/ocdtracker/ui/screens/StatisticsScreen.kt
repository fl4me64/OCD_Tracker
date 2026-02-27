package com.fl4me.ocdtracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.fl4me.ocdtracker.navigation.Screen
import com.fl4me.ocdtracker.viewmodel.OcdViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(viewModel: OcdViewModel, navController: NavController) {
    val entries by viewModel.ocdEntries.collectAsState()

    Scaffold { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Text(
                    text = "Your Obsessions: ${entries.size}",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(5.dp)
                )
            }
            items(entries) { entry ->
                Card(
                    onClick = {
                        navController.navigate(Screen.ObsessionDetails.withId(entry.id))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 5.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = entry.obsession)
                    }
                }
            }

            /*item {
                DebugDailyResults(viewModel)
            }*/
        }
    }
}

@Composable
fun DebugDailyResults(viewModel: OcdViewModel) {
    val results by viewModel.allDailyResults.collectAsState()
    val entries by viewModel.ocdEntries.collectAsState()

    // Map obsessionId -> obsession name
    val obsessionMap = entries.associateBy { it.id }

    Column(modifier = Modifier.padding(10.dp)) {
        Text(
            text = "🔍 Debug: Showing ${results.take(10).size} of ${results.size} daily results",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        results
            .sortedByDescending { it.date } // Sort by most recent first
            .take(10)
            .forEach { result ->
                val obsessionName = obsessionMap[result.obsessionId]?.obsession ?: "Unknown Obsession"
                Text(
                    text = "📅 ${result.date} | 🧠 $obsessionName | ✅ Success: ${result.successLevel}",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
    }
}