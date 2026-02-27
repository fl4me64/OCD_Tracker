package com.fl4me.ocdtracker.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import com.fl4me.ocdtracker.model.OcdEntryEntity
import com.fl4me.ocdtracker.viewmodel.OcdViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OcdListScreen(
    viewModel: OcdViewModel,
    onAddEntry: (OcdEntryEntity?) -> Unit,
    onNavigateToAbout: () -> Unit
) {
    // Collect a StateFlow of OCD entries from the ViewModel
    val entries by viewModel.ocdEntries.collectAsState()

    // Remember the scroll state of the LazyColumn
    val listState = rememberLazyListState()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    // Store the last known scroll position
    var previousIndex by remember { mutableStateOf(0) }
    var previousScrollOffset by remember { mutableStateOf(0) }

    // FAB visibility state
    var fabVisible by remember { mutableStateOf(true) }

    var recentlyDeletedEntry by remember { mutableStateOf<OcdEntryEntity?>(null) }

    // Start a coroutine
    LaunchedEffect(listState) {
        // Observe changes to the scroll position reactively
        snapshotFlow {
            listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        }.collect { (currentIndex, currentOffset) ->
            // Detect if the user is scrolling downward
            // The user is scrolling downward if the visible item index is increased and vice versa
            val isScrollingDown = when {
                currentIndex > previousIndex -> true
                currentIndex < previousIndex -> false
                else -> currentOffset > previousScrollOffset
            }
            // Show or hide FAB according to isScrollingDown
            fabVisible = !isScrollingDown

            // Save the current scroll position for the next comparison
            previousIndex = currentIndex
            previousScrollOffset = currentOffset
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            AnimatedVisibility(
                visible = fabVisible,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut()
            ) {
                FloatingActionButton(onClick = { onAddEntry(null) }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Entry")
                }
            }
        }
    ) { paddingValues ->
        LazyColumn(modifier = Modifier.fillMaxSize(), state = listState, verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Top), contentPadding = PaddingValues(vertical = 8.dp)) {
            items(entries) { entry ->
                val context = LocalContext.current

                OcdCardWithContextMenu(
                    entry = entry,
                    onEdit = { onAddEntry(entry) }, // Use the same handler for editing
                    onDelete = {
                        viewModel.deleteEntry(entry)
                        recentlyDeletedEntry = entry

                        // Show Snackbar
                        coroutineScope.launch {
                            val result = snackbarHostState.showSnackbar(
                                message = "Obsession deleted.",
                                actionLabel = "Undo",
                                duration = SnackbarDuration.Short
                            )

                            if(result == SnackbarResult.ActionPerformed) {
                                recentlyDeletedEntry?.let { viewModel.insertEntry(it) }
                                recentlyDeletedEntry = null
                            }
                        }
                    },
                    onShare = {
                        val shareText = buildString {
                            appendLine("Obsession:")
                            appendLine(entry.obsession)
                            appendLine()

                            appendLine("Severity:")
                            appendLine(entry.severity)
                            appendLine()

                            appendLine("Response Prevention:")
                            append(entry.responsePrevention)
                        }

                        val sendIntent = android.content.Intent().apply {
                            action = android.content.Intent.ACTION_SEND
                            putExtra(android.content.Intent.EXTRA_TEXT, shareText)
                            type = "text/plain"
                        }

                        val shareIntent = android.content.Intent.createChooser(sendIntent, "Share OCD Entry")
                        context.startActivity(shareIntent)
                    }
                )

                // Card without context menu
                /*Card(
                    onClick = {
                        onAddEntry(entry)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = "Obsession:", fontWeight = FontWeight.Bold)
                        Text(text = entry.obsession)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(text = "Severity:", fontWeight = FontWeight.Bold)
                        Text(text = entry.severity.toString())
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(text = "Response Prevention:", fontWeight = FontWeight.Bold)
                        Text(text = entry.responsePrevention)
                    }
                }*/
            }
        }
    }
}

@Composable
fun OcdCardWithContextMenu(
    entry: OcdEntryEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .clickable { onEdit() },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "Obsession:", fontWeight = FontWeight.Bold)
                Text(text = entry.obsession)
                Spacer(modifier = Modifier.height(10.dp))
                Text(text = "Severity:", fontWeight = FontWeight.Bold)
                Text(text = entry.severity.toString())
                Spacer(modifier = Modifier.height(10.dp))
                Text(text = "Response Prevention:", fontWeight = FontWeight.Bold)
                Text(text = entry.responsePrevention)
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
            ) {
                IconButton(
                    onClick = { menuExpanded = true },
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "More Options"
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit") },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete") },
                        onClick = {
                            menuExpanded = false
                            showDeleteConfirmation = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Share") },
                        onClick = {
                            menuExpanded = false
                            onShare()
                        }
                    )
                }
            }
        }

        if(showDeleteConfirmation) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirmation = false },
                title = { Text("Delete Entry?") },
                text = { Text("Are you sure you want to delete this obsession? This will remove all data associated with it.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showDeleteConfirmation = false
                            onDelete()
                        }
                    ) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirmation = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}