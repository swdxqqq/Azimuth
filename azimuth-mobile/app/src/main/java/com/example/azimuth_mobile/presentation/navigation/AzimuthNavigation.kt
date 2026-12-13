package com.example.azimuth_mobile.presentation.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.azimuth_mobile.R
import com.example.azimuth_mobile.domain.model.FavoriteFolder
import com.example.azimuth_mobile.presentation.auth.AuthScreen
import com.example.azimuth_mobile.presentation.auth.SessionViewModel
import com.example.azimuth_mobile.presentation.catalog.CatalogScreen
import com.example.azimuth_mobile.presentation.catalog.CatalogUiState
import com.example.azimuth_mobile.presentation.catalog.CatalogViewModel
import com.example.azimuth_mobile.presentation.catalog.CountryCard
import com.example.azimuth_mobile.presentation.catalog.PriorityBottomSheet
import com.example.azimuth_mobile.presentation.compare.CompareScreen
import com.example.azimuth_mobile.presentation.detail.CountryDetailScreen
import com.example.azimuth_mobile.presentation.detail.CountryDetailViewModel
import com.example.azimuth_mobile.presentation.profile.ProfileScreen
import com.example.azimuth_mobile.presentation.recommendations.RecommendationsScreen
import com.example.azimuth_mobile.presentation.similarity.SimilarityScreen
import com.example.azimuth_mobile.presentation.theme.nunitoFamily
import com.example.azimuth_mobile.presentation.theme.nunitoSansFamily

/** Маршруты навигационного графа приложения. */
private object Routes {
    const val Session = "session"
    const val Catalog = "catalog"
    const val Favorites = "favorites"
    const val Compare = "compare"
    const val Auth = "auth"
    const val AuthRequired = "auth_required"
    const val Profile = "profile"
    const val Recommendations = "recommendations"
    const val Similarity = "similarity"
    const val SimilarityPattern = "$Similarity/{source}"
    const val CountryDetail = "country_detail"
    const val CountryDetailPattern = "$CountryDetail/{countryId}"
}

