import pathlib, re
UI = pathlib.Path('app/src/main/java/com/v2ray/ang/ui/mobile')

def sub(path, pattern, repl, count=1, flags=0):
    t = path.read_text(encoding='utf-8')
    t, n = re.subn(pattern, repl, t, flags=flags)
    assert n >= count, (path.name, pattern, n)
    path.write_text(t, encoding='utf-8')

def lit(path, old, new):
    sub(path, re.escape(old), lambda m: new)

def imports(path, *names):
    t = path.read_text(encoding='utf-8')
    add = ''.join('import %s\n' % n for n in names if 'import %s\n' % n not in t)
    path.write_text(t.replace('\nimport ', '\n' + add + 'import ', 1), encoding='utf-8')

# 1) theme
theme = UI / 'compose/Theme.kt'
dark = dict(primary='2EE59D', onPrimary='03150D', primaryContainer='143D2C', onPrimaryContainer='BFFFE2',
    secondary='FF6FAE', background='06120E', onBackground='EAFFF4', surface='06120E', onSurface='EAFFF4',
    surfaceVariant='17372A', onSurfaceVariant='A3CDB9', outlineVariant='1F4534', surfaceTint='2EE59D',
    surfaceContainerLowest='040D0A', surfaceContainerLow='0A1B14', surfaceContainer='0C1F18',
    surfaceContainerHigh='112A20', surfaceContainerHighest='17372A')
t = theme.read_text(encoding='utf-8')
a = t.index('private val DarkColor'); b = t.index('// Semantic Colors')
block = t[a:b]
for k, v in dark.items():
    block, n = re.subn(r'(\n\s*%s = )Color\(0x[0-9A-Fa-f]+\)' % k, r'\g<1>Color(0xFF%s)' % v, block)
    assert n == 1, k
theme.write_text(t[:a] + block + t[b:], encoding='utf-8')
for k, v in dict(colorPing='2EE59D', colorConfigType='FF6FAE', colorFabActive='2EE59D', colorFabInactiveDark='2F5A48').items():
    sub(theme, r'(val %s = )Color\(0x[0-9A-Fa-f]+\)' % k, r'\g<1>Color(0xFF%s)' % v)
lit(theme, 'PREF_UI_MODE_NIGHT, "0") ?: "0"', 'PREF_UI_MODE_NIGHT, "2") ?: "2"')
for f in pathlib.Path('app/src/main/java').rglob('*.kt'):
    s = f.read_text(encoding='utf-8')
    s2 = re.sub(r'(PREF_DYNAMIC_COLOR,\s*)true', r'\1false', s)
    if s2 != s:
        f.write_text(s2, encoding='utf-8')

# 2) rounded server cards with colored ping
pager = UI / 'main/component/MainServerPager.kt'
lit(pager, '''    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)''', '''    Row(
        modifier = Modifier
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = if (isSelected) 0.9f else 0.18f), RoundedCornerShape(20.dp))
            .fillMaxWidth()
            .height(IntrinsicSize.Min)''')
lit(pager, 'color = if (row.testDelayMillis < 0L) colorPingRed else colorPing,', '''color = when {
                        row.testDelayMillis < 0L -> colorPingRed
                        row.testDelayMillis < 400L -> colorPing
                        row.testDelayMillis < 1000L -> Color(0xFFFFD166)
                        else -> Color(0xFFFF9F43)
                    },''')
sub(pager, r'(?<!fun )(?<!\.)\bItemDivider\(\)', 'Spacer(Modifier.height(0.dp))')
imports(pager, 'androidx.compose.foundation.border', 'androidx.compose.foundation.shape.RoundedCornerShape', 'androidx.compose.ui.graphics.Color')

