package com.miaomiao.ledger.ui

import android.content.Intent
import android.media.MediaPlayer
import android.provider.Settings
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.miaomiao.ledger.R
import com.miaomiao.ledger.automation.LedgerNotifications
import com.miaomiao.ledger.data.BudgetSettings
import com.miaomiao.ledger.data.CatMood
import com.miaomiao.ledger.data.EntryType
import com.miaomiao.ledger.data.LedgerCategory
import com.miaomiao.ledger.data.LedgerEntry
import com.miaomiao.ledger.data.LedgerState
import com.miaomiao.ledger.data.LedgerStore
import com.miaomiao.ledger.data.PendingPayment
import com.miaomiao.ledger.data.PetState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToLong

private val Pink = Color(0xFFED6F93)
private val DeepRose = Color(0xFF8F3F58)
private val Paper = Color(0xFFFFFAFD)
private val SoftPink = Color(0xFFFFE8EF)
private val PalePink = Color(0xFFFFF4F8)
private val Mint = Color(0xFFBFEADB)
private val Cream = Color(0xFFFFF0B8)
private val Lavender = Color(0xFFE9DDFC)
private val Sky = Color(0xFFD8EEF8)
private val TextMuted = Color(0xFF9A7884)

private val Accounts = listOf("微信", "支付宝", "银行卡", "现金")
private val DateFormatter = DateTimeFormatter.ofPattern("MM.dd HH:mm")

private val OutfitCatalog = listOf(
    PetOutfit("pink_bow", "粉蝴蝶结", 0, OutfitKind.Bow, Color(0xFFFF92BA), Color(0xFFFCE7F2)),
    PetOutfit("cream_scarf", "奶油围巾", 12, OutfitKind.Scarf, Color(0xFFFFDCC2), Color(0xFFF7C99B)),
    PetOutfit("star_cape", "星星披风", 24, OutfitKind.Cape, Color(0xFFF4E1FF), Color(0xFFC49AF0)),
    PetOutfit("blue_hood", "蓝色连帽", 36, OutfitKind.Hood, Color(0xFFD6EEFF), Color(0xFF7AB7E8)),
)

private enum class PetAction {
    Idle,
    Happy,
    Hungry,
    Sleep,
    Roll,
    Eat,
    Beg,
}

private enum class OutfitKind {
    Bow,
    Scarf,
    Cape,
    Hood,
}

private data class PetOutfit(
    val id: String,
    val name: String,
    val priceCoins: Int,
    val kind: OutfitKind,
    val primary: Color,
    val accent: Color,
)

