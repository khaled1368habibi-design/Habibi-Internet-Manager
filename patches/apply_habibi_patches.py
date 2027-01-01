from pathlib import Path

ROOT = Path("app/src/main/kotlin/com/rangandale/appthrottler")

def patch(path, old, new):
    p = ROOT / path
    s = p.read_text(encoding="utf-8")
    if old not in s:
        raise SystemExit(f"Patch anchor not found in {p}: {old[:90]!r}")
    p.write_text(s.replace(old, new, 1), encoding="utf-8")

daily_store = r'''package com.habibi.internetmanager.vpn

import android.content.Context
import android.content.SharedPreferences
import com.habibi.internetmanager.vpn.flow.AppTotals
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** On-device daily byte totals for apps routed through the VPN. */
object DailyUsageStore {
    private const val PREFS = "habibi_daily_usage"
    private const val DAY_KEY = "_day"
    private val lock = Any()
    private var prefs: SharedPreferences? = null
    private val previousSessionBytes = HashMap<Int, Long>()

    fun configure(context: Context) = synchronized(lock) {
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        ensureToday()
        previousSessionBytes.clear()
    }

    fun beginSession() = synchronized(lock) {
        previousSessionBytes.clear()
        ensureToday()
    }

    fun record(totals: List<AppTotals>) = synchronized(lock) {
        val store = prefs ?: return
        ensureToday()
        val edit = store.edit()
        var changed = false
        for (app in totals) {
            val current = (app.bytesUp + app.bytesDown).coerceAtLeast(0L)
            val previous = previousSessionBytes[app.uid] ?: 0L
            val delta = (current - previous).coerceAtLeast(0L)
            if (delta > 0L) {
                val key = "uid_${app.uid}"
                edit.putLong(key, store.getLong(key, 0L) + delta)
                changed = true
            }
            previousSessionBytes[app.uid] = current
        }
        if (changed) edit.apply()
    }

    fun bytes(uid: Int): Long = synchronized(lock) {
        ensureToday()
        prefs?.getLong("uid_$uid", 0L) ?: 0L
    }

    fun readBytes(context: Context, uid: Int): Long = synchronized(lock) {
        if (prefs == null) prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        ensureToday()
        prefs?.getLong("uid_$uid", 0L) ?: 0L
    }

    private fun ensureToday() {
        val store = prefs ?: return
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        if (store.getString(DAY_KEY, null) != today) {
            store.edit().clear().putString(DAY_KEY, today).apply()
        }
    }
}
'''
(ROOT / "vpn" / "DailyUsageStore.kt").write_text(daily_store, encoding="utf-8")

patch("domain/model/ThrottleConfig.kt",
'''    /** Name of the profile [throttle] was copied from, for display. */
    val throttleName: String? = null,
) {
    val isDefault: Boolean get() = !block && throttle == null
}''',
'''    /** Name of the profile [throttle] was copied from, for display. */
    val throttleName: String? = null,
    /** Daily combined upload/download limit in bytes; zero means unlimited. */
    val dailyLimitBytes: Long = 0L,
) {
    val isDefault: Boolean get() = !block && throttle == null && dailyLimitBytes <= 0L
}''')

patch("vpn/flow/FlowPolicy.kt",
'''    blockedDomains: Collection<String> = emptyList(),
) {''',
'''    blockedDomains: Collection<String> = emptyList(),
    private val dailyUsageBytes: (Int) -> Long = { 0L },
) {''')

patch("vpn/flow/FlowPolicy.kt",
'''    val hasRules: Boolean get() = rulesByUid.values.any { it.block } || domains.isNotEmpty()''',
'''    val hasRules: Boolean get() = rulesByUid.values.any { it.block || it.dailyLimitBytes > 0L } || domains.isNotEmpty()''')

patch("vpn/flow/FlowPolicy.kt",
'''        val rule = rulesByUid[uid] ?: return null
        if (!rule.block) return null''',
'''        val rule = rulesByUid[uid] ?: return null
        if (rule.dailyLimitBytes > 0L && dailyUsageBytes(uid) >= rule.dailyLimitBytes) {
            return "Daily data limit reached"
        }
        if (!rule.block) return null''')

patch("vpn/ThrottleVpnService.kt",
'''    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()''',
'''    override fun onCreate() {
        super.onCreate()
        DailyUsageStore.configure(this)
        createNotificationChannel()''')

patch("vpn/ThrottleVpnService.kt",
'''            val bytesIn = TrafficCounters.totalBytesIn
            val bytesOut = TrafficCounters.totalBytesOut''',
'''            DailyUsageStore.record(FlowRegistry.appTotals())
            val bytesIn = TrafficCounters.totalBytesIn
            val bytesOut = TrafficCounters.totalBytesOut''')

