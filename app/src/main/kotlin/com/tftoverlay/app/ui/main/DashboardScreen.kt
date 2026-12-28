package com.tftoverlay.app.ui.main

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.tftoverlay.app.data.BubbleShape
import com.tftoverlay.app.data.LocalPrefsStore
import com.tftoverlay.app.data.PanelSize
import com.tftoverlay.app.data.TftRepository
import com.tftoverlay.app.overlay.OverlayStateStore
import com.tftoverlay.app.sync.MetaSyncScheduler
import com.tftoverlay.app.ui.overlay.FloatingWidgetAvatar
import com.tftoverlay.app.ui.overlay.OverlayPanelContent
import com.tftoverlay.app.util.AppUpdateInfo
import com.tftoverlay.app.util.AppUpdateManager
import com.tftoverlay.app.ui.theme.DangerRed
import com.tftoverlay.app.ui.theme.HextechBg
import com.tftoverlay.app.ui.theme.HextechBorder
import com.tftoverlay.app.ui.theme.HextechCyan
import com.tftoverlay.app.ui.theme.HextechGold
import com.tftoverlay.app.ui.theme.HextechGoldBright
import com.tftoverlay.app.ui.theme.HextechSurface
import com.tftoverlay.app.ui.theme.HextechSurfaceElevated
import com.tftoverlay.app.ui.theme.SuccessGreen
import com.tftoverlay.app.ui.theme.TextMuted
import com.tftoverlay.app.ui.theme.TextPrimary
import com.tftoverlay.app.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
  hasOverlayPermission: Boolean,
  hasNotificationPermission: Boolean,
  onRequestOverlayPermission: () -> Unit,
  onRequestNotificationPermission: () -> Unit,
  onRequestMediaProjection: () -> Unit,
  onToggleOverlay: () -> Unit,
  onLaunchTftWithOverlay: () -> Unit,
  onTriggerScan: () -> Unit,
  onPickCustomIcon: () -> Unit,
  onPinHomeScreenIcon: () -> Unit,
  onResetCustomIcon: () -> Unit
) {
  val context = LocalContext.current
  val isRunning by OverlayStateStore.isOverlayRunning.collectAsState()
  val pinnedDeckId by OverlayStateStore.pinnedDeckId.collectAsState()
  val settings by OverlayStateStore.settings.collectAsState()
  val hasProjection by OverlayStateStore.hasMediaProjection.collectAsState()
  val scanResult by OverlayStateStore.scanResult.collectAsState()
  val autoSyncConfig by OverlayStateStore.autoSyncConfig.collectAsState()
  val isMetaSyncing by OverlayStateStore.isMetaSyncing.collectAsState()
  val customIconPath by OverlayStateStore.customIconPath.collectAsState()
  val customIconVersion by OverlayStateStore.customIconVersion.collectAsState()

  var activePage by remember { mutableIntStateOf(0) } // 0 = 제어판, 1 = 인앱 미리보기
  var showRemoteUrlEditor by remember { mutableStateOf(false) }
  var remoteUrlDraft by remember(autoSyncConfig.remoteMetaUrl) { mutableStateOf(autoSyncConfig.remoteMetaUrl) }
  var appUpdateInfo by remember { mutableStateOf<AppUpdateInfo?>(null) }
  var isDownloadingApk by remember { mutableStateOf(false) }
  var apkDownloadProgress by remember { mutableIntStateOf(0) }
  val installedVersion = remember { AppUpdateManager.getInstalledVersionName(context) }
  val scope = rememberCoroutineScope()

  val nextMidnightLabel = remember(autoSyncConfig.enabled, autoSyncConfig.wifiOnly) {
    MetaSyncScheduler.nextMidnightDisplayLabel()
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(HextechBg)
      .statusBarsPadding()
  ) {
    // 헤더
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.verticalGradient(listOf(HextechSurface, HextechBg))
        )
        .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        AppIconAvatar(
          customIconPath = customIconPath,
          customIconVersion = customIconVersion,
          sizeDp = 36
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column {
          Text(
            text = "롤체 오버레이",
            color = HextechGoldBright,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold
          )
          Text(
            text = "v$installedVersion · 패치 ${autoSyncConfig.ddragonVersion} · 아침 7시 자동 업데이트",
            color = TextSecondary,
            fontSize = 11.sp
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // 상단 모드 전환 탭
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .background(HextechSurface)
          .border(1.dp, HextechBorder, RoundedCornerShape(10.dp))
          .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        listOf("오버레이 제어 & 설정", "덱 · 아이템 미리보기").forEachIndexed { idx, title ->
          val active = activePage == idx
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(8.dp))
              .background(if (active) HextechGold else HextechSurface)
              .clickable { activePage = idx }
              .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = title,
              color = if (active) HextechBg else TextSecondary,
              fontSize = 12.sp,
              fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium
            )
          }
        }
      }
    }

    if (activePage == 1) {
      Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        OverlayPanelContent(
          pinnedDeckId = pinnedDeckId,
          settings = settings,
          hasMediaProjection = hasProjection,
          scanResult = scanResult,
          onCollapse = {},
          onCloseOverlay = {},
          onTogglePin = { OverlayStateStore.togglePinnedDeck(it) },
          onOpacityChange = { OverlayStateStore.updateOpacity(it) },
          onShopRoiChange = { top, bottom -> OverlayStateStore.updateShopRoi(top, bottom) },
          onTriggerScan = onTriggerScan,
          onRequestProjection = onRequestMediaProjection,
          embeddedMode = true
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        // 메인 실행 버튼 + 원터치 롤체 모바일 동시 실행
        item {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = {
                if (!hasOverlayPermission) {
                  onRequestOverlayPermission()
                } else {
                  onToggleOverlay()
                }
              },
              colors = ButtonDefaults.buttonColors(
                containerColor = if (isRunning) DangerRed else HextechGold,
                contentColor = if (isRunning) TextPrimary else HextechBg
              ),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
              Icon(
                imageVector = if (isRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(24.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = when {
                  !hasOverlayPermission -> "먼저 '다른 앱 위에 표시' 권한 허용하기"
                  isRunning -> "오버레이 끄기"
                  else -> "플로팅 오버레이 시작하기"
                },
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold
              )
            }

            OutlinedButton(
              onClick = {
                if (!hasOverlayPermission) {
                  onRequestOverlayPermission()
                } else {
                  onLaunchTftWithOverlay()
                }
              },
              border = BorderStroke(1.2.dp, HextechCyan),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth().height(46.dp)
            ) {
              Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null,
                tint = HextechCyan,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "오버레이 켜고 롤체 모바일 바로 실행",
                color = HextechCyan,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }

        // 아침 7시 자동 메타 업데이트 카드
        item {
          SectionCard(title = "메타 자동 업데이트 (매일 아침 7시)") {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Default.Schedule, contentDescription = null, tint = HextechCyan, modifier = Modifier.size(15.dp))
                  Spacer(modifier = Modifier.width(5.dp))
                  Text("매일 아침 07:00 자동 업데이트", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                  text = if (autoSyncConfig.enabled) {
                    "다음 예약: $nextMidnightLabel (${if (autoSyncConfig.wifiOnly) "Wi-Fi 연결 시" else "모든 인터넷 연결 시"})"
                  } else {
                    "자동 업데이트 꺼짐"
                  },
                  color = if (autoSyncConfig.enabled) HextechCyan else TextMuted,
                  fontSize = 10.sp
                )
              }
              Switch(
                checked = autoSyncConfig.enabled,
                onCheckedChange = { enabled ->
                  val updated = autoSyncConfig.copy(enabled = enabled)
                  LocalPrefsStore.saveAutoSyncConfig(context, updated)
                  OverlayStateStore.updateAutoSyncConfig(updated)
                  MetaSyncScheduler.applySchedule(context, enabled, updated.wifiOnly)
                },
                colors = SwitchDefaults.colors(checkedThumbColor = HextechBg, checkedTrackColor = HextechGold)
              )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Wi-Fi 전용 vs 모든 인터넷 선택
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              listOf(true to "Wi-Fi 연결 시만", false to "Wi-Fi + 모바일 데이터").forEach { (wifiOnlyOpt, label) ->
                val active = autoSyncConfig.wifiOnly == wifiOnlyOpt
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (active) HextechCyan else HextechSurfaceElevated)
                    .clickable {
                      val updated = autoSyncConfig.copy(wifiOnly = wifiOnlyOpt)
                      LocalPrefsStore.saveAutoSyncConfig(context, updated)
                      OverlayStateStore.updateAutoSyncConfig(updated)
                      MetaSyncScheduler.applySchedule(context, updated.enabled, wifiOnlyOpt)
                    }
                    .padding(vertical = 7.dp),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = label,
                    color = if (active) HextechBg else TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
              text = autoSyncConfig.lastSyncLabel,
              color = TextSecondary,
              fontSize = 10.sp,
              lineHeight = 14.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "🔒 인게임 최적화: 오버레이 실행 중에는 네트워크 통신(0B) 및 백그라운드 업데이트를 자동 차단하고 로컬 캐시만 사용합니다.",
              color = SuccessGreen,
              fontSize = 10.sp,
              lineHeight = 13.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              OutlinedButton(
                onClick = {
                  if (!isMetaSyncing && !isDownloadingApk) {
                    scope.launch {
                      OverlayStateStore.setMetaSyncing(true)
                      // 1. 메타 & 아이콘 로컬 캐시 업데이트
                      val res = TftRepository.performFullMetaSync(
                        context = context,
                        currentConfig = autoSyncConfig,
                        isAutoTrigger = false
                      )
                      LocalPrefsStore.saveAutoSyncConfig(context, res)
                      OverlayStateStore.updateAutoSyncConfig(res)
                      OverlayStateStore.bumpDeckDataVersion()

                      // 2. GitHub Releases 새 앱 버전(APK) 자동 확인 및 즉시 다운로드/설치
                      val update = AppUpdateManager.checkLatestRelease(context, res.remoteMetaUrl)
                      appUpdateInfo = update
                      OverlayStateStore.setMetaSyncing(false)

                      if (update.hasUpdate && !update.apkDownloadUrl.isNullOrBlank()) {
                        isDownloadingApk = true
                        apkDownloadProgress = 5
                        val (_, msg) = AppUpdateManager.downloadAndLaunchInstall(
                          context = context,
                          apkUrl = update.apkDownloadUrl,
                          onProgress = { pct -> apkDownloadProgress = pct }
                        )
                        isDownloadingApk = false
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                      } else if (update.statusMessage.isNotBlank()) {
                        Toast.makeText(context, update.statusMessage, Toast.LENGTH_SHORT).show()
                      }
                    }
                  }
                },
                border = BorderStroke(1.dp, HextechCyan),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.weight(1f)
              ) {
                if (isMetaSyncing || isDownloadingApk) {
                  CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = HextechCyan)
                } else {
                  Icon(Icons.Default.Refresh, contentDescription = null, tint = HextechCyan, modifier = Modifier.size(15.dp))
                }
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                  text = when {
                    isDownloadingApk -> "앱 받는 중 $apkDownloadProgress%"
                    isMetaSyncing -> "업데이트 중..."
                    else -> "지금 업데이트 (앱+메타)"
                  },
                  color = HextechCyan,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold
                )
              }

              OutlinedButton(
                onClick = { showRemoteUrlEditor = !showRemoteUrlEditor },
                border = BorderStroke(1.dp, HextechBorder),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
              ) {
                Text(
                  text = if (showRemoteUrlEditor) "JSON 주소 접기" else "외부 메타 JSON",
                  color = TextSecondary,
                  fontSize = 11.sp
                )
              }
            }

            if (isDownloadingApk) {
              Spacer(modifier = Modifier.height(6.dp))
              LinearProgressIndicator(
                progress = { (apkDownloadProgress / 100f).coerceIn(0.05f, 1f) },
                color = HextechGold,
                trackColor = HextechBg,
                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp))
              )
            } else if (appUpdateInfo != null) {
              Spacer(modifier = Modifier.height(5.dp))
              Text(
                text = appUpdateInfo?.statusMessage.orEmpty(),
                color = if (appUpdateInfo?.hasUpdate == true) HextechGoldBright else TextMuted,
                fontSize = 10.sp
              )
            }

            if (showRemoteUrlEditor) {
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = "GitHub Actions 자동화 연결: '내아이디/저장소명' (예: myid/tft-overlay) 또는 Raw JSON URL을 입력하면 매일 밤 12시 자동으로 최신 KR 챌린저 메타가 반영됩니다.",
                color = TextMuted,
                fontSize = 10.sp,
                lineHeight = 13.sp
              )
              Spacer(modifier = Modifier.height(6.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(HextechBg)
                    .border(1.dp, HextechBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp),
                  contentAlignment = Alignment.CenterStart
                ) {
                  if (remoteUrlDraft.isEmpty()) {
                    Text("아이디/저장소명 또는 https://.../meta_decks.json", color = TextMuted, fontSize = 10.sp)
                  }
                  BasicTextField(
                    value = remoteUrlDraft,
                    onValueChange = { remoteUrlDraft = it },
                    singleLine = true,
                    cursorBrush = SolidColor(HextechGold),
                    textStyle = TextStyle(color = TextPrimary, fontSize = 11.sp),
                    modifier = Modifier.fillMaxWidth()
                  )
                }
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(HextechGold)
                    .clickable {
                      val normalized = TftRepository.normalizeRemoteMetaUrl(remoteUrlDraft)
                      remoteUrlDraft = normalized
                      val updated = autoSyncConfig.copy(remoteMetaUrl = normalized)
                      LocalPrefsStore.saveAutoSyncConfig(context, updated)
                      OverlayStateStore.updateAutoSyncConfig(updated)
                      showRemoteUrlEditor = false
                    }
                    .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                  Text("저장", color = HextechBg, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
              }
            }
          }
        }

        // 앱 & 오버레이 아이콘 커스터마이징 카드
        item {
          SectionCard(title = "내 사진으로 아이콘 바꾸기") {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically
            ) {
              AppIconAvatar(
                customIconPath = customIconPath,
                customIconVersion = customIconVersion,
                sizeDp = 52
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (customIconPath != null) "커스텀 사진 아이콘 적용됨" else "기본 TFT 헥스테크 아이콘 사용 중",
                  color = TextPrimary,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = "사진을 고르면 플로팅 버블이 즉시 바뀌고, 홈 화면에도 같은 사진으로 앱 아이콘을 바로 만들 수 있어요.",
                  color = TextSecondary,
                  fontSize = 10.sp,
                  lineHeight = 14.sp
                )
              }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Button(
                onClick = onPickCustomIcon,
                colors = ButtonDefaults.buttonColors(containerColor = HextechGold, contentColor = HextechBg),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.weight(1f)
              ) {
                Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("사진 선택", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
              }

              OutlinedButton(
                onClick = onPinHomeScreenIcon,
                border = BorderStroke(1.dp, HextechCyan),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.weight(1f)
              ) {
                Icon(Icons.AutoMirrored.Filled.AddToHomeScreen, contentDescription = null, tint = HextechCyan, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("홈 아이콘 추가", color = HextechCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
              }

              if (customIconPath != null) {
                OutlinedButton(
                  onClick = onResetCustomIcon,
                  border = BorderStroke(1.dp, HextechBorder),
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                  shape = RoundedCornerShape(8.dp)
                ) {
                  Icon(Icons.Default.Restore, contentDescription = "복원", tint = TextSecondary, modifier = Modifier.size(16.dp))
                }
              }
            }
          }
        }

        // 플로팅 위젯 커스터마이징 & 동작 설정 카드
        item {
          val presetBorderColors = remember {
            listOf(
              0L to "없음",
              0xFFC9A86AL to "골드",
              0xFFFFFFFFL to "화이트",
              0xFF0AC8B9L to "시안",
              0xFFEC4899L to "핑크",
              0xFFA855F7L to "퍼플",
              0xFF3B82F6L to "블루",
              0xFF10B981L to "민트",
              0xFFF97316L to "오렌지",
              0xFFEF4444L to "레드",
              0xFF1E293BL to "다크"
            )
          }
          var customHexInput by remember(settings.bubbleBorderColorHex) {
            mutableStateOf(
              if (settings.bubbleBorderColorHex == 0L) "" else String.format("#%06X", settings.bubbleBorderColorHex and 0xFFFFFFL)
            )
          }

          SectionCard(title = "플로팅 위젯 & 동작 설정") {
            // 실시간 미리보기
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(HextechBg)
                .border(1.dp, HextechBorder, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Box(
                modifier = Modifier.size(86.dp),
                contentAlignment = Alignment.Center
              ) {
                FloatingWidgetAvatar(
                  shape = settings.bubbleShape,
                  borderColorHex = settings.bubbleBorderColorHex,
                  sizeDp = settings.bubbleSizeDp,
                  customIconPath = customIconPath,
                  customIconVersion = customIconVersion
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "위젯 실시간 미리보기",
                  color = HextechGoldBright,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = "형태: ${settings.bubbleShape.label} · 크기: ${settings.bubbleSizeDp}dp",
                  color = TextPrimary,
                  fontSize = 11.sp
                )
                Text(
                  text = if (settings.bubbleBorderColorHex == 0L) "테두리: 없음" else "테두리: ${String.format("#%06X", settings.bubbleBorderColorHex and 0xFFFFFFL)}",
                  color = TextSecondary,
                  fontSize = 10.sp
                )
              }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 1. 위젯 형태 선택 (동그라미 / 네모 / 육각형 / 세모)
            Text("위젯 형태", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              BubbleShape.entries.forEach { shape ->
                val selected = settings.bubbleShape == shape
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (selected) HextechGold else HextechSurfaceElevated)
                    .clickable { OverlayStateStore.updateBubbleShape(shape, context) }
                    .padding(vertical = 8.dp),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = shape.label,
                    color = if (selected) HextechBg else TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 2. 위젯 아이콘 크기 슬라이더 (36dp ~ 84dp, 확장 창 크기와 별도)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text("위젯 아이콘 크기 (창 크기와 별도)", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
              Text("${settings.bubbleSizeDp}dp", color = HextechGoldBright, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Slider(
              value = settings.bubbleSizeDp.toFloat(),
              onValueChange = { OverlayStateStore.updateBubbleSize(it.toInt(), context) },
              valueRange = 36f..84f,
              steps = 23,
              colors = SliderDefaults.colors(thumbColor = HextechGold, activeTrackColor = HextechGold)
            )

            Spacer(modifier = Modifier.height(6.dp))

            // 3. 테두리 색상 선택 + HEX 직접 입력
            Text("위젯 테두리 색상", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth()
            ) {
              presetBorderColors.forEach { (hex, label) ->
                val selected = settings.bubbleBorderColorHex == hex
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  modifier = Modifier.clickable {
                    OverlayStateStore.updateBubbleBorderColor(hex, context)
                  }
                ) {
                  Box(
                    modifier = Modifier
                      .size(28.dp)
                      .clip(CircleShape)
                      .background(if (hex == 0L) HextechBg else Color(hex))
                      .border(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) HextechCyan else HextechBorder,
                        shape = CircleShape
                      ),
                    contentAlignment = Alignment.Center
                  ) {
                    if (hex == 0L) {
                      Text("✕", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                  }
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = label,
                    color = if (selected) HextechGoldBright else TextMuted,
                    fontSize = 9.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Box(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(7.dp))
                  .background(HextechBg)
                  .border(1.dp, HextechBorder, RoundedCornerShape(7.dp))
                  .padding(horizontal = 10.dp, vertical = 7.dp)
              ) {
                if (customHexInput.isEmpty()) {
                  Text("직접 색상 입력 (예: #FFD700)", color = TextMuted, fontSize = 11.sp)
                }
                BasicTextField(
                  value = customHexInput,
                  onValueChange = { customHexInput = it.take(7) },
                  singleLine = true,
                  cursorBrush = SolidColor(HextechGold),
                  textStyle = TextStyle(color = TextPrimary, fontSize = 11.sp),
                  modifier = Modifier.fillMaxWidth()
                )
              }
              Button(
                onClick = {
                  val cleaned = customHexInput.trim().removePrefix("#")
                  val parsed = cleaned.toLongOrNull(16)
                  if (cleaned.length == 6 && parsed != null) {
                    OverlayStateStore.updateBubbleBorderColor(0xFF000000L or parsed, context)
                    Toast.makeText(context, "테두리 색상 #$cleaned 적용됨", Toast.LENGTH_SHORT).show()
                  } else {
                    Toast.makeText(context, "6자리 HEX 색상을 입력하세요 (예: #FF69B4)", Toast.LENGTH_SHORT).show()
                  }
                },
                colors = ButtonDefaults.buttonColors(containerColor = HextechSurfaceElevated, contentColor = HextechGoldBright),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(7.dp)
              ) {
                Text("색상 적용", fontSize = 11.sp, fontWeight = FontWeight.Bold)
              }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 4. 바깥 화면 터치 시 자동 접기 (기본값 OFF = 창 안 닫힘)
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text("다른 화면 터치 시 오버레이 자동 접기", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text(
                  text = if (settings.collapseOnOutsideTouch) {
                    "켜짐: 게임 화면 등 바깥을 누르면 아이콘으로 접힙니다."
                  } else {
                    "꺼짐(기본): 바깥 화면을 눌러도 창이 닫히지 않고 유지됩니다."
                  },
                  color = if (settings.collapseOnOutsideTouch) HextechCyan else TextSecondary,
                  fontSize = 10.sp,
                  lineHeight = 14.sp
                )
              }
              Switch(
                checked = settings.collapseOnOutsideTouch,
                onCheckedChange = { OverlayStateStore.updateCollapseOnOutsideTouch(it, context) },
                colors = SwitchDefaults.colors(checkedThumbColor = HextechBg, checkedTrackColor = HextechGold)
              )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 5. 위젯 가장자리 자석 붙이기 (엣지 스냅)
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text("위젯 가장자리 자석 붙이기", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text(
                  text = "위젯을 놓으면 좌·우 화면 끝선에 자동으로 깔끔하게 붙습니다.",
                  color = TextSecondary,
                  fontSize = 10.sp,
                  lineHeight = 14.sp
                )
              }
              Switch(
                checked = settings.edgeSnapEnabled,
                onCheckedChange = { OverlayStateStore.updateEdgeSnapEnabled(it, context) },
                colors = SwitchDefaults.colors(checkedThumbColor = HextechBg, checkedTrackColor = HextechGold)
              )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 6. 3초 미사용 시 자동 반투명
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text("위젯 미사용 시 자동 반투명", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text(
                  text = "3초간 만지지 않으면 은은하게 반투명해져 게임 시야를 덜 가립니다.",
                  color = TextSecondary,
                  fontSize = 10.sp,
                  lineHeight = 14.sp
                )
              }
              Switch(
                checked = settings.autoDimBubble,
                onCheckedChange = { OverlayStateStore.updateAutoDimBubble(it, context) },
                colors = SwitchDefaults.colors(checkedThumbColor = HextechBg, checkedTrackColor = HextechGold)
              )
            }
          }
        }

        // 권한 체크리스트
        item {
          SectionCard(title = "필수 · 선택 권한 설정") {
            PermissionRow(
              title = "1. 다른 앱 위에 표시 (필수)",
              subtitle = "롤체 모바일 위에 플로팅 버블과 덱 패널을 띄웁니다.",
              granted = hasOverlayPermission,
              actionLabel = "권한 설정",
              onAction = onRequestOverlayPermission
            )
            Spacer(modifier = Modifier.height(8.dp))
            PermissionRow(
              title = "2. 알림 권한 (권장)",
              subtitle = "백그라운드 유지 및 상단바 원터치 종료에 사용됩니다.",
              granted = hasNotificationPermission,
              actionLabel = "허용",
              onAction = onRequestNotificationPermission
            )
            Spacer(modifier = Modifier.height(8.dp))
            PermissionRow(
              title = "3. 화면 인식 권한 (3단계 스마트 기능)",
              subtitle = "MediaProjection으로 상점 5칸 ROI를 스캔합니다.",
              granted = hasProjection,
              actionLabel = if (isRunning) "권한 켜기" else "오버레이 후 켜기",
              onAction = onRequestMediaProjection
            )
          }
        }

        // 오버레이 커스터마이징
        item {
          SectionCard(title = "오버레이 화면 설정 (S26 울트라 최적화)") {
            Text(
              text = "배경 불투명도: ${(settings.opacity * 100).toInt()}%",
              color = TextPrimary,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold
            )
            Slider(
              value = settings.opacity,
              onValueChange = { OverlayStateStore.updateOpacity(it, context) },
              valueRange = 0.50f..1.0f,
              colors = SliderDefaults.colors(thumbColor = HextechGold, activeTrackColor = HextechGold)
            )

            Spacer(modifier = Modifier.height(6.dp))
            Text("패널 크기", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              PanelSize.entries.forEach { size ->
                val selected = settings.panelSize == size
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (selected) HextechGold else HextechSurfaceElevated)
                    .clickable { OverlayStateStore.updatePanelSize(size, context) }
                    .padding(vertical = 8.dp),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = size.label,
                    color = if (selected) HextechBg else TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("핀 고정 덱 미니바 표시", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text("접었을 때도 버블 옆에 목표 덱과 핵심템을 표시합니다.", color = TextSecondary, fontSize = 10.sp)
              }
              Switch(
                checked = settings.showPinnedMiniBar,
                onCheckedChange = { OverlayStateStore.updateShowPinnedMiniBar(it, context) },
                colors = SwitchDefaults.colors(checkedThumbColor = HextechBg, checkedTrackColor = HextechGold)
              )
            }
          }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
      }
    }
  }
}

@Composable
private fun AppIconAvatar(
  customIconPath: String?,
  customIconVersion: Long,
  sizeDp: Int
) {
  val context = LocalContext.current
  Box(
    modifier = Modifier
      .size(sizeDp.dp)
      .clip(CircleShape)
      .background(HextechSurfaceElevated)
      .border(1.8.dp, HextechGold, CircleShape),
    contentAlignment = Alignment.Center
  ) {
    if (!customIconPath.isNullOrBlank() && File(customIconPath).exists()) {
      val req = remember(customIconPath, customIconVersion) {
        ImageRequest.Builder(context)
          .data(File(customIconPath))
          .memoryCacheKey("$customIconPath#$customIconVersion")
          .diskCacheKey("$customIconPath#$customIconVersion")
          .build()
      }
      AsyncImage(
        model = req,
        contentDescription = "앱 아이콘",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize().clip(CircleShape)
      )
    } else {
      Icon(
        imageVector = Icons.Default.Layers,
        contentDescription = null,
        tint = HextechGold,
        modifier = Modifier.size((sizeDp * 0.55f).dp)
      )
    }
  }
}

@Composable
private fun SectionCard(
  title: String,
  content: @Composable () -> Unit
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .background(HextechSurface)
      .border(1.dp, HextechBorder, RoundedCornerShape(12.dp))
      .padding(14.dp)
  ) {
    Text(
      text = title,
      color = HextechGold,
      fontSize = 13.sp,
      fontWeight = FontWeight.Bold
    )
    Spacer(modifier = Modifier.height(10.dp))
    content()
  }
}

@Composable
private fun PermissionRow(
  title: String,
  subtitle: String,
  granted: Boolean,
  actionLabel: String,
  onAction: () -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(8.dp))
      .background(HextechSurfaceElevated.copy(alpha = 0.6f))
      .padding(10.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Icon(
      imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.Warning,
      contentDescription = null,
      tint = if (granted) SuccessGreen else HextechGold,
      modifier = Modifier.size(20.dp)
    )
    Spacer(modifier = Modifier.width(8.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(title, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
      Text(subtitle, color = TextSecondary, fontSize = 10.sp, lineHeight = 13.sp)
    }
    Spacer(modifier = Modifier.width(8.dp))
    if (granted) {
      Text(
        text = "허용됨",
        color = SuccessGreen,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold
      )
    } else {
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(6.dp))
          .background(HextechGold)
          .clickable { onAction() }
          .padding(horizontal = 10.dp, vertical = 6.dp)
      ) {
        Text(actionLabel, color = HextechBg, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
      }
    }
  }
}
