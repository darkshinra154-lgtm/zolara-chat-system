package com.example.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DynamicFeed
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.R
import com.example.data.model.CallStatus
import com.example.data.model.CallType
import com.example.data.model.UiState
import com.example.data.preferences.AppLanguageMode
import com.example.data.preferences.AppThemeMode
import com.example.data.preferences.UserPreferences
import com.example.ui.screens.ActiveCallScreen
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.CallsScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.ContactsTab
import com.example.ui.screens.CreateGroupScreen
import com.example.ui.screens.DiscoverTab
import com.example.ui.screens.EditProfileScreen
import com.example.ui.screens.FriendRequestsScreen
import com.example.ui.screens.GroupInfoScreen
import com.example.ui.screens.MessagesTab
import com.example.ui.screens.NewsfeedTab
import com.example.ui.screens.ProfileTab
import com.example.ui.screens.QrCodeScreen
import com.example.ui.screens.QrScannerScreen
import com.example.ui.screens.SearchUsersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.UserProfileDetailScreen
import com.example.ui.theme.ZolaraErrorRed
import com.example.ui.theme.ZolaraOnlineGreen
import com.example.ui.theme.ZolaraPrimaryDeep
import com.example.ui.viewmodel.ZolaraViewModel
import kotlinx.serialization.Serializable

@Serializable data object RouteMessages
@Serializable data object RouteContacts
@Serializable data object RouteDiscover
@Serializable data object RouteNewsfeed
@Serializable data object RouteProfile
@Serializable data class RouteChat(val conversationId: String)
@Serializable data class RouteGroupInfo(val conversationId: String)
@Serializable data class RouteAiAssistant(val initialPrompt: String? = null)
@Serializable data object RouteSearchUsers
@Serializable data object RouteFriendRequests
@Serializable data object RouteCreateGroup
@Serializable data class RouteUserProfile(val userId: String)
@Serializable data object RouteEditProfile
@Serializable data object RouteQrCode
@Serializable data object RouteQrScanner
@Serializable data object RouteCalls
@Serializable data class RouteActiveCall(val callId: String)
@Serializable data object RouteSettings

private data class TopTabItem(
    val route: Any,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
    val matches: (androidx.navigation.NavDestination?) -> Boolean
)

