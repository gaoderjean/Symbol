package com.example.ui.components

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val ALIPAY_QR_URL = "https://qr.alipay.com/2m61033402ctmeyllqvaa0d"
private val WeChatGreen = Color(0xFF07C160)
private val AlipayBlue = Color(0xFF1677FF)

private enum class DonateMethod(
  val title: String,
  val subtitle: String,
  val resId: Int,
  val fileName: String,
  val accentColor: Color,
) {
  WECHAT(
    title = "微信打赏",
    subtitle = "保存收款码并打开微信",
    resId = R.drawable.qr_wechat_donate,
    fileName = "shifu_wechat_donate.png",
    accentColor = WeChatGreen,
  ),
  ALIPAY(
    title = "支付宝打赏",
    subtitle = "点按直接跳转支付宝付款",
    resId = R.drawable.qr_alipay_donate,
    fileName = "shifu_alipay_donate.png",
    accentColor = AlipayBlue,
  ),
}

@Composable
fun DonateSupportCard(
  onNotify: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var zoomedMethod by remember { mutableStateOf<DonateMethod?>(null) }

  val triggerWeChatPay: () -> Unit = {
    scope.launch {
      val saved = saveQrDrawableToGallery(context, DonateMethod.WECHAT.resId, DonateMethod.WECHAT.fileName)
      val launched = launchWeChat(context)
      when {
        saved && launched -> onNotify("收款码已存相册，请在微信扫一扫中选取")
        saved -> onNotify("微信收款码已保存至相册，请打开微信扫一扫")
        launched -> onNotify("正在打开微信，可截图上方收款码扫码")
        else -> onNotify("请长按或点开收款码，使用微信扫一扫付款")
      }
    }
  }

  val triggerAlipayPay: () -> Unit = {
    val launched = launchAlipayDirect(context)
    if (launched) {
      onNotify("正在跳转支付宝付款")
    } else {
      scope.launch {
        val saved =
          saveQrDrawableToGallery(context, DonateMethod.ALIPAY.resId, DonateMethod.ALIPAY.fileName)
        onNotify(if (saved) "未检测到支付宝，已保存收款码至相册" else "未检测到支付宝，可点开二维码扫码")
      }
    }
  }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = modifier.fillMaxWidth().testTag("about_donate_card"),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Rounded.LocalCafe,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "给开发者买瓶矿泉水",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      Text(
        text = "如果「拾符」曾让你的文字输入更顺手，欢迎给开发者买瓶矿泉水 💧 您的每一份心意，都是独立维护下去的动力。",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      // Side-by-side trimmed WeChat & Alipay QR Cards
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        DonateQrColumn(
          method = DonateMethod.WECHAT,
          buttonLabel = "微信打赏",
          onZoom = { zoomedMethod = DonateMethod.WECHAT },
          onPayClick = triggerWeChatPay,
          modifier = Modifier.weight(1f).testTag("donate_wechat_card"),
        )
        DonateQrColumn(
          method = DonateMethod.ALIPAY,
          buttonLabel = "支付宝打赏",
          onZoom = { zoomedMethod = DonateMethod.ALIPAY },
          onPayClick = triggerAlipayPay,
          modifier = Modifier.weight(1f).testTag("donate_alipay_card"),
        )
      }

      // Voluntary Gift Notice
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = "特别说明：自愿赠与、非购买服务。「拾符」全部符号与悬浮功能均免费开放使用。",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
        )
      }
    }
  }

  zoomedMethod?.let { method ->
    AlertDialog(
      onDismissRequest = { zoomedMethod = null },
      title = { Text(method.title) },
      text = {
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shadowElevation = 3.dp,
            modifier = Modifier.fillMaxWidth(0.86f).aspectRatio(720f / 820f),
          ) {
            Image(
              painter = painterResource(id = method.resId),
              contentDescription = "${method.title}二维码",
              contentScale = ContentScale.Fit,
              modifier = Modifier.fillMaxSize().padding(6.dp),
            )
          }

          Text(
            text = method.subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = {
                scope.launch {
                  val saved = saveQrDrawableToGallery(context, method.resId, method.fileName)
                  onNotify(if (saved) "已保存收款码至系统相册" else "保存失败，请直接截图")
                }
              },
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
              modifier = Modifier.weight(1f).height(42.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Download,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text("保存图片", style = MaterialTheme.typography.labelMedium)
            }

            Button(
              onClick = {
                zoomedMethod = null
                if (method == DonateMethod.ALIPAY) triggerAlipayPay() else triggerWeChatPay()
              },
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = method.accentColor,
                  contentColor = Color.White,
                ),
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
              modifier = Modifier.weight(1f).height(42.dp),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = if (method == DonateMethod.ALIPAY) "打开支付宝" else "打开微信",
                style = MaterialTheme.typography.labelMedium,
              )
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { zoomedMethod = null }) {
          Text("关闭")
        }
      },
    )
  }
}

