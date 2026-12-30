package com.seniorenlauncher.ui.screens
import com.seniorenlauncher.ui.components.WholeWordsText
import com.seniorenlauncher.ui.components.FittedWord
import com.seniorenlauncher.ui.components.orTight
import com.seniorenlauncher.ui.components.isTight
import com.seniorenlauncher.ui.components.DayPicker
import com.seniorenlauncher.R
import com.seniorenlauncher.util.i18n

import android.app.TimePickerDialog
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Inventory
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.seniorenlauncher.data.model.Medication
import com.seniorenlauncher.data.model.MedicationLog
import com.seniorenlauncher.LauncherApp
import com.seniorenlauncher.ui.components.ScreenHeader
import com.seniorenlauncher.util.MedicationAlarmScheduler
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun MedicationScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dao = LauncherApp.instance.database.medicationDao()
    val medications by dao.getActive().collectAsState(initial = emptyList())
    val allLogs by dao.getAllLogs().collectAsState(initial = emptyList())
    
    var showAddDialog by remember { mutableStateOf(false) }
    var editingMed by remember { mutableStateOf<Medication?>(null) }
    var showHistory by remember { mutableStateOf(false) }
    
    Column(Modifier.fillMaxSize().background(Color(0xFF0F172A)).padding(horizontal = 20.dp.orTight(12.dp))) {
        val goBack = { if (showHistory) showHistory = false else onBack() }
        BackHandler(enabled = showHistory) { goBack() }
        ScreenHeader(
            title = if (showHistory) i18n(R.string.logboek) else i18n(R.string.medicijnen_2), 
            onBack = goBack,
            inner = showHistory
        )
        
        // Android 17 Glass Tab Switcher
        Surface(
            color = Color(0xFF1E293B).copy(alpha = 0.5f),
            shape = RoundedCornerShape(40.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp.orTight(4.dp))
                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(40.dp))
        ) {
            Row(
                modifier = Modifier.padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MedicationTabButton(
                    icon = Icons.Default.Medication,
                    label = i18n(R.string.overzicht),
                    isSelected = !showHistory,
                    modifier = Modifier.weight(1f),
                    onClick = { showHistory = false }
                )
                MedicationTabButton(
                    icon = Icons.Outlined.History,
                    label = i18n(R.string.logboek_2),
                    isSelected = showHistory,
                    modifier = Modifier.weight(1f),
                    onClick = { showHistory = true }
                )
            }
        }

        if (showHistory) {
            MedicationHistoryView(allLogs, medications)
        } else {
            MedicationOverview(
                medications = medications, 
                dao = dao, 
                onAddClick = { showAddDialog = true },
                onEditClick = { editingMed = it }
            )
        }
    }

    if (showAddDialog) {
        MedicationEditDialog(
            onDismiss = { showAddDialog = false },
            onSave = { med ->
                scope.launch {
                    val id = dao.insert(med)
                    MedicationAlarmScheduler.scheduleAlarms(context, med.copy(id = id))
                    showAddDialog = false
                }
            }
        )
    }

    if (editingMed != null) {
        MedicationEditDialog(
            medication = editingMed,
            onDismiss = { editingMed = null },
            onSave = { updatedMed ->
                scope.launch {
                    MedicationAlarmScheduler.cancelAlarms(context, updatedMed)
                    dao.update(updatedMed)
                    MedicationAlarmScheduler.scheduleAlarms(context, updatedMed)
                    editingMed = null
                }
            }
        )
    }
}

@Composable
fun MedicationTabButton(icon: ImageVector, label: String, isSelected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val containerColor = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
    val contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        onClick = onClick,
        modifier = modifier.height(64.dp.orTight(56.dp)),
        color = containerColor,
        shape = RoundedCornerShape(40.dp)
    ) {
        BoxWithConstraints(contentAlignment = Alignment.Center) {
            // Without room for the name of the open tab the icon is enough.
            val withLabel = isSelected && maxWidth >= 100.dp
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            ) {
                Icon(icon, label, modifier = Modifier.size(24.dp), tint = contentColor)
                if (withLabel) {
                    Spacer(Modifier.width(8.dp))
                    FittedWord(label, 14f, contentColor, Modifier.weight(1f, fill = false), FontWeight.Black)
                }
            }
        }
    }
}

