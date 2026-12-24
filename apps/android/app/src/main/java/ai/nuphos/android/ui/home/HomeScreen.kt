package ai.nuphos.android.ui.home

import ai.nuphos.android.ui.components.NuphosIconButtonDefaults
import ai.nuphos.android.ui.components.ActionTone
import ai.nuphos.android.ui.components.NuphosActionButton
import ai.nuphos.android.ui.components.M3eLoadingIndicator
import ai.nuphos.android.ui.components.NuphosAddButton
import ai.nuphos.android.ui.components.NuphosAlertDialog
import ai.nuphos.android.ui.components.NuphosDialogButton
import ai.nuphos.android.ui.components.NuphosFloatingAnchor
import ai.nuphos.android.ui.components.NuphosFloatingDialog
import ai.nuphos.android.ui.components.NuphosScaffold
import ai.nuphos.android.ui.components.NuphosIconButton
import ai.nuphos.android.ui.components.NuphosSheetHeader
import ai.nuphos.android.ui.components.NuphosSheetTextAction
import ai.nuphos.android.ui.components.nuphosMenuShadow
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import ai.nuphos.android.ui.theme.LocalDarkTheme
import ai.nuphos.android.ui.theme.LocalIndicationActive
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.ui.semantics.selected
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.PaneAdaptedValue
import androidx.compose.material3.adaptive.layout.ThreePaneScaffoldValue
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import ai.nuphos.android.ui.agent.NewChatComposer
import androidx.navigation.navArgument
import ai.nuphos.android.model.HomePage
import ai.nuphos.android.model.NuphosUser
import ai.nuphos.android.data.InvitationsApi
import ai.nuphos.android.model.Team
import ai.nuphos.android.data.WorkspaceApi
import ai.nuphos.android.session.InvitationsStore
import ai.nuphos.android.session.WorkspaceSetupStore
import ai.nuphos.android.ui.invitations.InvitationsBanner
import ai.nuphos.android.ui.invitations.InvitationsSheet
import ai.nuphos.android.session.AiAccess
import ai.nuphos.android.ui.workspace.WorkspaceSetupSheet
import ai.nuphos.android.data.NuphosApi
import ai.nuphos.android.data.TeamBoardsApi
import ai.nuphos.android.session.AgentStore
import ai.nuphos.android.session.AuthSession
import ai.nuphos.android.session.PlansStore
import ai.nuphos.android.session.TeamBoardsStore
import ai.nuphos.android.session.ConnectorsStore
import ai.nuphos.android.session.ConnectorIntents
import ai.nuphos.android.session.PersonalCredentialReturns
import ai.nuphos.android.ui.LocalConnectorsStore
import ai.nuphos.android.ui.connectors.ConnectedEntry
import ai.nuphos.android.ui.connectors.ConnectorsPage
import ai.nuphos.android.ui.connectors.rememberConnectorsNavigation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.material3.Badge
import androidx.lifecycle.repeatOnLifecycle
import ai.nuphos.android.ui.LocalAgentStore
import ai.nuphos.android.ui.LocalAuthSession
import ai.nuphos.android.ui.LocalPlansStore
import ai.nuphos.android.ui.agent.AgentPage
import ai.nuphos.android.ui.boards.TeamBoardScreen
import ai.nuphos.android.ui.boards.TeamBoardsPage
import ai.nuphos.android.ui.chat.ConversationScreen
import ai.nuphos.android.ui.chat.NewTaskSheet
import ai.nuphos.android.ui.chat.LocalNewTaskRequest
import ai.nuphos.android.session.HomeCreation
import ai.nuphos.android.ui.components.NuphosAvatar
import ai.nuphos.android.ui.components.LocalNuphosChromeInsets
import ai.nuphos.android.ui.components.NuphosBackdropState
import ai.nuphos.android.ui.components.NuphosFadeEdge
import ai.nuphos.android.ui.components.nuphosBackdropEdgeFade
import ai.nuphos.android.ui.components.nuphosBackdropGlass
import ai.nuphos.android.ui.components.nuphosBackdropSource
import ai.nuphos.android.ui.components.rememberNuphosBackdropState
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.toSize
import androidx.compose.foundation.layout.calculateEndPadding
import ai.nuphos.android.ui.components.SetupEmptyState
import ai.nuphos.android.ui.plans.PlanDetailScreen
import ai.nuphos.android.ui.chats.CreateBotDialog
import ai.nuphos.android.ui.profile.ProfileSheet
import ai.nuphos.android.ui.profile.TwoFactorResume
import ai.nuphos.android.ui.profile.WorkspacePickerContent
import ai.nuphos.android.ui.theme.IosText
import ai.nuphos.android.ui.login.SplashScreen
import androidx.compose.ui.res.stringResource
import ai.nuphos.android.R
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

/** Reads the teams; an expired sign-in signs out, unless the account or its AI access changed meanwhile. */
private suspend fun AgentStore.loadTeamsOrSignOut(auth: AuthSession) {
    val generation = auth.generation
    val token = auth.token
    val access = AiAccess.bind(token.orEmpty())
    loadTeams {
        if (auth.generation == generation && auth.token == token && access())
            auth.signOut(NuphosApi.Failure.Unauthorized.message)
    }
}

