package com.darulkirom.jadwalbola

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BolaTheme { App() }
        }
    }
}

@Composable
fun BolaTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val ctx = LocalContext.current
    val scheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        dark -> darkColorScheme(primary = Color(0xFF66BB6A))
        else -> lightColorScheme(primary = Color(0xFF1B8A3B))
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(vm: MainViewModel = viewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()

    val visible = remember(s.matches, s.league, s.query) {
        val q = s.query.trim()
        s.matches.filter { m ->
            (s.league == null || m.league == s.league) &&
                (q.isEmpty() || m.home.contains(q, true) || m.away.contains(q, true) ||
                    m.leagueName.contains(q, true))
        }
    }
    val leagues = remember(s.matches) { s.matches.map { it.league to it.leagueName }.distinct() }
    val groups = remember(visible) { visible.groupBy { it.league }.values.toList() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Jadwal Bola", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { vm.refresh() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Muat ulang")
                    }
                },
            )
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            if (s.loading) LinearProgressIndicator(Modifier.fillMaxWidth()) else Spacer(Modifier.height(4.dp))

            DateStrip(selected = s.date, onSelect = vm::setDate)

            OutlinedTextField(
                value = s.query,
                onValueChange = vm::setQuery,
                singleLine = true,
                placeholder = { Text("Cari tim atau liga") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            )

            if (leagues.size > 1) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(
                            selected = s.league == null,
                            onClick = { vm.setLeague(null) },
                            label = { Text("Semua") },
                        )
                    }
                    items(leagues, key = { it.first }) { (code, name) ->
                        FilterChip(
                            selected = s.league == code,
                            onClick = { vm.setLeague(code) },
                            label = { Text(name) },
                        )
                    }
                }
            }

            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    s.error != null && s.matches.isEmpty() -> Column(
                        Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(s.error ?: "", textAlign = TextAlign.Center)
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { vm.refresh() }) { Text("Coba lagi") }
                    }
                    groups.isEmpty() && !s.loading -> Text(
                        "Tidak ada pertandingan",
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    else -> LazyColumn(
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        groups.forEach { g ->
                            item(key = "h-${g.first().league}") { LeagueHeader(g.first()) }
                            items(g, key = { it.id }) { MatchCard(it) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DateStrip(selected: LocalDate, onSelect: (LocalDate) -> Unit) {
    val today = remember { LocalDate.now() }
    val days = remember { (-3L..10L).map { today.plusDays(it) } }
    val state = rememberLazyListState(initialFirstVisibleItemIndex = 1)
    val loc = remember { Locale("id", "ID") }
    LazyRow(
        state = state,
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(days) { d ->
            val label = if (d == today) "Hari ini"
            else d.dayOfWeek.getDisplayName(TextStyle.SHORT, loc) + " " + d.dayOfMonth
            FilterChip(selected = d == selected, onClick = { onSelect(d) }, label = { Text(label) })
        }
    }
}

@Composable
fun LeagueHeader(m: Match) {
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(24.dp).clip(CircleShape).background(Color.White).padding(2.dp),
        ) {
            AsyncImage(model = m.leagueLogo, contentDescription = null, modifier = Modifier.fillMaxSize())
        }
        Spacer(Modifier.width(8.dp))
        Text(
            m.leagueName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
fun MatchCard(m: Match) {
    val zone = remember { ZoneId.systemDefault() }
    val fmt = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val showScore = m.status == "live" || m.status == "finished" || m.status == "suspended"

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.width(60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    when (m.status) {
                        "live" -> Text("LIVE", color = Color(0xFFE53935), fontWeight = FontWeight.Bold)
                        "finished" -> Text("FT", fontWeight = FontWeight.Bold)
                        "postponed" -> Text("Ditunda", style = MaterialTheme.typography.labelMedium)
                        "cancelled" -> Text("Batal", style = MaterialTheme.typography.labelMedium)
                        "suspended" -> Text("Henti", style = MaterialTheme.typography.labelMedium)
                        else -> Text(
                            m.kickoff.atZone(zone).format(fmt),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    TeamRow(m.homeLogo, m.home, if (showScore) m.homeScore else null)
                    Spacer(Modifier.height(6.dp))
                    TeamRow(m.awayLogo, m.away, if (showScore) m.awayScore else null)
                }
            }
            if (m.channels.isNotEmpty()) {
                Text(
                    "\uD83D\uDCFA " + m.channels.joinToString(" \u2022 ") { it.name },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun TeamRow(logo: String?, name: String, score: Int?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        AsyncImage(model = logo, contentDescription = null, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            name,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyLarge,
        )
        if (score != null) {
            Text(score.toString(), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        }
    }
}