@Composable
fun ZolaraApp(
    vm: ZolaraViewModel,
    preferences: UserPreferences,
    onLanguageChange: (AppLanguageMode) -> Unit,
    onThemeChange: (AppThemeMode) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val callsState by vm.callsState.collectAsStateWithLifecycle()
    val profilesState by vm.profilesState.collectAsStateWithLifecycle()
    val profilesById = remember(profilesState) {
        (profilesState as? UiState.Success)?.data?.associateBy { it.userId }.orEmpty()
    }

    val incomingCall = remember(callsState, vm.currentUserId) {
        (callsState as? UiState.Success)?.data?.firstOrNull {
            it.receiverId == vm.currentUserId && it.status == CallStatus.RINGING.wireValue
        }
    }
    val onCallScreen = currentDest?.hasRoute<RouteActiveCall>() == true

    LaunchedEffect(vm) {
        vm.toast.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val tabs = remember {
        listOf(
            TopTabItem(
                route = RouteMessages,
                labelRes = R.string.tab_messages,
                selectedIcon = Icons.Rounded.ChatBubble,
                unselectedIcon = Icons.Outlined.ChatBubbleOutline,
                tag = "nav_messages",
                matches = { it?.hasRoute<RouteMessages>() == true }
            ),
            TopTabItem(
                route = RouteContacts,
                labelRes = R.string.tab_contacts,
                selectedIcon = Icons.Rounded.People,
                unselectedIcon = Icons.Outlined.PeopleOutline,
                tag = "nav_contacts",
                matches = { it?.hasRoute<RouteContacts>() == true }
            ),
            TopTabItem(
                route = RouteDiscover,
                labelRes = R.string.tab_discover,
                selectedIcon = Icons.Rounded.Explore,
                unselectedIcon = Icons.Outlined.Explore,
                tag = "nav_discover",
                matches = { it?.hasRoute<RouteDiscover>() == true }
            ),
            TopTabItem(
                route = RouteNewsfeed,
                labelRes = R.string.tab_newsfeed,
                selectedIcon = Icons.Rounded.DynamicFeed,
                unselectedIcon = Icons.Outlined.DynamicFeed,
                tag = "nav_newsfeed",
                matches = { it?.hasRoute<RouteNewsfeed>() == true }
            ),
            TopTabItem(
                route = RouteProfile,
                labelRes = R.string.tab_profile,
                selectedIcon = Icons.Rounded.Person,
                unselectedIcon = Icons.Outlined.PersonOutline,
                tag = "nav_profile",
                matches = { it?.hasRoute<RouteProfile>() == true }
            )
        )
    }

    val showChrome = tabs.any { it.matches(currentDest) }

    fun navigateToTab(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = if (showChrome) WindowInsets.navigationBars else WindowInsets(0, 0, 0, 0),
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (showChrome && !useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        tabs.forEach { tab ->
                            val selected = tab.matches(currentDest)
                            val label = stringResource(tab.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showChrome && useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        tabs.forEach { tab ->
                            val selected = tab.matches(currentDest)
                            val label = stringResource(tab.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = RouteMessages
                    ) {
                        composable<RouteMessages> {
                            MessagesTab(
                                vm = vm,
                                onOpenChat = { id -> navController.navigate(RouteChat(id)) },
                                onOpenAiAssistant = { prompt ->
                                    navController.navigate(RouteAiAssistant(prompt))
                                },
                                onOpenSearch = { navController.navigate(RouteSearchUsers) },
                                onOpenCreateGroup = { navController.navigate(RouteCreateGroup) },
                                onOpenQr = { navController.navigate(RouteQrCode) },
                                onOpenQrScanner = { navController.navigate(RouteQrScanner) },
                                onOpenCalls = { navController.navigate(RouteCalls) }
                            )
                        }
                        composable<RouteContacts> {
                            ContactsTab(
                                vm = vm,
                                onOpenUserProfile = { uid -> navController.navigate(RouteUserProfile(uid)) },
                                onOpenChat = { id -> navController.navigate(RouteChat(id)) },
                                onOpenSearch = { navController.navigate(RouteSearchUsers) },
                                onOpenFriendRequests = { navController.navigate(RouteFriendRequests) },
                                onOpenCreateGroup = { navController.navigate(RouteCreateGroup) }
                            )
                        }
                        composable<RouteDiscover> {
                            DiscoverTab(
                                onOpenAiAssistant = { prompt ->
                                    navController.navigate(RouteAiAssistant(prompt))
                                },
                                onOpenSearch = { navController.navigate(RouteSearchUsers) },
                                onOpenCreateGroup = { navController.navigate(RouteCreateGroup) },
                                onOpenQr = { navController.navigate(RouteQrCode) },
                                onOpenQrScanner = { navController.navigate(RouteQrScanner) },
                                onOpenCalls = { navController.navigate(RouteCalls) },
                                onOpenNewsfeed = { navigateToTab(RouteNewsfeed) }
                            )
                        }
                        composable<RouteNewsfeed> {
                            NewsfeedTab(
                                vm = vm,
                                onOpenUserProfile = { uid -> navController.navigate(RouteUserProfile(uid)) }
                            )
                        }
                        composable<RouteProfile> {
                            ProfileTab(
                                vm = vm,
                                onEditProfile = { navController.navigate(RouteEditProfile) },
                                onOpenQr = { navController.navigate(RouteQrCode) },
                                onOpenSettings = { navController.navigate(RouteSettings) },
                                onSignOut = onSignOut
                            )
                        }
                        composable<RouteChat> { entry ->
                            val args = entry.toRoute<RouteChat>()
                            ChatScreen(
                                vm = vm,
                                conversationId = args.conversationId,
                                onBack = { navController.popBackStack() },
                                onOpenUserProfile = { uid -> navController.navigate(RouteUserProfile(uid)) },
                                onOpenGroupInfo = { convId -> navController.navigate(RouteGroupInfo(convId)) },
                                onStartCall = { callId -> navController.navigate(RouteActiveCall(callId)) }
                            )
                        }
                        composable<RouteGroupInfo> { entry ->
                            val args = entry.toRoute<RouteGroupInfo>()
                            GroupInfoScreen(
                                vm = vm,
                                conversationId = args.conversationId,
                                onBack = { navController.popBackStack() },
                                onOpenUserProfile = { uid -> navController.navigate(RouteUserProfile(uid)) },
                                onLeftOrDeleted = {
                                    navController.popBackStack(RouteMessages, inclusive = false)
                                }
                            )
                        }
                        composable<RouteAiAssistant> { entry ->
                            val args = entry.toRoute<RouteAiAssistant>()
                            AiAssistantScreen(
                                vm = vm,
                                initialPrompt = args.initialPrompt,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable<RouteSearchUsers> {
                            SearchUsersScreen(
                                vm = vm,
                                onBack = { navController.popBackStack() },
                                onOpenUserProfile = { uid -> navController.navigate(RouteUserProfile(uid)) }
                            )
                        }
                        composable<RouteFriendRequests> {
                            FriendRequestsScreen(
                                vm = vm,
                                onBack = { navController.popBackStack() },
                                onOpenUserProfile = { uid -> navController.navigate(RouteUserProfile(uid)) }
                            )
                        }
                        composable<RouteCreateGroup> {
                            CreateGroupScreen(
                                vm = vm,
                                onBack = { navController.popBackStack() },
                                onGroupCreated = { convId ->
                                    navController.popBackStack()
                                    navController.navigate(RouteChat(convId))
                                }
                            )
                        }
                        composable<RouteUserProfile> { entry ->
                            val args = entry.toRoute<RouteUserProfile>()
                            UserProfileDetailScreen(
                                vm = vm,
                                userId = args.userId,
                                onBack = { navController.popBackStack() },
                                onOpenChat = { convId -> navController.navigate(RouteChat(convId)) },
                                onStartCall = { callId -> navController.navigate(RouteActiveCall(callId)) }
                            )
                        }
                        composable<RouteEditProfile> {
                            EditProfileScreen(
                                vm = vm,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable<RouteQrCode> {
                            QrCodeScreen(
                                vm = vm,
                                onBack = { navController.popBackStack() },
                                onOpenScanner = { navController.navigate(RouteQrScanner) }
                            )
                        }
                        composable<RouteQrScanner> {
                            QrScannerScreen(
                                vm = vm,
                                onBack = { navController.popBackStack() },
                                onOpenUserProfile = { uid ->
                                    navController.popBackStack()
                                    navController.navigate(RouteUserProfile(uid))
                                },
                                onOpenChat = { convId ->
                                    navController.popBackStack()
                                    navController.navigate(RouteChat(convId))
                                }
                            )
                        }
                        composable<RouteCalls> {
                            CallsScreen(
                                vm = vm,
                                onBack = { navController.popBackStack() },
                                onStartCall = { callId -> navController.navigate(RouteActiveCall(callId)) }
                            )
                        }
                        composable<RouteActiveCall> { entry ->
                            val args = entry.toRoute<RouteActiveCall>()
                            ActiveCallScreen(
                                vm = vm,
                                callId = args.callId,
                                onDismiss = { navController.popBackStack() }
                            )
                        }
                        composable<RouteSettings> {
                            SettingsScreen(
                                vm = vm,
                                preferences = preferences,
                                onLanguageChange = onLanguageChange,
                                onThemeChange = onThemeChange,
                                onNotificationsChange = onNotificationsChange,
                                onBack = { navController.popBackStack() },
                                onOpenQr = { navController.navigate(RouteQrCode) },
                                onOpenQrScanner = { navController.navigate(RouteQrScanner) },
                                onEditProfile = { navController.navigate(RouteEditProfile) },
                                onSignOut = onSignOut
                            )
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = incomingCall != null && !onCallScreen,
                        enter = slideInVertically { -it },
                        exit = slideOutVertically { -it },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(12.dp)
                    ) {
                        val call = incomingCall ?: return@AnimatedVisibility
                        val callerName = profilesById[call.callerId]?.fullName ?: "Digital Chat"
                        val isVideo = call.callType == CallType.VIDEO.wireValue
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = ZolaraPrimaryDeep,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("incoming_call_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = callerName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = stringResource(
                                            if (isVideo) R.string.calls_incoming_video else R.string.calls_incoming_audio
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                                IconButton(
                                    onClick = { vm.updateCallStatus(call.id, CallStatus.DECLINED) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CallEnd,
                                        contentDescription = stringResource(R.string.calls_decline),
                                        tint = ZolaraErrorRed
                                    )
                                }
                                Spacer(Modifier.width(4.dp))
                                IconButton(
                                    onClick = {
                                        vm.updateCallStatus(call.id, CallStatus.CONNECTED)
                                        navController.navigate(RouteActiveCall(call.id))
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Call,
                                        contentDescription = stringResource(R.string.calls_answer),
                                        tint = ZolaraOnlineGreen
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
