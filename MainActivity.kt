package com.ndri.igautogrowth

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ndri.igautogrowth.data.*
import kotlinx.coroutines.launch

val BgBlack = Color(0xFF09090F)
val CardDark = Color(0xFF141422)
val AccentPurple = Color(0xFF7B2CBF)
val AccentBlue = Color(0xFF3A86FF)
val GradientBrush = Brush.horizontalGradient(listOf(AccentPurple, AccentBlue))

class MainActivity : ComponentActivity() {
    private val oauthCodeState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIntent(intent)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(background = BgBlack, surface = CardDark)) {
                AppRoot(oauthCodeState.value) { oauthCodeState.value = null }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val data: Uri? = intent?.data
        if (data != null && data.scheme == "igautogrowth" && data.host == "oauth") {
            oauthCodeState.value = data.getQueryParameter("code")
        }
    }
}

@Composable
fun AppRoot(oauthCode: String?, onCodeConsumed: () -> Unit) {
    val context = LocalContext.current
    val storage = remember { SecureStorage(context) }
    val api = remember { ApiService.create() }
    val scope = rememberCoroutineScope()

    var userId by remember { mutableStateOf(storage.getUserId()) }
    var dashboardData by remember { mutableStateOf<DashboardResponse?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(oauthCode) {
        if (!oauthCode.isNullOrEmpty()) {
            isLoading = true
            errorMessage = null
            try {
                val res = api.exchangeCode(AuthRequest(oauthCode, "igautogrowth://oauth"))
                storage.saveUserId(res.user.id)
                userId = res.user.id
            } catch (e: Exception) {
                errorMessage = "OAuth Gagal: ${e.message}"
            } finally {
                isLoading = false
                onCodeConsumed()
            }
        }
    }

    LaunchedEffect(userId) {
        val uid = userId ?: return@LaunchedEffect
        isLoading = true
        errorMessage = null
        try {
            dashboardData = api.getDashboard(uid)
        } catch (e: Exception) {
            errorMessage = "Akses API Instagram tidak tersedia: ${e.message}"
        } finally {
            isLoading = false
        }
    }

    if (userId == null) {
        Column(
            modifier = Modifier.fillMaxSize().background(BgBlack).padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Instagram Auto Growth AI", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(Modifier.height(8.dp))
            Text("Autentikasi Resmi Meta Graph API • Tanpa Password", color = Color.Gray, fontSize = 14.sp)
            Spacer(Modifier.height(32.dp))
            if (errorMessage != null) {
                Text(errorMessage!!, color = Color(0xFFFF5252), fontSize = 13.sp)
                Spacer(Modifier.height(16.dp))
            }
            Button(
                onClick = {
                    val metaAppId = "ISI_APP_ID_META_ANDA"
                    val scopes = "instagram_basic,instagram_manage_insights,instagram_content_publish,pages_show_list"
                    val authUrl = "https://www.facebook.com/v21.0/dialog/oauth?client_id=$metaAppId&redirect_uri=igautogrowth://oauth&scope=$scopes&response_type=code"
                    CustomTabsIntent.Builder().build().launchUrl(context, Uri.parse(authUrl))
                },
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues()
            ) {
                Box(
                    modifier = Modifier.fillMaxSize().background(GradientBrush, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Login dengan Meta OAuth 2.0", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    } else {
        Scaffold(
            containerColor = BgBlack,
            bottomBar = {
                NavigationBar(containerColor = CardDark) {
                    val items = listOf(
                        Triple("Home", Icons.Default.Home, 0),
                        Triple("Auto Like", Icons.Default.Favorite, 1),
                        Triple("Followers", Icons.Default.TrendingUp, 2),
                        Triple("AI Tools", Icons.Default.AutoAwesome, 3),
                        Triple("Profile", Icons.Default.Person, 4)
                    )
                    items.forEach { (label, icon, index) ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }
            }
        ) { padding ->
            Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                if (isLoading && dashboardData == null) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = AccentBlue)
                } else if (errorMessage != null && dashboardData == null) {
                    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(errorMessage!!, color = Color(0xFFFF5252))
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = {
                            scope.launch {
                                try { dashboardData = api.getDashboard(userId!!); errorMessage = null } catch (e: Exception) { errorMessage = e.message }
                            }
                        }) { Text("Coba Lagi") }
                    }
                } else {
                    dashboardData?.let { data ->
                        when (selectedTab) {
                            0 -> DashboardTab(data) { active ->
                                scope.launch {
                                    val res = api.toggleOptimization(ToggleRequest(userId!!, active))
                                    dashboardData = data.copy(isOptimizationActive = res.isOptimizationActive)
                                }
                            }
                            1 -> AutoLikeTab(data.recentMedia)
                            2 -> FollowersTab(data, api)
                            3 -> AiToolsTab(userId!!, api)
                            4 -> ProfileTab(data.profile) {
                                scope.launch {
                                    api.revokeAccess(mapOf("userId" to userId!!))
                                    storage.clear()
                                    userId = null
                                    dashboardData = null
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DashboardTab(data: DashboardResponse, onToggleOpt: (Boolean) -> Unit) {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(model = data.profile.profile_picture_url, contentDescription = null, modifier = Modifier.size(64.dp).clip(CircleShape))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("@${data.profile.username}", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Akun Terverifikasi Graph API", color = AccentBlue, fontSize = 12.sp)
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatCard("Followers", "${data.profile.followers_count}", Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                StatCard("Following", "${data.profile.follows_count}", Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                StatCard("Postingan", "${data.profile.media_count}", Modifier.weight(1f))
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("Grafik Pertumbuhan Followers (Data Riil)", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(12.dp))
                    RealGrowthChart(data.growthHistory.map { it.followers_count.toFloat() })
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("Interaksi & Engagement Riil", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Text("Total Likes: ${data.metrics.totalLikes} • Komentar: ${data.metrics.totalComments}", color = Color.LightGray)
                    Text("Engagement Rate: ${data.metrics.engagementRate}%", color = AccentBlue, fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            Button(
                onClick = { onToggleOpt(!data.isOptimizationActive) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = if (data.isOptimizationActive) Color(0xFFD90429) else AccentPurple)
            ) {
                Text(if (data.isOptimizationActive) "Hentikan Optimasi AI" else "Mulai Optimasi AI", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun AutoLikeTab(media: List<MediaItem>) {
    val context = LocalContext.current
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("AI Smart Engagement Assistant", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("Rekomendasi interaksi aman sesuai kebijakan Meta API", color = Color.Gray, fontSize = 13.sp)
        }
        items(media) { post ->
            Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(12.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Text(post.caption?.take(80) ?: "Postingan Instagram", color = Color.White, fontSize = 14.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("Likes Riil: ${post.like_count} • Komentar: ${post.comments_count}", color = Color.Gray, fontSize = 12.sp)
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(post.permalink))) },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
                    ) { Text("Buka & Beri Like di Instagram", color = Color.White) }
                }
            }
        }
    }
}

@Composable
fun FollowersTab(data: DashboardResponse, api: ApiService) {
    val scope = rememberCoroutineScope()
    var niche by remember { mutableStateOf("Teknologi & Kreator Digital") }
    var strategy by remember { mutableStateOf<AiResponse?>(null) }
    var loading by remember { mutableStateOf(false) }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("AI Followers Growth & Analitik", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = niche, onValueChange = { niche = it }, label = { Text("Niche Akun Anda") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    scope.launch {
                        loading = true
                        try { strategy = api.generateAi(AiRequest("growth_strategy", niche, recentCaptions = data.recentMedia.mapNotNull { it.caption })) } finally { loading = false }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentPurple)
            ) { Text(if (loading) "Menganalisis..." else "Analisis Strategi Organik AI", color = Color.White) }
        }
        strategy?.let { res ->
            item {
                Card(colors = CardDefaults.cardColors(containerColor = CardDark)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Waktu Posting Terbaik:", color = AccentBlue, fontWeight = FontWeight.Bold)
                        res.bestTimes?.forEach { Text("• $it", color = Color.White) }
                        Spacer(Modifier.height(8.dp))
                        Text("Rekomendasi Komunitas & Audiens:", color = AccentBlue, fontWeight = FontWeight.Bold)
                        res.targetCommunities?.forEach { Text("• $it", color = Color.White) }
                    }
                }
            }
        }
    }
}

@Composable
fun AiToolsTab(userId: String, api: ApiService) {
    val scope = rememberCoroutineScope()
    var topic by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }
    var scheduleTime by remember { mutableStateOf("2026-12-15T19:00:00Z") }
    var aiResult by remember { mutableStateOf<AiResponse?>(null) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Auto Content Creator & Scheduler", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Topik Postingan") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { scope.launch { aiResult = api.generateAi(AiRequest("caption_hashtag", "Umum", topic)) } },
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
            ) { Text("Generate Caption & Hashtag AI", color = Color.White) }
        }
        aiResult?.let { res ->
            item {
                val chosenCaption = res.captions?.firstOrNull() ?: ""
                val chosenTags = res.hashtags?.joinToString(" ") ?: ""
                Card(colors = CardDefaults.cardColors(containerColor = CardDark)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Hasil Caption AI:", color = AccentBlue, fontWeight = FontWeight.Bold)
                        Text(chosenCaption, color = Color.White)
                        Text(chosenTags, color = Color.LightGray, fontSize = 12.sp)
                        OutlinedTextField(value = imageUrl, onValueChange = { imageUrl = it }, label = { Text("URL Gambar Publik (HTTPS)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = scheduleTime, onValueChange = { scheduleTime = it }, label = { Text("Waktu Jadwal (ISO 8601)") }, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                scope.launch {
                                    api.schedulePost(ScheduleRequest(userId, imageUrl, chosenCaption, chosenTags, scheduleTime))
                                    statusMsg = "Postingan dijadwalkan via Instagram Graph API!"
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentPurple)
                        ) { Text("Jadwalkan Publikasi Otomatis", color = Color.White) }
                        statusMsg?.let { Text(it, color = Color(0xFF4CAF50)) }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileTab(profile: IgProfile, onRevokeClick: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Keamanan & Koneksi Akun", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = CardDark)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Username: @${profile.username}", color = Color.White)
                Text("ID Graph API: ${profile.id}", color = Color.Gray, fontSize = 12.sp)
                Text("• Enkripsi Token: AES-256 + Android Keystore", color = Color.LightGray, fontSize = 13.sp)
                Text("• Password Instagram tidak pernah disimpan", color = Color.LightGray, fontSize = 13.sp)
            }
        }
        Button(onClick = onRevokeClick, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD90429))) {
            Text("Logout & Cabut Akses OAuth", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(12.dp)) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(label, color = Color.Gray, fontSize = 12.sp)
        }
    }
}

@Composable
fun RealGrowthChart(points: List<Float>) {
    if (points.size < 2) {
        Text("Menunggu minimal 2 titik data riil untuk menampilkan grafik.", color = Color.Gray, fontSize = 12.sp)
        return
    }
    Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
        val maxVal = points.max()
        val minVal = points.min()
        val range = (maxVal - minVal).coerceAtLeast(1f)
        val stepX = size.width / (points.size - 1)
        val path = Path()
        points.forEachIndexed { index, value ->
            val x = index * stepX
            val y = size.height - ((value - minVal) / range) * size.height
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            drawCircle(AccentBlue, radius = 4.dp.toPx(), center = Offset(x, y))
        }
        drawPath(path, brush = GradientBrush, style = Stroke(width = 3.dp.toPx()))
    }
}