@OptIn(androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun HomeRoute(
    user: NuphosUser,
    agentStore: AgentStore,
    plansStore: PlansStore,
    connectorsStore: ConnectorsStore,
    firstBotChat: ai.nuphos.android.data.OnboardingBotChat? = null,
) {
    val assists = (LocalContext.current.applicationContext as ai.nuphos.android.NuphosApplication).assistRequests
    val assistRequest by assists.pending.collectAsState()
    // The id of an assist gesture taken here, until the home screen has opened the new task with voice input.
    var assistVoice by remember { mutableStateOf(0L) }
    val shareDrafts = (LocalContext.current.applicationContext as ai.nuphos.android.NuphosApplication).incomingShares
    val membershipAuth = LocalAuthSession.current
    val strings = androidx.compose.ui.platform.LocalResources.current
    // Keep the controller registered for Activity state restoration while memberships load.
    val nav = rememberNavController()
    val newChatComposer = remember(nav) { movableContentOf { NewChatComposer(nav) } }
    LaunchedEffect(agentStore) { agentStore.loadTeamsOrSignOut(membershipAuth) }
    val token = LocalAuthSession.current.token.orEmpty()
    CompositionLocalProvider(
        LocalAgentStore provides agentStore,
        LocalPlansStore provides plansStore,
        LocalConnectorsStore provides connectorsStore,
    ) {
        LaunchedEffect(agentStore.selectedTeam) { connectorsStore.select(agentStore.selectedTeam) }
        LaunchedEffect(connectorsStore, connectorsStore.team?.id) {
            if (connectorsStore.team != null) ConnectorIntents.callback.collect { uri ->
                if (uri != null) {
                    ConnectorIntents.callback.value = null
                    connectorsStore.handleCallback(uri)
                }
            }
        }
        PersonalCredentialReturns(connectorsStore)
        LaunchedEffect(connectorsStore) {
            while (true) { delay(1000); connectorsStore.expire() }
        }
        // Keep NavHost attached during membership loading so restored entries receive lifecycle events.
        // Defer team-bound screens and link resolution until the selected workspace is known.
        val membershipsLoading = agentStore.selectedTeam == null &&
            agentStore.teamsPhase in setOf(AgentStore.Phase.Idle, AgentStore.Phase.Loading)
        val links = (LocalContext.current.applicationContext as ai.nuphos.android.NuphosApplication).conversationLinks
        val pendingLink by links.value.collectAsState()
        var linkError by remember(token, user.id) { mutableStateOf<String?>(null) }
        // A spinner while a link or notification learns whether it names a chat or a Task, as iOS.
        var openingLink by remember(token, user.id) { mutableStateOf<ai.nuphos.android.session.PendingConversationLink.Request?>(null) }
        // The system's assist gesture: back to Home, then a new task that starts listening. A request nobody
        // could answer yet (signed out, consent pending, no runtime) waits and expires instead of recording later.
        LaunchedEffect(assistRequest, user.id, membershipAuth.generation, membershipAuth.aiAllowed, agentStore.selectedTeam?.id,
            agentStore.creationRuntimes, membershipsLoading) {
            val request = assistRequest ?: return@LaunchedEffect
            if (membershipsLoading || membershipAuth.user?.id != user.id || !membershipAuth.aiAllowed ||
                agentStore.selectedTeam == null || !HomeCreation.canStart(agentStore.creationRuntimes)) return@LaunchedEffect
            if (!assists.take(request.id)) return@LaunchedEffect
            nav.popBackStack("home", false)
            assistVoice = request.id
        }
        LaunchedEffect(pendingLink, token, user.id, membershipAuth.generation, membershipAuth.aiAllowed, agentStore.workspaceRevision, membershipsLoading) {
            if (membershipsLoading) return@LaunchedEffect
            val request = pendingLink ?: return@LaunchedEffect
            if (!membershipAuth.aiAllowed || membershipAuth.user?.id != user.id) return@LaunchedEffect
            val generation = membershipAuth.generation
            val workspaceRevision = agentStore.workspaceRevision
            val access = AiAccess.bind(token)
            fun current() = membershipAuth.generation == generation && membershipAuth.token == token &&
                membershipAuth.user?.id == user.id && access() && links.value.value == request &&
                agentStore.workspaceRevision == workspaceRevision
            linkError = null
            openingLink = request
            try {
                val resolved = ai.nuphos.android.session.ConversationLinkAccess(
                    memberships = { WorkspaceApi(token).memberships() },
                    teamId = { team: ai.nuphos.android.model.Team -> team.id },
                    conversation = { destination ->
                        NuphosApi.conversationDetail(token, destination.teamId, destination.conversationId, tail = 1, runtimeState = false)
                    },
                ).resolve(request.destination, ::current)
                // Navigation and workspace mutations require the Android main thread.
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main.immediate) {
                    if (!current()) return@withContext
                    if (resolved == null) {
                        links.complete(request)
                        linkError = strings.getString(R.string.shell_link_unavailable)
                    } else if (agentStore.acceptMemberships(resolved.first, resolved.second.id)) {
                        // Its detail decides the screen, so a chat never shows the Task screen first.
                        val route = if (resolved.third.isChannel) "channel" else "conversation"
                        nav.navigate("$route/${android.net.Uri.encode(request.destination.conversationId)}") {
                            popUpTo("home")
                            launchSingleTop = true
                        }
                        links.complete(request)
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main.immediate) {
                    if (current()) {
                        if (e is NuphosApi.Failure.Unauthorized || (e is NuphosApi.Failure.Http && e.code in setOf(403, 404))) {
                            val key = ai.nuphos.android.session.ComposerDrafts.Key(user.id, request.destination.teamId,
                                ai.nuphos.android.session.ComposerDrafts.Destination.Chat(request.destination.conversationId))
                            shareDrafts.drop(key)
                        }
                        if (!current()) return@withContext
                        linkError = when (e) {
                            is NuphosApi.Failure.Unauthorized -> strings.getString(R.string.shell_link_expired)
                            is NuphosApi.Failure.Http -> if (e.code == 403 || e.code == 404)
                                strings.getString(R.string.shell_link_unavailable)
                                else strings.getString(R.string.shell_link_retry)
                            else -> strings.getString(R.string.shell_link_offline)
                        }
                        // Completing this request cancels its LaunchedEffect; do it after the awaited cleanup and error update.
                        links.complete(request)
                    }
                }
            } finally {
                if (openingLink == request) openingLink = null
            }
        }
        linkError?.let { message ->
            NuphosAlertDialog(onDismissRequest = { linkError = null }, title = { Text(stringResource(R.string.shell_link_error_title)) },
                text = { Text(message) }, confirmButton = { NuphosDialogButton(onClick = { linkError = null }) { Text(stringResource(R.string.shell_ok)) } })
        }
        val notifications = (LocalContext.current.applicationContext as ai.nuphos.android.NuphosApplication).localNotifications
        val notificationAuth = LocalAuthSession.current
        var openingNotification by remember(token, user.id) { mutableStateOf<ai.nuphos.android.notifications.LocalNotificationTarget?>(null) }
        ai.nuphos.android.notifications.NotificationNavigationEffect(notifications.pending,
            notificationAuth.user?.id, agentStore.selectedTeam?.id, notificationAuth.aiAllowed,
            agentStore.teamsPhase == AgentStore.Phase.Loaded) { target ->
            // Another workspace's notification switches to it first, as iOS and the workspace picker do.
            val team = agentStore.teams.firstOrNull { it.id == target.teamId }
            if (team != null && agentStore.selectedTeam?.id != team.id) {
                nav.popBackStack("home", false)
                agentStore.select(team)
            }
            // A workspace no longer listed opens nothing. A listed chat opens at once.
            // Otherwise its detail decides whether it opens as a chat or a Task.
            when {
                agentStore.selectedTeam?.id != target.teamId -> Unit
                agentStore.channel(target.sessionId) != null ->
                    nav.navigate("channel/${android.net.Uri.encode(target.sessionId)}") { launchSingleTop = true }
                else -> openingNotification = target
            }
        }
        LaunchedEffect(openingNotification, agentStore.workspaceRevision) {
            val target = openingNotification ?: return@LaunchedEffect
            // A failed read opens the Task route, which still shows a chat the list has learned meanwhile.
            val isChannel = try {
                NuphosApi.conversationDetail(token, target.teamId, target.sessionId, tail = 1, runtimeState = false).isChannel
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                false
            }
            if (openingNotification != target) return@LaunchedEffect
            openingNotification = null
            if (agentStore.selectedTeam?.id != target.teamId) return@LaunchedEffect
            nav.navigate("${if (isChannel) "channel" else "conversation"}/${android.net.Uri.encode(target.sessionId)}") { launchSingleTop = true }
        }
        ai.nuphos.android.ui.chat.IncomingShareSheet(nav)
        // The cloud tour's first Bot, as iOS `firstBotChat`: its workspace, then its chat, once.
        var firstChatOpened by rememberSaveable { mutableStateOf(firstBotChat == null) }
        LaunchedEffect(agentStore.teamsPhase, agentStore.teams) {
            val target = firstBotChat ?: return@LaunchedEffect
            if (firstChatOpened || agentStore.teamsPhase != AgentStore.Phase.Loaded) return@LaunchedEffect
            firstChatOpened = true
            val team = agentStore.teams.firstOrNull { it.id == target.teamId } ?: return@LaunchedEffect
            agentStore.select(team)
            if (agentStore.channelSession(target.sessionId, target.title) == null) return@LaunchedEffect
            nav.navigate("channel/${android.net.Uri.encode(target.sessionId)}") { launchSingleTop = true }
        }
        val entry by nav.currentBackStackEntryAsState()
        val visibleEntries by nav.visibleEntries.collectAsState()
        val showingDetail = entry?.destination?.route?.let { it != "home" } == true
        val info = currentWindowAdaptiveInfoV2()
        val wide = info.windowSizeClass.isWidthAtLeastBreakpoint(600)
        // Shared by the Boards tab and the open Board; another team or account starts over.
        val boards = remember(token, agentStore.selectedTeam?.id) {
            agentStore.selectedTeam?.let { TeamBoardsStore(TeamBoardsApi(token, it.id)) }
        }
        LaunchedEffect(showingDetail) {
            if (!showingDetail && !membershipsLoading) agentStore.refreshOnResume()
        }
        Box(Modifier.fillMaxSize()) {
            AdaptiveHomePanes(
                wide = wide,
                showingDetail = showingDetail,
                // The current route changes before NavHost finishes drawing the outgoing chat.
                detailVisible = showingDetail || visibleEntries.any { it.destination.route != "home" },
                listPane = {
                    Box(Modifier.fillMaxSize()) {
                        if (membershipsLoading) SplashScreen()
                        else HomeScreen(user, nav,
                            showComposer = !wide,
                            // On a phone the list pane stays composed behind an open chat; it must not poll there.
                            listVisible = wide || !showingDetail,
                            selectedSessionId = entry?.arguments?.getString("id"), newChatComposer = newChatComposer,
                            boards = boards, wide = wide, detailEmpty = !showingDetail,
                            selectedBoardId = entry?.arguments?.getString("boardId"),
                            assistVoice = assistVoice, onAssistVoiceOpened = { assistVoice = 0 })
                    }
                },
                detailPane = {
                    // M3E Expressive page transitions: content blooms in from 0.92 with the default spatial spring
                    // while fading in; leaving pages settle back with the fast springs, and pop reverses it.
                    val navMotion = MaterialTheme.motionScheme
                    NavHost(
                        nav, startDestination = "home",
                        enterTransition = {
                            fadeIn(navMotion.defaultEffectsSpec()) +
                                scaleIn(navMotion.defaultSpatialSpec(), initialScale = 0.92f) +
                                slideInHorizontally(navMotion.defaultSpatialSpec()) { it / 5 }
                        },
                        exitTransition = {
                            fadeOut(navMotion.fastEffectsSpec()) +
                                scaleOut(navMotion.fastSpatialSpec(), targetScale = 0.98f)
                        },
                        popEnterTransition = {
                            fadeIn(navMotion.defaultEffectsSpec()) +
                                scaleIn(navMotion.defaultSpatialSpec(), initialScale = 0.96f)
                        },
                        popExitTransition = {
                            fadeOut(navMotion.defaultEffectsSpec()) +
                                scaleOut(navMotion.defaultSpatialSpec(), targetScale = 0.94f) +
                                slideOutHorizontally(navMotion.defaultSpatialSpec()) { it / 3 }
                        },
                    ) {
                        composable("home") {
                            if (wide && !membershipsLoading) Column(Modifier.fillMaxSize().safeDrawingPadding().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = 720.dp)) {
                                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    Text(stringResource(R.string.shell_start_new_task), style = MaterialTheme.typography.headlineSmall)
                                }
                                newChatComposer()
                            }
                        }
                        composable(
                            "conversation/{id}?fresh={fresh}",
                            arguments = listOf(
                                navArgument("id") { type = NavType.StringType },
                                navArgument("fresh") { type = NavType.BoolType; defaultValue = false },
                            ),
                        ) { entry ->
                            val id = entry.arguments?.getString("id").orEmpty()
                            val fresh = entry.arguments?.getBoolean("fresh") == true
                            if (membershipsLoading) SplashScreen()
                            // A link or notification can name a chat: it opens as a chat, never as an agent.
                            else if (!fresh && agentStore.channel(id) != null)
                                ai.nuphos.android.ui.chats.ChannelScreen(sessionId = id, onBack = { nav.popBackStack() },
                                    onLink = ai.nuphos.android.ui.chat.rememberLinkHandler(nav),
                                    onOpenTask = { bot -> nav.navigate("conversation/${android.net.Uri.encode(bot)}") { launchSingleTop = true } })
                            else ConversationScreen(sessionId = id, fresh = fresh, onBack = { nav.popBackStack() }, nav = nav,
                                newChat = wide)
                        }
                        composable("channel/{id}") { entry ->
                            val id = entry.arguments?.getString("id").orEmpty()
                            if (membershipsLoading) SplashScreen()
                            else ai.nuphos.android.ui.chats.ChannelScreen(sessionId = id, onBack = { nav.popBackStack() },
                                onLink = ai.nuphos.android.ui.chat.rememberLinkHandler(nav),
                                onOpenTask = { bot -> nav.navigate("conversation/${android.net.Uri.encode(bot)}") { launchSingleTop = true } },
                                onboarding = firstBotChat?.takeIf { it.sessionId == id })
                        }
                        composable("dock-connectors") {
                            if (membershipsLoading) SplashScreen()
                            // The connected list and a service's accounts push over the whole page, header included.
                            else Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                                val connectors = rememberConnectorsNavigation()
                                ConnectorsPage(connectors) { catalog ->
                                    Column(Modifier.fillMaxSize()) {
                                        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                            NuphosActionButton(onClick = { nav.popBackStack() }, tone = ActionTone.Chrome) { Text(stringResource(R.string.chat_back)) }
                                            Text(stringResource(R.string.shell_page_connectors), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                                            ConnectedEntry(connectors)
                                        }
                                        Box(Modifier.weight(1f)) { catalog() }
                                    }
                                }
                            }
                        }
                        composable("plan/{id}") { entry ->
                            val id = entry.arguments?.getString("id").orEmpty()
                            if (membershipsLoading) SplashScreen()
                            else PlanDetailScreen(planId = id, nav = nav, teamId = agentStore.selectedTeam?.id)
                        }
                        composable(BOARD_ROUTE) { entry ->
                            val id = entry.arguments?.getString("boardId").orEmpty()
                            if (boards == null) SplashScreen()
                            else key(id) { TeamBoardScreen(boards, id, wide, onBack = { nav.popBackStack() }) }
                        }
                    }
                },
            )
            if (openingLink != null || openingNotification != null)
                M3eLoadingIndicator(Modifier.align(Alignment.Center))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeScreen(
    user: NuphosUser,
    nav: NavHostController,
    showComposer: Boolean = true,
    selectedSessionId: String? = null,
    newChatComposer: @Composable () -> Unit = { NewChatComposer(nav) },
    listVisible: Boolean = true,
    startOnChats: Boolean = true,
    boards: TeamBoardsStore? = null,
    wide: Boolean = false,
    detailEmpty: Boolean = true,
    selectedBoardId: String? = null,
    /** The system assist gesture to answer: open a new task and start voice input. */
    assistVoice: Long = 0,
    onAssistVoiceOpened: () -> Unit = {},
) {
    val store = LocalAgentStore.current
    val toolbarFocus = androidx.compose.ui.platform.LocalFocusManager.current
    var page by rememberSaveable(user.id) { mutableStateOf(if (startOnChats) HomePage.launch.route else HomePage.Agent.route) }
    val shares = (LocalContext.current.applicationContext as ai.nuphos.android.NuphosApplication).incomingShares
    val shared by shares.state.collectAsState()
    val current = HomePage.fromRoute(page)
    val unavailablePage = HomePage.unavailableRoute(page)
    // The Inbox's open question, told by its page, so the Home bar steps aside for the detail's own.
    var inboxDetail by remember { mutableStateOf(false) }
    // As iOS `HomeView`: a conversation opened from the Inbox (a tapped push, or the detail's arrow) leaves the Inbox
    // for Bots, or Tasks, under it, so Back lands on a list and the question is closed.
    val openedId = nav.currentBackStackEntryAsState().value?.arguments?.getString("id")
    LaunchedEffect(openedId) {
        if (openedId != null && HomePage.fromRoute(page) == HomePage.Inbox) {
            page = (if (store.channel(openedId) != null) HomePage.Chats else HomePage.Agent).route
        }
    }
    val context = LocalContext.current
    var showProfile by remember { mutableStateOf(TwoFactorResume.pending(context)) }
    var showSetup by remember { mutableStateOf(false) }
    var showInvitations by remember { mutableStateOf(false) }
    // Create team, as iOS's sheet of that name.
    val auth = LocalAuthSession.current
    var showRuntimes by rememberSaveable(user.id, auth.generation, store.workspaceRevision, AiAccess.revision) { mutableStateOf(false) }
    var runtimesAnchor by remember { mutableStateOf(Rect.Zero) }
    var accountAnchor by remember { mutableStateOf(Rect.Zero) }
    var showNewBot by remember(auth.generation, store.workspaceRevision, AiAccess.revision) { mutableStateOf(false) }
    var showNewTask by rememberSaveable(auth.generation, store.workspaceRevision, AiAccess.revision) { mutableStateOf(false) }
    var showCreateMenu by remember(auth.generation, store.workspaceRevision, AiAccess.revision) { mutableStateOf(false) }
    var showNewGroupChat by remember(auth.generation, store.workspaceRevision, AiAccess.revision) { mutableStateOf(false) }
    LaunchedEffect(shared?.id, shared?.destination) {
        if (shared?.destination?.destination == ai.nuphos.android.session.ComposerDrafts.Destination.NewChat) {
            page = HomePage.Agent.route
            showRuntimes = false; showProfile = false; showCreateMenu = false
        }
    }
    var sheetVoice by remember { mutableStateOf(0L) }
    LaunchedEffect(assistVoice) {
        if (assistVoice == 0L) return@LaunchedEffect
        page = HomePage.Agent.route
        showRuntimes = false; showProfile = false; showCreateMenu = false
        showNewBot = false; showNewGroupChat = false
        sheetVoice = assistVoice
        showNewTask = true
        onAssistVoiceOpened()
    }
    val canCreate = auth.aiAllowed && store.selectedTeam != null &&
        HomeCreation.canStart(store.creationRuntimes)
    val setupScope = rememberCoroutineScope()
    val setupStrings = androidx.compose.ui.platform.LocalResources.current
    var setupEpoch by remember { mutableStateOf(0L) }
    val setup = remember(store, auth.generation, auth.token, AiAccess.revision, setupEpoch) {
        val accountGeneration = auth.generation
        val token = auth.token.orEmpty()
        val access = AiAccess.bind(token)
        var workspaceRevision = store.workspaceRevision
        val current = { auth.generation == accountGeneration && auth.token == token && auth.user?.id == user.id &&
            access() && store.workspaceRevision == workspaceRevision }
        WorkspaceSetupStore(WorkspaceApi(token), setupScope, current,
            { saved, selected ->
                if (!current()) false else {
                    val accepted = store.acceptMemberships(saved, selected?.id)
                    if (accepted) workspaceRevision = store.workspaceRevision
                    // A verified workspace is now selected, so the sheet has done its job.
                    if (accepted && selected != null) { showSetup = false }
                    accepted
                }
            }, { if (current()) auth.signOut(NuphosApi.Failure.Unauthorized.message) }, auth.workspaceWriteReview, setupStrings)
    }
    DisposableEffect(setup) { onDispose { setup.close() } }
    // Invitations to a team, answered here; an accepted one selects its team, as joining from the setup sheet does.
    val invitations = remember(store, auth.generation, auth.token, AiAccess.revision, setupEpoch) {
        val accountGeneration = auth.generation
        val token = auth.token.orEmpty()
        val access = AiAccess.bind(token)
        // Invitations belong to the account, so a team created or joined from the setup sheet must not end them.
        val current = { auth.generation == accountGeneration && auth.token == token && auth.user?.id == user.id && access() }
        InvitationsStore(InvitationsApi(token), WorkspaceApi(token), setupScope, current,
            { saved, selected ->
                if (!current()) false else {
                    val accepted = store.acceptMemberships(saved, selected?.id)
                    if (accepted && selected != null) { showInvitations = false; showSetup = false }
                    accepted
                }
            }, { if (current()) auth.signOut(NuphosApi.Failure.Unauthorized.message) }, setupStrings)
    }
    DisposableEffect(invitations) { onDispose { invitations.close() } }
    LaunchedEffect(store.workspaceRevision, auth.generation, auth.token, AiAccess.revision) {
        if (!setup.isSourceCurrent()) {
            setup.close()
            showSetup = false
            if (auth.aiAllowed && auth.user?.id == user.id) setupEpoch++
        }
    }


    // The workspace's open questions, polled while in the foreground as Desktop's badge is.
    val inbox = remember(store, store.selectedTeam?.id, store.workspaceRevision, AiAccess.revision) { store.openQuestions() }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    // An invitation can arrive while the app is open, so Home looks again each time it is shown.
    LaunchedEffect(invitations, lifecycle) {
        lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) { invitations.refresh() }
    }
    LaunchedEffect(inbox, lifecycle) {
        if (inbox == null) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
            while (true) {
                inbox.refresh()
                delay(15_000)
            }
        }
    }

    // While no runtime is usable and a Box is on its way, Home reads the runtimes again every 3 s on any tab,
    // as iOS's poll does (#5538): a Box coming up or its host coming back then shows without leaving. With no
    // Box on its way or a usable runtime, the store reads no runtimes here.
    LaunchedEffect(store, store.selectedTeam?.id, store.workspaceRevision, lifecycle) {
        lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
            while (true) {
                delay(3_000)
                store.pollRuntimes()
            }
        }
    }

    fun selectPage(destination: HomePage) {
        // Read `page` state rather than the captured `current` val: HomeNavigationBar can retain
        // a click handler across recompositions where `current` would be stale.
        if (destination == HomePage.fromRoute(page)) return
        page = destination.route
        // As iOS, an open Board belongs to its tab.
        if (nav.currentDestination?.route == BOARD_ROUTE) nav.popBackStack("home", false)
    }

    val readsBoards = current == HomePage.Boards && listVisible
    LaunchedEffect(boards, readsBoards) { if (readsBoards) boards?.refresh() }

    val unreadTasks = remember(store.conversations, store.bots, store.selectedTeam?.id, selectedSessionId) {
        store.unreadTaskCount(readingSessionId = selectedSessionId)
    }
    val inboxCount = inbox?.waiting?.size ?: 0
    val profileLabel = stringResource(R.string.home_toolbar_account)
    // The Bots and Tasks lists sit on the surface, as on iOS.
    val canvas = if (current == HomePage.Chats || current == HomePage.Agent) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.background
    // The lists run under the top bar and the tab bar, which blur them, as iOS's navigation bar and floating tab
    // bar do (NuphosScrollUnder.kt carries the basis).
    val backdrop = rememberNuphosBackdropState()
    val motionScheme = MaterialTheme.motionScheme
    NuphosScaffold(
        containerColor = canvas,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            // The floating section bar steps aside while the keyboard is open, as M3E apps do.
            AnimatedVisibility(
                visible = !WindowInsets.isImeVisible,
                enter = fadeIn(motionScheme.defaultEffectsSpec()) + slideInVertically(motionScheme.defaultSpatialSpec()) { height -> height / 4 },
                exit = fadeOut(motionScheme.fastEffectsSpec()) + slideOutVertically(motionScheme.fastSpatialSpec()) { height -> height / 6 },
            ) {
                HomeNavigationBar(current, unreadTasks, inboxCount, backdrop, canvas, ::selectPage)
            }
        },
        topBar = {
            // The Inbox's question is a page of its own, with its own bar, as iOS pushes it over this one.
            if (!(current == HomePage.Inbox && inboxDetail)) CenterAlignedTopAppBar(
                modifier = Modifier.nuphosBackdropEdgeFade(backdrop, canvas, NuphosFadeEdge.Top),
                // Account sits top-left as an M3E filled tonal icon button and Home has no team title.
                // The current team is shown and switched in the Account sheet's Team section.
                navigationIcon = {
                    // TopAppBar keeps a 4dp start inset; 12dp more makes the 16dp outer margin.
                    Box(Modifier.padding(start = (HomeChromeMetrics.TOP_BAR_HORIZONTAL_MARGIN - 4).dp)
                        .onGloballyPositioned { accountAnchor = Rect(it.positionOnScreen(), it.size.toSize()) }) {
                        HomeAccountCircle(
                            onClick = { toolbarFocus.clearFocus(); showProfile = true },
                            contentDescription = profileLabel,
                        ) {
                            NuphosAvatar(user, size = HomeChromeMetrics.ACCOUNT_AVATAR_SIZE.dp,
                                modifier = Modifier.testTag("home-account-avatar"))
                        }
                    }
                },
                title = {
                    if (unavailablePage) Text(stringResource(R.string.shell_page_unavailable))
                },
                expandedHeight = HomeChromeMetrics.TOP_BAR_HEIGHT.dp,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurface,
                ),
                actions = {
                    // "+" follows its tab (#5825), as on iOS: Tasks makes a Task at once; elsewhere a menu,
                    // with New Group Chat once there is a chat or a Bot, and New Task only on Inbox and Boards.
                    val createsTask = current == HomePage.Agent
                    // + and monitor share one M3E floating toolbar pill with the bottom bar's shadow.
                    HomeActionsCapsule {
                        Box {
                            HomeActionItem(
                                onClick = { toolbarFocus.clearFocus(); if (createsTask) showNewTask = true else showCreateMenu = true },
                                enabled = canCreate,
                                contentDescription = stringResource(if (createsTask) R.string.home_toolbar_new_task else R.string.home_toolbar_create),
                                tag = "home-create",
                            ) {
                                Icon(painterResource(R.drawable.home_toolbar_plus), contentDescription = null,
                                    modifier = Modifier.size(HomeChromeMetrics.ACTION_ICON_SIZE.dp))
                            }
                            val createItems = buildList {
                                add(
                                    HomeCreateMenuAction(
                                        text = stringResource(R.string.home_toolbar_new_bot),
                                        iconRes = R.drawable.home_tab_bots,
                                        // Like New Task, it asks for a runtime when the remembered one is unavailable (#3947).
                                        enabled = canCreate && !store.creatingBot,
                                        onClick = { if (canCreate && !store.creatingBot) { showCreateMenu = false; showNewBot = true } },
                                    ),
                                )
                                if (store.botsList.isNotEmpty()) {
                                    add(
                                        HomeCreateMenuAction(
                                            text = stringResource(R.string.chats_new_group_chat),
                                            iconRes = R.drawable.home_lucide_users,
                                            enabled = canCreate,
                                            onClick = { if (canCreate) { showCreateMenu = false; showNewGroupChat = true } },
                                        ),
                                    )
                                }
                                if (current == HomePage.Inbox || current == HomePage.Boards) {
                                    add(
                                        HomeCreateMenuAction(
                                            text = stringResource(R.string.home_toolbar_new_task),
                                            iconRes = R.drawable.home_tab_tasks,
                                            enabled = canCreate,
                                            onClick = { if (canCreate) { showCreateMenu = false; showNewTask = true } },
                                        ),
                                    )
                                }
                            }
                            HomeCreateMenu(
                                expanded = showCreateMenu && canCreate && !createsTask,
                                onDismissRequest = { showCreateMenu = false },
                                items = createItems,
                            )
                        }
                        HomeActionItem(
                            onClick = { toolbarFocus.clearFocus(); showRuntimes = true },
                            contentDescription = stringResource(R.string.home_toolbar_runtimes),
                            tag = "home-runtimes",
                            modifier = Modifier.onGloballyPositioned {
                                runtimesAnchor = Rect(it.positionOnScreen(), it.size.toSize())
                            },
                        ) {
                            Icon(painterResource(R.drawable.home_toolbar_monitor), contentDescription = null,
                                modifier = Modifier.size(HomeChromeMetrics.ACTION_ICON_SIZE.dp))
                        }
                    }
                    // TopAppBar keeps a 4dp end inset; 12dp more makes the 16dp outer margin.
                    Spacer(Modifier.width((HomeChromeMetrics.TOP_BAR_HORIZONTAL_MARGIN - 4).dp))
                },
            )
        },
    ) { padding ->
        val layoutDirection = LocalLayoutDirection.current
        var bannerHeight by remember { mutableStateOf(0.dp) }
        val density = LocalDensity.current
        // Pages pad their lists by the bars (and a banner over the top) and still scroll under them.
        val chrome = PaddingValues(
            top = padding.calculateTopPadding() + bannerHeight,
            bottom = padding.calculateBottomPadding(),
        )
        Box(
            Modifier
                .fillMaxSize()
                .padding(
                    start = padding.calculateStartPadding(layoutDirection),
                    end = padding.calculateEndPadding(layoutDirection),
                )
                .consumeWindowInsets(padding),
        ) {
        CompositionLocalProvider(LocalNuphosChromeInsets provides chrome) {
        Column(Modifier.fillMaxSize().nuphosBackdropSource(backdrop)) {
            if (store.selectedTeam == null && store.teamsPhase == AgentStore.Phase.Loaded && current == HomePage.Inbox) {
                // As iOS's Inbox: its own setup page, not the shared prompt.
                Box(Modifier.fillMaxWidth().weight(1f).padding(chrome)) {
                    ai.nuphos.android.ui.inbox.InboxNoTeam(onSetup = { showSetup = true })
                }
            } else if (store.selectedTeam == null && store.teamsPhase == AgentStore.Phase.Loaded && current == HomePage.Boards) {
                Box(Modifier.fillMaxWidth().weight(1f)) {
                    SetupEmptyState(stringResource(R.string.shell_inbox_no_team_title), stringResource(R.string.boards_no_team),
                        stringResource(R.string.shell_set_up_workspace), { showSetup = true }, tag = "boards.no-team")
                }
            } else if (store.selectedTeam == null && store.teamsPhase == AgentStore.Phase.Loaded) {
                // As iOS's AgentPage: the shared setup empty state, centred on the canvas.
                Box(Modifier.fillMaxWidth().weight(1f).background(MaterialTheme.colorScheme.background).padding(chrome)) {
                    SetupEmptyState(stringResource(R.string.shell_no_team_title),
                        stringResource(R.string.shell_no_team_body), stringResource(R.string.shell_set_up_workspace),
                        { showSetup = true }, tag = "home.no-team")
                }
            } else if (unavailablePage) {
                Column(Modifier.weight(1f).fillMaxWidth().padding(chrome).padding(24.dp), verticalArrangement = Arrangement.Center) {
                    Text(stringResource(R.string.shell_page_gone), style = MaterialTheme.typography.titleMedium)
                    NuphosActionButton(tone = ActionTone.Primary, onClick = { page = HomePage.Agent.route }, modifier = Modifier.padding(top = 16.dp)) { Text(stringResource(R.string.shell_back_to_tasks)) }
                }
            } else {
                AnimatedContent(
                    targetState = current,
                    modifier = Modifier.weight(1f),
                    transitionSpec = {
                        val forward = HOME_TABS.indexOf(targetState) >= HOME_TABS.indexOf(initialState)
                        val slideIn = slideInHorizontally(motionScheme.defaultSpatialSpec()) { width ->
                            if (forward) width / 12 else -width / 12
                        }
                        val slideOut = slideOutHorizontally(motionScheme.fastSpatialSpec()) { width ->
                            if (forward) -width / 16 else width / 16
                        }
                        (fadeIn(motionScheme.defaultEffectsSpec()) + slideIn) togetherWith
                            (fadeOut(motionScheme.fastEffectsSpec()) + slideOut)
                    },
                    label = "page",
                ) { dest ->
                    when (dest) {
                        HomePage.Chats -> ai.nuphos.android.ui.chats.ChatsPage(nav, selectedSessionId.takeIf { wide }, active = listVisible)
                        HomePage.Agent -> CompositionLocalProvider(LocalNewTaskRequest provides { showNewTask = true }) {
                            AgentPage(nav = nav, selectedSessionId = selectedSessionId.takeIf { wide })
                        }
                        HomePage.Inbox -> {
                            val consent = AiAccess.revision
                            val team = store.selectedTeam?.id
                            ai.nuphos.android.ui.inbox.InboxPage(inbox, nav, allowed = {
                                AiAccess.revision == consent && store.selectedTeam?.id == team && auth.aiAllowed
                            }, onDetail = { inboxDetail = it })
                        }
                        HomePage.Boards -> TeamBoardsPage(boards, canEdit = store.selectedTeam?.canEdit == true, wide = wide,
                            selectedId = selectedBoardId, detailEmpty = detailEmpty) { id ->
                            // Beside the list, another Board takes the open one's place.
                            nav.navigate("board/${android.net.Uri.encode(id)}") { popUpTo("home"); launchSingleTop = true }
                        }
                    }
                }
            }
        }
        }
        // Above the lists, below the top bar; the lists pad past it.
        Box(
            Modifier
                .padding(top = padding.calculateTopPadding())
                .onSizeChanged { bannerHeight = with(density) { it.height.toDp() } },
        ) { InvitationsBanner(invitations) { showInvitations = true } }
        }
    }
    // The Account page's Members row and the switcher's Team members open this page, with the same rule.
    val membersTeam = store.selectedTeam?.takeIf { auth.aiAllowed }
    val membersPage: (@Composable (onLeft: () -> Unit) -> Unit)? = membersTeam?.let { team ->
        @Composable { onLeft: () -> Unit -> ai.nuphos.android.ui.members.TeamMembersHost(store, team, user, onLeft) }
    }
    // Closing the members page reads the teams again, as iOS's `onDismiss: { await store.loadTeams() }`, so a rename
    // or role change reaches the switcher.
    val reloadTeams: () -> Unit = { store.workScope.launch { store.loadTeamsOrSignOut(auth) } }
    val teamSwitcher: @Composable (back: () -> Unit) -> Unit = { back ->
        WorkspacePickerContent(
            teams = store.teams,
            selectedId = store.selectedTeam?.id,
            onSelect = { team ->
                setup.close()
                showSetup = false
                if (store.selectedTeam?.id != team.id) nav.popBackStack("home", false)
                store.select(team)
                // As iOS #7238: the switcher and Account close together, back on Home.
                back()
                showProfile = false
            },
            // As iOS #7238: Create or join team closes the switcher and Account and opens setup, as a team-less Account does.
            onCreate = {
                back()
                showProfile = false
                setup.close()
                showSetup = true
            },
        )
    }
    if (showNewBot) CreateBotDialog(nav, requireCurrentRuntime = true) { showNewBot = false }
    // The new chat opens on Bots, where it is listed.
    if (showNewGroupChat && auth.aiAllowed) ai.nuphos.android.ui.chats.NewGroupChatSheet(onCreated = { chat ->
        showNewGroupChat = false
        selectPage(HomePage.Chats)
        nav.navigate("channel/${android.net.Uri.encode(chat)}") { launchSingleTop = true }
    }) { showNewGroupChat = false }
    if (showNewTask && auth.aiAllowed) NewTaskSheet(nav, voiceRequest = sheetVoice) { showNewTask = false; sheetVoice = 0 }
    if (showRuntimes) {
        var addingComputer by remember { mutableStateOf(false) }
        // Anchored M3E floating modal dialog directly covering the top bar:
        // original top-right "Computers" button morphs in place into `×`, with `+` symmetric on the left.
        NuphosFloatingDialog(
            onDismissRequest = { showRuntimes = false; store.refreshRuntimes() },
            modifier = Modifier.testTag("home-runtimes-dialog"),
            anchorBoundsInScreen = runtimesAnchor,
            anchorAlignment = NuphosFloatingAnchor.TopEnd,
            closeContentDescription = stringResource(R.string.home_toolbar_close_workspace),
            closeTestTag = "home-runtimes-close",
            sourceIcon = { tint ->
                Icon(
                    painterResource(R.drawable.home_toolbar_monitor),
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(HomeChromeMetrics.ACTION_ICON_SIZE.dp),
                )
            },
            headerContent = {
                Box(Modifier.fillMaxSize()) {
                    if (store.selectedTeam != null && auth.aiAllowed) {
                        NuphosAddButton(
                            onClick = { addingComputer = true },
                            contentDescription = stringResource(R.string.home_toolbar_add_computer),
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = ai.nuphos.android.ui.components.NuphosFloatingDialogDefaults.HeaderActionStartPadding)
                                .testTag("home-runtimes-add"),
                        )
                    }
                    Text(
                        text = stringResource(R.string.home_toolbar_runtimes),
                        style = IosText.headline,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 72.dp)
                            .semantics { heading() },
                    )
                }
            },
        ) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                ai.nuphos.android.ui.agent.RuntimesPage(connecting = addingComputer, onConnectDone = { addingComputer = false })
            }
        }
    }
    if (showInvitations) InvitationsSheet(invitations) { showInvitations = false }
    if (showSetup) WorkspaceSetupSheet(setup, invitations) { showSetup = false }
    if (showProfile) {
        ProfileSheet(
            user = user,
            onDismiss = { showProfile = false },
            showIntegrations = true,
            team = store.selectedTeam,
            teamId = store.selectedTeam?.id,
            teamSwitcher = teamSwitcher,
            // A team-less account: Create or join team closes Account and opens the setup sheet, as Home's own entry does.
            onTeamSetup = { showProfile = false; setup.close(); showSetup = true },
            hasTeams = store.teams.isNotEmpty(),
            membersPage = membersPage,
            onMembersClosed = reloadTeams,
            floatingAnchor = accountAnchor,
            floatingIcon = { NuphosAvatar(user, size = HomeChromeMetrics.ACCOUNT_AVATAR_SIZE.dp) },
        )
    }
}

