package com.darulkirom.jadwalbola

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage

@Composable
fun StandingsDialog(st: StandingsUi, onClose: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(12.dp).heightIn(max = 640.dp),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = cs.surface),
        ) {
            Column {
                Row(
                    Modifier.fillMaxWidth().background(cs.primaryContainer.copy(alpha = 0.55f)).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Klasemen • ${st.name}",
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold,
                        color = cs.onPrimaryContainer,
                    )
                    Text(
                        "Tutup",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onClose)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                when {
                    st.loading -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text("Memuat…", color = cs.onSurfaceVariant)
                    }
                    st.error != null -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text(st.error, color = cs.onSurfaceVariant, textAlign = TextAlign.Center)
                    }
                    else -> LazyColumn(Modifier.padding(bottom = 8.dp)) {
                        st.groups.forEach { g ->
                            if (g.name != null) {
                                item {
                                    Text(
                                        g.name,
                                        modifier = Modifier.padding(start = 14.dp, top = 12.dp, end = 14.dp),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = cs.onSurface,
                                    )
                                }
                            }
                            item { TableHeader() }
                            items(g.rows) { r ->
                                HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = cs.outlineVariant.copy(alpha = 0.6f))
                                TableRow(r)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Num(text: String, bold: Boolean = false, w: Int = 28) {
    Text(
        text,
        modifier = Modifier.width(w.dp),
        textAlign = TextAlign.Center,
        fontSize = 12.sp,
        fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.Normal,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun TableHeader() {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("#", modifier = Modifier.width(24.dp), fontSize = 11.sp, color = cs.onSurfaceVariant)
        Spacer(Modifier.width(30.dp))
        Text("Tim", modifier = Modifier.weight(1f), fontSize = 11.sp, color = cs.onSurfaceVariant)
        for (h in listOf("Ma", "Me", "S", "K", "SG", "Poin")) {
            Text(
                h,
                modifier = Modifier.width(if (h == "Poin") 34.dp else 28.dp),
                textAlign = TextAlign.Center,
                fontSize = 11.sp,
                color = cs.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TableRow(r: StandingRow) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(r.rank.toString(), modifier = Modifier.width(24.dp), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant)
        Box(Modifier.size(22.dp).clip(CircleShape).background(cs.surfaceVariant.copy(alpha = 0.5f)).padding(2.dp)) {
            AsyncImage(model = r.logo, contentDescription = null, modifier = Modifier.fillMaxSize())
        }
        Spacer(Modifier.width(8.dp))
        Text(
            r.team,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = cs.onSurface,
        )
        Num(r.played.toString())
        Num(r.won.toString())
        Num(r.draw.toString())
        Num(r.lost.toString())
        Num(if (r.gd > 0) "+${r.gd}" else r.gd.toString())
        Num(r.points.toString(), bold = true, w = 34)
    }
}
