package com.example.fastlaunch

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.fastlaunch.ui.theme.FastLaunchTheme
import com.google.accompanist.drawablepainter.rememberDrawablePainter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FastLaunchTheme {
                LauncherScreen(packageManager = packageManager)
            }
        }
    }
}

@Composable
fun LauncherScreen(
    modifier: Modifier = Modifier,
    packageManager: PackageManager,
    viewModel: MainViewModel = viewModel()
) {
    val searchText by viewModel.searchText.collectAsState()
    val apps by viewModel.apps.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.loadApps(packageManager)
    }

    Column(modifier = modifier.fillMaxSize()) {
        OutlinedTextField(
            value = searchText,
            onValueChange = viewModel::onSearchTextChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(5),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            reverseLayout = true
        ) {
            items(apps) { app ->
                Column(
                    modifier = Modifier
                        .clickable {
                            val launchIntent = packageManager.getLaunchIntentForPackage(app.packageName.toString())
                            if (launchIntent != null) {
                                context.startActivity(launchIntent)
                            }
                        }
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = rememberDrawablePainter(drawable = app.icon),
                        contentDescription = app.label.toString(),
                        modifier = Modifier.size(64.dp)
                    )
                    Text(text = app.label.toString())
                }
            }
        }

        val keyboardRows = listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")

        Column(modifier = Modifier
            .fillMaxWidth()
            .padding(2.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                keyboardRows[0].forEach { char ->
                    Button(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 1.dp),
                        contentPadding = PaddingValues(0.dp),
                        onClick = { viewModel.onSearchTextChange(TextFieldValue(searchText.text + char)) }
                    ) {
                        Text(char.toString())
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Spacer(Modifier.weight(0.5f))
                keyboardRows[1].forEach { char ->
                    Button(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 1.dp),
                        contentPadding = PaddingValues(0.dp),
                        onClick = { viewModel.onSearchTextChange(TextFieldValue(searchText.text + char)) }
                    ) {
                        Text(char.toString())
                    }
                }
                Spacer(Modifier.weight(0.5f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Spacer(Modifier.weight(1.5f))
                keyboardRows[2].forEach { char ->
                    Button(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 1.dp),
                        contentPadding = PaddingValues(0.dp),
                        onClick = { viewModel.onSearchTextChange(TextFieldValue(searchText.text + char)) }
                    ) {
                        Text(char.toString())
                    }
                }
                Spacer(Modifier.weight(1.5f))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Button(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 2.dp),
                    onClick = { viewModel.onSearchTextChange(TextFieldValue("")) }
                ) {
                    Text("Reset")
                }
                Button(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 2.dp),
                    onClick = {
                        val currentText = searchText.text
                        if (currentText.isNotEmpty()) {
                            viewModel.onSearchTextChange(TextFieldValue(currentText.dropLast(1)))
                        }
                    }
                ) {
                    Text("<ـ")
                }
            }
        }
    }
}

class MainViewModel : ViewModel() {
    private val _searchText = MutableStateFlow(TextFieldValue(""))
    val searchText: StateFlow<TextFieldValue> = _searchText.asStateFlow()

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    private var allApps: List<AppInfo> = emptyList()

    fun onSearchTextChange(text: TextFieldValue) {
        _searchText.value = text
        viewModelScope.launch {
            _apps.update {
                allApps.filter {
                    it.label.toString().contains(text.text, ignoreCase = true)
                }
            }
        }
    }

    fun loadApps(packageManager: PackageManager) {
        viewModelScope.launch {
            val intent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolveInfoList = packageManager.queryIntentActivities(intent, 0)
            allApps = resolveInfoList.map { resolveInfo ->
                AppInfo(
                    label = resolveInfo.loadLabel(packageManager),
                    packageName = resolveInfo.activityInfo.packageName,
                    icon = resolveInfo.loadIcon(packageManager)
                )
            }.sortedBy { it.label.toString() }
            _apps.value = allApps
        }
    }
}