/**
 * iOS `HomeView.swift` and `TeamPickerView.swift` measures for the Home shell top/bottom chrome,
 * shared between the UI and parity device tests.
 */
internal object HomeChromeMetrics {
    const val TOP_BAR_HORIZONTAL_MARGIN = 16
    /** Top chrome keeps its original 52dp bar, 44dp actions capsule and 44dp account circle. */
    const val TOP_BAR_HEIGHT = 52
    /** + and monitor in the actions capsule: 44dp square each, so a pressed state is a full circle. */
    const val ACTION_ITEM_WIDTH = 44
    const val ACTION_ITEM_HEIGHT = 44
    /** Account's filled tonal icon button, top-left. */
    const val ACCOUNT_CIRCLE_SIZE = 44
    /** The M3 Expressive compact icon-only floating navigation pill: 52dp tall, 4dp padding, 4dp gaps, 16dp from screen edge, 0dp shadow. */
    const val TAB_BAR_HEIGHT = 52
    const val TAB_BAR_PADDING = 4
    const val TAB_BAR_VERTICAL_PADDING = 4
    const val TAB_BAR_ITEM_GAP = 4
    const val TAB_BAR_ITEM_WIDTH = 68
    const val TAB_BAR_ITEM_HEIGHT = 44
    const val TAB_BAR_SCREEN_OFFSET = 16
    const val TAB_ICON_LABEL_SPACING = 0
    /** How much of the canvas washes over the blurred content behind the bars (`.regularMaterial` is about this opaque). */
    const val BAR_TINT_ALPHA = 0.72f
    const val ACTION_ICON_SIZE = 16
    const val ACCOUNT_AVATAR_SIZE = 24
    const val TAB_ICON_SIZE = 23
}

