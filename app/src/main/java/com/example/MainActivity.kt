package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.ActivaCirclesResourcesRepository
import com.example.data.ActivaUserGoalsRepository
import com.example.data.UiState
import com.example.model.GoalCategory
import com.example.model.GoalStatus
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.circles.CircleDetailsScreen
import com.example.ui.circles.CirclesScreen
import com.example.ui.components.MilestoneCelebrationDialog
import com.example.ui.discover.DiscoverScreen
import com.example.ui.goals.CreateGoalScreen
import com.example.ui.goals.GoalDetailsScreen
import com.example.ui.goals.WeeklyReviewScreen
import com.example.ui.home.HomeTodayScreen
import com.example.ui.onboarding.OnboardingScreen
import com.example.ui.profile.ProfileScreen
import com.example.ui.theme.ActivaTheme
import com.example.viewmodel.ActivaEvent
import com.example.viewmodel.ActivaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

const val ROUTE_TODAY = "today"
const val ROUTE_DISCOVER = "discover"
const val ROUTE_CIRCLES = "circles"
const val ROUTE_PROFILE = "profile"
const val ROUTE_CREATE_GOAL = "create_goal"
const val ROUTE_GOAL_DETAILS = "goal_details"
const val ROUTE_WEEKLY_REVIEW = "weekly_review"
const val ROUTE_CIRCLE_DETAILS = "circle_details"

data class TopTab(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector
)

private val topTabs = listOf(
    TopTab(ROUTE_TODAY, R.string.tab_today, Icons.Filled.Home),
    TopTab(ROUTE_DISCOVER, R.string.tab_discover, Icons.Filled.Explore),
    TopTab(ROUTE_CIRCLES, R.string.tab_circles, Icons.Filled.Groups),
    TopTab(ROUTE_PROFILE, R.string.tab_profile, Icons.Filled.Person)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ActivaTheme {
                ActivaRoot()
            }
        }
    }
}

@Composable
fun ActivaRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        val email = user.email ?: ""
        val displayName = user.displayName ?: "Activa Member"
        val isPlatformAdmin = email.equals("emmanueltar14@gmail.com", ignoreCase = true) && user.isEmailVerified

        key(uid) {
            val viewModel: ActivaViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val dbId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(dbId)
                        ActivaViewModel(
                            userRepo = ActivaUserGoalsRepository(db),
                            circleRepo = ActivaCirclesResourcesRepository(db),
                            currentUserId = uid,
                            userEmail = email,
                            initialDisplayName = displayName,
                            isPlatformAdmin = isPlatformAdmin
                        )
                    }
                }
            )
            ActivaAuthenticatedShell(viewModel = viewModel)
        }
    }
}

