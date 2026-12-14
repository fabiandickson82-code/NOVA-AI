package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.CodeFile
import com.example.core.Conversation
import com.example.core.MemoryItem
import com.example.core.NovaDestination
import com.example.core.ResearchSession
import com.example.core.UserProfile
import com.example.core.WorkspaceDocument
import com.example.ui.theme.NovaAuroraMint
import com.example.ui.theme.NovaCosmicViolet
import com.example.ui.theme.NovaDeepSpaceNavy
import com.example.ui.theme.NovaElectricCyan
import com.example.ui.theme.NovaElevatedNavy
import com.example.ui.theme.NovaMutedText
import com.example.ui.theme.NovaNebulaNavy
import com.example.ui.theme.NovaOutlineGlow
import com.example.ui.theme.NovaOutlineSubtle
import com.example.ui.theme.NovaStellarWhite
import com.example.ui.theme.NovaSurfaceSubtle
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NovaAppShell(
    widthSizeClass: WindowWidthSizeClass,
    currentDestination: NovaDestination,
    userProfile: UserProfile?,
    userEmail: String?,
    isAdmin: Boolean,
    conversations: List<Conversation>,
    activeConversationId: String?,
    documents: List<WorkspaceDocument>,
    codeFiles: List<CodeFile>,
    memories: List<MemoryItem>,
    researchSessions: List<ResearchSession>,
    onNavigate: (NovaDestination) -> Unit,
    onNewConversation: () -> Unit,
    onSelectConversation: (String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onSelectCodeFile: (CodeFile) -> Unit,
    onSelectResearch: (String) -> Unit,
    onSignOut: () -> Unit,
    content: @Composable (Modifier) -> Unit
) {
    val isExpanded = widthSizeClass == WindowWidthSizeClass.Expanded
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showGlobalSearch by remember { mutableStateOf(false) }

    BackHandler(enabled = currentDestination != NovaDestination.OVERVIEW) {
        onNavigate(NovaDestination.OVERVIEW)
    }

    if (showGlobalSearch) {
        GlobalSearchDialog(
            conversations = conversations,
            documents = documents,
            codeFiles = codeFiles,
            memories = memories,
            researchSessions = researchSessions,
            isAdmin = isAdmin,
            onDismiss = { showGlobalSearch = false },
            onNavigate = onNavigate,
            onSelectConversation = onSelectConversation,
            onSelectCodeFile = onSelectCodeFile,
            onSelectResearch = onSelectResearch
        )
    }

    val drawerContent: @Composable () -> Unit = {
        NovaDrawerBody(
            currentDestination = currentDestination,
            userProfile = userProfile,
            userEmail = userEmail,
            isAdmin = isAdmin,
            conversations = conversations,
            activeConversationId = activeConversationId,
            onNavigate = { dest ->
                onNavigate(dest)
                if (!isExpanded) scope.launch { drawerState.close() }
            },
            onNewConversation = {
                onNewConversation()
                if (!isExpanded) scope.launch { drawerState.close() }
            },
            onSelectConversation = { id ->
                onSelectConversation(id)
                if (!isExpanded) scope.launch { drawerState.close() }
            },
            onDeleteConversation = onDeleteConversation,
            onSignOut = onSignOut
        )
    }

    val shellScaffold: @Composable () -> Unit = {
        CosmicAuroraBackground {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = NovaDeepSpaceNavy.copy(alpha = 0.85f),
                            titleContentColor = NovaStellarWhite
                        ),
                        navigationIcon = {
                            if (!isExpanded) {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("drawer_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Menu,
                                        contentDescription = "Open navigation menu",
                                        tint = NovaStellarWhite
                                    )
                                }
                            }
                        },
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Workspace",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NovaMutedText
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = NovaMutedText,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = currentDestination.breadcrumb,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = NovaStellarWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { showGlobalSearch = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("topbar_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Search workspace",
                                    tint = NovaElectricCyan
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = NovaAuroraMint.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, NovaAuroraMint.copy(alpha = 0.4f)),
                                modifier = Modifier.padding(end = 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(NovaAuroraMint)
                                    )
                                    Text(
                                        text = "Online",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NovaAuroraMint
                                    )
                                }
                            }
                        }
                    )
                }
            ) { innerPadding ->
                content(Modifier.padding(innerPadding))
            }
        }
    }

    if (isExpanded) {
        PermanentNavigationDrawer(
            drawerContent = {
                PermanentDrawerSheet(
                    modifier = Modifier.width(292.dp),
                    drawerContainerColor = NovaSurfaceSubtle,
                    drawerContentColor = NovaStellarWhite
                ) {
                    drawerContent()
                }
            },
            content = shellScaffold
        )
    } else {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet(
                    modifier = Modifier.width(304.dp),
                    drawerContainerColor = NovaSurfaceSubtle,
                    drawerContentColor = NovaStellarWhite
                ) {
                    drawerContent()
                }
            },
            content = shellScaffold
        )
    }
}