/** Its argument is not "id", which names the open conversation to the lists. */
private const val BOARD_ROUTE = "board/{boardId}"

private val HOME_TABS = listOf(HomePage.Chats, HomePage.Agent, HomePage.Inbox, HomePage.Boards)

/** Original Nuphos bottom-bar vector drawables kept on top of the M3E floating navigation pill. */
@get:DrawableRes
private val HomePage.tabIconRes: Int
    get() = when (this) {
        HomePage.Chats -> R.drawable.home_tab_bots
        HomePage.Agent -> R.drawable.home_tab_tasks
        HomePage.Inbox -> R.drawable.home_tab_inbox
        HomePage.Boards -> R.drawable.home_tab_boards
    }

private data class HomeCreateMenuAction(
    val text: String,
    @param:DrawableRes val iconRes: Int,
    val enabled: Boolean,
    val onClick: () -> Unit,
)

/**
 * Material 3 Expressive floating capsule menu (`fab-menu`) for the Home "+" action.
 * Renders independent pill buttons directly below the trailing edge of the `[+ | 电脑]` capsule
 * with no outer tray box, staggered enter/exit via [MaterialTheme.motionScheme]'s spatial and
 * effects specs, and subtle press scale feedback.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HomeCreateMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    items: List<HomeCreateMenuAction>,
) {
    val visible = remember { MutableTransitionState(false) }
    visible.targetState = expanded
    if ((!visible.currentState && !visible.targetState) || items.isEmpty()) return

    val isDark = LocalDarkTheme.current
    val motionScheme = MaterialTheme.motionScheme
    val density = LocalDensity.current
    val shadowInset = ai.nuphos.android.ui.components.NuphosMenuDefaults.ShadowInset
    var menuTransformOrigin by remember { mutableStateOf(TransformOrigin(1f, 0f)) }

    val positionProvider = remember(density) {
        val insetPx = with(density) { shadowInset.roundToPx() }
        val gapPx = with(density) { 10.dp.roundToPx() }
        val marginPx = with(density) { HomeChromeMetrics.TOP_BAR_HORIZONTAL_MARGIN.dp.roundToPx() }
        val siblingWidthPx = with(density) { HomeChromeMetrics.ACTION_ITEM_WIDTH.dp.roundToPx() }
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset {
                val ltr = layoutDirection == LayoutDirection.Ltr
                val menuWidth = (popupContentSize.width - 2 * insetPx).coerceAtLeast(1)
                val menuHeight = (popupContentSize.height - 2 * insetPx).coerceAtLeast(1)
                val desiredX = if (ltr) {
                    anchorBounds.right + siblingWidthPx - menuWidth
                } else {
                    anchorBounds.left - siblingWidthPx
                }
                val x = desiredX.coerceIn(
                    marginPx,
                    (windowSize.width - marginPx - menuWidth).coerceAtLeast(marginPx),
                )
                val belowY = anchorBounds.bottom + gapPx
                val aboveY = anchorBounds.top - gapPx - menuHeight
                val y = if (belowY + menuHeight <= windowSize.height - marginPx || aboveY < marginPx) {
                    belowY
                } else {
                    aboveY
                }
                val anchorCenterX = anchorBounds.left + anchorBounds.width / 2f
                val pivotX = ((anchorCenterX - x) / menuWidth).coerceIn(0f, 1f)
                val pivotY = if (y >= anchorBounds.bottom) 0f else 1f
                menuTransformOrigin = TransformOrigin(pivotX, pivotY)
                return IntOffset(x - insetPx, y - insetPx)
            }
        }
    }

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true, clippingEnabled = false),
    ) {
        AnimatedVisibility(
            visibleState = visible,
            enter = fadeIn(motionScheme.fastEffectsSpec()),
            exit = fadeOut(motionScheme.fastEffectsSpec()),
            label = "home-create-fab-menu",
        ) {
            Column(
                modifier = Modifier.padding(shadowInset),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items.forEachIndexed { index, action ->
                    val spatialSpec = motionScheme.fastSpatialSpec<Float>()
                    val effectsSpec = motionScheme.fastEffectsSpec<Float>()
                    val itemAlpha = remember { Animatable(0f) }
                    val itemScale = remember { Animatable(0.86f) }
                    val itemOffsetY = remember { Animatable(with(density) { -12.dp.toPx() }) }
                    LaunchedEffect(expanded) {
                        if (expanded) {
                            if (index > 0) delay(index * 35L)
                            launch { itemAlpha.animateTo(1f, effectsSpec) }
                            launch { itemScale.animateTo(1f, spatialSpec) }
                            launch { itemOffsetY.animateTo(0f, spatialSpec) }
                        } else {
                            launch { itemAlpha.animateTo(0f, effectsSpec) }
                            launch { itemScale.animateTo(0.9f, spatialSpec) }
                            launch { itemOffsetY.animateTo(with(density) { -8.dp.toPx() }, spatialSpec) }
                        }
                    }
                    val isPrimary = index == 0
                    val containerColor = when {
                        isPrimary -> MaterialTheme.colorScheme.tertiaryContainer
                        isDark -> MaterialTheme.colorScheme.surfaceContainerHigh
                        else -> MaterialTheme.colorScheme.surfaceContainer
                    }
                    val contentColor = if (isPrimary) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                    val rimColor = if (isPrimary) {
                        MaterialTheme.colorScheme.tertiary.copy(alpha = if (isDark) 0.35f else 0.18f)
                    } else {
                        ai.nuphos.android.ui.components.NuphosMenuDefaults.rimColor()
                    }
                    val interactionSource = remember { MutableInteractionSource() }
                    val pressed by interactionSource.collectIsPressedAsState()
                    val pressScale by animateFloatAsState(
                        targetValue = if (pressed && action.enabled) 0.95f else 1f,
                        animationSpec = motionScheme.fastSpatialSpec(),
                        label = "home-create-pill-scale-$index",
                    )
                    Surface(
                        onClick = action.onClick,
                        enabled = action.enabled,
                        interactionSource = interactionSource,
                        shape = CircleShape,
                        color = containerColor,
                        contentColor = contentColor,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .widthIn(min = 152.dp)
                            .heightIn(min = 48.dp)
                            .graphicsLayer {
                                alpha = itemAlpha.value
                                scaleX = itemScale.value * pressScale
                                scaleY = itemScale.value * pressScale
                                translationY = itemOffsetY.value
                                transformOrigin = menuTransformOrigin
                            }
                            .nuphosMenuShadow(
                                fillColor = containerColor,
                                rimColor = rimColor,
                                isDark = isDark,
                                pill = true,
                            )
                            .semantics { role = Role.Button },
                    ) {
                        Row(
                            modifier = Modifier
                                .alpha(if (action.enabled) 1f else 0.38f)
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                painter = painterResource(action.iconRes),
                                contentDescription = null,
                                modifier = Modifier.size(19.dp),
                            )
                            Text(
                                text = action.text,
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.5.sp),
                                fontWeight = if (isPrimary) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Account top-left: an M3E filled tonal icon button (48dp, circle that morphs towards the small shape on press). */