@Composable
private fun DonateQrColumn(
  method: DonateMethod,
  buttonLabel: String,
  onZoom: () -> Unit,
  onPayClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = method.accentColor.copy(alpha = 0.06f),
    border = BorderStroke(1.dp, method.accentColor.copy(alpha = 0.28f)),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Box(
          modifier =
            Modifier.size(8.dp)
              .clip(RoundedCornerShape(4.dp))
              .background(method.accentColor)
        )
        Text(
          text = method.title,
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        shadowElevation = 2.dp,
        modifier =
          Modifier.fillMaxWidth()
            .aspectRatio(720f / 820f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onZoom),
      ) {
        Image(
          painter = painterResource(id = method.resId),
          contentDescription = "${method.title}，点击放大",
          contentScale = ContentScale.Fit,
          modifier = Modifier.fillMaxSize().padding(4.dp),
        )
      }

      Button(
        onClick = onPayClick,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = method.accentColor,
            contentColor = Color.White,
          ),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
        modifier = Modifier.fillMaxWidth().height(38.dp),
      ) {
        Icon(
          imageVector =
            if (method == DonateMethod.ALIPAY) Icons.AutoMirrored.Rounded.OpenInNew
            else Icons.Rounded.QrCodeScanner,
          contentDescription = null,
          modifier = Modifier.size(14.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = buttonLabel, fontSize = 12.sp, fontWeight = FontWeight.Medium)
      }
    }
  }
}

private fun launchAlipayDirect(context: Context): Boolean {
  val encodedQr = Uri.encode(ALIPAY_QR_URL)
  val directUri =
    Uri.parse("alipays://platformapi/startapp?saId=10000007&qrcode=$encodedQr")
  val directIntent =
    Intent(Intent.ACTION_VIEW, directUri).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
  try {
    context.startActivity(directIntent)
    return true
  } catch (_: Exception) {
    // Fallback to Alipay HTTPS QR URL
  }
  val webIntent =
    Intent(Intent.ACTION_VIEW, Uri.parse(ALIPAY_QR_URL)).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  return try {
    context.startActivity(webIntent)
    true
  } catch (_: Exception) {
    false
  }
}

private fun launchWeChat(context: Context): Boolean {
  val scanIntent =
    Intent().apply {
      setClassName("com.tencent.mm", "com.tencent.mm.ui.LauncherUI")
      putExtra("LauncherUI.From.Scaner.Shortcut", true)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    }
  try {
    context.startActivity(scanIntent)
    return true
  } catch (_: Exception) {
    // Fallback to normal WeChat launch
  }
  val launchIntent = context.packageManager.getLaunchIntentForPackage("com.tencent.mm")
  if (launchIntent != null) {
    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return try {
      context.startActivity(launchIntent)
      true
    } catch (_: Exception) {
      false
    }
  }
  return false
}

private suspend fun saveQrDrawableToGallery(
  context: Context,
  resId: Int,
  fileName: String,
): Boolean =
  withContext(Dispatchers.IO) {
    try {
      val bitmap = BitmapFactory.decodeResource(context.resources, resId) ?: return@withContext false
      val resolver = context.contentResolver
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val values =
          ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/拾符")
            put(MediaStore.Images.Media.IS_PENDING, 1)
          }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
          ?: return@withContext false
        resolver.openOutputStream(uri)?.use { out ->
          bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        true
      } else {
        @Suppress("DEPRECATION")
        val inserted =
          MediaStore.Images.Media.insertImage(resolver, bitmap, fileName, "拾符打赏收款码")
        inserted != null
      }
    } catch (_: Exception) {
      false
    }
  }
