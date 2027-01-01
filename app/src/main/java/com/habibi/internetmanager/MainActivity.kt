package com.habibi.internetmanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { HabibiInternetManagerScreen() }
    }
}

@Composable
private fun HabibiInternetManagerScreen() {
    var downloadLimit by remember { mutableStateOf("256") }
    var uploadLimit by remember { mutableStateOf("64") }
    var selectedApp by remember { mutableStateOf("imo") }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Text("مدیر اینترنت حبیبی", style = MaterialTheme.typography.headlineMedium)
                    Text("کنترول مصرف و سرعت اینترنت برنامه‌ها")
                }
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("برنامه انتخاب‌شده", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { selectedApp = "imo" }) { Text("imo") }
                                OutlinedButton(onClick = { selectedApp = "other" }) { Text("برنامه دیگر") }
                            }
                            Text("انتخاب فعلی: $selectedApp")
                        }
                    }
                }
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("حد سرعت دانلود (کیلوبیت در ثانیه)")
                            Text(downloadLimit)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { downloadLimit = "128" }) { Text("128") }
                                OutlinedButton(onClick = { downloadLimit = "256" }) { Text("256") }
                                OutlinedButton(onClick = { downloadLimit = "512" }) { Text("512") }
                            }
                            Spacer(Modifier.height(12.dp))
                            Text("حد سرعت آپلود (کیلوبیت در ثانیه)")
                            Text(uploadLimit)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { uploadLimit = "32" }) { Text("32") }
                                OutlinedButton(onClick = { uploadLimit = "64" }) { Text("64") }
                                OutlinedButton(onClick = { uploadLimit = "128" }) { Text("128") }
                            }
                        }
                    }
                }
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("وضعیت موتور کنترول", style = MaterialTheme.typography.titleMedium)
                            Text("هنوز فعال نیست؛ محدودسازی واقعی تا تکمیل موتور VPN و آزمایش انتقال بسته‌ها فعال نمی‌شود.")
                        }
                    }
                }
                item {
                    Text("هدف: مصرف کم باتری، پردازش روی گوشی و بدون ارسال اطلاعات به سرور.")
                }
            }
        }
    }
}
