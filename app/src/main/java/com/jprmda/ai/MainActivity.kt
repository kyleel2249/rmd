package com.jprmda.ai

import android.content.Context
import android.os.Bundle
import java.util.Calendar
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF101322)
private val Panel = Color(0xFF1B2033)
private val Accent = Color(0xFF8B7CFF)
private val Muted = Color(0xFF9CA3B8)

private val LocalCompact = compositionLocalOf { false }
@Composable
private fun cardPad(normal: Int): androidx.compose.ui.unit.Dp = if (LocalCompact.current) (normal * 0.65f).dp else normal.dp

private const val PREFS = "rmd_prefs"

private fun greeting(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 5..11 -> "Good morning."
    in 12..17 -> "Good afternoon."
    else -> "Good evening."
}

sealed interface BackendState {
    data object NotConfigured : BackendState
    data object Checking : BackendState
    data class Connected(val aiReady: Boolean) : BackendState
    data class Unreachable(val reason: String) : BackendState
}

private val httpClient = okhttp3.OkHttpClient.Builder()
    .callTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
    .build()

private suspend fun checkBackend(): BackendState {
    val base = BuildConfig.RMD_API_BASE.trim().trimEnd('/')
    if (base.isEmpty()) return BackendState.NotConfigured
    return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val req = okhttp3.Request.Builder().url("$base/health").build()
            httpClient.newCall(req).execute().use { r ->
                if (r.isSuccessful) {
                    val ai = try { org.json.JSONObject(r.body?.string().orEmpty()).optBoolean("ai", false) } catch (e: Exception) { false }
                    BackendState.Connected(ai)
                } else BackendState.Unreachable("HTTP ${r.code}")
            }
        } catch (e: Exception) {
            BackendState.Unreachable(e.javaClass.simpleName)
        }
    }
}

data class AgentResult(val output: String?, val error: String?)

private val aiClient = okhttp3.OkHttpClient.Builder()
    .callTimeout(45, java.util.concurrent.TimeUnit.SECONDS)
    .build()

/** Runs an agent through the RMD Worker, which forwards to OpenRouter. The OpenRouter key never lives in the app. */
private suspend fun runAgent(agent: String, task: String): AgentResult {
    val base = BuildConfig.RMD_API_BASE.trim().trimEnd('/')
    if (base.isEmpty()) return AgentResult(null, "Backend not configured. Build with -PrmdApiBase=<worker URL>.")
    return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val payload = org.json.JSONObject().put("agent", agent).put("task", task).toString()
            val builder = okhttp3.Request.Builder().url("$base/v1/agents/run")
                .post(payload.toRequestBody("application/json".toMediaType()))
            if (BuildConfig.RMD_CLIENT_KEY.isNotEmpty()) builder.header("x-rmd-client-key", BuildConfig.RMD_CLIENT_KEY)
            aiClient.newCall(builder.build()).execute().use { r ->
                val body = r.body?.string().orEmpty()
                val json = try { org.json.JSONObject(body) } catch (e: Exception) { org.json.JSONObject() }
                if (r.isSuccessful) AgentResult(json.optString("output").ifBlank { null }, if (json.optString("output").isBlank()) "Empty response" else null)
                else AgentResult(null, json.optString("error", "HTTP ${r.code}"))
            }
        } catch (e: Exception) {
            AgentResult(null, "Network error: ${e.javaClass.simpleName}")
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RmdApp() }
    }
}