@Composable
fun MedicationOverview(
    medications: List<Medication>, 
    dao: com.seniorenlauncher.data.db.MedicationDao, 
    onAddClick: () -> Unit,
    onEditClick: (Medication) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (medications.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) {
                    WholeWordsText(i18n(R.string.nog_geen_medicijnen_toegevoegd), 20f, Color.Gray, weight = FontWeight.Black, textAlign = TextAlign.Center)
                }
            } else {
                val pendingMeds = medications.filter { it.isPending }
                if (pendingMeds.isNotEmpty()) {
                    WholeWordsText(i18n(R.string.nu_innemen), 20f, Color(0xFFEF4444), Modifier.padding(start = 4.dp), FontWeight.Black)
                    pendingMeds.forEach { med ->
                        MedicationActionCard(med, onTaken = {
                            scope.launch {
                                val updated = med.copy(
                                    isPending = false, 
                                    lastTakenDate = System.currentTimeMillis(),
                                    lastActionTime = System.currentTimeMillis(),
                                    stockCount = (med.stockCount - 1).coerceAtLeast(0)
                                )
                                dao.update(updated)
                                dao.insertLog(MedicationLog(
                                    medicationId = med.id, 
                                    date = System.currentTimeMillis(), 
                                    time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()), 
                                    status = "TAKEN"
                                ))
                            }
                        })
                    }
                }

                WholeWordsText(i18n(R.string.mijn_lijst_2), 20f, MaterialTheme.colorScheme.primary, Modifier.padding(start = 4.dp, top = 8.dp), FontWeight.Black)
                medications.forEach { med ->
                    MedicationInfoCard(
                        med = med, 
                        onDelete = {
                            scope.launch {
                                MedicationAlarmScheduler.cancelAlarms(context, med)
                                dao.delete(med)
                            }
                        },
                        onEdit = { onEditClick(med) }
                    )
                }
            }
            Spacer(Modifier.height(100.dp))
        }

        // Luminous Add Button
        Surface(
            onClick = onAddClick,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp.orTight(8.dp))
                .size(80.dp.orTight(60.dp)),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            shadowElevation = 12.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Add, null, modifier = Modifier.size(40.dp), tint = Color.White)
            }
        }
    }
}

@Composable
fun MedicationActionCard(med: Medication, onTaken: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFFEF4444).copy(alpha = 0.15f),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.5f)),
        shape = RoundedCornerShape(40.dp)
    ) {
        val tight = isTight()
        val picture = if (tight) 44.dp else 70.dp
        Row(Modifier.padding(if (tight) 10.dp else 16.dp), verticalAlignment = Alignment.CenterVertically) {
            if (med.photoUri != null) {
                AsyncImage(
                    model = med.photoUri,
                    contentDescription = null,
                    modifier = Modifier.size(picture).clip(RoundedCornerShape(20.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.width(if (tight) 8.dp else 16.dp))
            } else if (!tight) {
                Box(
                    Modifier.size(picture).background(Color(0xFFEF4444).copy(alpha = 0.2f), RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Medication, null, tint = Color(0xFFEF4444), modifier = Modifier.size(32.dp))
                }
                Spacer(Modifier.width(16.dp))
            }
            Column(Modifier.weight(1f)) {
                WholeWordsText(med.name, 22f, Color.White, weight = FontWeight.Black)
                WholeWordsText(med.dose, 18f, Color.White.copy(alpha = 0.7f))
            }
            Spacer(Modifier.width(8.dp))

            // Taken "Orb"
            Surface(
                onClick = onTaken,
                modifier = Modifier.size(70.dp.orTight(56.dp)),
                shape = CircleShape,
                color = Color(0xFF10B981),
                shadowElevation = 8.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Check, null, modifier = Modifier.size(36.dp), tint = Color.White)
                }
            }
        }
    }
}