@Composable
private fun NovaDrawerBody(
    currentDestination: NovaDestination,
    userProfile: UserProfile?,
    userEmail: String?,
    isAdmin: Boolean,
    conversations: List<Conversation>,
    activeConversationId: String?,
    onNavigate: (NovaDestination) -> Unit,
    onNewConversation: () -> Unit,
    onSelectConversation: (String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val mainTools = listOf(
        NovaDestination.OVERVIEW to Icons.Rounded.Home,
        NovaDestination.CHAT to Icons.Rounded.AutoAwesome,
        NovaDestination.WORKBENCH to Icons.Rounded.GridView,
        NovaDestination.DOCUMENTS to Icons.Rounded.Description,
        NovaDestination.CODE_STUDIO to Icons.Rounded.Code,
        NovaDestination.RESEARCH to Icons.Rounded.TravelExplore,
        NovaDestination.IMAGE_STUDIO to Icons.Rounded.Image
    )

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .padding(horizontal = 14.dp, vertical = 16.dp)
    ) {
        // Brand Logo
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.linearGradient(listOf(NovaElectricCyan, NovaCosmicViolet))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "NOVA AI icon",
                    tint = NovaDeepSpaceNavy,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = "NOVA",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = NovaStellarWhite
            )
            Text(
                text = "AI",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = NovaElectricCyan
            )
        }

        Spacer(Modifier.height(14.dp))

        // Workspace badge
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = NovaNebulaNavy,
            border = BorderStroke(1.dp, NovaOutlineSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val initial = (userProfile?.displayName?.firstOrNull() ?: 'N').uppercaseChar()
                if (!userProfile?.photoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = userProfile?.photoUrl,
                        contentDescription = "User avatar",
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(NovaElectricCyan.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initial.toString(),
                            style = MaterialTheme.typography.titleSmall,
                            color = NovaElectricCyan
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = userProfile?.displayName ?: "Personal workspace",
                        style = MaterialTheme.typography.titleSmall,
                        color = NovaStellarWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = userProfile?.planName ?: "Free plan",
                        style = MaterialTheme.typography.labelSmall,
                        color = NovaAuroraMint
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            item {
                DrawerSectionLabel("WORKSPACE")
            }

            items(mainTools) { (dest, icon) ->
                DrawerNavItem(
                    label = dest.label,
                    icon = icon,
                    selected = currentDestination == dest,
                    testTag = "nav_${dest.name.lowercase()}",
                    onClick = { onNavigate(dest) }
                )
            }

            if (isAdmin) {
                item {
                    DrawerNavItem(
                        label = NovaDestination.ADMIN.label,
                        icon = Icons.Rounded.AdminPanelSettings,
                        selected = currentDestination == NovaDestination.ADMIN,
                        testTag = "nav_admin",
                        onClick = { onNavigate(NovaDestination.ADMIN) }
                    )
                }
            }

            item {
                Spacer(Modifier.height(8.dp))
                DrawerSectionLabel("CHAT HISTORY")
                OutlinedButton(
                    onClick = onNewConversation,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("drawer_new_chat_button"),
                    border = BorderStroke(1.dp, NovaOutlineGlow),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = NovaElectricCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("New conversation", color = NovaStellarWhite)
                }
                Spacer(Modifier.height(6.dp))
            }

            if (conversations.isEmpty()) {
                item {
                    Text(
                        text = "No saved conversations yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NovaMutedText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            } else {
                items(conversations.take(15), key = { it.id }) { conv ->
                    val isSelected = currentDestination == NovaDestination.CHAT && activeConversationId == conv.id
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = if (isSelected) NovaElevatedNavy else Color.Transparent,
                        border = if (isSelected) BorderStroke(1.dp, NovaOutlineGlow) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .clickable { onSelectConversation(conv.id) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = conv.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isSelected) NovaElectricCyan else NovaStellarWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onDeleteConversation(conv.id) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete conversation ${conv.title}",
                                    tint = NovaMutedText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(8.dp))
                DrawerSectionLabel("YOUR SPACE")
                DrawerNavItem(
                    label = NovaDestination.MEMORY.label,
                    icon = Icons.Rounded.Psychology,
                    selected = currentDestination == NovaDestination.MEMORY,
                    testTag = "nav_memory",
                    onClick = { onNavigate(NovaDestination.MEMORY) }
                )
                DrawerNavItem(
                    label = NovaDestination.SETTINGS.label,
                    icon = Icons.Rounded.Settings,
                    selected = currentDestination == NovaDestination.SETTINGS,
                    testTag = "nav_settings",
                    onClick = { onNavigate(NovaDestination.SETTINGS) }
                )
            }
        }

        HorizontalDivider(color = NovaOutlineSubtle, modifier = Modifier.padding(vertical = 8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = userEmail ?: "Google Account",
                    style = MaterialTheme.typography.bodySmall,
                    color = NovaMutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onSignOut,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("drawer_sign_out_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = "Sign out",
                    tint = NovaElectricCyan
                )
            }
        }
    }
}

@Composable
private fun DrawerSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = NovaMutedText,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
    )
}

@Composable
private fun DrawerNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val bg = if (selected) NovaElevatedNavy else Color.Transparent
    val tint = if (selected) NovaElectricCyan else NovaMutedText
    val textColor = if (selected) NovaStellarWhite else NovaMutedText

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag(testTag),
        color = bg,
        shape = MaterialTheme.shapes.medium,
        border = if (selected) BorderStroke(1.dp, NovaOutlineGlow) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = textColor,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            )
        }
    }
}