patch("vpn/ThrottleVpnService.kt",
'''        TrafficCounters.reset()
        FlowRegistry.reset()
        val uids = uidsOf(config.selectedApps)''',
'''        TrafficCounters.reset()
        FlowRegistry.reset()
        DailyUsageStore.beginSession()
        val uids = uidsOf(config.selectedApps)''')

patch("vpn/ThrottleVpnService.kt",
'''        val newPolicy = FlowPolicy(rulesByUid, config.blockedDomains)''',
'''        val newPolicy = FlowPolicy(rulesByUid, config.blockedDomains) { uid ->
            DailyUsageStore.bytes(uid)
        }''')

patch("presentation/ui/screens/AppListScreen.kt",
'''    FlowRow(
        modifier = Modifier.padding(start = 52.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {''',
'''    Column(
        modifier = Modifier.padding(start = 52.dp, end = 4.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        var quotaText by remember(rule.packageName, rule.dailyLimitBytes) {
            mutableStateOf(if (rule.dailyLimitBytes > 0L) (rule.dailyLimitBytes / (1024L * 1024L)).toString() else "")
        }
        OutlinedTextField(
            value = quotaText,
            onValueChange = { value ->
                val digits = value.filter(Char::isDigit).take(7)
                quotaText = digits
                val megabytes = digits.toLongOrNull() ?: 0L
                onRuleChange { it.copy(dailyLimitBytes = megabytes * 1024L * 1024L) }
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Daily limit (MB; blank = unlimited)") },
            singleLine = true,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {''')

patch("presentation/ui/screens/AppListScreen.kt",
'''        }
    }
}

@Composable
private fun AppHeader''',
'''        }
        }
    }
}

@Composable
private fun AppHeader''')


patch("presentation/ui/screens/AppListScreen.kt",
'''import androidx.compose.ui.unit.dp
''',
'''import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import com.habibi.internetmanager.vpn.DailyUsageStore
''')

patch("presentation/ui/screens/AppListScreen.kt",
'''    Column(
        modifier = Modifier.padding(start = 52.dp, end = 4.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        var quotaText''',
'''    val context = LocalContext.current
    var usedTodayBytes by remember(rule.packageName) { mutableStateOf(0L) }
    LaunchedEffect(rule.packageName) {
        val uid = runCatching { context.packageManager.getApplicationInfo(rule.packageName, 0).uid }.getOrNull()
        if (uid != null) {
            while (true) {
                usedTodayBytes = DailyUsageStore.readBytes(context, uid)
                delay(5000)
            }
        }
    }
    Column(
        modifier = Modifier.padding(start = 52.dp, end = 4.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        var quotaText''')

patch("presentation/ui/screens/AppListScreen.kt",
'''            singleLine = true,
        )
        FlowRow(''',
'''            singleLine = true,
        )
        val usedMb = usedTodayBytes / (1024L * 1024L)
        val remainingMb = if (rule.dailyLimitBytes > 0L) {
            ((rule.dailyLimitBytes - usedTodayBytes).coerceAtLeast(0L) / (1024L * 1024L))
        } else null
        Text(
            text = if (remainingMb == null) "Used today: $usedMb MB" else "Used today: $usedMb MB · remaining: $remainingMb MB",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(''')

patch("vpn/ThrottleVpnService.kt",
'''    private fun recordSessionSummary(startTimeMs: Long, profileName: String) {
        val endTimeMs = System.currentTimeMillis()''',
'''    private fun recordSessionSummary(startTimeMs: Long, profileName: String) {
        DailyUsageStore.record(FlowRegistry.appTotals())
        val endTimeMs = System.currentTimeMillis()''')

test_path = Path("app/src/test/kotlin/com/rangandale/appthrottler/vpn/flow/DailyQuotaPolicyTest.kt")
test_path.parent.mkdir(parents=True, exist_ok=True)
test_path.write_text("""package com.habibi.internetmanager.vpn.flow

import com.habibi.internetmanager.domain.model.AppRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DailyQuotaPolicyTest {
    @Test
    fun blocksAppAtDailyLimit() {
        val policy = FlowPolicy(mapOf(42 to AppRule("test.app", dailyLimitBytes = 100L)), emptyList()) { 100L }
        assertEquals("Daily data limit reached", policy.blockReason(42))
    }

    @Test
    fun allowsAppBelowDailyLimit() {
        val policy = FlowPolicy(mapOf(42 to AppRule("test.app", dailyLimitBytes = 100L)), emptyList()) { 99L }
        assertNull(policy.blockReason(42))
    }
}
""", encoding="utf-8")

print("Habibi daily quota and usage display patch applied.")