data class TabItem(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

@Composable
fun RmdApp() {
    val tabs = listOf(
        TabItem("Home", Icons.Default.Home), TabItem("Agents", Icons.Default.Groups),
        TabItem("Create", Icons.Default.AddCircle), TabItem("Campaigns", Icons.Default.Campaign),
        TabItem("More", Icons.Default.Menu)
    )
    var selected by remember { mutableIntStateOf(0) }
    val prefs = LocalContext.current.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    var campaigns by remember { mutableStateOf(prefs.getString("campaigns", null)?.split('\u001F')?.filter { it.isNotBlank() } ?: listOf("Welcome campaign", "Short-form video series")) }
    var notifications by remember { mutableStateOf(prefs.getBoolean("notifications", true)) }
    var compact by remember { mutableStateOf(prefs.getBoolean("compact", false)) }
    var backend by remember { mutableStateOf<BackendState>(BackendState.Checking) }
    LaunchedEffect(backend) { if (backend == BackendState.Checking) backend = checkBackend() }
    CompositionLocalProvider(LocalCompact provides compact) {
    MaterialTheme(colorScheme = darkColorScheme(primary = Accent, background = Ink, surface = Panel)) {
        Scaffold(
            containerColor = Ink,
            bottomBar = {
                NavigationBar(containerColor = Panel, contentColor = Color.White) {
                    tabs.forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = selected == index, onClick = { selected = index },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Accent, selectedTextColor = Color.White,
                                indicatorColor = Accent.copy(alpha = .18f),
                                unselectedIconColor = Muted, unselectedTextColor = Muted
                            )
                        )
                    }
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                when (selected) {
                    0 -> HomeTab(
                        campaignCount = campaigns.size,
                        onAgents = { selected = 1 }, onCreate = { selected = 2 }, onCampaigns = { selected = 3 },
                        onNotifications = { selected = 4 }
                    )
                    1 -> AgentsTab()
                    2 -> CreateTab(onSave = { name ->
                        campaigns = campaigns + name
                        prefs.edit().putString("campaigns", campaigns.joinToString("\u001F")).apply()
                        selected = 3
                    })
                    3 -> CampaignsTab(campaigns = campaigns, onCreate = { selected = 2 })
                    else -> MoreTab(
                        notifications = notifications, compact = compact, backend = backend,
                        onNotifications = { notifications = it; prefs.edit().putBoolean("notifications", it).apply() },
                        onCompact = { compact = it; prefs.edit().putBoolean("compact", it).apply() },
                        onRetry = { backend = BackendState.Checking }
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun TabHeader(eyebrow: String, title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(eyebrow.uppercase(), color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Text(title, color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = Muted, fontSize = 13.sp)
    }
}

@Composable
private fun HomeTab(campaignCount: Int, onAgents: () -> Unit, onCreate: () -> Unit, onCampaigns: () -> Unit, onNotifications: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 22.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("RMD", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Black)
                    Text("AUTONOMOUS MARKETING", color = Muted, fontSize = 9.sp, letterSpacing = 2.sp)
                }
                IconButton(onClick = onNotifications) { Icon(Icons.Default.NotificationsNone, "Notification settings", tint = Color.White) }
            }
        }
        item { TabHeader("Command center", greeting(), "Your marketing operation at a glance.") }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("RMD INTELLIGENCE", color = Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("A coordinated AI marketing workforce.", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("Research, plan, create and measure campaigns from one mobile workspace.", color = Muted, fontSize = 13.sp)
                    Button(onClick = onAgents, modifier = Modifier.fillMaxWidth()) { Text("Explore the workforce") }
                }
            }
        }
        item { Text("WORKSPACE OVERVIEW", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard("AI AGENTS", "36", "9 departments", Modifier.weight(1f))
                MetricCard("CAMPAIGNS", campaignCount.toString(), "In your workspace", Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard("CONTENT", "0", "Assets created", Modifier.weight(1f))
                MetricCard("AUTOMATIONS", "0", "Active workflows", Modifier.weight(1f))
            }
        }
        item { Text("QUICK ACTIONS", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionRow(Icons.Default.Movie, "Create content", "Prepare a content brief") { onCreate() }
                ActionRow(Icons.Default.Campaign, "Build a campaign", "Organize a new campaign") { onCampaigns() }
                ActionRow(Icons.Default.Groups, "Meet your agents", "Browse all specialist roles") { onAgents() }
            }
        }
    }
}

private data class AgentItem(val name: String, val role: String, val team: String)

private val agentRoster = listOf(
    AgentItem("Atlas", "Audience intelligence", "Research"), AgentItem("Scout", "Competitor research", "Research"),
    AgentItem("Pulse", "Trend discovery", "Research"), AgentItem("Signal", "Customer insights", "Research"),
    AgentItem("Vega", "Go-to-market planning", "Strategy"), AgentItem("Northstar", "Brand positioning", "Strategy"),
    AgentItem("Vector", "Channel strategy", "Strategy"), AgentItem("Sage", "Campaign planning", "Strategy"),
    AgentItem("Nova", "Visual concepts", "Creative"), AgentItem("Pixel", "Design direction", "Creative"),
    AgentItem("Frame", "Video concepts", "Creative"), AgentItem("Muse", "UGC concepts", "Creative"),
    AgentItem("Quill", "Long-form copy", "Copywriting"), AgentItem("Echo", "Social captions", "Copywriting"),
    AgentItem("Hook", "Hooks and headlines", "Copywriting"), AgentItem("Script", "Video scripts", "Copywriting"),
    AgentItem("Orbit", "Publishing plans", "Social"), AgentItem("Relay", "Content calendar", "Social"),
    AgentItem("Trend", "Platform trends", "Social"), AgentItem("Channel", "Channel coordination", "Social"),
    AgentItem("Reply", "Comment response drafts", "Engagement"), AgentItem("Care", "Community support", "Engagement"),
    AgentItem("Voice", "Brand voice consistency", "Engagement"), AgentItem("Watch", "Conversation monitoring", "Engagement"),
    AgentItem("Metric", "Performance reporting", "Analytics"), AgentItem("Trace", "Attribution analysis", "Analytics"),
    AgentItem("Scope", "Audience performance", "Analytics"), AgentItem("Ledger", "KPI tracking", "Analytics"),
    AgentItem("Apex", "Creative testing", "Optimization"), AgentItem("Lift", "Conversion optimization", "Optimization"),
    AgentItem("Tuner", "Budget insights", "Optimization"), AgentItem("Refine", "Iteration recommendations", "Optimization"),
    AgentItem("Pilot", "Workflow coordination", "Operations"), AgentItem("Queue", "Task orchestration", "Operations"),
    AgentItem("Guard", "Quality review", "Operations"), AgentItem("Archive", "Asset records", "Operations")
)

@Composable
private fun AgentsTab() {
    var query by remember { mutableStateOf("") }
    var team by remember { mutableStateOf("All") }
    var picked by remember { mutableStateOf<AgentItem?>(null) }
    picked?.let { AgentRunDialog(it, onClose = { picked = null }) }
    val filtered = agentRoster.filter {
        (team == "All" || it.team == team) &&
            (query.isBlank() || it.name.contains(query, true) || it.role.contains(query, true) || it.team.contains(query, true))
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 24.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item { TabHeader("36 specialist roles", "AI workforce", "Browse the nine specialist departments.") }
        item {
            OutlinedTextField(
                value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search agents and skills", color = Muted) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = Muted) }, singleLine = true
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("All", "Research", "Strategy", "Creative", "Copywriting", "Social", "Engagement", "Analytics", "Optimization", "Operations").chunked(3).forEach { group ->
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        group.forEach { name ->
                            FilterChip(selected = team == name, onClick = { team = name }, label = { Text(name, fontSize = 10.sp) })
                        }
                    }
                }
            }
        }
        item { Text(filtered.size.toString() + " AGENTS", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
        items(filtered) { agent ->
            Card(onClick = { picked = agent }, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(15.dp)) {
                Row(Modifier.fillMaxWidth().padding(cardPad(14)), verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = Accent.copy(alpha = .16f), shape = RoundedCornerShape(12.dp)) {
                        Text(agent.name.take(1), Modifier.padding(horizontal = 15.dp, vertical = 12.dp), color = Accent, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(agent.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text(agent.role, color = Muted, fontSize = 11.sp)
                        Text(agent.team.uppercase(), color = Accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AgentRunDialog(agent: AgentItem, onClose: () -> Unit) {
    var task by remember { mutableStateOf("") }
    var running by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<AgentResult?>(null) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(agent.name + " • " + agent.role) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = task, onValueChange = { task = it.take(2000) }, modifier = Modifier.fillMaxWidth(), label = { Text("Task for " + agent.name) })
                if (running) CircularProgressIndicator()
                result?.let { r ->
                    if (r.error != null) Text(r.error, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    else Text(r.output.orEmpty(), fontSize = 13.sp)
                }
                Text("Runs through OpenRouter via the RMD backend. Output is a draft; nothing is published.", color = Muted, fontSize = 10.sp)
            }
        },
        confirmButton = {
            Button(enabled = task.isNotBlank() && !running, onClick = {
                running = true; result = null
                scope.launch { result = runAgent(agent.name, task.trim()); running = false }
            }) { Text("Run agent") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Close") } }
    )
}

@Composable
private fun CreateTab(onSave: (String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var format by remember { mutableStateOf("Short-form video") }
    var channel by remember { mutableStateOf("Instagram") }
    var objective by remember { mutableStateOf("Brand awareness") }
    var prepared by remember { mutableStateOf(false) }
    var drafting by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf<AgentResult?>(null) }
    val scope = rememberCoroutineScope()
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 24.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { TabHeader("Content studio", "Create", "Build a structured brief for your next asset.") }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("WHAT ARE YOU PROMOTING?", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = title, onValueChange = { title = it; prepared = false }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Product, service or idea") }, singleLine = true)
                    Text("FORMAT", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    listOf("Short-form video", "Social post", "Ad creative").forEach {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = format == it, onClick = { format = it; prepared = false })
                            Text(it, color = Color.White, fontSize = 13.sp)
                        }
                    }
                    Text("CHANNEL", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    listOf("Instagram", "TikTok", "YouTube", "Facebook").forEach {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = channel == it, onClick = { channel = it; prepared = false })
                            Text(it, color = Color.White, fontSize = 13.sp)
                        }
                    }
                    Text("OBJECTIVE", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    listOf("Brand awareness", "Generate leads", "Drive sales").forEach {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = objective == it, onClick = { objective = it; prepared = false })
                            Text(it, color = Color.White, fontSize = 13.sp)
                        }
                    }
                    Button(onClick = { prepared = title.isNotBlank(); draft = null }, enabled = title.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Description, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Prepare brief")
                    }
                }
            }
        }
        if (prepared) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("BRIEF PREVIEW", color = Accent, fontWeight = FontWeight.Bold)
                        Text(title, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Text(format + " • " + channel + " • " + objective, color = Muted, fontSize = 12.sp)
                        Text("This is a local brief preview. AI generation and publishing are not connected yet.", color = Muted, fontSize = 11.sp)
                        Button(enabled = !drafting, modifier = Modifier.fillMaxWidth(), onClick = {
                            drafting = true; draft = null
                            scope.launch {
                                draft = runAgent("Quill", "Write a " + format + " draft for " + channel + ". Objective: " + objective + ". Promoting: " + title + ".")
                                drafting = false
                            }
                        }) { Text(if (drafting) "Drafting…" else "Draft copy with AI agent") }
                        draft?.let { d ->
                            if (d.error != null) Text(d.error, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                            else Text(d.output.orEmpty(), color = Color.White, fontSize = 13.sp)
                        }
                        OutlinedButton(onClick = { onSave(title) }, modifier = Modifier.fillMaxWidth()) { Text("Add to campaigns") }
                    }
                }
            }
        }
    }
}

@Composable
private fun CampaignsTab(campaigns: List<String>, onCreate: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 24.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    TabHeader("Plan and organize", "Campaigns", "Track campaign briefs and their current stage.")
                }
                IconButton(onClick = onCreate) { Icon(Icons.Default.Add, "New campaign", tint = Accent) }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(17.dp)) {
                    Text("CAMPAIGN BRIEFS", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(campaigns.size.toString(), color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                    Text("Saved in this app session", color = Muted, fontSize = 11.sp)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = onCreate, modifier = Modifier.fillMaxWidth()) { Text("Create campaign brief") }
                }
            }
        }
        item { Text("YOUR CAMPAIGNS", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
        if (campaigns.isEmpty()) {
            item { Text("No campaigns yet. Create a brief to get started.", color = Muted) }
        } else {
            items(campaigns.reversed()) { campaign ->
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(cardPad(15)), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(campaign, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Text("DRAFT • Not published", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text("Campaign execution and channel publishing are not connected.", color = Muted, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun MoreTab(
    notifications: Boolean, compact: Boolean, backend: BackendState,
    onNotifications: (Boolean) -> Unit, onCompact: (Boolean) -> Unit, onRetry: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 24.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        item { TabHeader("Workspace controls", "More", "Preferences, app information and connected services.") }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("RMD WORKSPACE", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("RMD Mobile", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text("Version ${BuildConfig.VERSION_NAME} • Native Android", color = Muted, fontSize = 12.sp)
                    Text("Firebase project: jp-rmda", color = Muted, fontSize = 11.sp)
                }
            }
        }
        item { Text("PREFERENCES", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Notifications", color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text("Preference saved on this device. Push delivery is not connected yet.", color = Muted, fontSize = 10.sp)
                        }
                        Switch(checked = notifications, onCheckedChange = onNotifications)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Compact cards", color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text("Denser workspace layout", color = Muted, fontSize = 10.sp)
                        }
                        Switch(checked = compact, onCheckedChange = onCompact)
                    }
                }
            }
        }
        item { Text("SERVICE STATUS", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                when (backend) {
                    BackendState.NotConfigured -> ServiceStatus("Cloud backend", "Not configured", "Set rmdApiBase at build time to enable the connection check")
                    BackendState.Checking -> ServiceStatus("Cloud backend", "Checking…", BuildConfig.RMD_API_BASE)
                    is BackendState.Connected -> ServiceStatus("Cloud backend", "Connected", BuildConfig.RMD_API_BASE)
                    is BackendState.Unreachable -> {
                        ServiceStatus("Cloud backend", "Unreachable", backend.reason + " • " + BuildConfig.RMD_API_BASE)
                        OutlinedButton(onClick = onRetry, modifier = Modifier.fillMaxWidth()) { Text("Retry connection check") }
                    }
                }
                if (backend is BackendState.Connected && backend.aiReady) ServiceStatus("AI providers", "OpenRouter connected", "Agents run through the RMD backend")
                else ServiceStatus("AI providers", "Not configured", "Set the OPENROUTER_API_KEY secret on the Worker")
                ServiceStatus("Social integrations", "Not connected", "Platform integrations require backend setup")
                ServiceStatus("Workspace data", "Restricted", "Server-side data API is not configured")
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("ABOUT RMD", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("Agent execution, AI content generation, social publishing and live analytics are not yet connected. This screen reports those limitations rather than presenting them as active services.", color = Muted, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun ServiceStatus(title: String, status: String, detail: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.fillMaxWidth().padding(cardPad(14)), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text(status, color = Muted, fontSize = 10.sp)
            }
            Text(detail, color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
fun MetricCard(title: String, value: String, detail: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(cardPad(15)), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text(value, color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Text(detail, color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
fun ActionRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Card(onClick = onClick, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.fillMaxWidth().padding(cardPad(15)), verticalAlignment = Alignment.CenterVertically) {
            Surface(color = Accent.copy(alpha = .16f), shape = RoundedCornerShape(12.dp)) {
                Icon(icon, null, tint = Accent, modifier = Modifier.padding(11.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(subtitle, color = Muted, fontSize = 11.sp)
            }
            Icon(Icons.Default.ChevronRight, null, tint = Muted)
        }
    }
}
