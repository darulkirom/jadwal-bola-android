package com.darulkirom.jadwalbola

import android.Manifest
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val LiveRed = Color(0xFFE53935)
private val StarGold = Color(0xFFFFB300)

private val LightColors = lightColorScheme(
    primary = Color(0xFF1B8A3B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5F2DB),
    onPrimaryContainer = Color(0xFF06280F),
    background = Color(0xFFF1F6F2),
    onBackground = Color(0xFF111A13),
    surface = Color.White,
    onSurface = Color(0xFF111A13),
    surfaceVariant = Color(0xFFE3EAE4),
    onSurfaceVariant = Color(0xFF5B6A5E),
    outlineVariant = Color(0xFFD5DED7),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF66BB6A),
    onPrimary = Color(0xFF05260C),
    primaryContainer = Color(0xFF1F4A28),
    onPrimaryContainer = Color(0xFFD5F2DB),
    background = Color(0xFF0C120E),
    onBackground = Color(0xFFE6EEE8),
    surface = Color(0xFF161F18),
    onSurface = Color(0xFFE6EEE8),
    surfaceVariant = Color(0xFF243027),
    onSurfaceVariant = Color(0xFF9CB0A0),
    outlineVariant = Color(0xFF2E3B31),
)

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    private val dlReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            vm.onDownloadComplete(intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Header hijau gelap -> ikon status bar selalu terang
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        ContextCompat.registerReceiver(
            this, dlReceiver,
            IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
            ContextCompat.RECEIVER_EXPORTED,
        )
        setContent {
            BolaTheme { App(vm) }
        }
    }

    override fun onDestroy() {
        unregisterReceiver(dlReceiver)
        super.onDestroy()
    }
}

@Composable
fun BolaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content,
    )
}

private class Actions(
    val favorites: Set<String>,
    val reminders: Set<String>,
    val onStar: (String) -> Unit,
    val onBell: (Match) -> Unit,
    val onStandings: (String, String) -> Unit,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun App(vm: MainViewModel) {
    val s by vm.state.collectAsStateWithLifecycle()
    val cs = MaterialTheme.colorScheme
    val ctx = LocalContext.current

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    fun askNotif() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    val actions = Actions(
        favorites = s.favorites,
        reminders = s.reminders,
        onStar = { team ->
            if (team !in s.favorites) {
                askNotif()
                Toast.makeText(ctx, "$team ditambahkan ke favorit. Laganya diingatkan otomatis.", Toast.LENGTH_SHORT).show()
            }
            vm.toggleFavorite(team)
        },
        onBell = { m ->
            val on = m.id.toString() !in s.reminders
            if (on) askNotif()
            vm.toggleReminder(m)
            Toast.makeText(
                ctx,
                if (on) "Pengingat dipasang, 30 menit sebelum kickoff" else "Pengingat dimatikan",
                Toast.LENGTH_SHORT,
            ).show()
        },
        onStandings = { code, name -> vm.openStandings(code, name) },
    )

    val visible = remember(s.matches, s.league, s.query) {
        val q = s.query.trim()
        s.matches.filter { m ->
            (s.league == null || m.league == s.league) &&
                (q.isEmpty() || m.home.contains(q, true) || m.away.contains(q, true) ||
                    m.leagueName.contains(q, true))
        }
    }
    val leagues = remember(s.matches) { s.matches.map { it.league to it.leagueName }.distinct() }
    val split = remember(visible, s.favorites) {
        visible.partition { it.home in s.favorites || it.away in s.favorites }
    }
    val favMatches = split.first
    val groups = remember(split) { split.second.groupBy { it.league }.values.toList() }
    val liveCount = remember(s.matches) { s.matches.count { it.isLive } }
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(Modifier.fillMaxSize().background(cs.background)) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottom + 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Header(
                    date = s.date,
                    total = s.matches.size,
                    live = liveCount,
                    loading = s.loading,
                    onRefresh = { vm.refresh() },
                    onSelect = { vm.setDate(it) },
                )
            }

            val upd = s.update
            if (upd != null) {
                item {
                    UpdateBanner(
                        info = upd,
                        updating = s.updating,
                        onClick = { vm.startUpdate() },
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = s.query,
                    onValueChange = { vm.setQuery(it) },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                    placeholder = { Text("Cari tim atau liga") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = cs.surface,
                        unfocusedContainerColor = cs.surface,
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderColor = cs.primary,
                    ),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                )
            }

            if (leagues.size > 1) {
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item { LeagueChip("Semua", s.league == null) { vm.setLeague(null) } }
                        items(leagues, key = { it.first }) { (code, name) ->
                            LeagueChip(name, s.league == code) { vm.setLeague(code) }
                        }
                    }
                }
            }

            when {
                s.error != null && s.matches.isEmpty() -> item {
                    StateMessage(
                        emoji = "📡",
                        title = "Gagal memuat jadwal",
                        sub = s.error,
                        actionLabel = "Coba lagi",
                        onAction = { vm.refresh() },
                    )
                }
                s.loading && s.matches.isEmpty() -> items(3) {
                    SkeletonCard(Modifier.padding(horizontal = 12.dp))
                }
                groups.isEmpty() && favMatches.isEmpty() -> item {
                    StateMessage(
                        emoji = "⚽",
                        title = "Tidak ada pertandingan",
                        sub = "Coba pilih tanggal lain atau ubah pencarian.",
                    )
                }
                else -> {
                    if (favMatches.isNotEmpty()) {
                        item(key = "fav") {
                            MatchesCard(
                                favMatches, actions,
                                Modifier.animateItemPlacement().padding(horizontal = 12.dp),
                            ) { FavHeader(favMatches.size) }
                        }
                    }
                    groups.forEach { g ->
                        item(key = g.first().league) {
                            MatchesCard(
                                g, actions,
                                Modifier.animateItemPlacement().padding(horizontal = 12.dp),
                            ) { LeagueHeader(g.first(), g.size) { actions.onStandings(g.first().league, g.first().leagueName) } }
                        }
                    }
                }
            }
        }
    }

    s.standings?.let { StandingsDialog(it) { vm.closeStandings() } }
}

