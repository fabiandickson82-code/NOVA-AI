package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.NovaDestination
import com.example.core.UiState
import com.example.core.configureAppCheck
import com.example.data.NovaAiRepository
import com.example.data.NovaFirestoreRepository
import com.example.data.ResearchSearchService
import com.example.data.UserPreferencesRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.components.NovaAppShell
import com.example.ui.components.NovaGlassCard
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.CodeStudioScreen
import com.example.ui.screens.DocumentsScreen
import com.example.ui.screens.ImageStudioScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.ResearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WorkbenchScreen
import com.example.ui.theme.NovaAiTheme
import com.example.ui.theme.NovaCrimsonError
import com.example.ui.theme.NovaElectricCyan
import com.example.viewmodel.NovaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureAppCheck(this, intent)

        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            val currentUser by remember { Firebase.auth.authStateFlow() }
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

            NovaAiTheme {
                val user = currentUser
                if (user == null) {
                    AuthScreen()
                } else {
                    key(user.uid) {
                        NovaAuthenticatedWorkspace(
                            user = user,
                            widthSizeClass = windowSizeClass.widthSizeClass
                        )
                    }
                }
            }
        }
    }
}

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
private fun NovaAuthenticatedWorkspace(
    user: FirebaseUser,
    widthSizeClass: WindowWidthSizeClass
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val firestoreRepo = remember(user.uid) { NovaFirestoreRepository(context.applicationContext) }
    val aiRepo = remember(user.uid) { NovaAiRepository() }
    val searchService = remember(user.uid) { ResearchSearchService() }
    val prefsRepo = remember(user.uid) { UserPreferencesRepository(context.applicationContext) }

    LaunchedEffect(user.uid) {
        firestoreRepo.ensureUserProfile(user)
    }

    val vm: NovaViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                NovaViewModel(
                    currentUserId = user.uid,
                    userEmail = user.email,
                    firestoreRepo = firestoreRepo,
                    aiRepo = aiRepo,
                    searchService = searchService,
                    prefsRepo = prefsRepo
                )
            }
        }
    )

    val destination by vm.currentDestination.collectAsStateWithLifecycle()
    val userProfileState by vm.userProfile.collectAsStateWithLifecycle()
    val conversationsState by vm.conversations.collectAsStateWithLifecycle()
    val activeConversationId by vm.activeConversationId.collectAsStateWithLifecycle()
    val activeMessagesState by vm.activeMessages.collectAsStateWithLifecycle()
    val chatStreamState by vm.chatStreamState.collectAsStateWithLifecycle()
    val documentsState by vm.documents.collectAsStateWithLifecycle()
    val selectedDocIds by vm.selectedDocIds.collectAsStateWithLifecycle()
    val docStreamState by vm.docStreamState.collectAsStateWithLifecycle()
    val docStatus by vm.docStatus.collectAsStateWithLifecycle()
    val codeFilesState by vm.codeFiles.collectAsStateWithLifecycle()
    val activeCodeFileId by vm.activeCodeFileId.collectAsStateWithLifecycle()
    val codeFilename by vm.codeFilename.collectAsStateWithLifecycle()
    val codeContent by vm.codeContent.collectAsStateWithLifecycle()
    val syntaxResult by vm.syntaxResult.collectAsStateWithLifecycle()
    val codeStreamState by vm.codeStreamState.collectAsStateWithLifecycle()
    val codeStatus by vm.codeStatus.collectAsStateWithLifecycle()
    val researchState by vm.researchSessions.collectAsStateWithLifecycle()
    val activeResearchId by vm.activeResearchId.collectAsStateWithLifecycle()
    val researchSearching by vm.researchSearching.collectAsStateWithLifecycle()
    val researchError by vm.researchError.collectAsStateWithLifecycle()
    val researchSynthState by vm.researchSynthState.collectAsStateWithLifecycle()
    val imageLoading by vm.imageLoading.collectAsStateWithLifecycle()
    val imageBitmap by vm.imageBitmap.collectAsStateWithLifecycle()
    val imageModelUsed by vm.imageModelUsed.collectAsStateWithLifecycle()
    val imagePromptUsed by vm.imagePromptUsed.collectAsStateWithLifecycle()
    val imageError by vm.imageError.collectAsStateWithLifecycle()
    val memoriesState by vm.memories.collectAsStateWithLifecycle()
    val memoryStatus by vm.memoryStatus.collectAsStateWithLifecycle()
    val usageState by vm.usageRecords.collectAsStateWithLifecycle()
    val imageHistoryState by vm.imageHistory.collectAsStateWithLifecycle()
    val userPrefs by vm.userPrefs.collectAsStateWithLifecycle()

    val adminUsersState by vm.adminUsers.collectAsStateWithLifecycle()
    val adminModelsState by vm.adminModels.collectAsStateWithLifecycle()
    val adminPricingState by vm.adminPricing.collectAsStateWithLifecycle()
    val adminPlansState by vm.adminPlans.collectAsStateWithLifecycle()
    val adminAuditState by vm.adminAuditLogs.collectAsStateWithLifecycle()
    val adminStatus by vm.adminStatus.collectAsStateWithLifecycle()

    val userProfile = (userProfileState as? UiState.Success)?.data
    val conversations = (conversationsState as? UiState.Success)?.data.orEmpty()
    val documents = (documentsState as? UiState.Success)?.data.orEmpty()
    val codeFiles = (codeFilesState as? UiState.Success)?.data.orEmpty()
    val memories = (memoriesState as? UiState.Success)?.data.orEmpty()
    val researchSessions = (researchState as? UiState.Success)?.data.orEmpty()
    val usageRecords = (usageState as? UiState.Success)?.data.orEmpty()
    val imageHistory = (imageHistoryState as? UiState.Success)?.data.orEmpty()

    NovaAppShell(
        widthSizeClass = widthSizeClass,
        currentDestination = destination,
        userProfile = userProfile,
        userEmail = user.email,
        isAdmin = vm.isAdmin,
        conversations = conversations,
        activeConversationId = activeConversationId,
        documents = documents,
        codeFiles = codeFiles,
        memories = memories,
        researchSessions = researchSessions,
        onNavigate = vm::navigateTo,
        onNewConversation = vm::startNewConversation,
        onSelectConversation = vm::selectConversation,
        onDeleteConversation = vm::deleteConversation,
        onSelectCodeFile = vm::selectCodeFile,
        onSelectResearch = vm::selectResearchSession,
        onSignOut = {
            scope.launch { signOut(context) }
        }
    ) { shellModifier ->
        Box(modifier = shellModifier.fillMaxSize()) {
            Crossfade(targetState = destination, label = "nova_screen_transition") { current ->
                when (current) {
                    NovaDestination.OVERVIEW -> {
                        OverviewScreen(
                            userProfile = userProfile,
                            conversations = conversations,
                            documents = documents,
                            codeFiles = codeFiles,
                            memories = memories,
                            researchSessions = researchSessions,
                            onNavigate = vm::navigateTo,
                            onQuickPrompt = { prompt ->
                                vm.startNewConversation()
                                vm.sendChatMessage(prompt)
                            },
                            onSelectConversation = vm::selectConversation,
                            onExploreInChat = vm::exploreSubjectInChat,
                            onExploreInResearch = vm::exploreSubjectInResearch
                        )
                    }

                    NovaDestination.CHAT -> {
                        when (val msgState = activeMessagesState) {
                            is UiState.Loading -> LoadingCenter()
                            is UiState.Error -> ErrorBanner(msgState.message)
                            is UiState.Success -> ChatScreen(
                                conversations = conversations,
                                activeConversationId = activeConversationId,
                                messages = msgState.data,
                                streamState = chatStreamState,
                                voiceLocale = userPrefs.voiceLocale,
                                includeMemoryInChat = userPrefs.includeMemoryInChat,
                                onNewConversation = vm::startNewConversation,
                                onSelectConversation = vm::selectConversation,
                                onSendMessage = vm::sendChatMessage
                            )
                        }
                    }

                    NovaDestination.WORKBENCH -> {
                        WorkbenchScreen(
                            conversationsCount = conversations.size,
                            documentsCount = documents.size,
                            codeFilesCount = codeFiles.size,
                            researchCount = researchSessions.size,
                            memoriesCount = memories.size,
                            imageHistoryCount = imageHistory.size,
                            onNavigate = vm::navigateTo
                        )
                    }

                    NovaDestination.DOCUMENTS -> {
                        when (val state = documentsState) {
                            is UiState.Loading -> LoadingCenter()
                            is UiState.Error -> ErrorBanner(state.message)
                            is UiState.Success -> DocumentsScreen(
                                documents = state.data,
                                selectedDocIds = selectedDocIds,
                                streamState = docStreamState,
                                statusMessage = docStatus,
                                onUploadDocument = vm::uploadDocument,
                                onToggleSelect = vm::toggleDocSelection,
                                onAskDocument = vm::askDocument,
                                onSummarizeDocument = vm::summarizeDocument,
                                onAskSelectedDocuments = vm::askSelectedDocuments,
                                onDeleteDocument = vm::deleteDocument
                            )
                        }
                    }

                    NovaDestination.CODE_STUDIO -> {
                        CodeStudioScreen(
                            codeFiles = codeFiles,
                            activeFileId = activeCodeFileId,
                            filename = codeFilename,
                            content = codeContent,
                            syntaxResult = syntaxResult,
                            streamState = codeStreamState,
                            statusMessage = codeStatus,
                            onSelectFile = vm::selectCodeFile,
                            onNewFile = vm::createNewCodeFile,
                            onFilenameChange = vm::updateCodeFilename,
                            onContentChange = vm::updateCodeContent,
                            onSaveFile = vm::saveCurrentCodeFile,
                            onSyntaxCheck = vm::runSyntaxCheck,
                            onRunAssist = vm::runCodeAssist,
                            onDeleteFile = vm::deleteCodeFile
                        )
                    }

                    NovaDestination.RESEARCH -> {
                        ResearchScreen(
                            sessions = researchSessions,
                            activeResearchId = activeResearchId,
                            searching = researchSearching,
                            errorMessage = researchError,
                            synthState = researchSynthState,
                            customSearchUrl = userPrefs.customSearchUrl,
                            onRunResearch = vm::runResearch,
                            onSelectSession = vm::selectResearchSession,
                            onSynthesize = vm::synthesizeResearch,
                            onDeleteSession = vm::deleteResearchSession
                        )
                    }

                    NovaDestination.IMAGE_STUDIO -> {
                        ImageStudioScreen(
                            isLoading = imageLoading,
                            bitmap = imageBitmap,
                            modelUsed = imageModelUsed,
                            promptUsed = imagePromptUsed,
                            errorMessage = imageError,
                            history = imageHistory,
                            onGenerateImage = vm::generateImage
                        )
                    }

                    NovaDestination.MEMORY -> {
                        when (val state = memoriesState) {
                            is UiState.Loading -> LoadingCenter()
                            is UiState.Error -> ErrorBanner(state.message)
                            is UiState.Success -> MemoryScreen(
                                memories = state.data,
                                statusMessage = memoryStatus,
                                onSaveMemory = vm::saveMemory,
                                onTogglePin = vm::toggleMemoryPin,
                                onDeleteMemory = vm::deleteMemory
                            )
                        }
                    }

                    NovaDestination.SETTINGS -> {
                        SettingsScreen(
                            userProfile = userProfile,
                            userEmail = user.email,
                            prefs = userPrefs,
                            usageRecords = usageRecords,
                            onSetVoiceLocale = vm::setVoiceLocale,
                            onSetCustomSearchUrl = vm::setCustomSearchUrl,
                            onSetIncludeMemoryInChat = vm::setIncludeMemoryInChat,
                            onSignOut = {
                                scope.launch { signOut(context) }
                            }
                        )
                    }

                    NovaDestination.ADMIN -> {
                        if (vm.isAdmin) {
                            AdminScreen(
                                users = (adminUsersState as? UiState.Success)?.data.orEmpty(),
                                models = (adminModelsState as? UiState.Success)?.data.orEmpty(),
                                pricing = (adminPricingState as? UiState.Success)?.data.orEmpty(),
                                plans = (adminPlansState as? UiState.Success)?.data.orEmpty(),
                                auditLogs = (adminAuditState as? UiState.Success)?.data.orEmpty(),
                                statusMessage = adminStatus,
                                onToggleUserActive = vm::adminToggleUserActive,
                                onAddModel = vm::adminAddModel,
                                onSavePricing = vm::adminSavePricing,
                                onCreatePlan = vm::adminCreatePlan
                            )
                        } else {
                            ErrorBanner("Admin privileges are required.")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingCenter() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = NovaElectricCyan)
    }
}

@Composable
private fun ErrorBanner(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        NovaGlassCard {
            Text(text = message, color = NovaCrimsonError)
        }
    }
}