@Composable
private fun ActivaAuthenticatedShell(viewModel: ActivaViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()

    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val goalsState by viewModel.goalsState.collectAsStateWithLifecycle()
    val activeGoal by viewModel.activeGoal.collectAsStateWithLifecycle()
    val actions by viewModel.activeGoalActions.collectAsStateWithLifecycle()
    val reviews by viewModel.activeGoalReviews.collectAsStateWithLifecycle()
    val myCircles by viewModel.myCircles.collectAsStateWithLifecycle()
    val discoverableCircles by viewModel.discoverableCircles.collectAsStateWithLifecycle()
    val recommendedCircles by viewModel.recommendedCircles.collectAsStateWithLifecycle()
    val selectedCircle by viewModel.selectedCircle.collectAsStateWithLifecycle()
    val circleMembers by viewModel.selectedCircleMembers.collectAsStateWithLifecycle()
    val circleCheckins by viewModel.selectedCircleCheckins.collectAsStateWithLifecycle()
    val circleChallenges by viewModel.selectedCircleChallenges.collectAsStateWithLifecycle()
    val resourcesFeed by viewModel.resourcesFeed.collectAsStateWithLifecycle()
    val adminReports by viewModel.adminReports.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var celebratedMilestone by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ActivaEvent.Snackbar -> snackbarHostState.showSnackbar(event.message)
                is ActivaEvent.MilestoneCelebration -> celebratedMilestone = event.milestoneTitle
                is ActivaEvent.GoalCreated -> {
                    navController.navigate(ROUTE_TODAY) {
                        popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                    }
                }
                is ActivaEvent.CircleJoined -> {
                    navController.navigate(ROUTE_CIRCLE_DETAILS)
                }
            }
        }
    }

    when (val pState = profileState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            OnboardingScreen(
                initialName = viewModel.initialDisplayName,
                isBusy = isBusy,
                onCompleteOnboarding = viewModel::completeOnboarding
            )
        }
        is UiState.Success -> {
            val profile = pState.data
            if (profile == null || !profile.onboardingCompleted) {
                OnboardingScreen(
                    initialName = viewModel.initialDisplayName,
                    isBusy = isBusy,
                    onCompleteOnboarding = viewModel::completeOnboarding
                )
            } else {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route
                val showTopChrome = currentRoute in topTabs.map { it.route }

                val goalsList = (goalsState as? UiState.Success)?.data ?: emptyList()
                val startRoute = if (goalsList.isEmpty() && goalsState is UiState.Success) {
                    ROUTE_CREATE_GOAL
                } else {
                    ROUTE_TODAY
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp && showTopChrome

                    Scaffold(
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                        contentWindowInsets = WindowInsets.safeDrawing,
                        bottomBar = {
                            if (showTopChrome && !useRail) {
                                NavigationBar {
                                    topTabs.forEach { tab ->
                                        NavigationBarItem(
                                            selected = currentRoute == tab.route,
                                            onClick = {
                                                navController.navigate(tab.route) {
                                                    popUpTo(navController.graph.findStartDestination().id) {
                                                        saveState = true
                                                    }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            },
                                            icon = {
                                                Icon(
                                                    imageVector = tab.icon,
                                                    contentDescription = stringResource(tab.labelRes)
                                                )
                                            },
                                            label = { Text(stringResource(tab.labelRes)) }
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
                            if (useRail) {
                                NavigationRail(modifier = Modifier.fillMaxHeight()) {
                                    topTabs.forEach { tab ->
                                        NavigationRailItem(
                                            selected = currentRoute == tab.route,
                                            onClick = {
                                                navController.navigate(tab.route) {
                                                    popUpTo(navController.graph.findStartDestination().id) {
                                                        saveState = true
                                                    }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            },
                                            icon = {
                                                Icon(
                                                    imageVector = tab.icon,
                                                    contentDescription = stringResource(tab.labelRes)
                                                )
                                            },
                                            label = { Text(stringResource(tab.labelRes)) }
                                        )
                                    }
                                }
                            }

                            NavHost(
                                navController = navController,
                                startDestination = startRoute,
                                modifier = Modifier.weight(1f)
                            ) {
                                composable(ROUTE_TODAY) {
                                    HomeTodayScreen(
                                        userProfile = profile,
                                        goalsState = goalsState,
                                        activeGoal = activeGoal,
                                        actions = actions,
                                        myCircles = myCircles,
                                        recommendedCircles = recommendedCircles,
                                        onSelectGoal = viewModel::selectGoal,
                                        onCreateGoalClick = { navController.navigate(ROUTE_CREATE_GOAL) },
                                        onOpenGoalDetails = { goalId ->
                                            viewModel.selectGoal(goalId)
                                            navController.navigate(ROUTE_GOAL_DETAILS)
                                        },
                                        onOpenWeeklyReview = { goalId ->
                                            viewModel.selectGoal(goalId)
                                            navController.navigate(ROUTE_WEEKLY_REVIEW)
                                        },
                                        onCompleteAction = viewModel::completeAction,
                                        onSnoozeReminder = viewModel::snoozeReminder,
                                        onJoinRecommendedCircle = viewModel::joinCircle,
                                        onOpenCirclesTab = { navController.navigate(ROUTE_CIRCLES) }
                                    )
                                }

                                composable(ROUTE_CREATE_GOAL) {
                                    val activeCount = goalsList.count { it.statusEnum() == GoalStatus.ACTIVE }
                                    CreateGoalScreen(
                                        initialCategory = profile.primaryCategory(),
                                        activeGoalCount = activeCount,
                                        isBusy = isBusy,
                                        onBack = {
                                            if (!navController.popBackStack()) {
                                                navController.navigate(ROUTE_TODAY) {
                                                    popUpTo(ROUTE_CREATE_GOAL) { inclusive = true }
                                                }
                                            }
                                        },
                                        onCreateGoal = viewModel::createGoal
                                    )
                                }

                                composable(ROUTE_GOAL_DETAILS) {
                                    GoalDetailsScreen(
                                        goal = activeGoal,
                                        actions = actions,
                                        reviews = reviews,
                                        onBack = { navController.popBackStack() },
                                        onEditGoal = viewModel::editGoal,
                                        onChangeStatus = viewModel::changeGoalStatus,
                                        onCompleteAction = viewModel::completeAction,
                                        onOpenWeeklyReview = { navController.navigate(ROUTE_WEEKLY_REVIEW) }
                                    )
                                }

                                composable(ROUTE_WEEKLY_REVIEW) {
                                    WeeklyReviewScreen(
                                        goal = activeGoal,
                                        actions = actions,
                                        isBusy = isBusy,
                                        onBack = { navController.popBackStack() },
                                        onSubmitReview = viewModel::submitWeeklyReview
                                    )
                                }

                                composable(ROUTE_DISCOVER) {
                                    DiscoverScreen(
                                        userProfile = profile,
                                        resources = resourcesFeed,
                                        onToggleSave = viewModel::toggleSavedResource,
                                        onResourceClicked = viewModel::trackResourceClick,
                                        onShowMessage = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        }
                                    )
                                }

                                composable(ROUTE_CIRCLES) {
                                    CirclesScreen(
                                        userProfile = profile,
                                        myCircles = myCircles,
                                        discoverableCircles = discoverableCircles,
                                        recommendedCircles = recommendedCircles,
                                        currentUserId = viewModel.currentUserId,
                                        isBusy = isBusy,
                                        onOpenCircle = { id ->
                                            viewModel.selectCircle(id)
                                            navController.navigate(ROUTE_CIRCLE_DETAILS)
                                        },
                                        onCreateCircle = viewModel::createCircle,
                                        onJoinCircle = viewModel::joinCircle,
                                        onJoinByInviteCode = viewModel::joinByInviteCode
                                    )
                                }

                                composable(ROUTE_CIRCLE_DETAILS) {
                                    CircleDetailsScreen(
                                        circle = selectedCircle,
                                        members = circleMembers,
                                        checkins = circleCheckins,
                                        challenges = circleChallenges,
                                        userProfile = profile,
                                        currentUserId = viewModel.currentUserId,
                                        onBack = { navController.popBackStack() },
                                        onLeaveCircle = viewModel::leaveCircle,
                                        onSubmitCheckin = viewModel::submitCircleCheckin,
                                        onReactToCheckin = viewModel::reactToCheckin,
                                        onCreateChallenge = viewModel::createChallenge,
                                        onToggleChallengeOptIn = viewModel::toggleChallengeOptIn,
                                        onCheckInChallengeToday = viewModel::checkInChallengeToday,
                                        onReport = viewModel::reportContent,
                                        onBlockUser = viewModel::blockUser,
                                        onMuteUser = viewModel::muteUser
                                    )
                                }

                                composable(ROUTE_PROFILE) {
                                    ProfileScreen(
                                        userProfile = profile,
                                        goals = goalsList,
                                        isPlatformAdmin = viewModel.isPlatformAdmin,
                                        adminReports = adminReports,
                                        onUpdateSettings = viewModel::updateSettings,
                                        onOpenGoalDetails = { id ->
                                            viewModel.selectGoal(id)
                                            navController.navigate(ROUTE_GOAL_DETAILS)
                                        },
                                        onAdminPublishResource = viewModel::adminPublishResource,
                                        onAdminResolveReport = viewModel::adminResolveReport,
                                        onSignOutClick = {
                                            signOut(credentialManager, scope)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    celebratedMilestone?.let { title ->
        MilestoneCelebrationDialog(
            milestoneTitle = title,
            onDismiss = { celebratedMilestone = null }
        )
    }
}