@Composable
fun MedicationInfoCard(med: Medication, onDelete: () -> Unit, onEdit: () -> Unit) {
    val isLowStock = med.stockCount <= med.lowStockThreshold
    
    Surface(
        onClick = onEdit,
        shape = RoundedCornerShape(40.dp),
        color = Color(0xFF1E293B).copy(alpha = 0.5f),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        val tight = isTight()
        Column(Modifier.padding(if (tight) 12.dp else 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (med.photoUri != null) {
                    AsyncImage(
                        model = med.photoUri,
                        contentDescription = null,
                        modifier = Modifier.size(if (tight) 40.dp else 60.dp).clip(CircleShape).border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.width(if (tight) 8.dp else 16.dp))
                } else if (!tight) {
                    Box(
                        Modifier.size(60.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Medication, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                    }
                    Spacer(Modifier.width(16.dp))
                }
                Column(Modifier.weight(1f)) {
                    WholeWordsText(med.name, if (tight) 20f else 22f, MaterialTheme.colorScheme.onSurface, weight = FontWeight.Black)
                    WholeWordsText(i18n(R.string.txt_2, med.dose, com.seniorenlauncher.util.Clock.formatStoredList(med.times)), 16f, MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(width = if (tight) 44.dp else 56.dp, height = 56.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = i18n(R.string.verwijderen), tint = Color.White.copy(alpha = 0.6f))
                }
            }
            
            if (med.stockCount > 0 || isLowStock) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    color = if (isLowStock) Color(0xFFEF4444).copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Inventory, 
                            contentDescription = null, 
                            modifier = Modifier.size(18.dp), 
                            tint = if (isLowStock) Color(0xFFF87171) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(8.dp))
                        WholeWordsText(
                            if (isLowStock) i18n(R.string.bijna_op_nog_stuks, med.stockCount) else i18n(R.string.voorraad, med.stockCount), 15f,
                            if (isLowStock) Color(0xFFF87171) else MaterialTheme.colorScheme.onSurfaceVariant,
                            Modifier.weight(1f), if (isLowStock) FontWeight.Black else FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MedicationHistoryView(logs: List<MedicationLog>, meds: List<Medication>) {
    if (logs.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(i18n(R.string.nog_geen_geschiedenis), color = Color.Gray, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
    } else {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(logs) { log ->
                val med = meds.find { it.id == log.medicationId }
                val dateStr = com.seniorenlauncher.util.Dates.dayAndMonth(Date(log.date))
                
                Surface(
                    Modifier.fillMaxWidth(),
                    color = Color(0xFF1E293B).copy(alpha = 0.5f),
                    shape = RoundedCornerShape(40.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
                ) {
                    val tight = isTight()
                    Row(Modifier.padding(if (tight) 10.dp else 20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(if (tight) 40.dp else 50.dp).background(if (log.status == "TAKEN") Color(0xFF10B981).copy(alpha = 0.1f) else Color(0xFFEF4444).copy(alpha = 0.1f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(if (log.status == "TAKEN") "✅" else "❌", fontSize = if (tight) 14.sp else 24.sp)
                        }
                        Spacer(Modifier.width(if (tight) 8.dp else 20.dp))
                        Column(Modifier.weight(1f)) {
                            WholeWordsText(med?.name ?: i18n(R.string.verwijderd_medicijn), 20f, MaterialTheme.colorScheme.onSurface, weight = FontWeight.Black)
                            WholeWordsText(i18n(R.string.om_2, dateStr, com.seniorenlauncher.util.Clock.formatStored(log.time)), 15f, MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MedicationEditDialog(
    medication: Medication? = null,
    onDismiss: () -> Unit,
    onSave: (Medication) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(medication?.name ?: "") }
    var dose by remember { mutableStateOf(medication?.dose ?: "") }
    var stock by remember { mutableStateOf(medication?.stockCount?.toString() ?: "30") }
    var photoUri by remember { mutableStateOf(medication?.photoUri?.let { Uri.parse(it) }) }
    
    val selectedTimes = remember { 
        val list = mutableStateListOf<String>()
        medication?.times?.split(",")?.filter { it.isNotBlank() }?.let { list.addAll(it) }
        list
    }

    val selectedDays = remember { 
        val list = mutableStateListOf<Int>()
        medication?.daysOfWeek?.split(",")?.filter { it.isNotBlank() }?.map { it.toInt() }?.let { list.addAll(it) } ?: list.addAll(listOf(1,2,3,4,5,6,7))
        list
    }
    
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        photoUri = uri
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            Modifier.fillMaxWidth().fillMaxHeight(0.9f),
            shape = RoundedCornerShape(40.dp),
            color = Color(0xFF1E293B), // Slate 800
            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
        ) {
            Column(Modifier.padding(24.dp.orTight(12.dp)).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp.orTight(8.dp))) {
                WholeWordsText(if (medication == null) i18n(R.string.nieuw_medicijn) else i18n(R.string.aanpassen), 28f, Color.White, weight = FontWeight.Black)
                
                OutlinedTextField(
                    value = name, 
                    onValueChange = { name = it }, 
                    label = { Text(i18n(R.string.naam)) }, 
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
                OutlinedTextField(
                    value = dose, 
                    onValueChange = { dose = it }, 
                    label = { Text(i18n(R.string.dosering)) }, 
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
                OutlinedTextField(
                    value = stock, 
                    onValueChange = { stock = it }, 
                    label = { Text(i18n(R.string.voorraad_aantal)) }, 
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
                
                Text(i18n(R.string.herhaal_op), fontWeight = FontWeight.Black, color = Color.White)
                DayPicker(selectedDays) { if (it in selectedDays) selectedDays.remove(it) else selectedDays.add(it) }

                Text(i18n(R.string.foto), fontWeight = FontWeight.Black, color = Color.White)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    val picture = 80.dp.orTight(44.dp)
                    if (photoUri != null) {
                        AsyncImage(model = photoUri, contentDescription = null, modifier = Modifier.size(picture).clip(RoundedCornerShape(20.dp)), contentScale = ContentScale.Crop)
                    } else {
                        if (!isTight()) Box(Modifier.size(picture).background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.PhotoCamera, null, tint = Color.White.copy(alpha = 0.3f), modifier = Modifier.size(32.dp))
                        }
                    }
                    Button(
                        onClick = { galleryLauncher.launch("image/*") }, 
                        modifier = Modifier.weight(1f).heightIn(min = 70.dp.orTight(56.dp)),
                        contentPadding = PaddingValues(horizontal = 16.dp.orTight(8.dp), vertical = 4.dp),
                        shape = RoundedCornerShape(40.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, null)
                        Spacer(Modifier.width(8.dp))
                        WholeWordsText(i18n(R.string.kies_foto), 16f, modifier = Modifier.weight(1f, fill = false), weight = FontWeight.Black, textAlign = TextAlign.Center)
                    }
                }

                Text(i18n(R.string.tijden), fontWeight = FontWeight.Black, color = Color.White)
                selectedTimes.forEach { time ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = Color.White.copy(alpha = 0.05f),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(com.seniorenlauncher.util.Clock.formatStored(time), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
                            IconButton(onClick = { selectedTimes.remove(time) }, modifier = Modifier.size(56.dp)) { Icon(Icons.Default.Close, null, tint = Color(0xFFEF4444)) }
                        }
                    }
                }
                Button(
                    onClick = {
                        val c = Calendar.getInstance()
                        TimePickerDialog(context, { _, h, m ->
                            val timeStr = String.format(Locale.getDefault(), "%02d:%02d", h, m)
                            if (!selectedTimes.contains(timeStr)) {
                                selectedTimes.add(timeStr)
                                selectedTimes.sort()
                            }
                        }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), com.seniorenlauncher.util.Clock.is24h()).show()
                    }, 
                    modifier = Modifier.fillMaxWidth().heightIn(min = 70.dp.orTight(56.dp)),
                    contentPadding = PaddingValues(horizontal = 16.dp.orTight(8.dp), vertical = 4.dp),
                    shape = RoundedCornerShape(40.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.1f))
                ) {
                    Icon(Icons.Default.Add, null, tint = Color.White)
                    Spacer(Modifier.width(8.dp))
                    WholeWordsText(i18n(R.string.tijd_toevoegen), 16f, Color.White, modifier = Modifier.weight(1f, fill = false), weight = FontWeight.Black, textAlign = TextAlign.Center)
                }

                Spacer(Modifier.height(16.dp))
                
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(70.dp.orTight(56.dp)), contentPadding = PaddingValues(4.dp)) { 
                        FittedWord(i18n(R.string.annuleren), 16f, Color.White.copy(alpha = 0.7f), weight = FontWeight.Black) 
                    }
                    Button(
                        modifier = Modifier.weight(1f).height(70.dp.orTight(56.dp)),
                        contentPadding = PaddingValues(8.dp),
                        enabled = name.isNotBlank() && selectedTimes.isNotEmpty() && selectedDays.isNotEmpty(),
                        shape = RoundedCornerShape(40.dp),
                        onClick = {
                            val baseMed = medication ?: Medication(name = "", dose = "", times = "")
                            onSave(baseMed.copy(
                                name = name,
                                dose = dose,
                                times = selectedTimes.joinToString(","),
                                daysOfWeek = selectedDays.joinToString(","),
                                stockCount = stock.toIntOrNull() ?: 0,
                                photoUri = photoUri?.toString()
                            ))
                        }
                    ) { FittedWord(i18n(R.string.opslaan), 16f, LocalContentColor.current, weight = FontWeight.Black) }
                }
            }
        }
    }
}