@Composable
private fun HomeAccountCircle(
    onClick: () -> Unit,
    contentDescription: String,
    content: @Composable () -> Unit,
) {
    FilledTonalIconButton(
        onClick = onClick,
        shapes = IconButtonDefaults.shapes(),
        modifier = Modifier
            .size(HomeChromeMetrics.ACCOUNT_CIRCLE_SIZE.dp)
            .testTag("home-account")
            .semantics { this.contentDescription = contentDescription },
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = NuphosIconButtonDefaults.containerColor(),
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        content()
    }
}

/**
 * Home's + and runtimes actions in one M3E-styled tonal pill: shared tonal fill with
 * `onSurface` icons, borderless, matching Home's account circle and all inner top-bar tonal controls.
 */
@Composable
private fun HomeActionsCapsule(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier
            .height(HomeChromeMetrics.ACTION_ITEM_HEIGHT.dp)
            .testTag("home-actions-capsule"),
        shape = CircleShape,
        color = NuphosIconButtonDefaults.containerColor(),
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) { content() }
    }
}

/** One 44dp icon button inside the floating toolbar, with the M3E shape-morph press. */
@Composable
private fun HomeActionItem(
    onClick: () -> Unit,
    contentDescription: String,
    tag: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        shapes = IconButtonDefaults.shapes(),
        modifier = modifier
            .size(HomeChromeMetrics.ACTION_ITEM_WIDTH.dp, HomeChromeMetrics.ACTION_ITEM_HEIGHT.dp)
            .testTag(tag)
            .semantics { this.contentDescription = contentDescription },
        colors = IconButtonDefaults.iconButtonColors(
            contentColor = MaterialTheme.colorScheme.onSurface,
            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        ),
    ) {
        content()
    }
}

