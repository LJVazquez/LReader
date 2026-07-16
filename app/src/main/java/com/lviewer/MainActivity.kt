package com.lviewer

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.lviewer.data.GridItem
import com.lviewer.data.getMockItems
import com.lviewer.ui.theme.LViewerTheme
import com.lviewer.viewmodel.ComicViewerViewModel
import com.lviewer.viewmodel.GridViewModel
import com.lviewer.viewmodel.OptionsViewModel
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LViewerTheme {
                val navController = rememberNavController()
                NavHost(
                    navController = navController,
                    startDestination = "grid"
                ) {
                    composable("grid") {
                        val viewModel: GridViewModel = viewModel()
                        val items by viewModel.items.collectAsStateWithLifecycle()
                        val folderDisplayName by viewModel.folderDisplayName.collectAsStateWithLifecycle()

                        val folderTreeLauncher = rememberLauncherForActivityResult(
                            contract = ActivityResultContracts.OpenDocumentTree()
                        ) { uri: Uri? ->
                            uri?.let { viewModel.onFolderSelected(it) }
                        }

                        LViewerScreen(
                            items = items,
                            onComicClick = { id ->
                                navController.navigate("comicViewer/$id")
                            },
                            onSettingsClick = { navController.navigate("options") },
                            onFolderClick = { folderTreeLauncher.launch(null) },
                            folderDisplayName = folderDisplayName
                        )
                    }
                    composable(
                        route = "comicViewer/{itemId}",
                        arguments = listOf(
                            navArgument("itemId") { type = NavType.IntType }
                        )
                    ) {
                        val viewModel: ComicViewerViewModel = viewModel()
                        val currentPageBitmap by viewModel.currentPageBitmap.collectAsStateWithLifecycle()
                        val currentPageIndex by viewModel.currentPageIndex.collectAsStateWithLifecycle()
                        val totalPages by viewModel.totalPages.collectAsStateWithLifecycle()
                        val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
                        ComicViewerScreen(
                            getPageBitmap = viewModel::getPageBitmap,
                            currentPageIndex = currentPageIndex,
                            totalPages = totalPages,
                            isLoading = isLoading,
                            onNextPage = { viewModel.goToNextPage() },
                            onPreviousPage = { viewModel.goToPreviousPage() },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable("options") {
                        val viewModel: OptionsViewModel = viewModel()
                        val options by viewModel.options.collectAsStateWithLifecycle()
                        OptionsScreen(
                            options = options,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LViewerScreen(
    items: List<GridItem>,
    onComicClick: (Int) -> Unit,
    onSettingsClick: () -> Unit,
    onFolderClick: () -> Unit,
    folderDisplayName: String
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("LViewer") },
                actions = {
                    IconButton(onClick = onSettingsClick) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Opciones"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clickable(onClick = onFolderClick),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "\uD83D\uDCC1",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = folderDisplayName,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = "Seleccionar carpeta",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Seleccioná una carpeta para empezar",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = innerPadding.calculateBottomPadding()
                    ),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    items(items.size) { index ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onComicClick(items[index].id) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(2f / 3f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                            )
                            Text(
                                text = items[index].title,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun LViewerScreenPreview() {
    LViewerTheme {
        LViewerScreen(
            items = getMockItems(),
            onComicClick = {},
            onSettingsClick = {},
            onFolderClick = {},
            folderDisplayName = "/Descargas/Mis Comics"
        )
    }
}
