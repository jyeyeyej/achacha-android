package com.jyeyeyej.achacha.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jyeyeyej.achacha.di.AppContainer
import com.jyeyeyej.achacha.domain.model.ArrivalSnapshot
import com.jyeyeyej.achacha.domain.model.ArrivalStatus
import com.jyeyeyej.achacha.domain.model.BusRegion
import com.jyeyeyej.achacha.domain.model.BusRoute
import com.jyeyeyej.achacha.domain.model.BusStop
import com.jyeyeyej.achacha.domain.model.FavoriteBus
import com.jyeyeyej.achacha.ui.components.AchachaLogo
import com.jyeyeyej.achacha.ui.theme.AchachaTheme
import com.jyeyeyej.achacha.ui.theme.AchachaYellow
import kotlin.math.ceil

@Composable
fun HomeRoute(container: AppContainer) {
    val vm: MainViewModel = viewModel(factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            MainViewModel(container.busRepository, container.favorites) as T
    })
    val state by vm.uiState.collectAsState()
    MainScreen(state, vm)
}

@Composable
private fun MainScreen(state: MainUiState, vm: MainViewModel) {
    Scaffold { padding ->
        Box(Modifier.fillMaxSize().padding(padding).navigationBarsPadding()) {
            when (state.screen) {
                AppScreen.HOME -> HomeContent(state, vm::openRegistration, vm::openFavorite, vm::rename, vm::delete, vm::openConfig)
                AppScreen.CONFIG -> ConfigScreen(state, vm::saveConfig, vm::home)
                AppScreen.SEARCH -> SearchScreen(state, vm::setRegion, vm::setQuery, vm::search, vm::selectStop, vm::home)
                AppScreen.ROUTES -> RouteScreen(state, vm::selectRoute, vm::backToSearch)
                AppScreen.NAME -> NameScreen(state, vm::saveFavorite, { vm.selectStop(state.selectedStop!!) })
                AppScreen.ARRIVAL -> ArrivalScreen(state, vm::refresh, vm::home)
            }
        }
    }
}

@Composable
private fun HomeContent(
    state: MainUiState,
    onAdd: () -> Unit,
    onOpen: (FavoriteBus) -> Unit,
    onRename: (FavoriteBus, String) -> Unit,
    onDelete: (FavoriteBus) -> Unit,
    onConfig: () -> Unit,
) {
    var renaming by remember { mutableStateOf<FavoriteBus?>(null) }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            AchachaLogo(Modifier.size(68.dp))
            Text("아차차", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
            Text("이번 차 탈까, 다음 차 탈까?", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Button(onClick = onAdd, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(17.dp)) {
                Text("내 버스 등록하기", fontWeight = FontWeight.Bold)
            }
        }
        if (!state.config.isConfigured) {
            item { StatusCard("중계 서버 설정 필요", "서울 API의 HTTP 통신과 인증키 노출을 막기 위해 HTTPS 중계 주소가 필요해요.", onConfig) }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("즐겨찾기", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = onConfig) { Text("연결 설정") }
            }
        }
        if (state.favorites.isEmpty()) {
            item { StatusCard("등록된 버스가 없어요", "정류장과 노선을 등록하면 여기에서 실시간 도착정보를 확인할 수 있어요.") }
        } else {
            items(state.favorites, key = { it.id }) { favorite ->
                Card(Modifier.fillMaxWidth().clickable { onOpen(favorite) }, shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.padding(18.dp)) {
                        Text(favorite.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${favorite.route.number}번 · ${favorite.stop.name}", modifier = Modifier.padding(top = 5.dp))
                        Text(favorite.route.direction?.let { "$it 방향" } ?: "방향 정보 없음", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { renaming = favorite }) { Text("이름 수정") }
                            TextButton(onClick = { onDelete(favorite) }) { Text("삭제") }
                            TextButton(onClick = { onOpen(favorite) }) { Text("도착정보") }
                        }
                    }
                }
            }
        }
        item { Text("P2는 실제 조회만 제공합니다. 도착 알림과 백그라운드 감시는 P3에서 추가됩니다.", style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
    renaming?.let { favorite ->
        var label by remember(favorite.id) { mutableStateOf(favorite.label) }
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("즐겨찾기 이름 수정") },
            text = { OutlinedTextField(value = label, onValueChange = { label = it }, singleLine = true) },
            confirmButton = { TextButton(onClick = { onRename(favorite, label); renaming = null }) { Text("저장") } },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text("취소") } },
        )
    }
}