// ---------------------------------------------------------------- Update banner

@Composable
private fun UpdateBanner(
    info: UpdateInfo,
    updating: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cs.primary),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Update tersedia • v${info.name}",
                    color = cs.onPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "%.1f MB • dari GitHub Releases".format(info.size / 1_048_576.0),
                    color = cs.onPrimary.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                )
            }
            Button(
                onClick = onClick,
                enabled = !updating,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF0E6B2C),
                    disabledContainerColor = Color.White.copy(alpha = 0.6f),
                    disabledContentColor = Color(0xFF0E6B2C).copy(alpha = 0.7f),
                ),
            ) { Text(if (updating) "Mengunduh…" else "Perbarui") }
        }
    }
}

// ---------------------------------------------------------------- Header

@Composable
private fun Header(
    date: LocalDate,
    total: Int,
    live: Int,
    loading: Boolean,
    onRefresh: () -> Unit,
    onSelect: (LocalDate) -> Unit,
) {
    val dark = isSystemInDarkTheme()
    val brush = Brush.linearGradient(
        if (dark) listOf(Color(0xFF0B3D1A), Color(0xFF167A38))
        else listOf(Color(0xFF0A5C26), Color(0xFF22A84E))
    )
    val loc = remember { Locale("id", "ID") }
    val full = remember(date) { date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", loc)) }
    val t = rememberInfiniteTransition(label = "spin")
    val spin by t.animateFloat(
        0f, 360f,
        infiniteRepeatable(tween(900, easing = LinearEasing)),
        label = "rot",
    )

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(brush)
            .statusBarsPadding()
            .padding(top = 12.dp, bottom = 18.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "⚽ Jadwal Bola",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(full, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
            }
            IconButton(onClick = onRefresh) {
                Icon(
                    Icons.Default.Refresh,
                    contentDescription = "Muat ulang",
                    tint = Color.White,
                    modifier = Modifier.rotate(if (loading) spin else 0f),
                )
            }
        }

        Row(
            Modifier.padding(start = 20.dp, top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Pill("$total laga")
            if (live > 0) Pill("$live live", live = true)
        }

        Spacer(Modifier.height(14.dp))
        DateStrip(date, loc, onSelect)
    }
}

@Composable
private fun Pill(text: String, live: Boolean = false) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.18f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (live) {
            LiveDot()
            Spacer(Modifier.width(6.dp))
        }
        Text(text, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun DateStrip(selected: LocalDate, loc: Locale, onSelect: (LocalDate) -> Unit) {
    val today = remember { LocalDate.now() }
    val days = remember { (-3L..10L).map { today.plusDays(it) } }
    val state = rememberLazyListState(initialFirstVisibleItemIndex = 2)
    LazyRow(
        state = state,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(days) { d ->
            DatePill(d, today, d == selected, loc) { onSelect(d) }
        }
    }
}

@Composable
private fun DatePill(d: LocalDate, today: LocalDate, selected: Boolean, loc: Locale, onClick: () -> Unit) {
    val bg by animateColorAsState(
        if (selected) Color.White else Color.White.copy(alpha = 0.16f),
        label = "pillBg",
    )
    val fg by animateColorAsState(
        if (selected) Color(0xFF0E6B2C) else Color.White,
        label = "pillFg",
    )
    Column(
        Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .widthIn(min = 52.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            d.dayOfWeek.getDisplayName(TextStyle.SHORT, loc).uppercase(loc),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg.copy(alpha = 0.8f),
        )
        Text(d.dayOfMonth.toString(), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = fg)
        Box(
            Modifier.padding(top = 2.dp).size(5.dp).clip(CircleShape)
                .background(if (d == today) fg else Color.Transparent)
        )
    }
}

// ---------------------------------------------------------------- Filter

@Composable
private fun LeagueChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    FilterChip(
        selected = selected,
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        label = { Text(label, fontWeight = FontWeight.Medium) },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = cs.surface,
            selectedContainerColor = cs.primary,
            selectedLabelColor = cs.onPrimary,
        ),
    )
}

