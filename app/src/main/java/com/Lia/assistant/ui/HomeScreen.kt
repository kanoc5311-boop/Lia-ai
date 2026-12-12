package com.Lia.assistant.ui
import com.Lia.assistant.voice.VoiceSessionManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
@Composable
fun HomeScreen() {
    var message by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf("Lia") }
    var showSettings by remember { mutableStateOf(false) }
val orbState by VoiceSessionManager.state.collectAsState()
val amplitude by VoiceSessionManager.amplitude.collectAsState()
val amplitude by VoiceSessionManager.amplitude.collectAsState()	
    BackHandler(enabled = showSettings) {
        showSettings = false
    }

    if (showSettings) {
        Column(Modifier.fillMaxSize().background(Color(0xFF050B20))) {
            TextButton(onClick = { showSettings = false }) {
                Text("← Back to Lia", color = Color(0xFF00D9FF))
            }
            TestScreen()
        }
        return
    }

    val infinite = rememberInfiniteTransition(label = "orb")
    val pulse by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            tween(1800, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val bg = Color(0xFF050B20)
    val cyan = Color(0xFF00D9FF)

    MaterialTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(bg)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Namaste, Babu", color = Color.White, fontSize = 23.sp)
                    Text("LIA AI • YOUR COMPANION", color = cyan, fontSize = 11.sp)
                }
                IconButton(onClick = { showSettings = true }) {
                    Icon(Icons.Default.Settings, null, tint = Color.White, modifier = Modifier.size(28.dp))
                }
            }

            Spacer(Modifier.height(22.dp))

            Surface(
                color = Color(0xFF10233D),
                shape = RoundedCornerShape(30.dp)
            ) {
                Text(
                    "●  LIA AI  •  READY",
                    color = cyan,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
                    fontSize = 12.sp
                )
            }

            Spacer(Modifier.weight(1f))

            Box(
                modifier = Modifier
                    .size(260.dp)
                    .scale(pulse),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .size(250.dp)
                        .border(2.dp, cyan.copy(alpha = 0.25f), CircleShape)
                )
                Box(
                    Modifier
                        .size(205.dp)
                        .border(2.dp, cyan.copy(alpha = 0.45f), CircleShape)
                )
                Box(
                    Modifier
                        .size(155.dp)
                        .background(
                            Brush.radialGradient(
                                listOf(Color(0xFF26DFFF), Color(0xFF0755A0), Color(0xFF07152D))
                            ),
                            CircleShape
                        )
                        .border(2.dp, cyan, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Mic,
                        contentDescription = "Microphone",
                        tint = Color.White,
                        modifier = Modifier.size(55.dp)
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            Text("Hello, I'm Lia", color = Color.White, fontSize = 25.sp)
            Text("Your AI companion is ready", color = Color.LightGray, fontSize = 14.sp)

            Spacer(Modifier.height(25.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("Talk to me", "Tell me a joke", "Help me").forEach {
                    Surface(
                        color = Color(0xFF142844),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.clickable { message = it }
                    ) {
                        Text(it, color = cyan, modifier = Modifier.padding(11.dp), fontSize = 11.sp)
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Message Lia...", color = Color.Gray) },
                trailingIcon = {
                    IconButton(onClick = { message = "" }) {
                        Icon(Icons.Default.Send, null, tint = cyan)
                    }
                },
                shape = RoundedCornerShape(25.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = cyan,
                    unfocusedBorderColor = Color(0xFF34506C)
                )
            )

            Spacer(Modifier.height(18.dp))

            NavigationBar(containerColor = Color(0xFF101B34)) {
                listOf("Lia", "Priority", "Connect", "Settings").forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = {
                            selectedTab = tab
                            if (tab == "Settings" || tab == "Connect") {
                                showSettings = true
                            }
                        },
                        icon = {
                            Icon(
                                when (tab) {
                                    "Priority" -> Icons.Default.Favorite
                                    "Connect" -> Icons.Default.Hub
                                    "Settings" -> Icons.Default.Settings
                                    else -> Icons.Default.Home
                                },
                                contentDescription = tab
                            )
                        },
                        label = { Text(tab) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = cyan,
                            selectedTextColor = cyan,
                            indicatorColor = Color(0xFF183A5A),
                            unselectedIconColor = Color.Gray,
                            unselectedTextColor = Color.Gray
                        )
                    )
                }
            }
        }
    }
}
