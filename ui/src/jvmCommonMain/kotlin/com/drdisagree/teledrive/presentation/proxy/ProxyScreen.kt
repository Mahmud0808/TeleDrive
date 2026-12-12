package com.drdisagree.teledrive.presentation.proxy

import com.drdisagree.teledrive.presentation.components.glass.GlassSnackbarHost
import com.drdisagree.teledrive.presentation.components.glass.GlassDropdownMenu
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drdisagree.teledrive.core.telegram.ProxyLink
import com.drdisagree.teledrive.core.telegram.TelegramProxyType
import com.drdisagree.teledrive.domain.model.ProxyServer
import com.drdisagree.teledrive.presentation.common.CollectSnackbarMessages
import com.drdisagree.teledrive.presentation.common.add
import com.drdisagree.teledrive.presentation.common.imeTargetBottomInset
import com.drdisagree.teledrive.presentation.components.CollectionShortcuts
import com.drdisagree.teledrive.presentation.components.ConfirmDialog
import com.drdisagree.teledrive.presentation.components.EmptyState
import com.drdisagree.teledrive.presentation.components.FocusRingHost
import com.drdisagree.teledrive.presentation.components.VerticalScrollbar
import com.drdisagree.teledrive.presentation.components.dpadExit
import com.drdisagree.teledrive.presentation.components.glass.GlassModalBottomSheet
import com.drdisagree.teledrive.presentation.components.glass.GlassScaffold
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarItem
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarTitle
import com.drdisagree.teledrive.presentation.components.keyboardCollection
import com.drdisagree.teledrive.presentation.components.keyboardCollectionItem
import com.drdisagree.teledrive.presentation.components.liftedTopAppBarColors
import com.drdisagree.teledrive.presentation.components.rememberKeyboardCollection
import com.drdisagree.teledrive.presentation.components.rememberToolbarLift
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_actions
import com.drdisagree.teledrive.resources.common_back
import com.drdisagree.teledrive.resources.common_cancel
import com.drdisagree.teledrive.resources.common_save
import com.drdisagree.teledrive.resources.proxy_add
import com.drdisagree.teledrive.resources.proxy_delete_action
import com.drdisagree.teledrive.resources.proxy_delete_message
import com.drdisagree.teledrive.resources.proxy_delete_title
import com.drdisagree.teledrive.resources.proxy_edit
import com.drdisagree.teledrive.resources.proxy_endpoint
import com.drdisagree.teledrive.resources.proxy_host
import com.drdisagree.teledrive.resources.proxy_import
import com.drdisagree.teledrive.resources.proxy_link
import com.drdisagree.teledrive.resources.proxy_name_optional
import com.drdisagree.teledrive.resources.proxy_none_saved
import com.drdisagree.teledrive.resources.proxy_none_saved_summary
import com.drdisagree.teledrive.resources.proxy_password_optional
import com.drdisagree.teledrive.resources.proxy_paste_link
import com.drdisagree.teledrive.resources.proxy_paste_link_summary
import com.drdisagree.teledrive.resources.proxy_port
import com.drdisagree.teledrive.resources.proxy_reachable
import com.drdisagree.teledrive.resources.proxy_route_needs_one
import com.drdisagree.teledrive.resources.proxy_route_off_summary
import com.drdisagree.teledrive.resources.proxy_route_on_summary
import com.drdisagree.teledrive.resources.proxy_route_through
import com.drdisagree.teledrive.resources.proxy_saved
import com.drdisagree.teledrive.resources.proxy_secret
import com.drdisagree.teledrive.resources.proxy_server_reachable
import com.drdisagree.teledrive.resources.proxy_test
import com.drdisagree.teledrive.resources.proxy_testing
import com.drdisagree.teledrive.resources.proxy_title
import com.drdisagree.teledrive.resources.proxy_type_http
import com.drdisagree.teledrive.resources.proxy_type_mtproto
import com.drdisagree.teledrive.resources.proxy_type_socks5
import com.drdisagree.teledrive.resources.proxy_unreachable
import com.drdisagree.teledrive.resources.proxy_username_optional
import java.util.UUID
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProxyScreen(
    onBack: () -> Unit,
    viewModel: ProxyViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var editing by remember { mutableStateOf<ProxyServer?>(null) }
    var editorOpen by remember { mutableStateOf(false) }
    var importOpen by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<ProxyServer?>(null) }

    CollectSnackbarMessages(viewModel.messages, snackbarHostState)

    val listState = rememberLazyListState()
    val lifted by rememberToolbarLift(listState)

    GlassScaffold(
        snackbarHost = { GlassSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = liftedTopAppBarColors(lifted),
                title = {
                    GlassToolbarTitle { Text(stringResource(Res.string.proxy_title)) }
                },
                navigationIcon = {
                    GlassToolbarItem {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(Res.string.common_back)
                            )
                        }
                    }
                },
                actions = {
                    GlassToolbarItem {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { importOpen = true }) {
                                Icon(
                                    Icons.Filled.ContentPaste,
                                    contentDescription = stringResource(Res.string.proxy_paste_link)
                                )
                            }
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editing = null
                    editorOpen = true
                }
            ) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(Res.string.proxy_add))
            }
        }
    ) { padding ->
        val proxyStart = 2
        val keyboard = rememberKeyboardCollection(listState) { it >= proxyStart }
        val shortcuts = CollectionShortcuts(
            onDelete = { index -> state.proxies.getOrNull(index - proxyStart)?.let { pendingDelete = it } },
            onBack = onBack
        )
        Box {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .keyboardCollection(keyboard, state.proxies.size, shortcuts),
                contentPadding = padding.add(top = 8.dp, bottom = 96.dp)
            ) {
                item(key = ROUTING_CARD_KEY) {
                    RoutingCard(
                        enabled = state.enabled,
                        hasProxies = state.proxies.isNotEmpty(),
                        onChange = viewModel::setEnabled,
                        modifier = Modifier.animateItem()
                    )
                }
                if (state.loading) {
                    return@LazyColumn
                }
                if (state.proxies.isEmpty()) {
                    item(key = EMPTY_STATE_KEY) {
                        EmptyState(
                            icon = Icons.Outlined.VpnKey,
                            title = stringResource(Res.string.proxy_none_saved),
                            description = stringResource(Res.string.proxy_none_saved_summary),
                            modifier = Modifier
                                .animateItem()
                                .padding(top = 24.dp)
                        )
                    }
                } else {
                    item(key = LIST_HEADER_KEY) {
                        Text(
                            text = stringResource(Res.string.proxy_saved),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .animateItem()
                                .padding(start = 24.dp, top = 24.dp, bottom = 8.dp)
                                .semantics { heading() }
                        )
                    }
                    itemsIndexed(state.proxies, key = { _, it -> it.id }) { index, proxy ->
                        ProxyCard(
                            proxy = proxy,
                            routing = state.enabled,
                            reachability = state.reachability[proxy.id],
                            actionsFocusable = keyboard.current == proxyStart + index,
                            modifier = Modifier
                                .keyboardCollectionItem(keyboard, proxyStart + index, index)
                                .animateItem(),
                            onSelect = { viewModel.select(proxy.id) },
                            onTest = { viewModel.test(proxy) },
                            onEdit = {
                                editing = proxy
                                editorOpen = true
                            },
                            onDelete = { pendingDelete = proxy }
                        )
                    }
                }
            }
            VerticalScrollbar(listState, PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding()))
        }
    }

    if (editorOpen) {
        ProxyEditorSheet(
            original = editing,
            onSave = {
                editorOpen = false
                viewModel.save(it)
            },
            onDismiss = { editorOpen = false }
        )
    }

    if (importOpen) {
        ImportLinkSheet(
            onImport = {
                importOpen = false
                viewModel.importLink(it)
            },
            onDismiss = { importOpen = false }
        )
    }

    pendingDelete?.let { proxy ->
        ConfirmDialog(
            title = stringResource(Res.string.proxy_delete_title),
            message = stringResource(Res.string.proxy_delete_message, proxy.label),
            confirmLabel = stringResource(Res.string.proxy_delete_action),
            destructive = true,
            onConfirm = {
                pendingDelete = null
                viewModel.delete(proxy.id)
            },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
private fun RoutingCard(
    enabled: Boolean,
    hasProxies: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val container by animateColorAsState(
        targetValue = if (enabled) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = ColorSpec,
        label = COLOR_LABEL
    )
    val onContainer by animateColorAsState(
        targetValue = if (enabled) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = ColorSpec,
        label = COLOR_LABEL
    )
    val onContainerVariant by animateColorAsState(
        targetValue = if (enabled) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = ColorSpec,
        label = COLOR_LABEL
    )
    val shape = MaterialTheme.shapes.extraLarge
    Surface(
        shape = shape,
        color = container,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(shape)
            .toggleable(value = enabled, role = Role.Switch, onValueChange = onChange)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.proxy_route_through),
                    style = MaterialTheme.typography.titleMedium,
                    color = onContainer
                )
                Spacer(Modifier.height(4.dp))
                val summary = when {
                    !hasProxies -> Res.string.proxy_route_needs_one
                    enabled -> Res.string.proxy_route_on_summary
                    else -> Res.string.proxy_route_off_summary
                }
                AnimatedContent(targetState = summary, label = SUMMARY_LABEL) { line ->
                    Text(
                        text = stringResource(line),
                        style = MaterialTheme.typography.bodyMedium,
                        color = onContainerVariant
                    )
                }
            }
            Spacer(Modifier.width(16.dp))
            Switch(checked = enabled, onCheckedChange = null)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ProxyCard(
    proxy: ProxyServer,
    routing: Boolean,
    reachability: ProxyReachability?,
    actionsFocusable: Boolean,
    modifier: Modifier = Modifier,
    onSelect: () -> Unit,
    onTest: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val inUse = proxy.isActive && routing

    val container by animateColorAsState(
        targetValue = if (inUse) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = ColorSpec,
        label = COLOR_LABEL
    )
    val shape = MaterialTheme.shapes.extraLarge
    Surface(
        shape = shape,
        color = container,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(shape)
            .selectable(selected = proxy.isActive, role = Role.RadioButton, onClick = onSelect)
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 12.dp, end = 4.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(selected = proxy.isActive, onClick = null)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = proxy.label.ifBlank { proxy.host },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(
                        Res.string.proxy_endpoint,
                        typeLabel(proxy.type),
                        proxy.host,
                        proxy.port
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                AnimatedContent(
                    targetState = reachability,
                    label = REACHABILITY_LABEL
                ) { state ->
                    if (state == null) Box(Modifier.fillMaxWidth()) else ReachabilityLine(state)
                }
            }
            Spacer(Modifier.width(8.dp))
            Box {
                IconButton(
                    onClick = { menuOpen = true },
                    modifier = Modifier.focusProperties { canFocus = actionsFocusable }
                ) {
                    Icon(
                        Icons.Filled.MoreVert,
                        contentDescription = stringResource(Res.string.common_actions)
                    )
                }
                GlassDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    FocusRingHost {
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.proxy_test)) },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.NetworkCheck,
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                menuOpen = false
                                onTest()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.proxy_edit)) },
                            leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.proxy_delete_action)) },
                            leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ReachabilityLine(reachability: ProxyReachability) {
    val tint: Color = when (reachability) {
        ProxyReachability.TESTING -> MaterialTheme.colorScheme.onSurfaceVariant
        ProxyReachability.ANSWERED -> MaterialTheme.colorScheme.primary
        ProxyReachability.REACHABLE -> MaterialTheme.colorScheme.tertiary
        ProxyReachability.UNREACHABLE -> MaterialTheme.colorScheme.error
    }
    Row(
        modifier = Modifier.padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when (reachability) {
            ProxyReachability.TESTING -> LoadingIndicator(modifier = Modifier.size(16.dp))
            ProxyReachability.ANSWERED -> Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )

            ProxyReachability.REACHABLE -> Icon(
                imageVector = Icons.Filled.Bolt,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )

            ProxyReachability.UNREACHABLE -> Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = stringResource(
                when (reachability) {
                    ProxyReachability.TESTING -> Res.string.proxy_testing
                    ProxyReachability.ANSWERED -> Res.string.proxy_reachable
                    ProxyReachability.REACHABLE -> Res.string.proxy_server_reachable
                    ProxyReachability.UNREACHABLE -> Res.string.proxy_unreachable
                }
            ),
            style = MaterialTheme.typography.labelMedium,
            color = tint
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ProxyEditorSheet(
    original: ProxyServer?,
    onSave: (ProxyServer) -> Unit,
    onDismiss: () -> Unit
) {
    var type by remember { mutableStateOf(original?.type ?: TelegramProxyType.SOCKS5) }
    var label by remember { mutableStateOf(original?.label.orEmpty()) }
    var host by remember { mutableStateOf(original?.host.orEmpty()) }
    var port by remember { mutableStateOf(original?.port?.toString().orEmpty()) }
    var username by remember { mutableStateOf(original?.username.orEmpty()) }
    var password by remember { mutableStateOf(original?.password.orEmpty()) }
    var secret by remember { mutableStateOf(original?.secret.orEmpty()) }

    val portNumber = port.toIntOrNull()
    val valid = host.isNotBlank() &&
            portNumber != null &&
            portNumber in ProxyLink.MIN_PORT..ProxyLink.MAX_PORT &&
            (type != TelegramProxyType.MTPROTO || secret.isNotBlank())

    GlassModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = formSheetState(),
        contentWindowInsets = { SheetTopInset }
    ) {
        FocusRingHost {
            Box {
                val addScroll = rememberScrollState()
                Column(
                    modifier = Modifier
                        .verticalScroll(addScroll)
                        .padding(horizontal = 24.dp)
                        .padding(bottom = sheetBottomPadding() + 24.dp)
                ) {
                    Text(
                        text = stringResource(
                            if (original == null) Res.string.proxy_add else Res.string.proxy_edit
                        ),
                        style = MaterialTheme.typography.headlineSmallEmphasized
                    )
                    Spacer(Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(
                            ButtonGroupDefaults.ConnectedSpaceBetween
                        )
                    ) {
                        val types = TelegramProxyType.entries
                        types.forEachIndexed { index, option ->
                            ToggleButton(
                                checked = type == option,
                                onCheckedChange = { type = option },
                                shapes = when (index) {
                                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    types.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                },
                                colors = ToggleButtonDefaults.toggleButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                ),
                                contentPadding = ButtonDefaults.ContentPadding,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(typeLabel(option), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text(stringResource(Res.string.proxy_name_optional)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().dpadExit()
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = host,
                            onValueChange = { host = it.trim() },
                            label = { Text(stringResource(Res.string.proxy_host)) },
                            singleLine = true,
                            modifier = Modifier.weight(2f).dpadExit()
                        )
                        Spacer(Modifier.width(12.dp))
                        OutlinedTextField(
                            value = port,
                            onValueChange = { value -> port = value.filter { it.isDigit() } },
                            label = { Text(stringResource(Res.string.proxy_port)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f).dpadExit()
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    AnimatedContent(
                        targetState = type == TelegramProxyType.MTPROTO,
                        label = CREDENTIALS_LABEL
                    ) { mtproto ->
                        Column {
                            if (mtproto) {
                                OutlinedTextField(
                                    value = secret,
                                    onValueChange = { secret = it.trim() },
                                    label = { Text(stringResource(Res.string.proxy_secret)) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().dpadExit()
                                )
                            } else {
                                OutlinedTextField(
                                    value = username,
                                    onValueChange = { username = it },
                                    label = { Text(stringResource(Res.string.proxy_username_optional)) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().dpadExit()
                                )
                                Spacer(Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = password,
                                    onValueChange = { password = it },
                                    label = { Text(stringResource(Res.string.proxy_password_optional)) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().dpadExit()
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.weight(1f)
                        ) { Text(stringResource(Res.string.common_cancel)) }
                        Button(
                            onClick = {
                                onSave(
                                    ProxyServer(
                                        id = original?.id ?: UUID.randomUUID().toString(),
                                        label = label.trim().ifBlank { host.trim() },
                                        type = type,
                                        host = host.trim(),
                                        port = portNumber ?: return@Button,
                                        username = username.takeIf {
                                            type != TelegramProxyType.MTPROTO && it.isNotBlank()
                                        },
                                        password = password.takeIf {
                                            type != TelegramProxyType.MTPROTO && it.isNotBlank()
                                        },
                                        secret = secret.takeIf {
                                            type == TelegramProxyType.MTPROTO && it.isNotBlank()
                                        },
                                        isActive = original?.isActive == true
                                    )
                                )
                            },
                            shapes = ButtonDefaults.shapes(),
                            enabled = valid,
                            modifier = Modifier.weight(1f)
                        ) { Text(stringResource(Res.string.common_save)) }
                    }
                }
                VerticalScrollbar(addScroll)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ImportLinkSheet(onImport: (String) -> Unit, onDismiss: () -> Unit) {
    var link by remember { mutableStateOf("") }

    GlassModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = formSheetState(),
        contentWindowInsets = { SheetTopInset }
    ) {
        FocusRingHost {
            Box {
                val editScroll = rememberScrollState()
                Column(
                    modifier = Modifier
                        .verticalScroll(editScroll)
                        .padding(horizontal = 24.dp)
                        .padding(bottom = sheetBottomPadding() + 24.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.proxy_paste_link),
                        style = MaterialTheme.typography.headlineSmallEmphasized
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(Res.string.proxy_paste_link_summary),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(20.dp))
                    OutlinedTextField(
                        value = link,
                        onValueChange = { link = it },
                        label = { Text(stringResource(Res.string.proxy_link)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().dpadExit()
                    )
                    Spacer(Modifier.height(24.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.weight(1f)
                        ) { Text(stringResource(Res.string.common_cancel)) }
                        Button(
                            onClick = { onImport(link) },
                            shapes = ButtonDefaults.shapes(),
                            enabled = link.isNotBlank(),
                            modifier = Modifier.weight(1f)
                        ) { Text(stringResource(Res.string.proxy_import)) }
                    }
                }
                VerticalScrollbar(editScroll)
            }
        }
    }
}

private const val ROUTING_CARD_KEY = "routing"
private const val EMPTY_STATE_KEY = "empty"
private const val LIST_HEADER_KEY = "header"
private const val COLOR_LABEL = "container"
private const val SUMMARY_LABEL = "summary"
private const val CREDENTIALS_LABEL = "credentials"

private const val INSET_LABEL = "keyboard"
private const val REACHABILITY_LABEL = "reachability"

private val ColorSpec = tween<Color>(durationMillis = 250, easing = FastOutSlowInEasing)
private val InsetSpec = tween<Dp>(durationMillis = 250, easing = FastOutSlowInEasing)

/**
 * The bottom inset comes from [sheetBottomPadding], so the keyboard cannot resize the sheet in one
 * frame.
 */
private val SheetTopInset: WindowInsets
    @Composable get() = WindowInsets.safeDrawing.only(WindowInsetsSides.Top)

@Composable
private fun sheetBottomPadding(): Dp {
    val density = LocalDensity.current
    val keyboard = imeTargetBottomInset()
    val navigation = WindowInsets.navigationBars.getBottom(density)
    val target = with(density) { maxOf(keyboard, navigation).toDp() }
    val padding by animateDpAsState(
        targetValue = target,
        animationSpec = InsetSpec,
        label = INSET_LABEL
    )
    return padding
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun formSheetState(): SheetState = rememberBottomSheetState(
    initialValue = SheetValue.Hidden,
    enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
)

@Composable
private fun typeLabel(type: TelegramProxyType): String = stringResource(
    when (type) {
        TelegramProxyType.SOCKS5 -> Res.string.proxy_type_socks5
        TelegramProxyType.MTPROTO -> Res.string.proxy_type_mtproto
        TelegramProxyType.HTTP -> Res.string.proxy_type_http
    }
)