// ---------------------------------------------------------------- Kartu & baris pertandingan

@Composable
private fun MatchesCard(
    matches: List<Match>,
    a: Actions,
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = cs.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column {
            header()
            matches.forEach { m ->
                HorizontalDivider(
                    Modifier.padding(horizontal = 14.dp),
                    color = cs.outlineVariant.copy(alpha = 0.6f),
                )
                MatchRow(m, a)
            }
        }
    }
}

@Composable
private fun FavHeader(count: Int) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .background(StarGold.copy(alpha = 0.18f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.Star, contentDescription = null, tint = StarGold, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            "Tim favorit",
            modifier = Modifier.weight(1f),
            fontWeight = FontWeight.Bold,
            color = cs.onSurface,
        )
        Text("$count laga", fontSize = 12.sp, color = cs.onSurfaceVariant)
    }
}

@Composable
private fun LeagueHeader(m: Match, count: Int, onStandings: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .background(cs.primaryContainer.copy(alpha = 0.55f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(26.dp).clip(CircleShape).background(Color.White).padding(3.dp)) {
            AsyncImage(model = m.leagueLogo, contentDescription = null, modifier = Modifier.fillMaxSize())
        }
        Spacer(Modifier.width(10.dp))
        Text(
            m.leagueName,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontWeight = FontWeight.Bold,
            color = cs.onPrimaryContainer,
        )
        Text(
            "Klasemen",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = cs.primary,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onStandings)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text("$count laga", fontSize = 12.sp, color = cs.onPrimaryContainer.copy(alpha = 0.75f))
    }
}