@Composable
private fun HomeTabIcon(
    destination: HomePage,
    unreadTasks: Int,
    inboxCount: Int,
    selected: Boolean,
) {
    val count = when (destination) {
        HomePage.Agent -> unreadTasks
        HomePage.Inbox -> inboxCount
        HomePage.Chats, HomePage.Boards -> 0
    }
    val badgeTag = if (destination == HomePage.Agent) "tasks-badge" else "inbox-badge"
    val badgeDescription = when {
        destination == HomePage.Agent && count > 0 -> stringResource(R.string.shell_tasks_badge, count)
        destination == HomePage.Inbox && count > 0 -> stringResource(R.string.shell_inbox_badge, count)
        else -> null
    }
    BadgedBox(
        badge = {
            if (count > 0 && badgeDescription != null) {
                Badge(
                    modifier = Modifier
                        .testTag(badgeTag)
                        .semantics { contentDescription = badgeDescription },
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ) {
                    Text(
                        text = "$count",
                        style = IosText.caption2,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        },
    ) {
        val motionScheme = MaterialTheme.motionScheme
        val iconTint by animateColorAsState(
            targetValue = if (selected) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            animationSpec = motionScheme.fastEffectsSpec(),
            label = "tab-icon-tint",
        )
        val iconScale by animateFloatAsState(
            targetValue = if (selected) 1f else 0.96f,
            animationSpec = motionScheme.fastSpatialSpec(),
            label = "tab-icon-scale",
        )
        Icon(
            painterResource(destination.tabIconRes),
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier
                .size(HomeChromeMetrics.TAB_ICON_SIZE.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                },
        )
    }
}

@Composable
private fun HomeTabLabel(destination: HomePage, selected: Boolean) {
    val labelColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "tab-label-color",
    )
    // The onboarding tour's tab name, which can be shorter than the page title (French).
    Text(
        text = stringResource(if (destination == HomePage.Inbox) R.string.onboarding_app_tab_inbox else destination.label),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        color = labelColor,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * Material 3 Expressive floating navigation pill. The container follows the M3E floating toolbar:
 * a fully rounded surfaceContainer pill 64dp tall with no shadow, 8dp horizontal padding, 4dp item gaps
 * and 16dp from the screen edge above the system navigation inset, with the full-width scroll edge
 * fade behind it. Each tab keeps the original Nuphos 24dp vector icon and labelMedium label; a single
 * sliding tertiaryContainer pill moves across tabs using [MaterialTheme.motionScheme]'s spatial spring.
 */
@Composable
private fun HomeNavigationBar(
    current: HomePage,
    unreadTasks: Int,
    inboxCount: Int,
    backdrop: NuphosBackdropState,
    canvas: Color,
    onSelect: (HomePage) -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme
    val selectedIndex = HOME_TABS.indexOf(current).coerceAtLeast(0)
    val itemWidth = HomeChromeMetrics.TAB_BAR_ITEM_WIDTH.dp
    val itemGap = HomeChromeMetrics.TAB_BAR_ITEM_GAP.dp
    val indicatorOffset by animateDpAsState(
        targetValue = (itemWidth + itemGap) * selectedIndex,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "tab-indicator-offset",
    )
    Box(
        Modifier
            .fillMaxWidth()
            // The full-width scroll edge fade: content scrolled under the pill is blurred and washed from
            // the bottom edge upward, so the floating pill always sits over a clean, shadowed edge.
            .nuphosBackdropEdgeFade(backdrop, canvas, NuphosFadeEdge.Bottom)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(
                horizontal = HomeChromeMetrics.TAB_BAR_SCREEN_OFFSET.dp,
                vertical = HomeChromeMetrics.TAB_BAR_SCREEN_OFFSET.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .height(HomeChromeMetrics.TAB_BAR_HEIGHT.dp)
                .testTag("home-navigation-bar"),
            shape = CircleShape,
            // The shared chrome fill: the same grey as every top-bar button and the chat composer.
            color = ai.nuphos.android.ui.components.NuphosChromeDefaults.containerColor(),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .padding(
                        horizontal = HomeChromeMetrics.TAB_BAR_PADDING.dp,
                        vertical = HomeChromeMetrics.TAB_BAR_VERTICAL_PADDING.dp,
                    ),
            ) {
                Box(
                    Modifier
                        .offset { IntOffset(indicatorOffset.roundToPx(), 0) }
                        .width(itemWidth)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.tertiaryContainer, CircleShape),
                )
                Row(
                    Modifier
                        .fillMaxHeight()
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(itemGap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HOME_TABS.forEach { destination ->
                        val selected = current == destination
                        val tabLabel = stringResource(if (destination == HomePage.Inbox) R.string.onboarding_app_tab_inbox else destination.label)
                        val interactionSource = remember { MutableInteractionSource() }
                        val pressed by interactionSource.collectIsPressedAsState()
                        val pressScale by animateFloatAsState(
                            targetValue = if (pressed) 0.94f else 1f,
                            animationSpec = motionScheme.fastSpatialSpec(),
                            label = "tab-press-scale",
                        )
                        Box(
                            modifier = Modifier
                                .width(itemWidth)
                                .fillMaxHeight()
                                .graphicsLayer {
                                    scaleX = pressScale
                                    scaleY = pressScale
                                }
                                .clip(CircleShape)
                                .selectable(
                                    selected = selected,
                                    interactionSource = interactionSource,
                                    indication = null,
                                    role = Role.Tab,
                                    onClick = { onSelect(destination) },
                                )
                                .semantics { contentDescription = tabLabel }
                                .testTag("home-tab-${destination.route}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            HomeTabIcon(destination, unreadTasks, inboxCount, selected)
                        }
                    }
                }
            }
        }
    }
}

/** The page name shown on screen; [HomePage.title] stays the English identifier. */
@get:StringRes
internal val HomePage.label: Int get() = when (this) {
    HomePage.Chats -> R.string.shell_page_bots
    HomePage.Agent -> R.string.page_agent
    HomePage.Inbox -> R.string.shell_page_inbox
    HomePage.Boards -> R.string.boards_title
}

@OptIn(androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi::class)
@Composable
internal fun AdaptiveHomePanes(
    wide: Boolean,
    showingDetail: Boolean,
    detailVisible: Boolean = showingDetail,
    listPane: @Composable () -> Unit,
    detailPane: @Composable () -> Unit,
) {
    val directive = calculatePaneScaffoldDirective(currentWindowAdaptiveInfoV2()).copy(
        maxHorizontalPartitions = if (wide) 2 else 1,
        horizontalPartitionSpacerSize = 1.dp,
        defaultPanePreferredWidth = 320.dp,
    )
    // Keep NavHost in the primary pane across resizes. On phones the list is the
    // backdrop of the same pane, so popping can reveal it while the chat exits.
    val list = remember { movableContentOf<@Composable () -> Unit> { it() } }
    val panes = ThreePaneScaffoldValue(
        primary = PaneAdaptedValue.Expanded,
        secondary = if (wide) PaneAdaptedValue.Expanded else PaneAdaptedValue.Hidden,
        tertiary = PaneAdaptedValue.Hidden,
    )
    ListDetailPaneScaffold(directive = directive, value = panes,
        listPane = { if (wide) list(listPane) },
        detailPane = {
            Box(Modifier.fillMaxSize()) {
                if (!wide) {
                    val listIndicationActive = remember { mutableStateOf(!showingDetail) }
                    SideEffect { listIndicationActive.value = !showingDetail }
                    val scale by animateFloatAsState(
                        if (showingDetail) 0.96f else 1f,
                        MaterialTheme.motionScheme.defaultSpatialSpec(), label = "home-return",
                    )
                    Box(Modifier.placePane(!showingDetail).graphicsLayer { scaleX = scale; scaleY = scale }) {
                        CompositionLocalProvider(LocalIndicationActive provides listIndicationActive) {
                            list(listPane)
                        }
                    }
                }
                Box(Modifier.placePane(wide || detailVisible)) { detailPane() }
            }
        },
    )
}

// Unplaced panes keep their navigation and draft state without intercepting input.
private fun Modifier.placePane(visible: Boolean) = layout { measurable, constraints ->
    val pane = measurable.measure(constraints)
    layout(pane.width, pane.height) {
        if (visible) pane.place(0, 0)
    }
}