# 3) big animated connect button + 4) live speed
bar = UI / 'main/component/MainBottomBar.kt'
lit(bar, 'private val KNOB_SIZE = 56.dp', 'private val KNOB_SIZE = 76.dp')
lit(bar, '\nfun MainBottomBar(', '\nprivate fun MainBottomTrack(')
lit(bar, '                FloatingActionButton(\n', '''                val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(tween(durationMillis = 1600), RepeatMode.Restart),
                    label = "ring"
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = knobInset)
                        .size(KNOB_SIZE)
                        .graphicsLayer {
                            val s = 1f + pulse * if (isRunning) 0.5f else 0.22f
                            scaleX = s
                            scaleY = s
                            alpha = (1f - pulse) * if (isRunning) 0.6f else 0.35f
                        }
                        .background(Color(0xFF2EE59D), CircleShape)
                )
                FloatingActionButton(
''')
lit(bar, 'tint = Color.White,', 'tint = if (isRunning) Color(0xFF03150D) else Color.White,')
lit(bar, '.size(24.dp)\n                            .graphicsLayer', '.size(34.dp)\n                            .graphicsLayer')
bar.write_text(bar.read_text(encoding='utf-8') + '''
@Composable
fun MainBottomBar(
    displayText: String,
    isRunning: Boolean,
    isDarkTheme: Boolean,
    onAction: (MainAction) -> Unit,
    modifier: Modifier = Modifier
) {
    var down by remember { mutableLongStateOf(0L) }
    var up by remember { mutableLongStateOf(0L) }
    LaunchedEffect(isRunning) {
        down = 0L
        up = 0L
        if (isRunning) {
            // all traffic of this app, which includes the proxy core
            val uid = android.os.Process.myUid()
            var rx = android.net.TrafficStats.getUidRxBytes(uid)
            var tx = android.net.TrafficStats.getUidTxBytes(uid)
            while (true) {
                delay(1000)
                val newRx = android.net.TrafficStats.getUidRxBytes(uid)
                val newTx = android.net.TrafficStats.getUidTxBytes(uid)
                down = (newRx - rx).coerceAtLeast(0L)
                up = (newTx - tx).coerceAtLeast(0L)
                rx = newRx
                tx = newTx
            }
        }
    }
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (isRunning) {
            Text(
                text = "\\u2193 " + speedLabel(down) + "     \\u2191 " + speedLabel(up),
                color = Color(0xFF2EE59D),
                style = MaterialTheme.typography.titleSmall.copy(textDirection = TextDirection.Ltr),
                modifier = Modifier
                    .background(Color(0xE6112A20), CircleShape)
                    .padding(horizontal = 18.dp, vertical = 7.dp)
            )
        }
        MainBottomTrack(displayText, isRunning, isDarkTheme, onAction)
    }
}

private fun speedLabel(bytes: Long): String =
    if (bytes >= 1_048_576L) String.format(java.util.Locale.US, "%.1f MB/s", bytes / 1_048_576.0)
    else (bytes / 1024L).toString() + " KB/s"
''', encoding='utf-8')
imports(bar, *['androidx.compose.animation.core.' + n for n in ('RepeatMode', 'animateFloat', 'infiniteRepeatable', 'rememberInfiniteTransition')],
    'androidx.compose.foundation.layout.Column', 'androidx.compose.runtime.mutableLongStateOf',
    'androidx.compose.ui.text.style.TextDirection', 'kotlinx.coroutines.delay')
print('UI patched')

# 5) completely new home screen; the old list lives in a full screen sheet
import shutil
comp = UI / 'main/component'
shutil.copy(pathlib.Path(__file__).parent / 'CactusHome.kt', comp / 'CactusHome.kt')
screen = comp / 'MainScreen.kt'
s = screen.read_text(encoding='utf-8')
start = s.index('        Scaffold(\n')
end = s.index('\n        }\n    }\n}', start) + len('\n        }')
old = s[start:end]
topbar = old[old.index('topBar = {\n') + 11:old.index('\n            },\n            floatingActionButton')]
body = old[old.index('if (groups.isNotEmpty()) {'):old.index('                MainBottomBar(')].rstrip()
body, n = re.subn(r'\.padding\(\s*start = innerPadding.*?\n\s*\)\n', '\n', body, flags=re.S)
assert n == 1
body = body.replace('bottom = bottomBarHeight + 8.dp', 'bottom = 24.dp')
topbar = topbar.replace('onMenuClick = { scope.launch { drawerState.open() } },',
    'onMenuClick = { close(); scope.launch { drawerState.open() } },')
new = '''        CactusHome(
            isRunning = isRunning,
            status = displayText,
            selectedGuid = selectedGuid,
            onAction = onAction,
            onMenu = { scope.launch { drawerState.open() } },
        ) { close ->
            Column(Modifier.fillMaxSize()) {
''' + topbar + '\n                ' + body + '''
            }
        }'''
screen.write_text(s[:start] + new + s[end:], encoding='utf-8')
print('new home installed')

# 6) every build gets a higher version, so it installs over the previous one
import os
run = int(os.environ.get('GITHUB_RUN_NUMBER', '1'))
gradle = pathlib.Path('app/build.gradle.kts')
sub(gradle, r'versionCode = (\d+)', lambda m: 'versionCode = %d' % (int(m[1]) + run))
sub(gradle, r'versionName = "([0-9.]+)"', lambda m: 'versionName = "%s.%d"' % (m[1], run))
print('version bumped, run', run)