@Composable
private fun ConfigScreen(state: MainUiState, onSave: (String, String) -> Unit, onBack: () -> Unit) {
    var url by remember(state.config.baseUrl) { mutableStateOf(state.config.baseUrl) }
    var token by remember(state.config.accessToken) { mutableStateOf(state.config.accessToken) }
    FormColumn("HTTPS 중계 서버 설정", onBack) {
        Text("공공데이터 인증키는 입력하지 않습니다. 배포한 아차차 중계 서버의 HTTPS 주소와 선택적인 접근 토큰만 저장해요.")
        OutlinedTextField(url, { url = it }, label = { Text("중계 서버 URL") }, placeholder = { Text("https://example.run.app") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(token, { token = it }, label = { Text("접근 토큰 (선택)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
        ErrorText(state.error)
        Button(onClick = { onSave(url, token) }, modifier = Modifier.fillMaxWidth()) { Text("저장하고 정류장 검색") }
    }
}

@Composable
private fun SearchScreen(state: MainUiState, onRegion: (BusRegion) -> Unit, onQuery: (String) -> Unit, onSearch: () -> Unit, onStop: (BusStop) -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("정류장 검색", onBack)
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BusRegion.entries.forEach { region -> FilterChip(selected = state.region == region, onClick = { onRegion(region) }, label = { Text(if (region == BusRegion.SEOUL) "서울" else "경기") }) }
            }
            OutlinedTextField(
                value = state.query, onValueChange = onQuery, modifier = Modifier.fillMaxWidth(),
                label = { Text("정류장 이름 또는 번호") }, singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                trailingIcon = { TextButton(onClick = onSearch) { Text("검색") } },
            )
            ErrorText(state.error)
        }
        when {
            state.loading -> LoadingBox()
            state.searched && state.stops.isEmpty() && state.error == null -> EmptyBox("검색 결과가 없어요.")
            else -> LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.stops, key = { "${it.region}:${it.id}" }) { stop ->
                    ResultCard(onClick = { onStop(stop) }) {
                        Text(stop.name, fontWeight = FontWeight.Bold)
                        Text(listOfNotNull(stop.publicNumber, stop.direction).joinToString(" · ").ifBlank { "번호·방향 정보 없음" }, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun RouteScreen(state: MainUiState, onRoute: (BusRoute) -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("버스 노선 선택", onBack)
        state.selectedStop?.let { Text("${it.name} · ${it.publicNumber ?: "번호 없음"}", modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp), fontWeight = FontWeight.SemiBold) }
        ErrorText(state.error, Modifier.padding(horizontal = 20.dp))
        when {
            state.loading -> LoadingBox()
            state.routes.isEmpty() && state.error == null -> EmptyBox("이 정류장을 경유하는 노선이 없어요.")
            else -> LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.routes, key = { "${it.id}:${it.stopOrder}" }) { route ->
                    ResultCard(onClick = { onRoute(route) }) {
                        Text("${route.number}번", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(route.direction?.let { "$it 방향 · 정류장 순번 ${route.stopOrder}" } ?: "정류장 순번 ${route.stopOrder}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun NameScreen(state: MainUiState, onSave: (String) -> Unit, onBack: () -> Unit) {
    var label by remember { mutableStateOf("") }
    FormColumn("즐겨찾기 이름", onBack) {
        Text("${state.selectedRoute?.number}번 · ${state.selectedStop?.name}", fontWeight = FontWeight.Bold)
        Text(state.selectedRoute?.direction?.let { "$it 방향" } ?: "방향 정보 없음")
        OutlinedTextField(label, { label = it }, label = { Text("예: 집 앞 버스") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        ErrorText(state.error)
        Button(onClick = { onSave(label) }, modifier = Modifier.fillMaxWidth()) { Text("등록하고 도착정보 보기") }
    }
}

@Composable
private fun ArrivalScreen(state: MainUiState, onRefresh: () -> Unit, onBack: () -> Unit) {
    val favorite = state.selectedFavorite
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("실시간 도착정보", onBack)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                Text(favorite?.label.orEmpty(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("${favorite?.route?.number}번 · ${favorite?.stop?.name}")
                Text(favorite?.route?.direction?.let { "$it 방향" } ?: "방향 정보 없음", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("실제 중계 API 데이터", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            if (state.loading) item { LoadingBox() }
            state.error?.let { item { StatusCard("API 연결 오류", it) } }
            state.arrival?.let { snapshot -> item { ArrivalCard(snapshot) } }
            item { Button(onClick = onRefresh, enabled = !state.loading, modifier = Modifier.fillMaxWidth()) { Text("새로고침") } }
        }
    }
}

@Composable
private fun ArrivalCard(snapshot: ArrivalSnapshot) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (snapshot.status == ArrivalStatus.NO_SERVICE) {
                Text("현재 제공되는 도착정보가 없어요.", fontWeight = FontWeight.Bold)
            } else {
                Text("이번 버스  ${etaText(snapshot.first?.remainingSeconds)}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                Text(snapshot.first?.vehicleId?.let { "차량 ID $it" } ?: "차량 ID 정보 없음", style = MaterialTheme.typography.bodySmall)
                HorizontalDivider()
                Text(snapshot.second?.let { "다음 버스  ${etaText(it.remainingSeconds)}" } ?: "다음 버스 정보 없음", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                snapshot.second?.vehicleId?.let { Text("차량 ID $it", style = MaterialTheme.typography.bodySmall) }
                val first = snapshot.first?.remainingSeconds
                val second = snapshot.second?.remainingSeconds
                if (first != null && second != null && second >= first) Text("두 버스 간격  ${etaText(second - first)}")
            }
            Text("마지막 앱 조회: ${snapshot.fetchedAt.replace('T', ' ').take(19)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun etaText(seconds: Int?): String = if (seconds == null || seconds <= 0) "정보 없음" else {
    val minutes = ceil(seconds / 60.0).toInt()
    if (minutes <= 1) "약 1분 이내" else "약 ${minutes}분"
}

@Composable
private fun FormColumn(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(title, onBack)
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp), content = content)
    }
}

@Composable private fun ScreenHeader(title: String, onBack: () -> Unit) = Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
    TextButton(onClick = onBack) { Text("‹ 뒤로") }
    Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
}

@Composable private fun ResultCard(onClick: () -> Unit, content: @Composable ColumnScope.() -> Unit) = Card(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(16.dp)) { Column(Modifier.padding(16.dp), content = content) }

@Composable private fun StatusCard(title: String, body: String, action: (() -> Unit)? = null) = Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = AchachaYellow.copy(alpha = 0.16f)), shape = RoundedCornerShape(18.dp)) {
    Column(Modifier.padding(18.dp)) { Text(title, fontWeight = FontWeight.Bold); Text(body, modifier = Modifier.padding(top = 5.dp)); action?.let { TextButton(onClick = it, modifier = Modifier.align(Alignment.End)) { Text("설정하기") } } }
}

@Composable private fun ErrorText(error: String?, modifier: Modifier = Modifier) { error?.let { Text(it, modifier = modifier, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) } }
@Composable private fun LoadingBox() = Box(Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
@Composable private fun EmptyBox(text: String) = Box(Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) { Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant) }

@Preview(showBackground = true, widthDp = 360, heightDp = 780)
@Composable
private fun HomePreview() {
    AchachaTheme(darkTheme = false) {
        HomeContent(MainUiState(), {}, {}, { _, _ -> }, {}, {})
    }
}
