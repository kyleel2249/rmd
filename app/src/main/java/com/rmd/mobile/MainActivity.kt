package com.rmd.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
    MaterialTheme(colorScheme = darkColorScheme(primary = Accent, background = Ink, surface = Panel)) {
        Scaffold(
            containerColor = Ink,
            bottomBar = {
                NavigationBar(containerColor = Panel, contentColor = Color.White) {
                    tabs.forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = selected == index,
                            onClick = { selected = index },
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
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
                contentPadding = PaddingValues(top = 22.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("RMD", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Black)
                            Text("AUTONOMOUS MARKETING", color = Muted, fontSize = 9.sp, letterSpacing = 2.sp)
                        }
                        Surface(shape = RoundedCornerShape(50), color = Panel) {
                            IconButton(onClick = {}) { Icon(Icons.Default.NotificationsNone, "Notifications", tint = Color.White) }
                        }
                    }
                }
                item {
                    Text(when(selected) { 1 -> "Your AI workforce"; 2 -> "Create something great"; 3 -> "Campaign command"; 4 -> "Workspace"; else -> "Good morning" },
                        color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                    Text(when(selected) { 1 -> "36 specialist agents across 9 departments."; 2 -> "Turn ideas into high-performing content."; 3 -> "Plan, launch and optimize campaigns."; else -> "Your marketing operation at a glance." },
                        color = Muted, fontSize = 13.sp)
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AutoAwesome, null, tint = Accent)
                                Spacer(Modifier.width(8.dp))
                                Text("RMD INTELLIGENCE", color = Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.weight(1f))
                                Surface(color = Color(0xFF183D35), shape = RoundedCornerShape(20.dp)) {
                                    Text("READY", Modifier.padding(horizontal = 10.dp, vertical = 5.dp), color = Color(0xFF6DE0B1), fontSize = 9.sp)
                                }
                            }
                            Text("Your AI marketing team, in your pocket.", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Text("Coordinate research, creative production, publishing and performance from one mobile command center.", color = Muted, fontSize = 13.sp)
                            Button(onClick = { selected = 1 }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                                Text("Explore AI workforce")
                                Spacer(Modifier.width(8.dp)); Icon(Icons.Default.ArrowForward, null)
                            }
                        }
                    }
                }
                item { Text("OVERVIEW", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricCard("AI AGENTS", "36", "9 departments", Modifier.weight(1f))
                        MetricCard("CAMPAIGNS", "0", "Ready to launch", Modifier.weight(1f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricCard("CONTENT", "0", "Assets created", Modifier.weight(1f))
                        MetricCard("WORKFLOWS", "0", "Active automations", Modifier.weight(1f))
                    }
                }
                item { Text("QUICK ACTIONS", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp) }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ActionRow(Icons.Default.Movie, "Create UGC video", "Generate scripts and video concepts") { selected = 2 }
                        ActionRow(Icons.Default.Groups, "Manage AI agents", "Assign tasks to specialist agents") { selected = 1 }
                        ActionRow(Icons.Default.Campaign, "Start a campaign", "Build a multi-channel campaign") { selected = 3 }
                    }
                }
                item {
                    Text("RMD MOBILE • SECURE WORKSPACE", color = Muted, fontSize = 9.sp, letterSpacing = 1.sp, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
                }
            }
        }
    }
}

@Composable
fun MetricCard(title: String, value: String, detail: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text(value, color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Text(detail, color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
fun ActionRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Card(onClick = onClick, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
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