@Composable
private fun MatchRow(m: Match, a: Actions) {
    val cs = MaterialTheme.colorScheme
    val zone = remember { ZoneId.systemDefault() }
    val fmt = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val finished = m.status == "finished"
    val showScore = m.status == "live" || finished || m.status == "suspended"
    val hs = m.homeScore ?: 0
    val aws = m.awayScore ?: 0
    val homeLost = finished && hs < aws
    val awayLost = finished && aws < hs
    val canRemind = m.status == "scheduled" && m.kickoff.isAfter(Instant.now())
    val reminded = m.id.toString() in a.reminders

    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(54.dp), contentAlignment = Alignment.Center) {
                when (m.status) {
                    "live" -> Row(verticalAlignment = Alignment.CenterVertically) {
                        LiveDot()
                        Spacer(Modifier.width(5.dp))
                        Text(m.minute ?: "LIVE", color = LiveRed, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    "finished" -> Text(
                        "FT", color = cs.onSurfaceVariant, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                    )
                    "postponed" -> StatusTag("Ditunda")
                    "cancelled" -> StatusTag("Batal")
                    "suspended" -> StatusTag("Henti")
                    else -> Text(
                        m.kickoff.atZone(zone).format(fmt),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = cs.onSurface,
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TeamLine(m.homeLogo, m.home, homeLost, m.home in a.favorites) { a.onStar(m.home) }
                TeamLine(m.awayLogo, m.away, awayLost, m.away in a.favorites) { a.onStar(m.away) }
            }
            if (showScore) {
                Spacer(Modifier.width(10.dp))
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScoreText(m.homeScore, m.isLive, homeLost)
                    ScoreText(m.awayScore, m.isLive, awayLost)
                }
            } else if (canRemind) {
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (reminded) cs.primaryContainer else Color.Transparent)
                        .clickable { a.onBell(m) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Default.Notifications,
                        contentDescription = if (reminded) "Matikan pengingat" else "Ingatkan saya",
                        tint = if (reminded) cs.primary else cs.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
        if (m.channels.isNotEmpty()) {
            Text(
                "📺  " + m.channels.joinToString(" • ") { it.name },
                fontSize = 11.sp,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(start = 64.dp, top = 10.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(cs.surfaceVariant.copy(alpha = 0.6f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun StatusTag(text: String) {
    Text(
        text,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = Color(0xFFB26A00),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFFFFB300).copy(alpha = 0.18f))
            .padding(horizontal = 6.dp, vertical = 3.dp),
    )
}

@Composable
private fun TeamLine(logo: String?, name: String, dim: Boolean, fav: Boolean, onStar: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.height(28.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(28.dp).clip(CircleShape)
                .background(cs.surfaceVariant.copy(alpha = 0.5f)).padding(3.dp)
        ) {
            AsyncImage(model = logo, contentDescription = null, modifier = Modifier.fillMaxSize())
        }
        Spacer(Modifier.width(10.dp))
        Text(
            name,
            modifier = Modifier.weight(1f, fill = false),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = 15.sp,
            fontWeight = if (dim) FontWeight.Normal else FontWeight.SemiBold,
            color = if (dim) cs.onSurfaceVariant else cs.onSurface,
        )
        Box(
            Modifier.size(28.dp).clip(CircleShape).clickable(onClick = onStar),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Default.Star,
                contentDescription = if (fav) "Hapus dari favorit" else "Jadikan favorit",
                tint = if (fav) StarGold else cs.outlineVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun ScoreText(score: Int?, live: Boolean, dim: Boolean) {
    val cs = MaterialTheme.colorScheme
    Box(Modifier.height(28.dp).widthIn(min = 22.dp), contentAlignment = Alignment.CenterEnd) {
        Text(
            score?.toString() ?: "-",
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            color = when {
                live -> LiveRed
                dim -> cs.onSurfaceVariant
                else -> cs.onSurface
            },
        )
    }
}

@Composable
private fun LiveDot() {
    val t = rememberInfiniteTransition(label = "live")
    val a by t.animateFloat(
        1f, 0.25f,
        infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "alpha",
    )
    Box(Modifier.size(8.dp).clip(CircleShape).background(LiveRed.copy(alpha = a)))
}

// ---------------------------------------------------------------- State kosong / error / loading

@Composable
private fun StateMessage(
    emoji: String,
    title: String,
    sub: String?,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(emoji, fontSize = 52.sp)
        Spacer(Modifier.height(12.dp))
        Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = cs.onSurface)
        if (sub != null) {
            Spacer(Modifier.height(4.dp))
            Text(sub, color = cs.onSurfaceVariant, textAlign = TextAlign.Center, fontSize = 14.sp)
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Button(onClick = onAction, shape = RoundedCornerShape(20.dp)) { Text(actionLabel) }
        }
    }
}

@Composable
private fun SkeletonCard(modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val t = rememberInfiniteTransition(label = "skeleton")
    val a by t.animateFloat(
        0.35f, 0.9f,
        infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "sk",
    )
    val c = cs.surfaceVariant.copy(alpha = a)
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = cs.surface),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.width(130.dp).height(14.dp).clip(RoundedCornerShape(6.dp)).background(c))
            repeat(3) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(44.dp).height(16.dp).clip(RoundedCornerShape(6.dp)).background(c))
                    Spacer(Modifier.width(20.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.width(180.dp).height(14.dp).clip(RoundedCornerShape(6.dp)).background(c))
                        Box(Modifier.width(130.dp).height(14.dp).clip(RoundedCornerShape(6.dp)).background(c))
                    }
                }
            }
        }
    }
}