@Composable
fun MiaomiaoLedgerApp() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val store = remember { LedgerStore(context.applicationContext) }
    var appState by remember { mutableStateOf(store.load()) }
    var tab by remember { mutableStateOf(AppTab.Home) }
    var catMood by remember { mutableStateOf(CatMood.Neutral) }
    var petAction by remember { mutableStateOf(PetAction.Idle) }
    var editingEntry by remember { mutableStateOf<LedgerEntry?>(null) }
    var editingPending by remember { mutableStateOf<PendingPayment?>(null) }
    var pendingDelete by remember { mutableStateOf<LedgerEntry?>(null) }

    LaunchedEffect(petAction) {
        if (petAction != PetAction.Idle && petAction != PetAction.Sleep) {
            delay(2200)
            petAction = PetAction.Idle
        }
    }

    DisposableEffect(lifecycleOwner, store) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                appState = store.load()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun persist(next: LedgerState) {
        appState = next
        store.save(next)
    }

    fun maybeWarnBudget(entries: List<LedgerEntry>, budget: BudgetSettings) {
        val today = LocalDate.now()
        val monthExpense = entries.monthExpense(today)
        val todayExpense = entries.dayExpense(today)
        val progress = monthExpense.toFloat() / budget.monthlyBudgetCents.coerceAtLeast(1)
        val message = when {
            progress > 1f -> "本月已经超出预算 ${formatMoney(monthExpense - budget.monthlyBudgetCents)}，小猫轻轻拉住你。"
            progress >= budget.warningPercent / 100f -> "本月预算已经用到 ${budget.warningPercent}% 附近啦，慢一点也很好。"
            todayExpense > budget.dailyReferenceCents -> "今天支出已超过每日参考 ${formatMoney(budget.dailyReferenceCents)}。"
            else -> null
        }
        if (message != null) {
            LedgerNotifications.show(context.applicationContext, 2201, "喵喵账本提醒", message)
        }
    }

    fun saveEntry(entry: LedgerEntry, fromPendingId: Long? = null) {
        val entries = (appState.entries.filterNot { it.id == entry.id } + entry).sortedByDescending { it.createdAt }
        val pending = if (fromPendingId == null) appState.pendingPayments else appState.pendingPayments.filterNot { it.id == fromPendingId }
        val rewardFish = if (entry.type == EntryType.Expense) 1 else 0
        persist(
            appState.copy(
                entries = entries,
                pendingPayments = pending,
                pet = appState.pet.copy(
                    fish = appState.pet.fish + rewardFish,
                    coins = appState.pet.coins + 5,
                    intimacy = appState.pet.intimacy + 1,
                    lastTouchedAt = System.currentTimeMillis(),
                ),
            ),
        )
        maybeWarnBudget(entries, appState.budget)
        catMood = if (entry.type == EntryType.Expense) CatMood.Happy else CatMood.Confirm
        editingEntry = null
        editingPending = null
        tab = AppTab.Home
    }

    fun confirmPending(payment: PendingPayment) {
        saveEntry(payment.toEntry(), payment.id)
    }

    fun ignorePending(payment: PendingPayment) {
        persist(appState.copy(pendingPayments = appState.pendingPayments.filterNot { it.id == payment.id }))
        catMood = CatMood.Neutral
    }

    fun deleteEntry(entry: LedgerEntry) {
        persist(appState.copy(entries = appState.entries.filterNot { it.id == entry.id }))
        pendingDelete = null
        catMood = CatMood.Worried
    }

    fun updateCategories(next: List<LedgerCategory>) {
        persist(appState.copy(categories = next.normalizedCategories()))
    }

    MaterialTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(SoftPink, Paper, Color.White))),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp)
                    .padding(top = 22.dp, bottom = 84.dp),
            ) {
                Crossfade(
                    targetState = tab,
                    animationSpec = tween(240),
                    label = "tab-switch",
                ) { currentTab ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                    ) {
                    when (currentTab) {
                        AppTab.Home -> HomeScreen(
                            state = appState,
                            catMood = catMood,
                            petAction = petAction,
                            onAddClick = {
                                editingEntry = null
                                editingPending = null
                                tab = AppTab.Entry
                            },
                            onConfirmPending = ::confirmPending,
                            onEditPending = {
                                editingPending = it
                                editingEntry = it.toEntry()
                                tab = AppTab.Entry
                            },
                            onIgnorePending = ::ignorePending,
                            onEdit = {
                                editingEntry = it
                                editingPending = null
                                tab = AppTab.Entry
                            },
                            onDelete = { pendingDelete = it },
                            onPetTap = {
                                playCatSound(context)
                                catMood = CatMood.Happy
                                petAction = PetAction.Happy
                                persist(
                                    appState.copy(
                                        pet = appState.pet.copy(
                                            intimacy = appState.pet.intimacy + 1,
                                            lastTouchedAt = System.currentTimeMillis(),
                                        ),
                                    ),
                                )
                            },
                        )

                        AppTab.Entry -> EntryScreen(
                            initialEntry = editingEntry,
                            pendingSource = editingPending,
                            categories = appState.categories,
                            onCancel = {
                                editingEntry = null
                                editingPending = null
                                tab = AppTab.Home
                            },
                            onSaved = { saveEntry(it, editingPending?.id) },
                        )

                        AppTab.Pet -> PetScreen(
                            pet = appState.pet,
                            catMood = catMood,
                            petAction = petAction,
                            onMoodChange = { catMood = it },
                            onPetTap = {
                                playCatSound(context)
                                catMood = CatMood.Happy
                                petAction = PetAction.Happy
                                persist(
                                    appState.copy(
                                        pet = appState.pet.copy(
                                            intimacy = appState.pet.intimacy + 1,
                                            lastTouchedAt = System.currentTimeMillis(),
                                        ),
                                    ),
                                )
                            },
                            onFeed = {
                                if (appState.pet.fish > 0) {
                                    playCatSound(context)
                                    petAction = PetAction.Eat
                                    persist(
                                        appState.copy(
                                            pet = appState.pet.copy(
                                                fish = appState.pet.fish - 1,
                                                intimacy = appState.pet.intimacy + 2,
                                                fedCount = appState.pet.fedCount + 1,
                                                lastFedAt = System.currentTimeMillis(),
                                                lastTouchedAt = System.currentTimeMillis(),
                                            ),
                                        ),
                                    )
                                    catMood = CatMood.Eating
                                } else {
                                    petAction = PetAction.Hungry
                                    catMood = CatMood.Sad
                                }
                            },
                            onSleep = {
                                petAction = PetAction.Sleep
                                catMood = CatMood.Neutral
                            },
                            onRoll = {
                                petAction = PetAction.Roll
                                playCatSound(context)
                                catMood = CatMood.Happy
                                persist(appState.copy(pet = appState.pet.copy(lastTouchedAt = System.currentTimeMillis())))
                            },
                            onBuyOutfit = { outfit ->
                                val catalog = OutfitCatalog.firstOrNull { it.id == outfit } ?: return@PetScreen
                                if (appState.pet.coins >= catalog.priceCoins) {
                                    petAction = PetAction.Happy
                                    persist(
                                        appState.copy(
                                            pet = appState.pet.copy(
                                                coins = appState.pet.coins - catalog.priceCoins,
                                                clothes = appState.pet.clothes + 1,
                                                ownedOutfits = (appState.pet.ownedOutfits + catalog.id).distinct(),
                                                currentOutfit = catalog.id,
                                                lastTouchedAt = System.currentTimeMillis(),
                                            ),
                                        ),
                                    )
                                } else {
                                    catMood = CatMood.Worried
                                }
                            },
                            onWearOutfit = { outfit ->
                                if (appState.pet.ownedOutfits.contains(outfit)) {
                                    petAction = PetAction.Happy
                                    persist(appState.copy(pet = appState.pet.copy(currentOutfit = outfit, lastTouchedAt = System.currentTimeMillis())))
                                }
                            },
                        )

                        AppTab.Report -> ReportScreen(appState.entries, appState.budget)

                        AppTab.Settings -> SettingsScreen(
                            budget = appState.budget,
                            categories = appState.categories,
                            onBudgetSaved = {
                                persist(appState.copy(budget = it))
                                maybeWarnBudget(appState.entries, it)
                            },
                            onCategoriesChanged = ::updateCategories,
                            onOpenNotificationAccess = {
                                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                            },
                            onOpenAccessibility = {
                                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                            },
                        )
                    }
                }
            }
            }

            BottomTabs(
                selected = tab,
                onSelected = {
                    editingEntry = null
                    editingPending = null
                    tab = it
                },
                modifier = Modifier.align(Alignment.BottomCenter),
            )

            pendingDelete?.let { entry ->
                AlertDialog(
                    onDismissRequest = { pendingDelete = null },
                    title = { Text("删除这一笔吗？", color = DeepRose, fontWeight = FontWeight.Black) },
                    text = { Text("${entry.title}  ${entry.signText()}${formatMoney(entry.amountCents)}", color = TextMuted) },
                    confirmButton = {
                        Button(
                            onClick = { deleteEntry(entry) },
                            colors = ButtonDefaults.buttonColors(containerColor = Pink),
                        ) {
                            Text("删除")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { pendingDelete = null }) {
                            Text("取消", color = DeepRose)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun HomeScreen(
    state: LedgerState,
    catMood: CatMood,
    petAction: PetAction,
    onAddClick: () -> Unit,
    onConfirmPending: (PendingPayment) -> Unit,
    onEditPending: (PendingPayment) -> Unit,
    onIgnorePending: (PendingPayment) -> Unit,
    onEdit: (LedgerEntry) -> Unit,
    onDelete: (LedgerEntry) -> Unit,
    onPetTap: () -> Unit,
) {
    val today = LocalDate.now()
    val monthExpense = state.entries.monthExpense(today)
    val monthIncome = state.entries.monthIncome(today)
    val todayExpense = state.entries.dayExpense(today)
    val left = state.budget.monthlyBudgetCents - monthExpense
    val progress = monthExpense.toFloat() / state.budget.monthlyBudgetCents.coerceAtLeast(1)

    Header(title = "喵喵账本", subtitle = "${today.monthValue} 月预算 · 自动账单先确认再入账")
    Spacer(Modifier.height(12.dp))

    if (state.pendingPayments.isNotEmpty()) {
        AutoPaymentPanel(
            pendingPayments = state.pendingPayments,
            onConfirm = onConfirmPending,
            onEdit = onEditPending,
            onIgnore = onIgnorePending,
        )
        Spacer(Modifier.height(12.dp))
    }

    CardPanel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Label(if (left >= 0) "本月还可以花" else "本月已超出")
                Text(
                    text = formatMoney(abs(left)),
                    color = if (left >= 0) DeepRose else Pink,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Black,
                )
                Text(
                    text = "支出 ${formatMoney(monthExpense)} / ${formatMoney(state.budget.monthlyBudgetCents)}",
                    color = TextMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(12.dp))
                BudgetBar(progress = progress)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = budgetHint(progress, todayExpense, state.budget),
                    color = TextMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            AnimatedCatImage(
                mood = catMood,
                pet = state.pet,
                action = petAction,
                modifier = Modifier.size(120.dp),
                onClick = onPetTap,
            )
        }
    }

    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatCard("本月收入", formatMoney(monthIncome), Mint, Modifier.weight(1f))
        StatCard("今日支出", formatMoney(todayExpense), Cream, Modifier.weight(1f))
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatCard("小鱼干", "${state.pet.fish} 条", Lavender, Modifier.weight(1f))
        StatCard("金币", "${state.pet.coins} 枚", Sky, Modifier.weight(1f))
    }

    Spacer(Modifier.height(14.dp))
    Button(
        onClick = onAddClick,
        colors = ButtonDefaults.buttonColors(containerColor = Pink),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text("手动记一笔")
    }

    Spacer(Modifier.height(16.dp))
    SectionTitle("最近记录", "${state.entries.size} 笔")
    if (state.entries.isEmpty()) {
        EmptyPanel("微信/支付宝通知识别到的账单，会先出现在首页待确认区。")
    } else {
        state.entries.take(10).forEach { entry ->
            BillRow(entry = entry, onEdit = { onEdit(entry) }, onDelete = { onDelete(entry) })
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun AutoPaymentPanel(
    pendingPayments: List<PendingPayment>,
    onConfirm: (PendingPayment) -> Unit,
    onEdit: (PendingPayment) -> Unit,
    onIgnore: (PendingPayment) -> Unit,
) {
    CardPanel {
        SectionTitle("待确认自动账单", "${pendingPayments.size} 笔")
        Spacer(Modifier.height(8.dp))
        pendingPayments.take(3).forEach { payment ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(payment.title, color = DeepRose, fontWeight = FontWeight.Black)
                    Text(
                        "${payment.account} · ${payment.category} · ${payment.detectedAt.formatDate()}",
                        color = TextMuted,
                        fontSize = 12.sp,
                    )
                    Text("${payment.type.label} ${formatMoney(payment.amountCents)}", color = DeepRose, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onConfirm(payment) }, colors = ButtonDefaults.buttonColors(containerColor = Pink), modifier = Modifier.weight(1f)) {
                    Text("确认")
                }
                OutlinedButton(onClick = { onEdit(payment) }, modifier = Modifier.weight(1f)) {
                    Text("修改")
                }
                OutlinedButton(onClick = { onIgnore(payment) }, modifier = Modifier.weight(1f)) {
                    Text("忽略")
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun EntryScreen(
    initialEntry: LedgerEntry?,
    pendingSource: PendingPayment?,
    categories: List<LedgerCategory>,
    onCancel: () -> Unit,
    onSaved: (LedgerEntry) -> Unit,
) {
    var type by remember(initialEntry?.id) { mutableStateOf(initialEntry?.type ?: EntryType.Expense) }
    val categoryChoices = remember(categories, type) { categories.filter { it.type == type }.ifEmpty { categories } }
    var amount by remember(initialEntry?.id) { mutableStateOf(initialEntry?.amountCents?.toYuanText() ?: "") }
    var title by remember(initialEntry?.id) { mutableStateOf(initialEntry?.title ?: "") }
    var category by remember(initialEntry?.id) { mutableStateOf(initialEntry?.category ?: categoryChoices.firstOrNull()?.name.orEmpty()) }
    var account by remember(initialEntry?.id) { mutableStateOf(initialEntry?.account ?: "微信") }
    var note by remember(initialEntry?.id) { mutableStateOf(initialEntry?.note ?: "") }
    var error by remember(initialEntry?.id) { mutableStateOf("") }

    LaunchedEffect(type, categoryChoices) {
        if (categoryChoices.none { it.name == category }) {
            category = categoryChoices.firstOrNull()?.name.orEmpty()
        }
    }

    Header(title = if (initialEntry == null) "记一笔" else "修改账单", subtitle = if (pendingSource == null) "支出奖励小鱼干，收入奖励金币" else "来自${pendingSource.source}通知，确认后才入账")
    Spacer(Modifier.height(14.dp))

    ChoicePanel(
        title = "类型",
        choices = EntryType.entries.map { it.label },
        selected = type.label,
        onSelected = { label -> type = EntryType.entries.first { it.label == label } },
    )
    Spacer(Modifier.height(10.dp))
    CardPanel {
        Label("金额")
        OutlinedTextField(
            value = amount,
            onValueChange = { amount = it },
            singleLine = true,
            prefix = { Text("¥") },
            placeholder = { Text("例如 18.5") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        Label("这笔是什么")
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            singleLine = true,
            placeholder = { Text("午饭、奶茶、工资、退款...") },
            modifier = Modifier.fillMaxWidth(),
        )
    }

    Spacer(Modifier.height(10.dp))
    ChoicePanel(title = "分类", choices = categoryChoices.map { it.name }, selected = category, onSelected = { category = it })
    Spacer(Modifier.height(10.dp))
    ChoicePanel(title = "账户", choices = Accounts, selected = account, onSelected = { account = it })

    Spacer(Modifier.height(10.dp))
    CardPanel {
        Label("备注")
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            placeholder = { Text("可以不填") },
            modifier = Modifier.fillMaxWidth(),
        )
        if (pendingSource != null) {
            Spacer(Modifier.height(8.dp))
            Text("通知原文：${pendingSource.rawText}", color = TextMuted, fontSize = 12.sp)
        }
    }

    if (error.isNotBlank()) {
        Spacer(Modifier.height(8.dp))
        Text(error, color = Pink, fontWeight = FontWeight.Bold)
    }

    Spacer(Modifier.height(18.dp))
    Button(
        onClick = {
            val cents = amount.toCentsOrNull()
            if (cents == null || cents <= 0) {
                error = "金额要填大于 0 的数字。"
                return@Button
            }
            onSaved(
                LedgerEntry(
                    id = initialEntry?.id ?: System.currentTimeMillis(),
                    title = title.ifBlank { category.ifBlank { type.label } },
                    category = category.ifBlank { if (type == EntryType.Expense) "其他" else "其他收入" },
                    amountCents = cents,
                    type = type,
                    account = account,
                    note = note.ifBlank { pendingSource?.rawText.orEmpty() },
                    createdAt = initialEntry?.createdAt ?: System.currentTimeMillis(),
                ),
            )
        },
        colors = ButtonDefaults.buttonColors(containerColor = Pink),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(if (initialEntry == null) "保存" else "保存修改")
    }
    TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
        Text("先不记了", color = DeepRose)
    }
}

@Composable
private fun PetScreen(
    pet: PetState,
    catMood: CatMood,
    petAction: PetAction,
    onMoodChange: (CatMood) -> Unit,
    onPetTap: () -> Unit,
    onFeed: () -> Unit,
    onSleep: () -> Unit,
    onRoll: () -> Unit,
    onBuyOutfit: (String) -> Unit,
    onWearOutfit: (String) -> Unit,
) {
    Header(title = "小猫房间", subtitle = "亲密度 Lv.${pet.intimacy} · 原始猫咪形象")
    Spacer(Modifier.height(12.dp))
    CardPanel {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Brush.verticalGradient(listOf(Color.White, SoftPink, PalePink))),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedCatImage(
                mood = catMood,
                pet = pet,
                action = petAction,
                modifier = Modifier.size(260.dp),
                onClick = onPetTap,
            )
            Text(
                text = petLifeMessage(pet, catMood, petAction),
                color = DeepRose,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.8f))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            )
        }
    }
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatCard("小鱼干", "${pet.fish}", Mint, Modifier.weight(1f))
        StatCard("金币", "${pet.coins}", Cream, Modifier.weight(1f))
        StatCard("衣服", "${pet.ownedOutfits.size} 件", Lavender, Modifier.weight(1f))
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onFeed, colors = ButtonDefaults.buttonColors(containerColor = Pink), modifier = Modifier.weight(1f)) {
            Text("喂小鱼干")
        }
        OutlinedButton(onClick = onRoll, modifier = Modifier.weight(1f)) {
            Text("打滚撒娇")
        }
        OutlinedButton(onClick = onSleep, modifier = Modifier.weight(1f)) {
            Text("哄睡觉")
        }
    }
    Spacer(Modifier.height(12.dp))
    SectionTitle("情绪", catMood.label)
    CatMood.entries.chunked(3).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { mood ->
                OutlinedButton(
                    onClick = { onMoodChange(mood) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(mood.label, color = if (mood == catMood) Pink else DeepRose)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
    Spacer(Modifier.height(8.dp))
    SectionTitle("衣柜", "买了就能穿")
    OutfitCatalog.forEach { outfit ->
        OutfitCard(
            outfit = outfit,
            owned = pet.ownedOutfits.contains(outfit.id),
            wearing = pet.currentOutfit == outfit.id,
            coins = pet.coins,
            onBuy = { onBuyOutfit(outfit.id) },
            onWear = { onWearOutfit(outfit.id) },
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ReportScreen(entries: List<LedgerEntry>, budget: BudgetSettings) {
    val today = LocalDate.now()
    val monthEntries = entries.filter { it.createdAt.isSameMonth(today) }
    val monthExpense = monthEntries.filter { it.type == EntryType.Expense }.sumOf { it.amountCents }
    val monthIncome = monthEntries.filter { it.type == EntryType.Income }.sumOf { it.amountCents }
    val categoryTotals = monthEntries
        .filter { it.type == EntryType.Expense }
        .groupBy { it.category }
        .mapValues { item -> item.value.sumOf { it.amountCents } }
        .toList()
        .sortedByDescending { it.second }

    Header(title = "花费总结", subtitle = "${today.monthValue} 月 · ${monthEntries.size} 笔")
    Spacer(Modifier.height(12.dp))
    CardPanel {
        Label("本月支出")
        Text(formatMoney(monthExpense), color = DeepRose, fontSize = 42.sp, fontWeight = FontWeight.Black)
        Text(monthSummary(monthExpense, budget.monthlyBudgetCents), color = TextMuted, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        BudgetBar(progress = monthExpense.toFloat() / budget.monthlyBudgetCents.coerceAtLeast(1))
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatCard("收入", formatMoney(monthIncome), Mint, Modifier.weight(1f))
        StatCard("结余", formatMoney(monthIncome - monthExpense), Cream, Modifier.weight(1f))
    }
    Spacer(Modifier.height(12.dp))
    SectionTitle("分类排行", "支出")
    if (categoryTotals.isEmpty()) {
        EmptyPanel("记几笔以后，这里会长出你的消费地图。")
    } else {
        categoryTotals.forEach { (category, total) ->
            CategoryRow(category, total, monthExpense)
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SettingsScreen(
    budget: BudgetSettings,
    categories: List<LedgerCategory>,
    onBudgetSaved: (BudgetSettings) -> Unit,
    onCategoriesChanged: (List<LedgerCategory>) -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenAccessibility: () -> Unit,
) {
    var monthly by remember(budget) { mutableStateOf(budget.monthlyBudgetCents.toYuanText()) }
    var daily by remember(budget) { mutableStateOf(budget.dailyReferenceCents.toYuanText()) }
    var warning by remember(budget) { mutableStateOf(budget.warningPercent.toString()) }
    var autoPost by remember(budget) { mutableStateOf(budget.autoPostPayments) }
    var savedTip by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(EntryType.Expense) }
    var newCategory by remember { mutableStateOf("") }

    Header(title = "我的设置", subtitle = "预算、自动记账、分类都可以自己管")
    Spacer(Modifier.height(12.dp))
    CardPanel {
        Label("预算提醒")
        BudgetInput("每月预算", monthly, { monthly = it }, "¥")
        Spacer(Modifier.height(8.dp))
        BudgetInput("每日参考", daily, { daily = it }, "¥")
        Spacer(Modifier.height(8.dp))
        BudgetInput("提醒阈值", warning, { warning = it.filter(Char::isDigit).take(3) }, "%", KeyboardType.Number)
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                val nextMonthly = monthly.toCentsOrNull()
                val nextDaily = daily.toCentsOrNull()
                val nextWarning = warning.toIntOrNull()?.coerceIn(1, 100)
                if (nextMonthly != null && nextMonthly > 0 && nextDaily != null && nextDaily > 0 && nextWarning != null) {
                    onBudgetSaved(BudgetSettings(nextMonthly, nextDaily, nextWarning, autoPost))
                    savedTip = "预算已经保存。"
                } else {
                    savedTip = "请检查预算数字。"
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = Pink),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("保存预算")
        }
        if (savedTip.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(savedTip, color = TextMuted, fontWeight = FontWeight.Bold)
        }
    }

    Spacer(Modifier.height(10.dp))
    CardPanel {
        Label("自动记账权限")
        Text(
            if (autoPost) {
                "已开启自动入账：识别到微信/支付宝通知后会直接记账，之后可在账单里修改。"
            } else {
                "当前为确认模式：识别到微信/支付宝通知后会先进入待确认账单。"
            },
            color = DeepRose,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("识别后直接入账", color = DeepRose, fontWeight = FontWeight.Black)
                Text("可能误识别，建议先小额测试后再长期打开。", color = TextMuted, fontSize = 12.sp)
            }
            Switch(
                checked = autoPost,
                onCheckedChange = {
                    autoPost = it
                    onBudgetSaved(BudgetSettings(monthly.toCentsOrNull() ?: budget.monthlyBudgetCents, daily.toCentsOrNull() ?: budget.dailyReferenceCents, warning.toIntOrNull()?.coerceIn(1, 100) ?: budget.warningPercent, it))
                },
            )
        }
        Spacer(Modifier.height(10.dp))
        Button(onClick = onOpenNotificationAccess, colors = ButtonDefaults.buttonColors(containerColor = Pink), modifier = Modifier.fillMaxWidth()) {
            Text("开启通知读取")
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onOpenAccessibility, modifier = Modifier.fillMaxWidth()) {
            Text("无障碍识别入口（下一阶段）")
        }
    }

    Spacer(Modifier.height(10.dp))
    CardPanel {
        SectionTitle("分类管理", selectedType.label)
        Spacer(Modifier.height(8.dp))
        ChoicePanel(
            title = "分类类型",
            choices = EntryType.entries.map { it.label },
            selected = selectedType.label,
            onSelected = { label -> selectedType = EntryType.entries.first { it.label == label } },
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = newCategory,
            onValueChange = { newCategory = it },
            singleLine = true,
            placeholder = { Text("新增分类名") },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                val clean = newCategory.trim()
                if (clean.isNotEmpty()) {
                    onCategoriesChanged(categories + LedgerCategory(clean, selectedType))
                    newCategory = ""
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = Pink),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("新增分类")
        }
        Spacer(Modifier.height(12.dp))
        categories.filter { it.type == selectedType }.forEach { category ->
            CategoryEditorRow(
                category = category,
                onRename = { newName ->
                    onCategoriesChanged(categories.map { if (it == category) it.copy(name = newName) else it })
                },
                onDelete = {
                    onCategoriesChanged(categories.filterNot { it == category })
                },
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun CategoryEditorRow(
    category: LedgerCategory,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
) {
    var draft by remember(category.name) { mutableStateOf(category.name) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        OutlinedButton(onClick = { if (draft.isNotBlank()) onRename(draft.trim()) }) {
            Text("改名")
        }
        OutlinedButton(onClick = onDelete) {
            Text("删")
        }
    }
}

@Composable
private fun BudgetInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    suffix: String,
    keyboardType: KeyboardType = KeyboardType.Decimal,
) {
    Label(label)
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        suffix = { Text(suffix) },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun OutfitCard(
    outfit: PetOutfit,
    owned: Boolean,
    wearing: Boolean,
    coins: Int,
    onBuy: () -> Unit,
    onWear: () -> Unit,
) {
    CardPanel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(74.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White)
                    .padding(6.dp),
                contentAlignment = Alignment.Center,
            ) {
                OutfitPreview(outfit)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(outfit.name, color = DeepRose, fontWeight = FontWeight.Black)
                Text(
                    if (owned) {
                        if (wearing) "正在穿戴"
                        else "已拥有"
                    } else {
                        "需要 ${outfit.priceCoins} 金币"
                    },
                    color = TextMuted,
                    fontSize = 12.sp,
                )
            }
            if (owned) {
                OutlinedButton(onClick = onWear) {
                    Text(if (wearing) "已穿上" else "穿上")
                }
            } else {
                Button(
                    onClick = onBuy,
                    enabled = coins >= outfit.priceCoins,
                    colors = ButtonDefaults.buttonColors(containerColor = Pink),
                ) {
                    Text("购买")
                }
            }
        }
    }
}

@Composable
private fun OutfitPreview(outfit: PetOutfit) {
    Canvas(modifier = Modifier.size(62.dp)) {
        val body = size
        when (outfit.kind) {
            OutfitKind.Bow -> {
                drawCircle(outfit.primary, radius = body.minDimension * 0.18f, center = Offset(body.width * 0.34f, body.height * 0.28f))
                drawCircle(outfit.primary, radius = body.minDimension * 0.18f, center = Offset(body.width * 0.58f, body.height * 0.28f))
                drawCircle(outfit.accent, radius = body.minDimension * 0.07f, center = Offset(body.width * 0.46f, body.height * 0.28f))
            }
            OutfitKind.Scarf -> {
                drawRoundRect(outfit.primary, topLeft = Offset(body.width * 0.18f, body.height * 0.34f), size = androidx.compose.ui.geometry.Size(body.width * 0.64f, body.height * 0.22f), cornerRadius = CornerRadius(18f, 18f))
                drawRect(outfit.accent, topLeft = Offset(body.width * 0.54f, body.height * 0.52f), size = androidx.compose.ui.geometry.Size(body.width * 0.12f, body.height * 0.18f))
                drawRect(outfit.accent, topLeft = Offset(body.width * 0.64f, body.height * 0.52f), size = androidx.compose.ui.geometry.Size(body.width * 0.08f, body.height * 0.16f))
            }
            OutfitKind.Cape -> {
                val path = Path().apply {
                    moveTo(body.width * 0.28f, body.height * 0.18f)
                    lineTo(body.width * 0.74f, body.height * 0.18f)
                    lineTo(body.width * 0.88f, body.height * 0.76f)
                    lineTo(body.width * 0.18f, body.height * 0.76f)
                    close()
                }
                drawPath(path, outfit.primary)
                drawCircle(outfit.accent, radius = body.minDimension * 0.07f, center = Offset(body.width * 0.5f, body.height * 0.28f))
            }
            OutfitKind.Hood -> {
                drawCircle(outfit.primary, radius = body.minDimension * 0.22f, center = Offset(body.width * 0.5f, body.height * 0.36f))
                drawCircle(Color.White, radius = body.minDimension * 0.08f, center = Offset(body.width * 0.38f, body.height * 0.32f))
                drawCircle(Color.White, radius = body.minDimension * 0.08f, center = Offset(body.width * 0.62f, body.height * 0.32f))
                drawCircle(outfit.accent, radius = body.minDimension * 0.07f, center = Offset(body.width * 0.5f, body.height * 0.54f))
            }
        }
    }
}

@Composable
private fun AnimatedCatImage(
    mood: CatMood,
    pet: PetState,
    action: PetAction,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val transition = rememberInfiniteTransition(label = "cat")
    val bob by transition.animateFloat(
        initialValue = if (action == PetAction.Sleep) -2f else -6f,
        targetValue = if (action == PetAction.Sleep) 2f else 6f,
        animationSpec = infiniteRepeatable(animation = tween(if (action == PetAction.Sleep) 2200 else 1200), repeatMode = RepeatMode.Reverse),
        label = "bob",
    )
    val sway by transition.animateFloat(
        initialValue = when (action) {
            PetAction.Roll -> -16f
            PetAction.Beg -> -6f
            PetAction.Sleep -> -1f
            else -> -3f
        },
        targetValue = when (action) {
            PetAction.Roll -> 16f
            PetAction.Beg -> 6f
            PetAction.Sleep -> 1f
            else -> 3f
        },
        animationSpec = infiniteRepeatable(animation = tween(if (action == PetAction.Roll) 650 else 1600), repeatMode = RepeatMode.Reverse),
        label = "sway",
    )
    val pulse by animateFloatAsState(
        targetValue = when {
            action == PetAction.Eat -> 1.1f
            action == PetAction.Sleep -> 0.94f
            action == PetAction.Hungry -> 0.98f
            action == PetAction.Roll -> 1.04f
            mood == CatMood.Happy || mood == CatMood.Eating -> 1.06f
            mood == CatMood.Sad || mood == CatMood.Worried -> 0.98f
            else -> 1f
        },
        label = "pulse",
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                translationY = bob
                rotationZ = sway
                scaleX = pulse
                scaleY = pulse
            }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(mood.imageRes),
            contentDescription = mood.label,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
        )
    }
}

@Composable
private fun Header(title: String, subtitle: String) {
    Column {
        Text(title, color = DeepRose, fontSize = 26.sp, fontWeight = FontWeight.Black)
        Text(subtitle, color = TextMuted, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun CardPanel(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.92f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            content()
        }
    }
}

@Composable
private fun ChoicePanel(
    title: String,
    choices: List<String>,
    selected: String,
    onSelected: (String) -> Unit,
) {
    Column {
        Label(title)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            choices.forEach { choice ->
                Chip(
                    text = choice,
                    selected = selected == choice,
                    onClick = { onSelected(choice) },
                )
            }
        }
    }
}

@Composable
private fun BudgetBar(progress: Float) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(SoftPink),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(12.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Brush.horizontalGradient(listOf(Pink, Cream, Mint))),
        )
    }
}

@Composable
private fun Label(text: String) {
    Text(text, color = TextMuted, fontSize = 13.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun StatCard(label: String, value: String, tint: Color, modifier: Modifier = Modifier) {
    CardPanel(modifier = modifier) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(tint)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Text(label, color = DeepRose, fontSize = 12.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.height(8.dp))
        Text(value, color = DeepRose, fontSize = 21.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun SectionTitle(title: String, trailing: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(title, color = DeepRose, fontWeight = FontWeight.Black)
        Text(trailing, color = TextMuted, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text = text,
        color = if (selected) Color.White else DeepRose,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) Pink else PalePink)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

@Composable
private fun BillRow(entry: LedgerEntry, onEdit: () -> Unit, onDelete: () -> Unit) {
    CardPanel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(entry.title, color = DeepRose, fontWeight = FontWeight.Black)
                Text("${entry.account} · ${entry.category} · ${entry.createdAt.formatDate()}", color = TextMuted, fontSize = 12.sp)
                if (entry.note.isNotBlank()) {
                    Text(entry.note.take(48), color = TextMuted, fontSize = 12.sp)
                }
            }
            Text(
                "${entry.signText()}${formatMoney(entry.amountCents)}",
                color = if (entry.type == EntryType.Income) Color(0xFF468B68) else DeepRose,
                fontWeight = FontWeight.Black,
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) {
                Text("修改")
            }
            OutlinedButton(onClick = onDelete, modifier = Modifier.weight(1f)) {
                Text("删除")
            }
        }
    }
}

@Composable
private fun CategoryRow(category: String, total: Long, monthTotal: Long) {
    CardPanel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(category, color = DeepRose, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(8.dp))
                BudgetBar(progress = total.toFloat() / monthTotal.coerceAtLeast(1))
            }
            Spacer(Modifier.width(12.dp))
            Text(formatMoney(total), color = DeepRose, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun EmptyPanel(text: String) {
    CardPanel {
        Text(text, color = TextMuted, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun BottomTabs(selected: AppTab, onSelected: (AppTab) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(12.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White.copy(alpha = 0.96f))
            .padding(8.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppTab.entries.forEach { tab ->
            Text(
                text = tab.label,
                color = if (tab == selected) Pink else TextMuted,
                fontWeight = FontWeight.Black,
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (tab == selected) SoftPink else Color.Transparent)
                    .clickable { onSelected(tab) }
                    .padding(horizontal = 10.dp, vertical = 10.dp),
            )
        }
    }
}

private fun budgetHint(progress: Float, spentToday: Long, budget: BudgetSettings): String {
    return when {
        progress > 1f -> "已经超过月预算了，小猫会温柔提醒你慢一点。"
        progress >= budget.warningPercent / 100f -> "快到 ${budget.warningPercent}% 了，小猫轻轻提醒。"
        spentToday > budget.dailyReferenceCents -> "今天已超过参考 ${formatMoney(budget.dailyReferenceCents)}。"
        else -> "今天已花 ${formatMoney(spentToday)}，节奏还不错。"
    }
}

private fun petLifeMessage(pet: PetState, mood: CatMood, action: PetAction): String {
    val now = System.currentTimeMillis()
    val hour = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).hour
    val hungryHours = if (pet.lastFedAt == 0L) 999 else (now - pet.lastFedAt) / 3_600_000
    return when {
        hour in 0..6 -> "小猫睡着了，呼噜呼噜。"
        action == PetAction.Sleep -> "小猫蜷起来睡觉了，别吵它。"
        action == PetAction.Roll -> "小猫在打滚撒娇，想被摸摸。"
        action == PetAction.Eat -> "小鱼干好香，吃饱会打滚。"
        action == PetAction.Beg -> "小猫抬头看你，想要一点小鱼干。"
        hungryHours >= 8 && pet.fish > 0 -> "肚子咕噜咕噜，可以喂我一条小鱼干吗？"
        hungryHours >= 8 -> "小鱼干空空了，小猫有点饿。"
        mood == CatMood.Happy -> "喵～再摸一下嘛"
        mood == CatMood.Eating -> "小鱼干好香，吃饱会打滚。"
        mood == CatMood.Worried -> "金币还不够哦，但小猫会陪你攒。"
        mood == CatMood.Sad -> "小猫委屈，但摸摸就会好。"
        mood == CatMood.Confirm -> "这笔要确认吗？我帮你看着。"
        else -> "点点小猫，会撒娇回应你。"
    }
}

private fun playCatSound(context: android.content.Context) {
    runCatching {
        MediaPlayer.create(context.applicationContext, R.raw.cat_meow)?.apply {
            setOnCompletionListener { player -> player.release() }
            start()
        }
    }
}

private fun monthSummary(spent: Long, budget: Long): String {
    val left = budget - spent
    return if (left >= 0) {
        "距离预算还剩 ${formatMoney(left)}"
    } else {
        "已经超出 ${formatMoney(-left)}，小猫会温柔提醒"
    }
}

private fun PendingPayment.toEntry(): LedgerEntry =
    LedgerEntry(
        id = id,
        title = title,
        category = category,
        amountCents = amountCents,
        type = type,
        account = account,
        note = rawText,
        createdAt = detectedAt,
    )

private fun List<LedgerEntry>.monthExpense(today: LocalDate): Long =
    filter { it.type == EntryType.Expense && it.createdAt.isSameMonth(today) }.sumOf { it.amountCents }

private fun List<LedgerEntry>.monthIncome(today: LocalDate): Long =
    filter { it.type == EntryType.Income && it.createdAt.isSameMonth(today) }.sumOf { it.amountCents }

private fun List<LedgerEntry>.dayExpense(today: LocalDate): Long =
    filter { it.type == EntryType.Expense && it.createdAt.isSameDay(today) }.sumOf { it.amountCents }

private fun List<LedgerCategory>.normalizedCategories(): List<LedgerCategory> =
    filter { it.name.isNotBlank() }.map { it.copy(name = it.name.trim()) }.distinctBy { it.type.name + it.name }

private fun LedgerEntry.signText(): String = if (type == EntryType.Income) "+" else "-"

private fun Long.formatDate(): String {
    return Instant.ofEpochMilli(this)
        .atZone(ZoneId.systemDefault())
        .format(DateFormatter)
}

private fun Long.isSameDay(day: LocalDate): Boolean {
    return Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate() == day
}

private fun Long.isSameMonth(day: LocalDate): Boolean {
    val date = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()
    return date.year == day.year && date.monthValue == day.monthValue
}

private fun String.toCentsOrNull(): Long? {
    val number = trim().replace("，", ".").replace(",", ".").toDoubleOrNull() ?: return null
    return (number * 100).roundToLong()
}

private fun Long.toYuanText(): String {
    val yuan = this / 100
    val cents = abs(this % 100)
    return if (cents == 0L) yuan.toString() else "$yuan.${cents.toString().padStart(2, '0')}"
}

private fun formatMoney(cents: Long): String {
    val sign = if (cents < 0) "-" else ""
    return "$sign¥${abs(cents).toYuanText()}"
}

private enum class AppTab(val label: String) {
    Home("首页"),
    Entry("记账"),
    Pet("小猫"),
    Report("报表"),
    Settings("我的"),
}
