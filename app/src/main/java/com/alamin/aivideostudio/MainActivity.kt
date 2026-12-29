package com.alamin.aivideostudio

import android.os.Bundle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.*
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.util.Locale

private val Blue = Color(0xFF1769E0)
private val PaleBlue = Color(0xFFEAF2FF)
private val Ink = Color(0xFF17243A)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { StudioScreen() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudioScreen() {
    val context = LocalContext.current
    var idea by remember { mutableStateOf("") }
    var script by remember { mutableStateOf("") }
    var voice by remember { mutableStateOf("পুরুষ কণ্ঠ") }
    var duration by remember { mutableStateOf("৬০ সেকেন্ড") }
    var mode by remember { mutableStateOf("এক ক্লিকে") }
    var status by remember { mutableStateOf("আপনার গল্প লিখে শুরু করুন।") }
    var backendUrl by remember { mutableStateOf("http://10.0.2.2:3000/generate") }
    var isGenerating by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var ttsReady by remember { mutableStateOf(false) }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }

    DisposableEffect(context) {
        val engine = TextToSpeech(context) { result ->
            ttsReady = result == TextToSpeech.SUCCESS
            if (ttsReady) {
                tts?.language = Locale("bn", "BD")
            }
        }
        tts = engine
        onDispose {
            engine.stop()
            engine.shutdown()
        }
    }

    fun makeDraft() {
        val clean = idea.trim()
        if (clean.isEmpty()) {
            status = "আগে গল্প বা ভিডিওর আইডিয়া লিখুন।"
            return
        }
        script = """
            শিরোনাম: একটি নতুন গল্প

            দৃশ্য ১ — শুরু
            $clean

            দৃশ্য ২ — গল্পের মোড়
            চরিত্রগুলোর অনুভূতি ও পরিস্থিতি দেখান। ধীর ক্যামেরা মুভমেন্ট এবং বাস্তবসম্মত পরিবেশ ব্যবহার করুন।

            দৃশ্য ৩ — আবেগের মুহূর্ত
            মূল চরিত্রের মুখের অভিব্যক্তি, পরিবেশ এবং ঘটনার প্রভাব দেখান।

            দৃশ্য ৪ — সমাপ্তি
            গল্পের শিক্ষা বা নতুন শুরুর বার্তা দিয়ে শেষ করুন।

            ভয়েসওভার:
            $clean
        """.trimIndent()
        status = "খসড়া তৈরি হয়েছে। ভয়েস শুনতে পারবেন এবং প্রজেক্ট হিসেবে সেভ করতে পারবেন।"
    }

    fun speak() {
        if (script.isBlank()) {
            status = "প্রথমে স্ক্রিপ্ট তৈরি করুন।"
            return
        }
        val engine = tts
        if (engine == null || !ttsReady) {
            status = "Text-to-Speech প্রস্তুত হচ্ছে। কিছুক্ষণ পর আবার চেষ্টা করুন।"
            return
        }
        val result = engine.setLanguage(Locale("bn", "BD"))
        if (result == TextToSpeech.LANG_MISSING_DATA ||
            result == TextToSpeech.LANG_NOT_SUPPORTED) {
            status = "এই ফোনে বাংলা TTS ভয়েস নেই। ফোনের Text-to-Speech ভাষা সেটিংসে বাংলা যোগ করুন।"
            return
        }
        // Android chooses an installed Bengali voice. Gender availability depends on the device engine.
        engine.setSpeechRate(0.92f)
        engine.speak(script, TextToSpeech.QUEUE_FLUSH, null, "studio_voice")
        status = "$voice-এ ভয়েস প্লে হচ্ছে (ফোনে উপলভ্য বাংলা ভয়েস ব্যবহার হবে)।"
    }

    fun saveProject() {
        if (script.isBlank()) {
            status = "সেভ করার আগে স্ক্রিপ্ট তৈরি করুন।"
            return
        }
        try {
            val folder = File(context.getExternalFilesDir(null), "AI_Video_Studio")
            folder.mkdirs()
            val file = File(folder, "project_${System.currentTimeMillis()}.txt")
            file.writeText(
                "AI Video alamin hossain rasel\nভয়েস: $voice\nদৈর্ঘ্য: $duration\nমোড: $mode\n\n$script",
                Charsets.UTF_8
            )
            status = "প্রজেক্ট সেভ হয়েছে: ${file.name}"
        } catch (e: Exception) {
            status = "সেভ করা যায়নি: ${e.localizedMessage ?: "অজানা সমস্যা"}"
        }
    }

    suspend fun generateWithGemini() {
        val prompt = idea.trim()
        if (prompt.isEmpty()) {
            status = "আগে গল্প বা ভিডিওর আইডিয়া লিখুন।"
            return
        }
        if (backendUrl.isBlank()) {
            status = "Backend URL লিখুন।"
            return
        }
        isGenerating = true
        status = "Gemini AI থেকে স্ক্রিপ্ট আনা হচ্ছে..."
        try {
            val result = withContext(Dispatchers.IO) {
                val connection = (URL(backendUrl.trim()).openConnection() as HttpURLConnection)
                connection.requestMethod = "POST"
                connection.connectTimeout = 20000
                connection.readTimeout = 90000
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                val body = JSONObject()
                    .put("prompt", "বাংলায় ${duration} দৈর্ঘ্যের TikTok 9:16 ভিডিওর জন্য একটি আবেগপূর্ণ, মৌলিক স্ক্রিপ্ট তৈরি করো। ভয়েস: $voice। গল্পের ধারণা: $prompt। ৬-৮টি দৃশ্য, প্রতিটি দৃশ্যের ভিজ্যুয়াল নির্দেশনা এবং ভয়েসওভার দাও।")
                    .toString()
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
                val response = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val statusCode = connection.responseCode
                connection.disconnect()
                if (statusCode !in 200..299) error("Backend HTTP $statusCode: $response")
                JSONObject(response).optString("text").ifBlank { error("Backend response-এ text পাওয়া যায়নি।") }
            }
            script = result
            status = "Gemini AI স্ক্রিপ্ট তৈরি করেছে। এখন ভয়েস শুনতে বা প্রজেক্ট সেভ করতে পারবেন।"
        } catch (e: Exception) {
            status = "Gemini সংযোগে সমস্যা: ${e.localizedMessage ?: "অজানা সমস্যা"}। Backend চালু আছে এবং URL ঠিক আছে কি না দেখুন।"
        } finally {
            isGenerating = false
        }
    }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Blue,
            secondary = Color(0xFF4C8FEF),
            background = Color(0xFFF7F9FD),
            surface = Color.White
        )
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.foundation.Image(
                                painter = painterResource(id = R.drawable.app_logo),
                                contentDescription = "AI Video Studio logo",
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("AI Video Studio", fontWeight = FontWeight.Bold, color = Ink)
                                Text("alamin hossain rasel", fontSize = 11.sp, color = Blue)
                            }
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.White)
                )
            },
            containerColor = Color(0xFFF7F9FD)
        ) { padding ->
            Column(
                modifier = Modifier.padding(padding).fillMaxSize()
                    .verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = PaleBlue),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, null, tint = Blue)
                            Spacer(Modifier.width(8.dp))
                            Text("একটি গল্প থেকে ভিডিওর পরিকল্পনা", fontWeight = FontWeight.Bold, color = Ink)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("গল্প লিখুন। অ্যাপ স্ক্রিপ্টের খসড়া তৈরি করবে, বাংলা ভয়েস শুনতে এবং প্রজেক্ট সেভ করতে পারবেন।",
                            color = Ink, fontSize = 13.sp)
                    }
                }

                Text("ভিডিওর আইডিয়া", fontWeight = FontWeight.Bold, color = Ink)
                OutlinedTextField(
                    value = idea,
                    onValueChange = { idea = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 4,
                    placeholder = { Text("যেমন: এক তরুণ নতুন করে জীবন শুরু করার সিদ্ধান্ত নেয়...") },
                    shape = RoundedCornerShape(16.dp)
                )

                Text("ভয়েস নির্বাচন", fontWeight = FontWeight.Bold, color = Ink)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("পুরুষ কণ্ঠ", "নারী কণ্ঠ").forEach { option ->
                        FilterChip(
                            selected = voice == option,
                            onClick = { voice = option },
                            label = { Text(option) }
                        )
                    }
                }
                Text("নোট: পুরুষ/নারী নির্বাচনটি UI পছন্দ হিসেবে রাখা হয়েছে। Android TTS ইঞ্জিনে বাংলার নির্দিষ্ট লিঙ্গের ভয়েস না থাকলে সেটি নিশ্চিত করা যায় না।", fontSize = 11.sp, color = Color.Gray)

                Text("ভিডিওর দৈর্ঘ্য", fontWeight = FontWeight.Bold, color = Ink)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("৩০ সেকেন্ড", "৬০ সেকেন্ড", "৩ মিনিট").forEach { option ->
                        FilterChip(selected = duration == option, onClick = { duration = option }, label = { Text(option) })
                    }
                }

                Text("তৈরির মোড", fontWeight = FontWeight.Bold, color = Ink)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("এক ক্লিকে", "ধাপে ধাপে").forEach { option ->
                        FilterChip(selected = mode == option, onClick = { mode = option }, label = { Text(option) })
                    }
                }

                Text("Gemini Backend URL", fontWeight = FontWeight.Bold, color = Ink)
                OutlinedTextField(
                    value = backendUrl,
                    onValueChange = { backendUrl = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("http://10.0.2.2:3000/generate") },
                    shape = RoundedCornerShape(14.dp)
                )
                Button(
                    onClick = { scope.launch { generateWithGemini() } },
                    enabled = !isGenerating,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(15.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (isGenerating) "Gemini তৈরি করছে..." else "Gemini দিয়ে স্ক্রিপ্ট তৈরি")
                }
                OutlinedButton(
                    onClick = { makeDraft() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("অফলাইন ডেমো স্ক্রিপ্ট তৈরি")
                }

                if (script.isNotBlank()) {
                    Text("স্ক্রিপ্ট", fontWeight = FontWeight.Bold, color = Ink)
                    OutlinedTextField(
                        value = script,
                        onValueChange = { script = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 8,
                        shape = RoundedCornerShape(16.dp)
                    )
                    OutlinedButton(onClick = { speak() }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Mic, null)
                        Spacer(Modifier.width(8.dp))
                        Text("বাংলা ভয়েস শুনুন")
                    }
                    OutlinedButton(onClick = {
                        tts?.stop()
                        status = "ভয়েস বন্ধ করা হয়েছে।"
                    }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Stop, null)
                        Spacer(Modifier.width(8.dp))
                        Text("ভয়েস বন্ধ")
                    }
                    Button(onClick = { saveProject() }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Download, null)
                        Spacer(Modifier.width(8.dp))
                        Text("প্রজেক্ট সেভ করুন")
                    }
                }

                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = Blue)
                        Spacer(Modifier.width(10.dp))
                        Text(status, fontSize = 13.sp, color = Ink)
                    }
                }

                Text(
                    "প্রাথমিক সংস্করণ: স্ক্রিপ্ট খসড়া, ফোনের বাংলা TTS এবং প্রজেক্ট সেভ। AI API ও MP4 ভিডিও রেন্ডারিং পরের ধাপে যুক্ত হবে।",
                    fontSize = 11.sp, color = Color.Gray
                )
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}
