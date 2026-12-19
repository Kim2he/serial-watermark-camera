package com.serialcam.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {

    private val viewModel: CameraViewModel by viewModels()
    private lateinit var imageCapture: ImageCapture
    private lateinit var cameraExecutor: ExecutorService

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                Toast.makeText(this, "相机权限已授予", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "需要相机权限才能拍照", Toast.LENGTH_LONG).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        cameraExecutor = Executors.newSingleThreadExecutor()
        requestCameraPermissionIfNeeded()

        setContent {
            MaterialTheme {
                CameraScreen(
                    viewModel = viewModel,
                    onTakePhoto = { takePhoto() },
                    onNextGroup = { viewModel.nextGroup() },
                    onPrevGroup = { viewModel.prevGroup() },
                    onReset = { viewModel.reset() },
                    onImageCaptureReady = { imageCapture = it }
                )
            }
        }
    }

    private fun requestCameraPermissionIfNeeded() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun takePhoto() {
        if (!::imageCapture.isInitialized) {
            Toast.makeText(this, "相机尚未就绪，请稍候", Toast.LENGTH_SHORT).show()
            return
        }
        // 先取出"本次拍摄"的编号（同时让状态推进到下一张）
        val taken = viewModel.onPhotoTaken()
        val timestamp = System.currentTimeMillis()

        imageCapture.takePicture(
            cameraExecutor,
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    // 在后台线程处理：转换 Bitmap → 烧水印 → 保存
                    val bitmap = imageProxyToBitmap(image)
                    image.close()
                    if (bitmap != null) {
                        val watermarked = WatermarkRenderer.render(
                            bitmap,
                            taken.toString(),
                            viewModel.showDate.value,
                            viewModel.showTime.value,
                            timestamp
                        )
                        val saved = PhotoSaver.save(
                            this@MainActivity,
                            watermarked,
                            taken.toString()
                        )
                        runOnUiThread {
                            if (saved != null) {
                                Toast.makeText(this@MainActivity, "已保存 $taken", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(this@MainActivity, "保存失败", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    runOnUiThread {
                        Toast.makeText(this@MainActivity, "拍照失败: ${exception.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }

    private fun imageProxyToBitmap(image: ImageProxy): android.graphics.Bitmap? {
        val buffer = image.planes[0].buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        val bitmap = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        // 处理旋转
        val rotation = image.imageInfo.rotationDegrees
        if (rotation != 0 && bitmap != null) {
            val matrix = android.graphics.Matrix()
            matrix.postRotate(rotation.toFloat())
            val rotated = android.graphics.Bitmap.createBitmap(
                bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true
            )
            if (rotated != bitmap) bitmap.recycle()
            return rotated
        }
        return bitmap
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }
}

/**
 * 相机预览组件：用 AndroidView 嵌入 CameraX 的 PreviewView。
 */
@Composable
fun CameraPreview(
    onImageCaptureReady: (ImageCapture) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }

    DisposableEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = Executors.newSingleThreadExecutor()

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            val imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageCapture
                )
                onImageCaptureReady(imageCapture)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            executor.shutdown()
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}

@Composable
fun CameraScreen(
    viewModel: CameraViewModel,
    onTakePhoto: () -> Unit,
    onNextGroup: () -> Unit,
    onPrevGroup: () -> Unit,
    onReset: () -> Unit,
    onImageCaptureReady: (ImageCapture) -> Unit
) {
    val serial by viewModel.serial.collectAsStateWithLifecycle()
    val showTime by viewModel.showTime.collectAsStateWithLifecycle()
    val showDate by viewModel.showDate.collectAsStateWithLifecycle()
    val lastSaved by viewModel.lastSaved.collectAsStateWithLifecycle()

    var showSettings by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {

        // 相机预览铺满全屏
        CameraPreview(
            onImageCaptureReady = onImageCaptureReady,
            modifier = Modifier.fillMaxSize()
        )

        // 顶部：当前编号显示
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xCC000000)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "当前编号",
                        color = Color(0xFFBBBBBB),
                        fontSize = 14.sp
                    )
                    Text(
                        text = serial.toString(),
                        color = Color.White,
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 切换大组的按钮行
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(onClick = onPrevGroup) {
                    Text("◀ 上一大组")
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "第 ${serial.group} 大组",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(12.dp))
                Button(onClick = onNextGroup) {
                    Text("下一大组 ▶")
                }
            }
        }

        // 底部：快门 + 设置按钮
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(24.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 设置按钮
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(Color(0xCC000000), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                TextButton(onClick = { showSettings = true }) {
                    Text("⚙", fontSize = 24.sp, color = Color.White)
                }
            }

            Spacer(modifier = Modifier.width(32.dp))

            // 快门按钮
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .background(Color.White, CircleShape)
                    .padding(6.dp)
                    .background(Color(0xFFCCCCCC), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Button(
                    onClick = { onTakePhoto() },
                    modifier = Modifier.size(72.dp),
                    shape = CircleShape
                ) {}
            }

            Spacer(modifier = Modifier.width(32.dp))

            // 占位（保持快门居中）
            Box(modifier = Modifier.size(56.dp))
        }
    }

    // 设置弹窗
    if (showSettings) {
        SettingsDialog(
            showTime = showTime,
            showDate = showDate,
            onShowTimeChange = viewModel::setShowTime,
            onShowDateChange = viewModel::setShowDate,
            onReset = {
                onReset()
                showSettings = false
            },
            onDismiss = { showSettings = false }
        )
    }

    // 拍照成功提示
    LaunchedEffect(lastSaved) {
        if (lastSaved != null) {
            viewModel.clearLastSaved()
        }
    }
}

@Composable
fun SettingsDialog(
    showTime: Boolean,
    showDate: Boolean,
    onShowTimeChange: (Boolean) -> Unit,
    onShowDateChange: (Boolean) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp)
            .background(Color.White),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(8.dp)
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text(
                text = "设置",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("水印显示时间", color = Color.Black, fontSize = 16.sp)
                Switch(checked = showTime, onCheckedChange = onShowTimeChange)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("水印显示日期", color = Color.Black, fontSize = 16.sp)
                Switch(checked = showDate, onCheckedChange = onShowDateChange)
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("重置编号到 1-1-a", color = Color.Black, fontSize = 16.sp)
                Button(onClick = onReset, colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFD32F2F)
                )) {
                    Text("重置")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("关闭", color = Color(0xFF1E88E5))
            }
        }
    }
}