/** Корневой навигационный граф Azimuth с нижней навигацией и общим состоянием каталога. */
@Composable
fun AzimuthNavigation() {
    val navController = rememberNavController()
    val viewModel: CatalogViewModel = hiltViewModel()
    val state by viewModel.uiState.collectAsState()
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route ?: Routes.Session
    var showPriorities by remember { mutableStateOf(false) }
    var folderChooserCountryId by remember { mutableStateOf<Int?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val favoriteActionError = state.favoriteActionError?.let { stringResource(it) }
    val folderActionError = state.folderActionError

    LaunchedEffect(favoriteActionError) {
        favoriteActionError?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearFavoriteActionError()
        }
    }
    LaunchedEffect(folderActionError) {
        folderActionError?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearFolderActionError()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (
                currentRoute != Routes.Session &&
                currentRoute != Routes.Auth &&
                currentRoute != Routes.AuthRequired &&
                currentRoute != Routes.Recommendations &&
                !currentRoute.startsWith(Routes.Similarity) &&
                currentRoute != Routes.Profile
            ) {
                BottomNavigationBar(
                    selectedRoute = if (currentRoute.startsWith(Routes.CountryDetail)) {
                        Routes.Catalog
                    } else {
                        currentRoute
                    },
                    onNavigate = { route ->
                        if (route == Routes.Catalog && currentRoute != Routes.Catalog) {
                            if (!navController.popBackStack(Routes.Catalog, inclusive = false)) {
                                navigateTo(navController, Routes.Catalog)
                            }
                        } else {
                            navigateTo(navController, route)
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.Session,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
        ) {
            composable(Routes.Session) {
                val sessionViewModel: SessionViewModel = hiltViewModel()
                val sessionState by sessionViewModel.uiState.collectAsState()
                LaunchedEffect(sessionState.isChecking, sessionState.isAuthenticated) {
                    if (!sessionState.isChecking) {
                        val startRoute = if (sessionState.isAuthenticated) {
                            viewModel.loadCountries()
                            Routes.Catalog
                        } else {
                            Routes.AuthRequired
                        }
                        navController.navigate(startRoute) {
                            popUpTo(Routes.Session) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            composable(Routes.Catalog) {
                CatalogScreen(
                    state = state,
                    onQueryChanged = viewModel::onQueryChanged,
                    onRegionSelected = viewModel::onRegionSelected,
                    onFavoriteClicked = viewModel::toggleFavorite,
                    onFavoriteLongClicked = { folderChooserCountryId = it },
                    onCountryClicked = { countryId ->
                        navController.navigate("${Routes.CountryDetail}/$countryId")
                    },
                    onRetry = viewModel::loadCountries,
                    onFilterClick = { showPriorities = true },
                    onAccountClick = { navController.navigate(Routes.Profile) }
                )
            }
            composable(Routes.Auth) {
                AuthScreen(
                    onBack = {
                        if (!navController.popBackStack()) navigateTo(navController, Routes.Catalog)
                    },
                    onAuthenticated = {
                        viewModel.loadCountries()
                        if (!navController.popBackStack(Routes.Catalog, inclusive = false)) {
                            navigateTo(navController, Routes.Catalog)
                        }
                    }
                )
            }
            composable(Routes.AuthRequired) {
                AuthScreen(
                    onBack = {},
                    onAuthenticated = {
                        viewModel.loadCountries()
                        navController.navigate(Routes.Catalog) {
                            popUpTo(Routes.AuthRequired) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    showBack = false
                )
            }
            composable(Routes.Profile) {
                ProfileScreen(
                    onBack = {
                        if (!navController.popBackStack()) navigateTo(navController, Routes.Catalog)
                    },
                    onLoggedOut = {
                        viewModel.clearFavorites()
                        navController.navigate(Routes.AuthRequired) {
                            popUpTo(Routes.Catalog) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(Routes.Recommendations) {
                RecommendationsScreen(
                    state = state,
                    onBack = {
                        if (!navController.popBackStack()) navigateTo(navController, Routes.Catalog)
                    },
                    onRetry = viewModel::retryRecommendations,
                    onCountryClick = { countryId ->
                        navController.navigate("${Routes.CountryDetail}/$countryId")
                    },
                    onFavoriteClick = viewModel::toggleFavorite,
                    onFavoriteLongClick = { folderChooserCountryId = it }
                )
            }
            composable(Routes.Favorites) {
                FavoritesScreen(
                    state = state,
                    onFavoriteClicked = viewModel::toggleFavorite,
                    onCountryClicked = { countryId ->
                        navController.navigate("${Routes.CountryDetail}/$countryId")
                    },
                    onFolderSelected = viewModel::selectFavoriteFolder,
                    onCreateFolder = viewModel::createFolder,
                    onRenameFolder = viewModel::renameFolder,
                    onDeleteFolder = viewModel::deleteFolder,
                    onRemoveCountry = viewModel::removeCountryFromFolder
                )
            }
            composable(Routes.Compare) {
                CompareScreen(
                    state = state,
                    onAddCountry = viewModel::addToCompare,
                    onRemoveCountry = viewModel::removeFromCompare,
                    onRetry = viewModel::loadCountries
                )
            }
            composable(
                route = Routes.SimilarityPattern,
                arguments = listOf(navArgument("source") { type = NavType.StringType })
            ) { backStackEntry ->
                val source = requireNotNull(backStackEntry.arguments?.getString("source"))
                val similarityViewModel: com.example.azimuth_mobile.presentation.similarity.SimilarityViewModel =
                    hiltViewModel()
                SimilarityScreen(
                    source = source,
                    countries = state.countries,
                    onBack = {
                        if (!navController.popBackStack()) navigateTo(navController, Routes.Catalog)
                    },
                    onSourceSelected = { countryCode ->
                        navController.navigate("${Routes.Similarity}/$countryCode") {
                            popUpTo(backStackEntry.destination.id) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onCountryClick = { countryId ->
                        navController.navigate("${Routes.CountryDetail}/$countryId")
                    },
                    viewModel = similarityViewModel
                )
            }
            composable(
                route = Routes.CountryDetailPattern,
                arguments = listOf(navArgument("countryId") { type = NavType.IntType })
            ) { backStackEntry ->
                val countryId = requireNotNull(backStackEntry.arguments?.getInt("countryId"))
                val detailViewModel: CountryDetailViewModel = hiltViewModel()
                val detailState by detailViewModel.uiState.collectAsState()
                LaunchedEffect(countryId) {
                    detailViewModel.loadCountry(countryId)
                }
                CountryDetailScreen(
                    state = detailState,
                    isFavorite = countryId in state.favoriteIds,
                    onBack = {
                        if (!navController.popBackStack()) navigateTo(navController, Routes.Catalog)
                    },
                    onFavoriteClick = { viewModel.toggleFavorite(countryId) },
                    onFavoriteLongClick = { folderChooserCountryId = countryId },
                    onCompareClick = {
                        viewModel.addToCompare(countryId)
                        navigateTo(navController, Routes.Compare)
                    },
                    onSimilarClick = { countryCode ->
                        navController.navigate("${Routes.Similarity}/$countryCode")
                    },
                    onRetry = { detailViewModel.loadCountry(countryId) },
                    onNewsClick = detailViewModel::loadNews
                )
            }
        }
    }

    if (showPriorities) {
        PriorityBottomSheet(
            onDismiss = { showPriorities = false },
            onApply = { preferences, temperaturePreference ->
                showPriorities = false
                viewModel.loadRecommendations(preferences, temperaturePreference)
                navController.navigate(Routes.Recommendations)
            }
        )
    }

    folderChooserCountryId?.let { countryId ->
        FavoriteFolderChooserBottomSheet(
            folders = state.favoriteFolders.ifEmpty {
                listOf(
                    FavoriteFolder(
                        id = 0,
                        name = stringResource(R.string.favorites),
                        countries = emptyList()
                    )
                )
            },
            onFolderSelected = { folderId ->
                viewModel.addCountryToFolder(folderId, countryId)
                folderChooserCountryId = null
            },
            onDismiss = { folderChooserCountryId = null }
        )
    }
}

private fun navigateTo(navController: NavHostController, route: String) {
    navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun BottomNavigationBar(
    selectedRoute: String,
    onNavigate: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .height(59.dp),
            color = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NavigationItem(
                    label = stringResource(R.string.home),
                    route = Routes.Catalog,
                    iconRes = R.drawable.ic_home,
                    selectedIconRes = R.drawable.ic_home,
                    selectedRoute = selectedRoute,
                    onClick = onNavigate,
                    modifier = Modifier.weight(1f)
                )
                NavigationItem(
                    label = stringResource(R.string.favorites),
                    route = Routes.Favorites,
                    iconRes = R.drawable.ic_favorite,
                    selectedIconRes = R.drawable.ic_favorite,
                    selectedRoute = selectedRoute,
                    onClick = onNavigate,
                    modifier = Modifier.weight(1f)
                )
                NavigationItem(
                    label = stringResource(R.string.compare),
                    route = Routes.Compare,
                    iconRes = R.drawable.ic_compare,
                    selectedIconRes = R.drawable.ic_compare,
                    selectedRoute = selectedRoute,
                    onClick = onNavigate,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun NavigationItem(
    label: String,
    route: String,
    iconRes: Int,
    selectedIconRes: Int,
    selectedRoute: String,
    onClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val selected = route == selectedRoute
    val iconResource = if (selected) selectedIconRes else iconRes
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val iconScale by animateFloatAsState(
        targetValue = if (isPressed) 0.82f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "bottom-nav-icon-scale"
    )
    val iconCanvasSize = when (iconResource) {
        R.drawable.ic_home -> 22.dp
        R.drawable.ic_favorite -> 26.dp
        R.drawable.ic_compare -> 33.dp
        else -> 22.dp
    }
    Column(
        modifier = modifier
            .height(59.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab
            ) { onClick(route) },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(33.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = iconResource),
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier
                    .size(iconCanvasSize)
                    .offset(y = 2.dp)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    }
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            fontFamily = nunitoSansFamily,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1
        )
    }
}

@Composable
private fun FavoritesScreen(
    state: CatalogUiState,
    onFavoriteClicked: (Int) -> Unit,
    onCountryClicked: (Int) -> Unit,
    onFolderSelected: (Int) -> Unit,
    onCreateFolder: (String) -> Unit,
    onRenameFolder: (Int, String) -> Unit,
    onDeleteFolder: (Int) -> Unit,
    onRemoveCountry: (Int, Int) -> Unit
) {
    var showCreateFolder by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var editingFolder by remember { mutableStateOf<FavoriteFolder?>(null) }
    var editingFolderName by remember { mutableStateOf("") }
    val folders = state.favoriteFolders.ifEmpty {
        listOf(
            FavoriteFolder(
                id = 0,
                name = stringResource(R.string.favorites),
                countries = emptyList()
            )
        )
    }
    val selectedFolder = folders.firstOrNull { it.id == state.selectedFavoriteFolderId } ?: folders.first()
    val favorites = selectedFolder.countries.map { favorite ->
        state.countries.find { it.country.id == favorite.id }
            ?: com.example.azimuth_mobile.domain.model.CountryListItem(
                country = com.example.azimuth_mobile.domain.model.Country(
                    id = favorite.id,
                    name = favorite.name,
                    code = favorite.code,
                    capital = favorite.capital,
                    region = favorite.region,
                    flagUrl = favorite.flagUrl
                ),
                metrics = null
            )
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (selectedFolder.id == 0) {
                        stringResource(R.string.favorites)
                    } else {
                        selectedFolder.name
                    },
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onBackground,
                    fontFamily = nunitoFamily,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                folders.forEach { folder ->
                    FolderChip(
                        label = if (folder.id == 0) stringResource(R.string.favorites) else folder.name,
                        selected = selectedFolder.id == folder.id,
                        onClick = { onFolderSelected(folder.id) },
                        onLongClick = if (folder.id == 0) {
                            null
                        } else {
                            {
                                editingFolder = folder
                                editingFolderName = folder.name
                            }
                        }
                    )
                }
            }
            if (favorites.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(top = 16.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(favorites, key = { it.country.id }) { item ->
                        CountryCard(
                            item = item,
                            isFavorite = true,
                            onCountryClick = { onCountryClicked(item.country.id) },
                            onFavoriteClick = {
                                if (selectedFolder.id == 0) {
                                    onFavoriteClicked(item.country.id)
                                } else {
                                    onRemoveCountry(selectedFolder.id, item.country.id)
                                }
                            }
                        )
                    }
                }
            }
        }
        if (favorites.isEmpty()) {
            EmptyFavoritesState(
                modifier = Modifier.align(Alignment.Center),
                folder = selectedFolder
            )
        }
        Surface(
            onClick = {
                newFolderName = ""
                showCreateFolder = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp)
                .size(56.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shadowElevation = 4.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.ic_plus),
                    contentDescription = stringResource(R.string.create_favorites_folder),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
    if (showCreateFolder) {
        FavoriteFolderEditorBottomSheet(
            title = stringResource(R.string.create_favorites_folder),
            name = newFolderName,
            onNameChange = { if (it.length <= 20) newFolderName = it },
            onSave = {
                onCreateFolder(it)
                newFolderName = ""
                showCreateFolder = false
            },
            onDismiss = {
                newFolderName = ""
                showCreateFolder = false
            }
        )
    }
    editingFolder?.let { folder ->
        FavoriteFolderEditorBottomSheet(
            title = stringResource(R.string.edit_favorites_folder),
            name = editingFolderName,
            onNameChange = { if (it.length <= 20) editingFolderName = it },
            onSave = { updatedName ->
                onRenameFolder(folder.id, updatedName)
                editingFolder = null
                editingFolderName = ""
            },
            onDelete = {
                onDeleteFolder(folder.id)
                editingFolder = null
                editingFolderName = ""
            },
            onDismiss = {
                editingFolder = null
                editingFolderName = ""
            }
        )
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun FolderChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(18.dp)
    Surface(
        modifier = Modifier
            .height(34.dp)
            .clip(shape)
            .combinedClickable(
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = shape,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = if (selected) {
            null
        } else {
            androidx.compose.foundation.BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant
            )
        }
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                fontFamily = nunitoSansFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun EmptyFavoritesState(
    modifier: Modifier = Modifier,
    folder: FavoriteFolder
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(280.dp)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        EmptyMessageIcon {
            Icon(
                painter = painterResource(id = R.drawable.ic_favorite),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(38.dp)
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = if (folder.id == 0) {
                stringResource(R.string.no_favorites_countries_yet)
            } else {
                stringResource(R.string.no_folder_countries_yet, folder.name)
            },
            color = MaterialTheme.colorScheme.onBackground,
            fontFamily = nunitoFamily,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (folder.id == 0) {
                stringResource(R.string.empty_favorites_hint)
            } else {
                stringResource(R.string.empty_folder_hint)
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = nunitoSansFamily,
            fontSize = 14.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
private fun EmptyMessageIcon(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.size(88.dp),
        shape = RoundedCornerShape(44.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Box(contentAlignment = Alignment.Center, content = { content() })
    }
}
