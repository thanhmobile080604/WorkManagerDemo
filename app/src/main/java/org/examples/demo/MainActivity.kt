package org.examples.demo

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import java.util.concurrent.TimeUnit
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import org.examples.demo.ui.theme.WorkManagerDemoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WorkManagerDemoTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Greeting(
                        name = "Android",
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }

        //Permission
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    101
                )
            }
        }

        //1: Tạo điều kiện chạy, ví dụ chỉ chạy khi có mạng
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()

        //2: Set lịch cho work, chạy một lần hoặc lặp đi lại lại
        //Chạy 1 lần
        val oneTimeWorkRequest = OneTimeWorkRequestBuilder<MyWorker>()
            .setConstraints(constraints)
            .setInitialDelay(6, TimeUnit.SECONDS) // Trì hoãn time mới chạy
            .build()
        //Set bao nhiêu lâu thì chạy một lần (tối thiếu 15 phút và sai số 5 phút)
        /*
        So sánh khi CÓ và KHÔNG CÓ Flex Interval
        Chỉ truyền repeatInterval (Ví dụ 1 giờ): WorkManager có thể chạy tác vụ ở bất kỳ thời điểm nào trong suốt 60 phút đó (tùy thuộc vào thuật toán tối ưu pin của Android OS).
        Truyền thêm flexInterval (Ví dụ 1 giờ, flex 15 phút): Bạn ép hệ thống chỉ được chạy ở 15 phút cuối của chu kỳ 1 giờ.
        Nếu Flex > Repeat -> warning và hệ thống tự kéo flex = repeat (5 phút <= flex <= repeat)
         */
        val periodicWorkRequest = PeriodicWorkRequestBuilder<MyWorker>(15, TimeUnit.MINUTES, 5, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()
        //3: Cho vào hàng đợi: tùy vào vừa nãy dùng cái gì mà dùng hàm enqueue tương ứng
        WorkManager.getInstance(this).enqueue(oneTimeWorkRequest)
//        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
//            "MyPeriodicWork", // Unique name
//            ExistingPeriodicWorkPolicy.UPDATE, // Replace if already scheduled, có nhiều kiểu của cái này tự tìm hiểu
//            periodicWorkRequest
//        )
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    WorkManagerDemoTheme {
        Greeting("Android")
    }
}

class MyWorker(context: Context, workerParams: WorkerParameters) : Worker(context, workerParams) {

    override fun doWork(): Result {
        // Log or perform background task
        showNotification("WorkManager", "Background task executed successfully!")
        Log.d("MyWorkManagerDemo", "Some Periodic Work")
        // Indicate success
        return Result.success()
    }

    private fun showNotification(title: String, message: String) {
        val channelId = "work_manager_channel"
        val notificationManager =
            applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        Log.d("MyWorkManagerDemo", "Sending Notification")
        // Create notification channel for Android O+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "WorkManager Notifications",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            notificationManager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setContentTitle(title)
            .setContentText(message)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .build()

        notificationManager.notify(1, notification)
    }
}