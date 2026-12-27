package com.nowman.k9defense
//2026.12.27 수정3

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.media.AudioAttributes
import android.media.SoundPool
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import com.airbnb.lottie.LottieComposition
import com.airbnb.lottie.LottieCompositionFactory
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class GameView(context: Context) : SurfaceView(context), SurfaceHolder.Callback, Runnable {

    private var gameThread: Thread? = null
    private var running = false

    // Bitmaps
    private var turretBottomBitmap: Bitmap? = null
    private var turretBottom1Bitmap: Bitmap? = null
    private var turretTopBitmap: Bitmap? = null
    private var turretTopDamaged1: Bitmap? = null
    private var turretTopDamaged2: Bitmap? = null
    private var turretTopDamaged3: Bitmap? = null
    private var monsterBitmap: Bitmap? = null
    private var drone1Bitmap: Bitmap? = null
    private var drone2Bitmap: Bitmap? = null
    private var boss1Bitmap: Bitmap? = null
    private var boss2Bitmap: Bitmap? = null
    private var boss3Bitmap: Bitmap? = null
    private var bulletBitmap: Bitmap? = null
    private var backgroundBitmap: Bitmap? = null
    private var background2Bitmap: Bitmap? = null
    private var background3Bitmap: Bitmap? = null
    private var crosshairBitmap: Bitmap? = null
    private var laserTurretBitmap: Bitmap? = null
    private var miniTurretBottomBitmap: Bitmap? = null
    private var miniTurretTopBitmap: Bitmap? = null
    private var miniTurretBrokenTopBitmap: Bitmap? = null
    private var capturedBgBitmap: Bitmap? = null
    private var guardComposition: LottieComposition? = null
    private var tankerDroneComposition: LottieComposition? = null

    // Game State
    private var score = 0
    private var lives = 3
    private var isGameOver = false
    private var isSelectingLevel = true
    private var levelScrollY = 0f
    private val levelButtons = mutableListOf<RectF>()
    private var wave = 1
    private var monstersKilledInWave = 0
    private var monstersSpawnedInWave = 0
    private var monstersPerWave = 10

    // FPS Counter
    private var currentFPS = 0
    private var frameCount = 0
    private var lastFPSUpdateTime = 0L

    // Sound System
    private var soundPool: SoundPool? = null
    private var gunSoundId: Int = 0
    private var laserSoundId: Int = 0
    private var bossLaserSoundId: Int = 0
    private var radarSoundId: Int = 0
    private var k9MoveSoundId: Int = 0
    private var moveSoundStreamId: Int = 0
    private var shockSoundId: Int = 0
    private var explosionSoundId: Int = 0
    private var alertSoundId: Int = 0
    private var enemyGunSoundId: Int = 0
    private var droneSpawnSoundId: Int = 0
    private var droneDestroySoundId1: Int = 0
    private var droneDestroySoundId2: Int = 0
    private var sparkSoundId: Int = 0
    private var soundsLoaded = false

    private val droneSpawnSoundTimes = mutableListOf<Long>()
    private val droneDestroySoundTimes = mutableListOf<Long>()
    private val sparkSoundTimes = mutableListOf<Long>()
    private val MAX_DRONE_SIMULTANEOUS_SOUNDS = 3
    private val DRONE_SOUND_WINDOW_MS = 300L

    // Wave Warning System
    private var isShowingWaveWarning = true
    private var waveWarningTimer = 120
    private var autoHealTimer = 0
    private val HEAL_COOLDOWN = 40 * 60

    // Upgrade System
    private var miniTurretCount = 0
    private var miniTurretUpgradeLevel = 0
    private var splashMultiplier = 1.0f
    private var atkLevel = 0
    private var spdLevel = 0
    private var countLevel = 0
    private var pierceLevel_stat = 0
    
    // Obstacle Placement System
    private var isPlacingObstacle = false
    private var tempObstaclePos = android.graphics.PointF()
    private val obstacles = mutableListOf<Obstacle>()
    private val confirmBtnRect = RectF()

    // Mini-game System
    private var isShowingUpgrade = false
    private val cardBounds = mutableListOf<RectF>()
    private var isMiniGameActive = false
    private var miniGameScrollX = 0f
    private var miniGameScrollY = 0f 
    private var miniGameTargetX = 0f
    private var miniGameTargetY = 0f
    private var miniGameFlightType = 0
    private var miniGameDirection = 1
    private var miniGameSuccess = false
    private var isChoosingCards = false
    private var miniGameDelayTimer = 0 
    private var miniGameFrameTimer = 0f
    private val MINIGAME_DELAY = 40 
    private var miniGameCaptureCount = 0
    private var miniGameRequiredCaptures = 1
    private var stunLevel = 0
    private val continueBtnRect = RectF()
    private val tutorialBtnRect = RectF()
    
    // Vertical Scrolling Roadmap System (Option C 2x Scale)
    private var isDevMode = false
    private var maxUnlockedWave = 1
    private var selectedRoadmapWave = 1
    private var roadmapScrollY = 0f
    private var isDraggingRoadmap = false
    private var touchDownY = 0f
    private var lastScrollY = 0f
    private val roadmapNodeRects = Array(30) { RectF() }
    private val startRoadmapBtnRect = RectF()
    private val devModeBtnRect = RectF()

    private var miniGameAmmo = 3
    private var miniGameShellsInFlight = 0
    private var miniGameReloadTimer = 0
    private var cardsPickedCount = 0
    private var maxCardsToPick = 1
    private val flippedCards = mutableListOf<Boolean>()
    private val cardSelectionPool = mutableListOf<UpgradeCard>()
    private val miniGameRect = RectF()
    private val greenZoneRect = RectF()
    private var greenZoneX = 0f 
    private val captureBtnRect = RectF()
    private val allUpgradeOptions = mutableListOf<UpgradeCard>()

    // Tutorial System
    private var tutorialStep = 0
    private var isTutorialActive = false
    private var captureTutorialStep = 0
    private var isCaptureTutorialActive = false
    private var isShowingNewDronePopup = false
    private var newDronePopupTitle = ""
    private var newDronePopupDesc = ""
    private var newDronePopupBitmap: Bitmap? = null
    private var isShowingCardIntroPopup = false
    private var isShowingObstacleIntroPopup = false
    private var hasShownCardIntro = false
    private var lastIntroWave = -1
    private val tutorialOverlayP = Paint().apply { color = Color.argb(180, 0, 0, 0); isAntiAlias = true }
    private val tutorialTextP = Paint().apply { color = Color.WHITE; textSize = 68f; textAlign = Paint.Align.CENTER; isFakeBoldText = true; isAntiAlias = true; setShadowLayer(8f, 0f, 0f, Color.BLACK) }
    private val tutorialHighlightP = Paint().apply { color = Color.YELLOW; style = Paint.Style.STROKE; strokeWidth = 8f; isAntiAlias = true }

    // Screen Transition System
    private var isTransitioning = false
    private var transitionAlpha = 0f
    private var transitionDirection = 1
    private var pendingUpgradeScreen = false
    private var isWaveClearTransition = false
    private var isShowingWaveClearMessage = false
    private var isShowingBossWarning = false
    private var bossWarningTimer = 0

    // Card Animation System
    private var selectedCard: UpgradeCard? = null
    private var cardFlipProgress = 0f
    private var cardZoomProgress = 0f
    private var isAnimatingCard = false
    private var animationTimer = 0
    private val ANIM_DURATION = 30

    // Laser System
    private var hasLaser = false
    private var laserLevel = 0
    private var laserAngle = -90f
    private var laserCooldown = 0
    private var laserActiveFrames = 0
    private val laserMaxCooldown = 120

    // Special Skill
    private var chargeLevel = 0f
    private val maxCharge = 100f
    private val chargePerFrame = 1f / 24f
    private var isFlashing = false
    private var flashAlpha = 0
    private var touchStartX = 0f
    private var touchStartY = 0f
    private var isDraggingTurret = false
    
    // Visual Effects
    private var hintAlpha = 0
    private var hintDirection = 1
    private var shockwaveRadius = 0f
    private var isShockwaving = false
    private var isTouchOnGauge = false

    // Game Objects
    private val turrets = mutableListOf<Turret>()
    private val bullets = mutableListOf<Bullet>()
    private val monsters = mutableListOf<Monster>()
    private val particles = mutableListOf<Particle>()

    // Reusable Paint & UI Objects (Memory Optimization)
    private val navBarP = Paint().apply { color = Color.BLACK; style = Paint.Style.FILL; isAntiAlias = true }
    private val waveGaugeBgP = Paint().apply { color = Color.DKGRAY; style = Paint.Style.FILL; isAntiAlias = true }
    private val waveGaugeFillP = Paint().apply { color = Color.YELLOW; style = Paint.Style.FILL; isAntiAlias = true }
    private val navTextP = Paint().apply { color = Color.WHITE; textSize = 35f; isFakeBoldText = true; textAlign = Paint.Align.CENTER; isAntiAlias = true }
    private val textP = Paint().apply { color = Color.WHITE; textSize = 60f; isFakeBoldText = true; isAntiAlias = true }
    private val warningP = Paint().apply { color = Color.YELLOW; textSize = 100f; textAlign = Paint.Align.CENTER; isFakeBoldText = true; isAntiAlias = true }
    private val flashP = Paint().apply { color = Color.WHITE; isAntiAlias = true }
    private val shockwaveP = Paint().apply { color = Color.CYAN; style = Paint.Style.STROKE; strokeWidth = 30f; isAntiAlias = true }
    private val laserGuideP = Paint().apply { color = Color.RED; alpha = 50; strokeWidth = 2f; isAntiAlias = true }
    private val laserMainP = Paint().apply { color = Color.RED; strokeWidth = 15f; setShadowLayer(30f, 0f, 0f, Color.RED); isAntiAlias = true }
    private val laserCoreP = Paint().apply { color = Color.WHITE; strokeWidth = 5f; isAntiAlias = true }
    private val overlayP = Paint().apply { color = Color.argb(210, 10, 15, 30); isAntiAlias = true }
    private val cardBgP = Paint().apply { color = Color.rgb(30, 40, 60); style = Paint.Style.FILL; isAntiAlias = true }
    private val cardBorderP = Paint().apply { style = Paint.Style.STROKE; strokeWidth = 6f; isAntiAlias = true }
    private val iconP = Paint().apply { style = Paint.Style.FILL; isAntiAlias = true }
    private val lightningP = Paint().apply { color = Color.CYAN; strokeWidth = 5f; style = Paint.Style.STROKE; isAntiAlias = true }
    private val gaugeBgP = Paint().apply { color = Color.DKGRAY; style = Paint.Style.FILL; isAntiAlias = true }
    private val gaugeBorderP = Paint().apply { color = Color.WHITE; style = Paint.Style.STROKE; strokeWidth = 3f; isAntiAlias = true }
    private val gaugeFillP = Paint().apply { style = Paint.Style.FILL; isAntiAlias = true }
    private val tempRectF = RectF()
    private val tempPath = Path()
    private val sharedPaint = Paint().apply { isAntiAlias = true }

    private var isPaused = false
    private val pauseBtnRect = RectF()
    private val resumeBtnRect = RectF()
    private val quitBtnRect = RectF()
    private val debugUpgradeBtnRect = RectF()
    private val exitUpgradeBtnRect = RectF()
    private var isInitialized = false

    init {
        holder.addCallback(this)
        loadResources()
        initSound()
    }

    private fun initSound() {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        soundPool = SoundPool.Builder().setMaxStreams(15).setAudioAttributes(audioAttributes).build()
        soundPool?.setOnLoadCompleteListener { _, _, status -> if (status == 0) soundsLoaded = true }
        gunSoundId = soundPool?.load(context, resources.getIdentifier("gun", "raw", context.packageName), 1) ?: 0
        laserSoundId = soundPool?.load(context, resources.getIdentifier("laser", "raw", context.packageName), 1) ?: 0
        bossLaserSoundId = soundPool?.load(context, resources.getIdentifier("boss_laser", "raw", context.packageName), 1) ?: 0
        radarSoundId = soundPool?.load(context, resources.getIdentifier("radar", "raw", context.packageName), 1) ?: 0
        k9MoveSoundId = soundPool?.load(context, resources.getIdentifier("k9_move", "raw", context.packageName), 1) ?: 0
        shockSoundId = soundPool?.load(context, resources.getIdentifier("shock", "raw", context.packageName), 1) ?: 0
        explosionSoundId = soundPool?.load(context, resources.getIdentifier("explosion", "raw", context.packageName), 1) ?: 0
        alertSoundId = soundPool?.load(context, resources.getIdentifier("alert1", "raw", context.packageName), 1) ?: 0
        enemyGunSoundId = soundPool?.load(context, resources.getIdentifier("gun_1", "raw", context.packageName), 1) ?: 0

        droneSpawnSoundId = soundPool?.load(context, resources.getIdentifier("radar", "raw", context.packageName), 1) ?: 0
        droneDestroySoundId1 = soundPool?.load(context, resources.getIdentifier("game_explosion1", "raw", context.packageName), 1) ?: 0
        droneDestroySoundId2 = soundPool?.load(context, resources.getIdentifier("game_explosion2", "raw", context.packageName), 1) ?: 0
        sparkSoundId = soundPool?.load(context, resources.getIdentifier("spark1", "raw", context.packageName), 1) ?: 0
    }

    private fun playDroneSpawnSound() {
        playControlledDroneSound(droneSpawnSoundId, 0.5f, droneSpawnSoundTimes, probability = 0.4)
    }

    private fun playDroneDestroySound() {
        val soundId = if (Math.random() < 0.5) droneDestroySoundId1 else droneDestroySoundId2
        playControlledDroneSound(soundId, 0.6f, droneDestroySoundTimes, probability = 1.0)
    }

    private fun playSparkSound() {
        playControlledDroneSound(sparkSoundId, 0.6f, sparkSoundTimes, probability = 1.0)
    }

    private fun playControlledDroneSound(soundId: Int, volume: Float, trackerList: MutableList<Long>, probability: Double = 1.0) {
        if (!soundsLoaded || soundPool == null || soundId == 0) return

        // 확률 재생 체크 (100%일 경우 즉시 통과, 40%일 경우 확률 제어)
        if (probability < 1.0 && Math.random() >= probability) return

        val now = System.currentTimeMillis()
        synchronized(trackerList) {
            // 300ms 이내 재생된 효과음만 카운트
            trackerList.removeAll { now - it > DRONE_SOUND_WINDOW_MS }

            // 최대 동시 재생 수 3개 제한
            if (trackerList.size >= MAX_DRONE_SIMULTANEOUS_SOUNDS) return

            trackerList.add(now)
        }

        // 피치 랜덤 변조 (0.8f ~ 1.2f)로 타격감 및 다채로움 부여
        val randomPitch = 0.8f + (Math.random().toFloat() * 0.4f)
        soundPool?.play(soundId, volume, volume, 0, 0, randomPitch)
    }

    private fun loadResources() {
        turretBottomBitmap = loadBitmap("turret_bottom")
        turretBottom1Bitmap = loadBitmap("turret_bottom1")
        turretTopBitmap = loadBitmap("turret_top")
        turretTopDamaged1 = loadBitmap("turret1_top"); turretTopDamaged2 = loadBitmap("turret2_top"); turretTopDamaged3 = loadBitmap("turret3_top")
        monsterBitmap = loadBitmap("drone_ani"); drone1Bitmap = loadBitmap("drone1_ani"); drone2Bitmap = loadBitmap("drone2_ani")
        boss1Bitmap = loadBitmap("drone_boss1_ani"); boss2Bitmap = loadBitmap("drone_boss2_ani"); boss3Bitmap = loadBitmap("drone_boss3_ani")
        bulletBitmap = loadBitmap("bullet"); backgroundBitmap = loadBitmap("back1"); background2Bitmap = loadBitmap("back2"); background3Bitmap = loadBitmap("back3")
        crosshairBitmap = loadBitmap("crosshair"); laserTurretBitmap = loadBitmap("razer"); miniTurretBottomBitmap = loadBitmap("mini_turret_bottom")
        miniTurretTopBitmap = loadBitmap("mini_turret_top"); miniTurretBrokenTopBitmap = loadBitmap("mini_turret2_top"); capturedBgBitmap = loadBitmap("captured")
        val guardId = resources.getIdentifier("guard", "raw", context.packageName)
        if (guardId != 0) LottieCompositionFactory.fromRawRes(context, guardId).addListener { guardComposition = it }
        val droneLottieId = resources.getIdentifier("drone", "raw", context.packageName)
        if (droneLottieId != 0) LottieCompositionFactory.fromRawRes(context, droneLottieId).addListener { tankerDroneComposition = it }
    }

    private fun loadBitmap(name: String): Bitmap? {
        val id = resources.getIdentifier(name, "drawable", context.packageName); return if (id != 0) BitmapFactory.decodeResource(resources, id) else null
    }

    override fun surfaceCreated(holder: SurfaceHolder) { resume() }
    override fun surfaceChanged(holder: SurfaceHolder, f: Int, w: Int, h: Int) { if (!isInitialized) { initGame(); isInitialized = true } }
    override fun surfaceDestroyed(holder: SurfaceHolder) { saveGameState(); pause() }

    private fun initGame() { resetGame() }
    private fun resetGame() {
        score = 0; lives = 3; isGameOver = false; isSelectingLevel = true; isShowingUpgrade = false; isPlacingObstacle = false
        obstacles.clear(); waveWarningTimer = 120; wave = 1; monstersKilledInWave = 0; monstersSpawnedInWave = 0
        isShowingWaveWarning = false
        lastIntroWave = -1
        hasShownCardIntro = false
        val prefs = context.getSharedPreferences("GameSave", Context.MODE_PRIVATE)
        maxUnlockedWave = prefs.getInt("maxUnlockedWave", 1)
        selectedRoadmapWave = maxUnlockedWave
        roadmapScrollY = ((maxUnlockedWave - 1) * 160f).coerceIn(0f, 29 * 160f)
        miniTurretCount = 0; miniTurretUpgradeLevel = 0; atkLevel = 0; spdLevel = 0; countLevel = 0; pierceLevel_stat = 0
        chargeLevel = 0f; isFlashing = false; flashAlpha = 0; splashMultiplier = 1.0f; hasLaser = false; laserLevel = 0; laserCooldown = 0; laserActiveFrames = 0
        tutorialStep = 0; isTutorialActive = false
        synchronized(turrets) { turrets.clear() }; synchronized(bullets) { bullets.clear() }; synchronized(monsters) { monsters.clear() }; synchronized(particles) { particles.clear() }
        stunLevel = 0; if (width > 0) synchronized(turrets) { turrets.add(Turret(width / 2f, height - 200f, turretBottomBitmap, turretTopBitmap, shootInterval = 1600L, secondaryBottomBitmap = turretBottom1Bitmap)) }
    }

    private fun saveGameState() {
        if (isGameOver) { clearSave(); return }
        val prefs = context.getSharedPreferences("GameSave", Context.MODE_PRIVATE)
        maxUnlockedWave = maxOf(maxUnlockedWave, wave)
        with(prefs.edit()) {
            putInt("score", score); putInt("lives", lives); putInt("wave", wave); putInt("maxUnlockedWave", maxUnlockedWave); putInt("miniTurretCount", miniTurretCount)
            putInt("miniTurretUpgradeLevel", miniTurretUpgradeLevel); putInt("atkLevel", atkLevel); putInt("spdLevel", spdLevel); putInt("countLevel", countLevel)
            putInt("pierceLevel_stat", pierceLevel_stat); putBoolean("hasLaser", hasLaser); putInt("laserLevel", laserLevel); putFloat("splashMultiplier", splashMultiplier); putInt("stunLevel", stunLevel)
            putString("obstacles", obstacles.joinToString(";") { "${it.x},${it.y}" }); putBoolean("hasSave", true); apply()
        }
    }

    private fun loadGameState(): Boolean {
        val prefs = context.getSharedPreferences("GameSave", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("hasSave", false)) return false
        score = prefs.getInt("score", 0); lives = prefs.getInt("lives", 3); wave = prefs.getInt("wave", 1); maxUnlockedWave = prefs.getInt("maxUnlockedWave", wave)
        miniTurretCount = prefs.getInt("miniTurretCount", 0)
        miniTurretUpgradeLevel = prefs.getInt("miniTurretUpgradeLevel", 0); atkLevel = prefs.getInt("atkLevel", 0); spdLevel = prefs.getInt("spdLevel", 0)
        countLevel = prefs.getInt("countLevel", 0); pierceLevel_stat = prefs.getInt("pierceLevel_stat", 0); hasLaser = prefs.getBoolean("hasLaser", false)
        laserLevel = prefs.getInt("laserLevel", 0); splashMultiplier = prefs.getFloat("splashMultiplier", 1.0f); stunLevel = prefs.getInt("stunLevel", 0)
        synchronized(obstacles) { obstacles.clear(); val obsString = prefs.getString("obstacles", ""); if (!obsString.isNullOrEmpty()) obsString.split(";").forEach { val pts = it.split(","); if (pts.size == 2) obstacles.add(Obstacle(pts[0].toFloat(), pts[1].toFloat())) } }
        isSelectingLevel = false; isGameOver = false; isShowingUpgrade = false; reinitTurretsWithStats(); return true
    }

    private fun clearSave() { context.getSharedPreferences("GameSave", Context.MODE_PRIVATE).edit().clear().apply() }

    private fun reinitTurretsWithStats() {
        synchronized(turrets) {
            if (turrets.size != (1 + miniTurretCount)) {
                turrets.clear(); turrets.add(Turret(width / 2f, height - 200f, turretBottomBitmap, turretTopBitmap, shootInterval = 1600L, secondaryBottomBitmap = turretBottom1Bitmap))
                for (i in 1..miniTurretCount) { val pos = getMiniTurretPosition(i); turrets.add(Turret(pos.x, pos.y, miniTurretBottomBitmap, miniTurretTopBitmap, size = 173f, topRatio = 1.155f, isMachineGun = true)) }
            }
            val baseDmgMultiplier = Math.pow(1.15, countLevel.toDouble()) * Math.pow(1.15, pierceLevel_stat.toDouble())
            turrets.forEach { t ->
                if (t.isMachineGun) { val m = Math.pow(1.2, miniTurretUpgradeLevel.toDouble()); t.shootInterval = (400L / m).toLong().coerceAtLeast(80L); t.bulletDamage = (0.28f * m * baseDmgMultiplier).toFloat(); t.bulletCount = 1 }
                else { t.bulletDamage = (1.0 * baseDmgMultiplier).toFloat().coerceAtLeast(1f); t.shootInterval = (1600L * Math.pow(0.85, spdLevel.toDouble())).toLong().coerceAtLeast(300L); t.bulletCount = 1 + (countLevel / 5); t.pierceLevel = if (pierceLevel_stat > 0) 1 + (pierceLevel_stat / 5) else 0 }
                if (splashMultiplier > 1.0f) t.hasSplash = true
                if (stunLevel > 0) { t.hasStun = true; t.stunLevel = stunLevel + 1 }
            }
            if (hasLaser && turrets.isNotEmpty()) { val t = turrets[0]; t.hasLaser = true; t.laserBitmap = laserTurretBitmap }
        }
    }

    fun resume() {
        if (running) return // 이미 실행 중이면 중복 생성 방지
        running = true
        gameThread = Thread(this, "GameLoopThread").apply { start() }
    }
    fun pause() {
        running = false
        if (moveSoundStreamId != 0) {
            soundPool?.stop(moveSoundStreamId)
            moveSoundStreamId = 0
        }
        try {
            gameThread?.join(500) // 최대 0.5초 대기 후 강제 종료 시도
        } catch (e: Exception) {
            android.util.Log.e("GameView", "Error joining thread", e)
        }
        gameThread = null
    }

    override fun run() {
        var lastTime = System.nanoTime()
        while (running) {
            try {
                val now = System.nanoTime()
                var dt = (now - lastTime) / 1_000_000_000f
                lastTime = now
                
                // dt가 비정상적(0 이하)이거나 너무 크면(렉 발생) 고정 60FPS 값 사용
                if (dt <= 0 || dt > 0.1f) dt = 1f / 60f
                
                update(dt)
                drawFrame()
                frameCount++
                val currentTime = System.currentTimeMillis()
                if (currentTime - lastFPSUpdateTime >= 1000L) { currentFPS = frameCount; frameCount = 0; lastFPSUpdateTime = currentTime }
                val targetFrameTime = 1_000_000_000L / 60
                val sleepTime = (targetFrameTime - (System.nanoTime() - now)) / 1_000_000L
                if (sleepTime > 0) Thread.sleep(sleepTime)
            } catch (e: Exception) { android.util.Log.e("GameView", "Critical error in game loop", e) }
        }
    }

    private fun update(dt: Float) {
        if (isAnimatingCard) {
            animationTimer++
            if (animationTimer <= ANIM_DURATION) {
                cardFlipProgress = animationTimer.toFloat() / ANIM_DURATION
            } else if (animationTimer <= ANIM_DURATION * 2) {
                cardZoomProgress = (animationTimer - ANIM_DURATION).toFloat() / ANIM_DURATION
            } else {
                synchronized(this@GameView) {
                    isAnimatingCard = false
                    animationTimer = 0
                    cardFlipProgress = 0f
                    cardZoomProgress = 0f
                    if (cardsPickedCount >= maxCardsToPick) {
                        isShowingUpgrade = false
                        isChoosingCards = false
                        if (!isPlacingObstacle && !isShowingObstacleIntroPopup) {
                            isShowingWaveWarning = true
                            waveWarningTimer = 120
                            monstersSpawnedInWave = 0
                        }
                    }
                }
            }
            return
        }

        if (isShowingNewDronePopup || isShowingCardIntroPopup || isShowingObstacleIntroPopup) return
        // 튜토리얼 중에는 게임 로직 일시정지 (이동 제외)
        if (isTutorialActive) {
            synchronized(turrets) { if (turrets.isNotEmpty()) turrets[0].update(dt) }
            if (tutorialStep == 2 && turrets.isNotEmpty() && turrets[0].x < width * 0.3f) tutorialStep = 3
            else if (tutorialStep == 4 && turrets.isNotEmpty() && turrets[0].x > width * 0.7f) tutorialStep = 5
        }

        // 자주포 이동 사운드 처리
        if (turrets.isNotEmpty() && !isSelectingLevel && !isShowingUpgrade) {
            val mT = turrets[0]
            if (mT.isMoving && !isPaused && !isGameOver) {
                if (moveSoundStreamId == 0 && soundsLoaded) {
                    moveSoundStreamId = soundPool?.play(k9MoveSoundId, 0.4f, 0.4f, 1, -1, 1.0f) ?: 0
                }
            } else {
                if (moveSoundStreamId != 0) {
                    soundPool?.stop(moveSoundStreamId)
                    moveSoundStreamId = 0
                }
            }
        } else if (moveSoundStreamId != 0) {
            soundPool?.stop(moveSoundStreamId)
            moveSoundStreamId = 0
        }

        if (isTutorialActive && tutorialStep != 5) return

        if (isGameOver || isPaused) return
        val frameScale = dt * 60f
        if (isTransitioning) {
            transitionAlpha += 0.04f * transitionDirection * frameScale
            if (transitionAlpha >= 1.0f) { transitionAlpha = 1.0f; transitionDirection = -1; if (pendingUpgradeScreen) { actualShowUpgradeScreen(isWaveClearTransition); pendingUpgradeScreen = false } }
            else if (transitionAlpha <= 0.0f) { transitionAlpha = 0.0f; isTransitioning = false }
            return
        }
        if (isFlashing) { flashAlpha = (flashAlpha - 10 * frameScale).toInt().coerceAtLeast(0); if (flashAlpha <= 0) isFlashing = false }
        if (isShockwaving) { shockwaveRadius += 50f * frameScale; if (shockwaveRadius > height * 1.5f) isShockwaving = false }
        if (lives < 3 && !isGameOver && !isSelectingLevel && !isShowingWaveClearMessage && !isShowingUpgrade) {
            autoHealTimer = (autoHealTimer + 1 * frameScale).toInt()
            if (autoHealTimer >= HEAL_COOLDOWN) { lives++; autoHealTimer = 0; updateTurretAppearance(); isFlashing = true; flashAlpha = 100 }
        }
        if (isShowingBossWarning) { bossWarningTimer = (bossWarningTimer - 1 * frameScale).toInt(); if (bossWarningTimer <= 0) isShowingBossWarning = false }
        if (isSelectingLevel) return
        if (isShowingUpgrade || isPlacingObstacle) {
            if (miniGameReloadTimer > 0) miniGameReloadTimer = (miniGameReloadTimer - 1 * frameScale).toInt().coerceAtLeast(0)
            synchronized(particles) { for (i in particles.indices.reversed()) { if (i >= particles.size) continue; val p = particles[i]; p.update(dt); if (p.lifeSpan <= 0) { if (p.isHeavyShell) { checkMiniGameHit(p.targetX, p.targetY); miniGameShellsInFlight = (miniGameShellsInFlight - 1).coerceAtLeast(0) }; particles.removeAt(i); Particle.recycle(p) } } }
            if (miniGameDelayTimer > 0) {
                miniGameDelayTimer = (miniGameDelayTimer - 1 * frameScale).toInt(); if (miniGameDelayTimer <= 0) {
                    if (miniGameSuccess) { isChoosingCards = true; if (wave == 2 && !hasShownCardIntro) { hasShownCardIntro = true; isShowingCardIntroPopup = true }; synchronized(particles) { particles.forEach { Particle.recycle(it) }; particles.clear() } }
                    else { isShowingUpgrade = false; isShowingWaveWarning = true; waveWarningTimer = 120; monstersSpawnedInWave = 0 }; isMiniGameActive = false
                }
                return
            }
            if (isMiniGameActive) {
                // 보급 찬스 모드 드론 이동 속도: 레벨(웨이브)당 2%씩 증가 (Math.pow(1.02, wave - 1))
                miniGameFrameTimer += 0.02f * frameScale 
                val speedFactor = Math.pow(1.02, (wave - 1).toDouble()).toFloat()
                
                // 다양한 움직임을 위해 여러 사인파 조합
                val moveX = (sin(miniGameFrameTimer.toDouble() * speedFactor) * 0.7 + 
                             sin(miniGameFrameTimer.toDouble() * speedFactor * 0.6) * 0.3).toFloat()
                val moveY = (cos(miniGameFrameTimer.toDouble() * speedFactor * 0.8) * 0.7 + 
                             sin(miniGameFrameTimer.toDouble() * speedFactor * 0.5) * 0.3).toFloat()
                
                val centerX = width / 2f; val centerY = height * 0.32f; val rangeX = width * 0.38f; val rangeY = height * 0.16f
                
                // 5가지 고유 움직임 패턴
                val patternIdx = miniGameFlightType % 5
                when (patternIdx) {
                    0 -> { // 패턴 1: 복합 타원
                        miniGameTargetX = centerX + moveX * rangeX
                        miniGameTargetY = centerY + moveY * rangeY
                    }
                    1 -> { // 패턴 2: 8자 모양 (Lissajous)
                        miniGameTargetX = centerX + sin(miniGameFrameTimer.toDouble() * speedFactor).toFloat() * rangeX
                        miniGameTargetY = centerY + sin(miniGameFrameTimer.toDouble() * speedFactor * 2.0).toFloat() * rangeY
                    }
                    2 -> { // 패턴 3: 원형 궤도 회전
                        miniGameTargetX = centerX + cos(miniGameFrameTimer.toDouble() * speedFactor * 0.7).toFloat() * rangeX
                        miniGameTargetY = centerY + sin(miniGameFrameTimer.toDouble() * speedFactor * 0.7).toFloat() * rangeY
                    }
                    3 -> { // 패턴 4: 지그재그 / 급선회
                        miniGameTargetX = centerX + moveX * rangeX
                        miniGameTargetY = centerY + (sin(miniGameFrameTimer.toDouble() * speedFactor * 3.0).toFloat() * rangeY * 0.5f)
                    }
                    4 -> { // 패턴 5: 불규칙 웨이브 / 변칙 요동
                        val noiseX = sin(miniGameFrameTimer.toDouble() * speedFactor * 1.5).toFloat()
                        miniGameTargetX = centerX + moveX * rangeX + noiseX * 60f
                        miniGameTargetY = centerY + moveY * rangeY + cos(miniGameFrameTimer.toDouble() * speedFactor * 1.2).toFloat() * 40f
                    }
                    else -> {
                        miniGameTargetX = centerX + moveX * rangeX
                        miniGameTargetY = centerY + moveY * rangeY
                    }
                }
            }
            return
        }
        if (hasLaser) {
            if (laserCooldown > 0) laserCooldown = (laserCooldown - 1 * frameScale).toInt(); if (laserActiveFrames > 0) laserActiveFrames = (laserActiveFrames - 1 * frameScale).toInt()
            if (!isShowingWaveWarning && laserCooldown <= 0 && monsters.isNotEmpty()) { fireLaser(); laserCooldown = laserMaxCooldown; laserActiveFrames = 30 } // 지속 시간 15 -> 30 상향 (정상화)
            if (turrets.isNotEmpty()) { val mainTurret = turrets[0]; mainTurret.hasLaser = true; mainTurret.laserBitmap = laserTurretBitmap; mainTurret.laserAngleOverride = laserAngle }
        } else if (turrets.isNotEmpty()) { turrets[0].hasLaser = false; turrets[0].laserAngleOverride = null }
        if (!isShowingWaveWarning && !isShowingWaveClearMessage && !isShowingUpgrade) chargeLevel = (chargeLevel + chargePerFrame * frameScale).coerceAtMost(maxCharge)
        if (chargeLevel >= maxCharge) { hintAlpha = (hintAlpha + (5 * hintDirection * frameScale).toInt()); if (hintAlpha >= 255 || hintAlpha <= 100) hintDirection *= -1 }
        if (isShowingWaveWarning) { if (isPlacingObstacle || isShowingObstacleIntroPopup) return; waveWarningTimer = (waveWarningTimer - 1 * frameScale).toInt(); if (waveWarningTimer <= 0) { isShowingWaveWarning = false; checkNewDroneIntroForWave(wave) }; return }
        synchronized(monsters) {
            if ((wave == 10 || wave == 20 || wave == 30) && monstersSpawnedInWave == 0 && monsters.none { it.isBoss }) {
                isShowingBossWarning = true; bossWarningTimer = 180; soundPool?.play(alertSoundId, 1.0f, 1.0f, 0, 0, 1f)
                val bossHp = when(wave) {
                    30 -> 3800 // 기존 5,000에서 3,800으로 조정하여 후반 보스전 늘어짐 방지
                    20 -> 2000
                    else -> 500 // wave 10
                }
                val bossBitmap = when(wave) {
                    30 -> boss3Bitmap
                    20 -> boss1Bitmap
                    else -> boss2Bitmap // wave 10
                }
                val newBoss = Monster.obtain(width / 2f, -200f, bossBitmap, bossHp, false)
                newBoss.isBoss = true; newBoss.moveSpeed = if (wave == 30) 2.5f else 1.5f; if (turrets.isNotEmpty()) newBoss.targetTurret = turrets[0]
                if (wave == 10) newBoss.isLevel20Boss = true
                if (wave == 30) newBoss.isLevel30Boss = true
                monsters.add(newBoss); monstersSpawnedInWave++; monstersPerWave = 1
                playDroneSpawnSound()
            }
            
            // 튜토리얼 중에는 몬스터 스폰 방지
            if (isTutorialActive) return@synchronized

            val maxLimit = if (wave >= 20) 20 else 15
            val maxOnScreen = if (wave == 10 || wave == 20 || wave == 30) 1 else (monstersPerWave * 0.1f).toInt().coerceIn(3, maxLimit)
            if (wave != 10 && wave != 20 && wave != 30 && monsters.size < maxOnScreen && monstersSpawnedInWave < monstersPerWave && Math.random() < 0.1) {
                val isDrone1 = wave >= 3 && Math.random() < 0.3; val isTanker = !isDrone1 && wave >= 5 && monstersSpawnedInWave == monstersPerWave - 1
                val hp = when { isDrone1 -> (wave * 1.5f).toInt().coerceAtLeast(1); isTanker -> (wave * 3.0f).toInt().coerceAtLeast(1); else -> wave }; val startX: Float; val startY: Float; val bitmap: Bitmap?
                if (isDrone1) { val side = if (Math.random() < 0.5) 0 else 1; startX = if (side == 0) -100f else width + 100f; startY = (Math.random() * (height * 0.3f) + 300f).toFloat(); bitmap = drone1Bitmap }
                else { startX = (Math.random() * width).toFloat(); startY = 300f; bitmap = if (isTanker) drone2Bitmap else monsterBitmap }
                val m = Monster.obtain(startX, startY, bitmap, hp, isTanker); m.isMissileDrone = isDrone1; m.isSuicideDrone = !isDrone1; if (isDrone1) m.droneDirection = if (startX < 0) 1f else -1f
                m.moveSpeed = (1.6f + (wave - 1) * 0.03f).coerceAtMost(4.5f); if (turrets.isNotEmpty()) m.targetTurret = turrets[0]
                if (wave >= 3) m.isCurvedPath = true
                monsters.add(m); monstersSpawnedInWave++
                playDroneSpawnSound()
            }
        }
        synchronized(monsters) {
            val mIter = monsters.iterator(); while (mIter.hasNext()) {
                val m = mIter.next(); if (m.hp <= 0) { if (m.isBoss) { createLargeExplosion(m.x, m.y); repeat(10) { createExplosion(m.x + (Math.random()*300-150).toFloat(), m.y + (Math.random()*300-150).toFloat()) }; isFlashing = true; flashAlpha = 150; soundPool?.play(explosionSoundId, 1f, 1f, 1, 0, 0.8f) } else { createExplosion(m.x, m.y); playDroneDestroySound() }; mIter.remove(); Monster.recycle(m); score += if (m.isBoss) 5000 else 100; monstersKilledInWave++; if (monstersKilledInWave >= monstersPerWave) { triggerWaveClear(); break }; continue }
                synchronized(obstacles) { m.updateWithObstacles(dt, obstacles) { playSparkSound() } }; if (m.isBoss) m.updateBossAttack(bullets, particles, if (turrets.isNotEmpty()) turrets[0] else null, {
                    if (soundsLoaded) {
                        val soundId = if (m.isLevel20Boss || wave == 10) bossLaserSoundId else laserSoundId
                        soundPool?.play(soundId, 1f, 1f, 0, 0, 1f)
                    }
                }, {
                    if (soundsLoaded) soundPool?.play(radarSoundId, 1f, 1f, 0, 0, 1f)
                }, {
                    if (soundsLoaded) soundPool?.play(enemyGunSoundId, 0.7f, 0.7f, 0, 0, 1f)
                }); if (m.isMissileDrone) m.updateDrone1Attack(bullets, particles, wave, width) {
                    if (soundsLoaded) soundPool?.play(enemyGunSoundId, 0.7f, 0.7f, 0, 0, 1f)
                }
                if (m.isFiringLaser && turrets.isNotEmpty()) {
                    synchronized(turrets) {
                        for (i in turrets.indices) {
                            val t = turrets[i]
                            val dx = m.laserTargetX - m.x
                            val dy = 2500f - m.y
                            val mag = sqrt((dx * dx + dy * dy).toDouble()).toFloat()
                            if (mag > 0) {
                                val unitDx = dx / mag
                                val unitDy = dy / mag
                                val vTurretX = t.x - m.x
                                val vTurretY = t.y - m.y
                                val proj = vTurretX * unitDx + vTurretY * unitDy
                                if (proj > 0) {
                                    val pX = m.x + proj * unitDx
                                    val pY = m.y + proj * unitDy
                                    val distSq = (t.x - pX) * (t.x - pX) + (t.y - pY) * (t.y - pY)
                                    if (distSq < 4900f) {
                                        if (i == 0) {
                                            lives--; updateTurretAppearance(); createLargeExplosion(t.x, t.y)
                                            soundPool?.play(explosionSoundId, 1.0f, 1.0f, 0, 0, 0.8f)
                                            if (lives <= 0) { lives = 0; isGameOver = true; clearSave() }
                                        } else if (!t.isBroken) {
                                            t.isBroken = true
                                            t.topBitmap = miniTurretBrokenTopBitmap
                                            t.repairTimer = 40 * 60
                                            createLargeExplosion(t.x, t.y)
                                            soundPool?.play(explosionSoundId, 0.7f, 0.7f, 0, 0, 1.2f)
                                        }
                                        m.isFiringLaser = false
                                        break
                                    }
                                }
                            }
                        }
                    }
                }
                var hitTurretIndex = -1
                synchronized(turrets) {
                    for (i in turrets.indices) {
                        val t = turrets[i]
                        // 이미 고장난 발칸포면 충돌 무시
                        if (i > 0 && t.isBroken) continue
                        if (RectF.intersects(m.getBounds(), t.getBounds())) {
                            hitTurretIndex = i; break
                        }
                    }
                }
                if (hitTurretIndex != -1) {
                    val t = turrets[hitTurretIndex]
                    
                    // 레벨 30 보스 돌격 중이면 자폭하지 않음
                    if (m.isLevel30Boss && m.isDashing) {
                        createLargeExplosion(t.x, t.y)
                        if (hitTurretIndex == 0) {
                            lives--
                            updateTurretAppearance()
                            soundPool?.play(explosionSoundId, 1.0f, 1.0f, 0, 0, 0.8f)
                            if (lives <= 0) { lives = 0; isGameOver = true; clearSave() }
                        } else if (!t.isBroken) {
                            t.isBroken = true
                            t.topBitmap = miniTurretBrokenTopBitmap
                            t.repairTimer = 40 * 60
                            soundPool?.play(explosionSoundId, 0.7f, 0.7f, 0, 0, 1.2f)
                        }
                        m.isDashing = false
                        m.bossState = 0
                        m.y = -200f // 화면 상단 밖으로 일시 이동 후 재진입
                    } else {
                        createLargeExplosion(m.x, m.y); createLargeExplosion(t.x, t.y)
                        playDroneDestroySound()
                        mIter.remove(); Monster.recycle(m); score += 50; monstersKilledInWave++
                        if (hitTurretIndex == 0) {
                            lives--; updateTurretAppearance()
                            soundPool?.play(explosionSoundId, 1.0f, 1.0f, 0, 0, 0.8f)
                            if (lives <= 0) { lives = 0; isGameOver = true; clearSave() }
                        } else {
                            t.isBroken = true
                            t.topBitmap = miniTurretBrokenTopBitmap
                            t.repairTimer = 40 * 60
                            soundPool?.play(explosionSoundId, 0.7f, 0.7f, 0, 0, 1.2f)
                        }
                    }
                    if (monstersKilledInWave >= monstersPerWave) { triggerWaveClear(); break }; continue
                }
                if (m.y > height + 200 || m.x > width + 200) { mIter.remove(); Monster.recycle(m); monstersKilledInWave++; if (monstersKilledInWave >= monstersPerWave) { triggerWaveClear(); break } }
            }
        }
        synchronized(turrets) {
            turrets.forEach { it.update(dt) } // 자주포 이동 로직 실행
            turrets.forEach { t ->
                if (t.isBroken) {
                    t.repairTimer = (t.repairTimer - 1 * frameScale).toInt().coerceAtLeast(0)
                    if (t.repairTimer <= 0) {
                        t.isBroken = false
                        t.topBitmap = t.originalTopBitmap
                        createLargeExplosion(t.x, t.y)
                    }
                }
            }
            if (turrets.isNotEmpty() && !isSelectingLevel) {
                val mT = turrets[0]; val smokeConfig = when (lives) { 2 -> 0.08f to 1; 1 -> 0.15f to 2; 0 -> 0.30f to 3; else -> null }
                smokeConfig?.let { (prob, count) -> if (Math.random() < prob) synchronized(particles) { repeat(count) { val p = Particle.obtain(mT.x + (Math.random() * 80 - 40).toFloat(), mT.y - 60f); p.vx = (Math.random() * 1.4 - 0.7).toFloat(); p.vy = (Math.random() * -3 - 1).toFloat(); p.color = if (Math.random() > 0.4) Color.rgb(100, 100, 100) else Color.rgb(60, 60, 60); p.lifeSpan = 70f; p.maxLife = 70f; p.sizeScale = (Math.random() * 0.8 + 0.8).toFloat(); particles.add(p) } } }
            }
            synchronized(monsters) { turrets.forEachIndexed { index, turret ->
                if (turret.isMachineGun) turret.bulletCount = 1
                var nearest: GameObject? = null; var minDistSq = Float.MAX_VALUE
                synchronized(bullets) { for (b in bullets) { if (b.isEnemyBullet) { val dSq = (b.x - turret.x)*(b.x - turret.x) + (b.y - turret.y)*(b.y - turret.y); if (dSq < minDistSq) { minDistSq = dSq; nearest = b } } } }
                if (nearest == null) for (m in monsters) { if (m.hp > 0f && m.growth >= 0.8f) { val dSq = (m.x - turret.x)*(m.x - turret.x) + (m.y - turret.y)*(m.y - turret.y); if (dSq < minDistSq) { minDistSq = dSq; nearest = m } } }
                if (index == 0) turret.updateTurret(dt, bullets, particles, bulletBitmap, nearest) { if (soundsLoaded) soundPool?.play(gunSoundId, 1f, 1f, 0, 0, 1f) }
                else turret.updateTurret(dt, bullets, particles, null, nearest) { if (soundsLoaded) soundPool?.play(gunSoundId, 0.3f, 0.3f, 0, 0, 1.8f) }
            } }
        }
        synchronized(bullets) {
            val hasEnemyProjectiles = bullets.any { it.isEnemyBullet }
            for (i in bullets.indices.reversed()) {
                if (i >= bullets.size) continue; val b = bullets[i]; b.update(dt)
                if (b.x < -150 || b.x > width + 150 || b.y < -150 || b.y > height + 150) { bullets.removeAt(i); Bullet.recycle(b); continue }
                var removed = false
                if (!b.isEnemyBullet && hasEnemyProjectiles) {
                    for (j in bullets.indices.reversed()) {
                        if (j >= bullets.size) continue; val other = bullets[j]
                        if (other != b && other.isEnemyBullet && (b.x-other.x)*(b.x-other.x)+(b.y-other.y)*(b.y-other.y) < 1600f) { createExplosion(other.x, other.y); bullets.removeAt(j); Bullet.recycle(other); val adj = if (j < i) i-1 else i; if (adj >= 0 && adj < bullets.size) { bullets.removeAt(adj); Bullet.recycle(b) }; removed = true; break }
                    }
                }
                if (removed) continue
                if (!b.isEnemyBullet) {
                    synchronized(monsters) {
                        for (m in monsters) {
                            if (m.hp > 0f && b.collidesWith(m)) {
                                if (m.growth < 0.4f) continue
                                if (b.isStunBullet) {
                                    m.stunTimer = (24 + 12 * (b.stunLevel - 1))
                                    bullets.removeAt(i); Bullet.recycle(b); removed = true
                                } else {
                                    applyDamage(m, b.damage, b.isSplash)
                                    b.hitMonsterIds.add(m.id)
                                    if (b.pierceCount > 0) {
                                        b.pierceCount--
                                    } else {
                                        bullets.removeAt(i); Bullet.recycle(b); removed = true
                                    }
                                }
                                break
                            }
                        }
                    }
                }
                else {
                    var hitTurretIdx = -1
                    synchronized(turrets) {
                        for (idx in turrets.indices) {
                            val t = turrets[idx]
                            val dx = b.x - t.x
                            val dy = b.y - (t.y - t.size/8)
                            if (dx*dx+dy*dy < (t.size*0.4f)*(t.size*0.4f)) {
                                hitTurretIdx = idx; break
                            }
                        }
                    }
                    if (hitTurretIdx != -1) {
                        val t = turrets[hitTurretIdx]
                        createLargeExplosion(b.x, b.y)
                        if (hitTurretIdx == 0) {
                            lives--;
                            soundPool?.play(explosionSoundId, 1.0f, 1.0f, 0, 0, 0.8f)
                            if (lives <= 0) { lives = 0; isGameOver = true; clearSave() }
                        } else if (!t.isBroken) {
                            t.isBroken = true
                            t.topBitmap = miniTurretBrokenTopBitmap
                            t.repairTimer = 40 * 60
                            soundPool?.play(explosionSoundId, 0.7f, 0.7f, 0, 0, 1.2f)
                        }
                        bullets.removeAt(i); Bullet.recycle(b); removed = true
                    }
                }
            }
        }
        synchronized(particles) { for (i in particles.indices.reversed()) { if (i >= particles.size) continue; val p = particles[i]; p.update(dt); if (p.lifeSpan <= 0) { if (p.isHeavyShell) { checkMiniGameHit(p.targetX, p.targetY); miniGameShellsInFlight = (miniGameShellsInFlight - 1).coerceAtLeast(0) }; particles.removeAt(i); Particle.recycle(p) } } }
    }

    private fun checkMiniGameHit(tx: Float, ty: Float) {
        val dx = tx - miniGameTargetX; val dy = ty - miniGameTargetY; if (sqrt((dx * dx + dy * dy).toDouble()) < 150f) { 
            miniGameCaptureCount++; soundPool?.play(explosionSoundId, 1.0f, 1.0f, 0, 0, 1.2f); createLargeExplosion(miniGameTargetX, miniGameTargetY); 
            miniGameSuccess = true; miniGameDelayTimer = MINIGAME_DELAY; 
            if (isCaptureTutorialActive && captureTutorialStep == 2) captureTutorialStep = 3 
        }
        else { isFlashing = true; flashAlpha = 50 }; if (miniGameAmmo <= 0 && miniGameShellsInFlight <= 1 && !miniGameSuccess) { 
            miniGameSuccess = false; miniGameDelayTimer = MINIGAME_DELAY; 
            if (isCaptureTutorialActive && captureTutorialStep == 2) captureTutorialStep = 3 
        }
    }

    private fun createExplosion(x: Float, y: Float) { synchronized(particles) { repeat(if (currentFPS < 50) 5 else 10) { particles.add(Particle.obtain(x, y)) } } }
    private fun createLargeExplosion(x: Float, y: Float) { synchronized(particles) { repeat(if (currentFPS < 50) 20 else 35) { val p = Particle.obtain(x, y); p.sizeScale = 2.5f; p.lifeSpan = 50f; p.maxLife = 50f; p.color = if (Math.random() > 0.5) Color.WHITE else Color.rgb(255, 100, 0); particles.add(p) } } }

    private fun fireLaser() {
        if (turrets.isEmpty()) return; soundPool?.play(laserSoundId, 0.8f, 0.8f, 0, 0, 1f); val mT = turrets[0]; val lO = mT.size / 3.5f; val rad = Math.toRadians(laserAngle.toDouble()); val cosA = cos(rad); val sinA = sin(rad)
        synchronized(monsters) {
            val mIter = monsters.iterator()
            while (mIter.hasNext()) {
                val m = mIter.next()
                if (m.hp <= 0 || m.growth < 0.8f) continue
                val dx = m.x - mT.x
                val dy = m.y - (mT.y - lO)
                val t = dx * cosA + dy * sinA
                if (t > 0) {
                    val cX = mT.x + t * cosA
                    val cY = (mT.y - lO) + t * sinA
                    if ((m.x - cX) * (m.x - cX) + (m.y - cY) * (m.y - cY) < (m.size / 2) * (m.size / 2)) {
                        m.hp -= ((wave * 0.2f).coerceAtLeast(1f) * Math.pow(1.2, (laserLevel - 1).toDouble())).toFloat().coerceAtLeast(1f)
                        m.triggerHit()
                        synchronized(particles) { repeat(2) { particles.add(Particle.obtain(m.x, m.y)) } }
                        if (m.hp <= 0f) {
                            createExplosion(m.x, m.y)
                            playDroneDestroySound()
                            mIter.remove()
                            score += 100
                            monstersKilledInWave++
                            if (monstersKilledInWave >= monstersPerWave) {
                                triggerWaveClear()
                                break
                            }
                        }
                    }
                }
            }
        }
        synchronized(bullets) {
            val bIter = bullets.iterator()
            while (bIter.hasNext()) {
                val b = bIter.next()
                if (!b.isEnemyBullet) continue
                val dx = b.x - mT.x
                val dy = b.y - (mT.y - lO)
                val t = dx * cosA + dy * sinA
                if (t > 0) {
                    val cX = mT.x + t * cosA
                    val cY = (mT.y - lO) + t * sinA
                    if ((b.x - cX) * (b.x - cX) + (b.y - cY) * (b.y - cY) < (b.bulletSize / 1.5f) * (b.bulletSize / 1.5f)) {
                        createExplosion(b.x, b.y)
                        bIter.remove()
                        Bullet.recycle(b)
                    }
                }
            }
        }
    }

    private fun applyDamage(target: Monster, damage: Float, splash: Boolean) {
        target.hp -= damage; if (splash) target.triggerFlameHit() else target.triggerHit(); synchronized(particles) { repeat(3) { particles.add(Particle.obtain(target.x, target.y)) } }
        if (splash) { val rSq = 250f*250f; monsters.forEach { m -> if (m != target && (m.x-target.x)*(m.x-target.x)+(m.y-target.y)*(m.y-target.y) <= rSq) { m.hp -= (damage*(splashMultiplier-1f+0.2f)); m.triggerFlameHit() } } }
    }

    private fun triggerWaveClear() { if (isShowingWaveClearMessage || isShowingUpgrade) return; isShowingWaveClearMessage = true; updateTurretAppearance(); synchronized(monsters) { monsters.forEach { Monster.recycle(it) }; monsters.clear() }; synchronized(bullets) { bullets.forEach { Bullet.recycle(it) }; bullets.clear() } }

    private fun showUpgradeScreen(isWaveClear: Boolean = true) { if (isTransitioning || isShowingUpgrade) return; isTransitioning = true; transitionAlpha = 0f; transitionDirection = 1; pendingUpgradeScreen = true; isWaveClearTransition = isWaveClear }

    private fun actualShowUpgradeScreen(isWaveClear: Boolean = true) {
        isShowingUpgrade = true; monstersKilledInWave = 0; if (isWaveClear) { wave = (wave + 1).coerceAtMost(30); monstersPerWave = (10 + wave * 3).coerceAtMost(300) }; monstersSpawnedInWave = 0
        synchronized(monsters) { monsters.forEach { Monster.recycle(it) }; monsters.clear() }; synchronized(bullets) { bullets.forEach { Bullet.recycle(it) }; bullets.clear() }; synchronized(particles) { particles.forEach { Particle.recycle(it) }; particles.clear() }
        laserActiveFrames = 0; isFlashing = false; isShockwaving = false; flashAlpha = 0
        if (allUpgradeOptions.isEmpty()) {
            allUpgradeOptions.addAll(listOf(
                UpgradeCard(context.getString(R.string.upg_spd_title), context.getString(R.string.upg_spd_desc), UpgradeType.SPD_UP),
                UpgradeCard(context.getString(R.string.upg_count_title), context.getString(R.string.upg_count_desc), UpgradeType.COUNT_UP),
                UpgradeCard(context.getString(R.string.upg_pierce_title), context.getString(R.string.upg_pierce_desc), UpgradeType.PIERCE_UP),
                UpgradeCard(context.getString(R.string.upg_splash_title), context.getString(R.string.upg_splash_desc), UpgradeType.ENHANCE_SPLASH),
                UpgradeCard(context.getString(R.string.upg_stun_title), context.getString(R.string.upg_stun_desc), UpgradeType.ADD_STUN_BULLET),
                UpgradeCard(context.getString(R.string.upg_laser_title), context.getString(R.string.upg_laser_desc), UpgradeType.ADD_LASER),
                UpgradeCard(context.getString(R.string.upg_turret_title), context.getString(R.string.upg_turret_desc), UpgradeType.ADD_MINI_TURRET),
                UpgradeCard(context.getString(R.string.upg_obstacle_title), context.getString(R.string.upg_obstacle_desc), UpgradeType.ADD_OBSTACLE)
            ))
        }
        val currentOptions = allUpgradeOptions.toMutableList(); if (miniTurretCount >= 5) currentOptions.removeIf { it.type == UpgradeType.ADD_MINI_TURRET }; cardSelectionPool.clear(); cardSelectionPool.addAll(currentOptions.shuffled().take(8)); flippedCards.clear(); repeat(cardSelectionPool.size) { flippedCards.add(true) }; cardBounds.clear()
        val cW = width * 0.38f; val cH = height * 0.14f; val mX = width * 0.05f; val mY = 10f; val sX = (width-(cW*2+mX))/2f; val sY = height*0.18f; for (i in 0 until cardSelectionPool.size) { val r = i % 4; val c = i / 4; cardBounds.add(RectF(sX + c * (cW + mX), sY + r * (cH + mY), sX + c * (cW + mX) + cW, sY + r * (cH + mY) + cH)) }; saveGameState(); startMiniGame()
    }

    private fun startMiniGame() {
        isMiniGameActive = true; isChoosingCards = false; miniGameScrollX = 50f; miniGameScrollY = 100f; miniGameSuccess = false; miniGameCaptureCount = 0; cardsPickedCount = 0; maxCardsToPick = 1; miniGameAmmo = 3; miniGameShellsInFlight = 0; miniGameReloadTimer = 0; miniGameRequiredCaptures = ((wave - 1) / 10 + 1).coerceAtMost(3); miniGameFrameTimer = 0f; miniGameFlightType = (Math.random() * 5).toInt()
        if (wave == 2 && !isSelectingLevel) { // Wave 1 클리어 후 첫 캡쳐모드
            isCaptureTutorialActive = true
            captureTutorialStep = 0
        }
    }

    private fun startSelectedWave(targetWave: Int) {
        wave = targetWave
        monstersPerWave = wave * 10
        isSelectingLevel = false
        isShowingWaveWarning = true
        waveWarningTimer = 120
        if (wave > 1) synchronized(turrets) {
            turrets.forEach {
                it.bulletCount = 1 + (wave / 10)
                it.shootInterval = (1600L - (wave * 16L)).coerceAtLeast(400L)
                it.pierceLevel = wave / 15
                if (wave >= 20) it.hasSplash = true
                if (wave >= 10) hasLaser = true
                if (wave >= 10) laserLevel = wave / 10
            }
        }
        if (soundsLoaded) soundPool?.play(gunSoundId, 0.8f, 0.8f, 0, 0, 1.0f)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                performClick(); touchStartX = event.x; touchStartY = event.y; touchDownY = event.y; lastScrollY = roadmapScrollY; isDraggingRoadmap = false; val gBW = 40f; val gBH = height * 0.4f; val gBX = 30f; val gBY = height/2f - gBH/2f; val gaugeTouchRect = RectF(gBX-60f, gBY-60f, gBX+gBW+60f, gBY+gBH+60f); isTouchOnGauge = gaugeTouchRect.contains(event.x, event.y)
                if (isShowingNewDronePopup || isShowingCardIntroPopup) {
                    isShowingNewDronePopup = false
                    isShowingCardIntroPopup = false
                    return true
                }
                if (isAnimatingCard) {
                    synchronized(this@GameView) {
                        isAnimatingCard = false
                        animationTimer = 0
                        cardFlipProgress = 0f
                        cardZoomProgress = 0f
                        if (cardsPickedCount >= maxCardsToPick) {
                            isShowingUpgrade = false
                            isChoosingCards = false
                            if (!isPlacingObstacle && !isShowingObstacleIntroPopup) {
                                isShowingWaveWarning = true
                                waveWarningTimer = 120
                                monstersSpawnedInWave = 0
                            }
                        }
                    }
                    return true
                }
                if (isShowingObstacleIntroPopup) {
                    isShowingObstacleIntroPopup = false
                    isPlacingObstacle = true
                    return true
                }
                if (isSelectingLevel) {
                    // 1. 개발자 모드 토글 버튼
                    if (devModeBtnRect.contains(event.x, event.y)) {
                        isDevMode = !isDevMode
                        if (soundsLoaded) soundPool?.play(laserSoundId, 0.7f, 0.7f, 0, 0, 1.5f)
                        return true
                    }

                    // 2. 이어서 하기 버튼
                    if (continueBtnRect.contains(event.x, event.y)) {
                        if (loadGameState()) return true
                    }

                    // 3. 튜토리얼 버튼
                    if (tutorialBtnRect.contains(event.x, event.y)) {
                        wave = 1; monstersPerWave = wave * 10; isSelectingLevel = false;
                        isTutorialActive = true; tutorialStep = 0; isShowingWaveWarning = false
                        return true
                    }

                    // 4. 게임 시작 버튼
                    if (startRoadmapBtnRect.contains(event.x, event.y)) {
                        if (isDevMode || selectedRoadmapWave <= maxUnlockedWave) startSelectedWave(selectedRoadmapWave)
                        return true
                    }

                    // 5. 로드맵 노드 터치 (클리핑 영역 내)
                    val mapTop = height * 0.11f
                    val mapBottom = height * 0.64f
                    if (event.y in mapTop..mapBottom) {
                        val stepY = 160f
                        val baseCenterY = mapBottom - 100f
                        val centerX = width / 2f
                        val curveAmp = width * 0.28f

                        for (i in 0 until 30) {
                            val waveNum = i + 1
                            val y = baseCenterY - i * stepY + roadmapScrollY
                            val x = (centerX + sin(i * 0.6) * curveAmp).toFloat()
                            val isBoss = waveNum % 10 == 0
                            val nodeR = if (isBoss) 85f else 54f

                            val dx = event.x - x
                            val dy = event.y - y
                            if (dx * dx + dy * dy <= (nodeR + 25f) * (nodeR + 25f)) {
                                selectedRoadmapWave = waveNum
                                if (soundsLoaded) soundPool?.play(gunSoundId, 0.5f, 0.5f, 0, 0, 1.2f)
                                return true
                            }
                        }
                    }
                    return true
                }

                if (isTutorialActive) {
                    when(tutorialStep) {
                        0 -> { tutorialStep = 1; return true } // 환영 인사 -> HP 설명
                        1 -> { tutorialStep = 2; return true } // HP 설명 -> 좌로 이동
                        2 -> { /* 이동 감지는 update()에서 수행 */ }
                        3 -> { tutorialStep = 4; return true } // 좌 성공 -> 우로 이동
                        4 -> { /* 이동 감지는 update()에서 수행 */ }
                        5 -> { tutorialStep = 6; return true } // 우 성공 -> 업그레이드
                        6 -> { tutorialStep = 7; return true } // 업그레이드 -> 필살기
                        7 -> { /* 필살기는 ACTION_UP에서 체크 */ }
                        8 -> { 
                            isTutorialActive = false; 
                            isShowingWaveWarning = true; waveWarningTimer = 120; // 튜토리얼 종료 후 웨이브 1 시작
                            return true 
                        }
                    }
                }

                // 자주포 좌우 이동 처리 (하단 영역 터치/스와이프 감지 전 기본 이동)
                if (!isGameOver && !isShowingUpgrade && !isSelectingLevel && !isPlacingObstacle && event.y > height * 0.7f) {
                    val leftX = width * 0.2f
                    val centerX = width * 0.5f
                    val rightX = width * 0.8f
                    
                    val newTargetX = if (event.x < width * 0.33f) leftX
                    else if (event.x < width * 0.66f) centerX
                    else rightX

                    // synchronized 블록을 최소화하여 메인 스레드 차단 방지
                    synchronized(turrets) {
                        if (turrets.isNotEmpty()) {
                            turrets[0].targetX = newTargetX
                        }
                    }
                }

                if (pauseBtnRect.contains(event.x, event.y)) { isPaused = !isPaused; return true }
                if (!isGameOver && !isSelectingLevel && !isShowingUpgrade && !isPlacingObstacle) { if (debugUpgradeBtnRect.contains(event.x, event.y)) { showUpgradeScreen(false); return true } }
                if (isPaused) { if (resumeBtnRect.contains(event.x, event.y)) { isPaused = false; return true }; if (quitBtnRect.contains(event.x, event.y)) { (context as? android.app.Activity)?.finish(); return true }; return true }
                if (isPlacingObstacle && !isAnimatingCard) { if (confirmBtnRect.contains(event.x, event.y)) { synchronized(obstacles) { obstacles.add(Obstacle(tempObstaclePos.x, tempObstaclePos.y)) }; isPlacingObstacle = false; resumeFromUpgrade(); saveGameState() } else tempObstaclePos.set(event.x, event.y); return true }
                if (isShowingWaveClearMessage) { isShowingWaveClearMessage = false; showUpgradeScreen(true); return true }
                if (isGameOver) { resetGame(); return true }
                if (isShowingUpgrade) {
                    if (exitUpgradeBtnRect.contains(event.x, event.y)) { isShowingUpgrade = false; isMiniGameActive = false; isChoosingCards = false; return true }
                    if (isMiniGameActive && miniGameAmmo <= 0 && miniGameShellsInFlight <= 0 && !miniGameSuccess) { isShowingUpgrade = false; isShowingWaveWarning = true; waveWarningTimer = 120; monstersSpawnedInWave = 0; isMiniGameActive = false; return true }
                    
                    if (isCaptureTutorialActive) {
                        when(captureTutorialStep) {
                            0, 1, 2 -> { captureTutorialStep++; return true }
                            3 -> { isCaptureTutorialActive = false; return true }
                        }
                    }

                    if (isMiniGameActive) {
                        if (captureBtnRect.contains(event.x, event.y)) {
                            if (miniGameAmmo > 0 && miniGameReloadTimer == 0) {
                                if (isCaptureTutorialActive && captureTutorialStep == 2) {
                                    if (miniGameAmmo <= 1) captureTutorialStep = 3
                                }
                                miniGameAmmo--; miniGameShellsInFlight++; miniGameReloadTimer = 50; if (soundsLoaded) soundPool?.play(gunSoundId, 1.0f, 1.0f, 0, 0, 1.0f)
                                val gunX = width/2f + (miniGameScrollX - width/2f)*0.12f; val gunY = height*0.95f + (miniGameScrollY - height*0.5f)*0.08f; val rotation = (miniGameScrollX - width/2f) / (width/2f) * 15f; val rad = Math.toRadians(rotation.toDouble()); val muzzleX = gunX + sin(rad).toFloat() * -450f; val muzzleY = gunY + cos(rad).toFloat() * -450f
                                synchronized(particles) { val f = Particle.obtain(muzzleX, muzzleY); f.isMuzzleFlash = true; f.lifeSpan = 15f; f.maxLife = 15f; f.sizeScale = 1.2f; particles.add(f); repeat(12) { val p = Particle.obtain(muzzleX, muzzleY); p.vx = (Math.random()*10-5).toFloat(); p.vy = (Math.random()*-8-2).toFloat(); p.lifeSpan = 40f; p.maxLife = 40f; p.color = if (Math.random()>0.5) Color.GRAY else Color.DKGRAY; p.sizeScale = 4.0f; particles.add(p) }; val p = Particle.obtain(muzzleX, muzzleY); p.isHeavyShell = true; p.startX = muzzleX; p.startY = muzzleY; p.targetX = miniGameScrollX; p.targetY = miniGameScrollY; p.lifeSpan = 45f; p.maxLife = 45f; p.sizeScale = 3.2f; particles.add(p) }
                            }
                            return true
                        }
                        if (!captureBtnRect.contains(event.x, event.y)) {
                            val scopeCenterX = width/2f; val scopeCenterY = height*0.32f; val scopeRadius = width*0.48f-50f
                            if (event.y > height * 0.6f) { isDraggingTurret = true; touchStartX = event.x; touchStartY = event.y }
                            else { isDraggingTurret = false; val dx = event.x - scopeCenterX; val dy = event.y - scopeCenterY; val dist = sqrt((dx*dx+dy*dy).toDouble()).toFloat(); if (dist <= scopeRadius) { miniGameScrollX = event.x; miniGameScrollY = event.y } else { val r = scopeRadius/dist; miniGameScrollX = scopeCenterX + dx*r; miniGameScrollY = scopeCenterY + dy*r } }
                        }
                        return true
                    }
                    if (isChoosingCards) {
                        if (!isAnimatingCard) {
                            var pickedIndex = -1
                            for (i in 0 until cardBounds.size) {
                                if (cardBounds[i].contains(event.x, event.y) && flippedCards[i]) {
                                    pickedIndex = i
                                    break
                                }
                            }
                            
                            if (pickedIndex != -1) {
                                synchronized(this@GameView) {
                                    flippedCards[pickedIndex] = false
                                    selectedCard = cardSelectionPool[pickedIndex]
                                    isAnimatingCard = true
                                    animationTimer = 0
                                    applyUpgrade(selectedCard!!.type)
                                    cardsPickedCount++
                                }
                                return true
                            }
                        }
                    }
                    return true
                }
                updateLaserAngle(event.x, event.y)
            }
            MotionEvent.ACTION_MOVE -> {
                if (isSelectingLevel) {
                    val dy = event.y - touchDownY
                    if (Math.abs(dy) > 8f) {
                        isDraggingRoadmap = true
                        val maxScroll = (29 * 160f)
                        roadmapScrollY = (lastScrollY + dy).coerceIn(0f, maxScroll)
                    }
                }
                if (isPlacingObstacle) tempObstaclePos.set(event.x, event.y)
                if (hasLaser) updateLaserAngle(event.x, event.y)
                if (isShowingUpgrade && isMiniGameActive && !captureBtnRect.contains(event.x, event.y)) {
                    // Block movement during non-interactive tutorial steps
                    if (isCaptureTutorialActive && captureTutorialStep != 2) return true
                    
                    val scopeCenterX = width/2f; val scopeCenterY = height*0.32f; val scopeRadius = width*0.48f-50f
                    if (isDraggingTurret) { miniGameScrollX += (event.x - touchStartX); miniGameScrollY += (event.y - touchStartY); touchStartX = event.x; touchStartY = event.y; val rDx = miniGameScrollX - scopeCenterX; val rDy = miniGameScrollY - scopeCenterY; val rDist = sqrt((rDx*rDx+rDy*rDy).toDouble()).toFloat(); if (rDist > scopeRadius) { val r = scopeRadius/rDist; miniGameScrollX = scopeCenterX+rDx*r; miniGameScrollY = scopeCenterY+rDy*r } }
                    else { val dx = event.x - scopeCenterX; val dy = event.y - scopeCenterY; val dist = sqrt((dx*dx+dy*dy).toDouble()).toFloat(); if (dist <= scopeRadius) { miniGameScrollX = event.x; miniGameScrollY = event.y } else { val r = scopeRadius/dist; miniGameScrollX = scopeCenterX + dx*r; miniGameScrollY = scopeCenterY + dy*r } }
                }
            }
            MotionEvent.ACTION_UP -> {
                if (isTutorialActive && tutorialStep == 7) {
                    val swipe = touchStartY - event.y
                    if (chargeLevel >= maxCharge && isTouchOnGauge && swipe > 200) {
                        useUltimateSkill()
                        tutorialStep = 8
                        isFlashing = false; flashAlpha = 0
                    }
                    isTouchOnGauge = false
                    return true
                }
                if (isPlacingObstacle) return true; isDraggingTurret = false; val swipe = touchStartY - event.y; if (!isGameOver && !isShowingUpgrade && chargeLevel >= maxCharge && isTouchOnGauge && swipe > 200) useUltimateSkill(); isTouchOnGauge = false }
        }
        return true
    }

    private fun updateLaserAngle(tx: Float, ty: Float) {
        if (turrets.isEmpty()) return; val t = turrets[0]; val dx = tx - t.x; val dy = ty - (t.y - t.size/3.5f)
        var a = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
        if (a < -140f) a = -140f else if (a > -40f && a < 0) a = -40f else if (a >= 0) a = if (dx > 0) -40f else -140f
        laserAngle = a
    }

    private fun useUltimateSkill() {
        chargeLevel = 0f; isFlashing = true; flashAlpha = 255; isShockwaving = true; shockwaveRadius = 0f
        if (soundsLoaded) soundPool?.play(shockSoundId, 1.0f, 1.0f, 1, 0, 1.0f)
        synchronized(monsters) { monsters.forEach { if (it.isBoss) { it.hp -= it.maxHp * 0.1f; if (it.hp < 0f) it.hp = 0f } else it.hp = 0f } }
    }

    private fun applyUpgrade(type: UpgradeType) { synchronized(turrets) { when (type) { UpgradeType.ATK_UP -> atkLevel++; UpgradeType.SPD_UP -> if (spdLevel < 10) spdLevel++; UpgradeType.COUNT_UP -> if (countLevel < 50) countLevel++; UpgradeType.PIERCE_UP -> if (pierceLevel_stat < 50) pierceLevel_stat++; UpgradeType.ENHANCE_SPLASH -> { splashMultiplier += 0.2f; turrets.forEach { it.hasSplash = true } }; UpgradeType.ADD_STUN_BULLET -> { stunLevel++; turrets.forEach { it.hasStun = true; it.stunLevel = stunLevel + 1 } }; UpgradeType.ADD_LASER -> { hasLaser = true; laserLevel++ }; UpgradeType.ADD_OBSTACLE -> { isShowingObstacleIntroPopup = true; tempObstaclePos.set(width / 2f, height / 2f); confirmBtnRect.set(width * 0.3f, height * 0.85f, width * 0.7f, height * 0.92f) }; UpgradeType.ADD_MINI_TURRET -> { if (miniTurretCount < 5) { miniTurretCount++; val pos = getMiniTurretPosition(miniTurretCount); turrets.add(Turret(pos.x, pos.y, miniTurretBottomBitmap, miniTurretTopBitmap, size = 173f, topRatio = 1.155f, isMachineGun = true)) } else miniTurretUpgradeLevel++ } }; reinitTurretsWithStats(); if (type != UpgradeType.ADD_OBSTACLE) resumeFromUpgrade(); saveGameState() } }

    private fun getMiniTurretPosition(i: Int): android.graphics.PointF { val cX = width / 2f; val bY = height - 200f; val o = 173f; return when (i) { 1 -> android.graphics.PointF(cX + 250f, bY - 280f - o); 2 -> android.graphics.PointF(cX - 250f, bY - 280f - o); 3 -> android.graphics.PointF(cX, bY - 280f - o); 4 -> android.graphics.PointF(cX + 250f, bY - 30f - o); 5 -> android.graphics.PointF(cX - 250f, bY - 30f - o); else -> android.graphics.PointF(cX, bY - o) } }
    private fun resumeFromUpgrade() { isShowingWaveWarning = true; waveWarningTimer = 120; monstersSpawnedInWave = 0 }
    private fun updateTurretAppearance() { if (turrets.isEmpty()) return; val mainT = turrets[0]; if (lives <= 0) { mainT.topBitmap = turretTopDamaged3; hasLaser = false; mainT.hasLaser = false; mainT.laserAngleOverride = null } else mainT.topBitmap = when (lives) { 2 -> turretTopDamaged1; 1 -> turretTopDamaged2; else -> turretTopBitmap } }

    private fun drawFrame() {
        if (!holder.surface.isValid) return
        val c: Canvas = try { holder.lockCanvas() } catch (e: Exception) { null } ?: return
        try {
            c.drawColor(Color.BLACK)
            val currentBg = when {
                wave >= 21 -> background3Bitmap
                wave >= 11 -> background2Bitmap
                else -> backgroundBitmap
            }
            currentBg?.let { val sc = Math.max(width.toFloat() / it.width, (height - 280f) / it.height); val dW = it.width * sc; val dH = it.height * sc; c.drawBitmap(it, null, RectF((width - dW) / 2f, 280f + (height - 280f - dH) / 2f, (width - dW) / 2f + dW, 280f + (height - 280f - dH) / 2f + dH), null) }
            synchronized(turrets) { turrets.forEach { it.draw(c) } }; synchronized(bullets) { bullets.forEach { it.draw(c) } }; synchronized(monsters) { monsters.forEach { it.draw(c) } }; synchronized(obstacles) { obstacles.forEach { it.draw(c) } }
            drawTopNav(c)
            if (isPlacingObstacle) { c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), overlayP); val tP = Paint().apply { color = Color.YELLOW; textSize = 68f; textAlign = Paint.Align.CENTER; isFakeBoldText = true; isAntiAlias = true; setShadowLayer(10f, 0f, 0f, Color.BLACK) }; c.drawText(context.getString(R.string.obstacle_placement_title), width/2f, height * 0.15f, tP); tP.textSize = 48f; tP.color = Color.WHITE; c.drawText(context.getString(R.string.obstacle_placement_desc), width/2f, height * 0.21f, tP); tempRectF.set(tempObstaclePos.x - 75f, tempObstaclePos.y - 75f, tempObstaclePos.x + 75f, tempObstaclePos.y + 75f); c.drawRoundRect(tempRectF, 20f, 20f, Paint().apply { color = Color.LTGRAY; alpha = 100 }); c.drawRoundRect(confirmBtnRect, 20f, 20f, Paint().apply { color = Color.rgb(0, 150, 0); style = Paint.Style.FILL }); c.drawText(context.getString(R.string.obstacle_confirm), confirmBtnRect.centerX(), confirmBtnRect.centerY() + 15f, Paint().apply { color = Color.WHITE; textSize = 50f; textAlign = Paint.Align.CENTER; isFakeBoldText = true; isAntiAlias = true }) }
            if (isShowingUpgrade || isPlacingObstacle) {
                // ... (생략된 기존 입자 처리 로직)
            }
            if (isShowingWaveWarning && !isPlacingObstacle && !isShowingObstacleIntroPopup) {
                c.drawText(context.getString(R.string.wave) + " $wave", width / 2f, height / 2f - 50f, warningP)
                c.drawText(context.getString(R.string.ready), width / 2f, height / 2f + 80f, warningP)
            }
            if (isShowingBossWarning && bossWarningTimer > 0) {
                val alphaVal = (Math.sin(bossWarningTimer * 0.2) * 127 + 128).toInt().coerceIn(0, 255)
                sharedPaint.color = Color.RED
                sharedPaint.textSize = 100f
                sharedPaint.textAlign = Paint.Align.CENTER
                sharedPaint.isFakeBoldText = true
                sharedPaint.alpha = alphaVal
                c.drawText(context.getString(R.string.boss_appearance), width / 2f, height / 2f, sharedPaint)
                sharedPaint.style = Paint.Style.STROKE
                sharedPaint.strokeWidth = 40f
                sharedPaint.alpha = (alphaVal * 0.6f).toInt()
                c.drawRect(20f, 20f, width - 20f, height - 20f, sharedPaint)
                sharedPaint.style = Paint.Style.FILL
            }
            if (hasLaser) drawLaser(c); drawChargeGauge(c); if (chargeLevel >= maxCharge) { drawTurretLightning(c); drawSwipeHint(c) }
            if (turrets.isNotEmpty() && !isSelectingLevel) {
                val mT = turrets[0]; val bW = 35f; val bH = 50f; val s = 15f; val sX = mT.x - mT.size / 2f - 60f; val sY = mT.y - 40f
                for (i in 0 until 3) { tempRectF.set(sX, sY - i * (bH + s), sX + bW, sY - i * (bH + s) + bH); sharedPaint.color = if (i < lives) Color.RED else Color.DKGRAY; c.drawRoundRect(tempRectF, 8f, 8f, sharedPaint); sharedPaint.color = Color.BLACK; sharedPaint.style = Paint.Style.STROKE; sharedPaint.strokeWidth = 3f; c.drawRoundRect(tempRectF, 8f, 8f, sharedPaint); sharedPaint.style = Paint.Style.FILL }
                if (lives < 3 && !isGameOver) { val progress = autoHealTimer.toFloat() / HEAL_COOLDOWN; tempRectF.set(sX - 15f, sY - 2 * (bH + s), sX - 5f, sY + bH); sharedPaint.color = Color.DKGRAY; c.drawRect(tempRectF, sharedPaint); sharedPaint.color = Color.GREEN; c.drawRect(tempRectF.left, tempRectF.bottom - tempRectF.height() * progress, tempRectF.right, tempRectF.bottom, sharedPaint); sharedPaint.textSize = 20f; sharedPaint.isFakeBoldText = true; sharedPaint.textAlign = Paint.Align.RIGHT; c.drawText("REPAIRING...", sX - 20f, sY + bH, sharedPaint) }
            }
            if (isShockwaving) { shockwaveP.alpha = ((1f - shockwaveRadius / (height * 1.5f)) * 255).toInt().coerceIn(0, 255); c.drawCircle(width / 2f, height.toFloat(), shockwaveRadius, shockwaveP) }
            if (isFlashing) { flashP.alpha = flashAlpha; c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), flashP) }
            if (isSelectingLevel) drawLevelSelectionUI(c); if (isShowingUpgrade) drawUpgradeUI(c); if (isShowingWaveClearMessage) drawWaveClearUI(c)
            synchronized(particles) { particles.forEach { if (!isShowingUpgrade || (it.isMuzzleFlash || it.color == Color.GRAY || it.color == Color.DKGRAY)) it.draw(c) } }
            if (isTransitioning) { c.drawColor(Color.argb((transitionAlpha * 255).toInt().coerceIn(0, 255), 0, 0, 0)) }
            synchronized(monsters) { val boss = monsters.find { it.isBoss }; if (boss != null) { val barW = width * 0.8f; val barH = 40f; val left = (width - barW) / 2f; val top = 230f; c.drawRect(left, top, left + barW, top + barH, Monster.hpBarBgPaint); c.drawRect(left, top, left + barW * (boss.hp / boss.maxHp.coerceAtLeast(1f)), top + barH, Monster.hpBarPaint); sharedPaint.color = Color.WHITE; sharedPaint.textSize = 32f; sharedPaint.textAlign = Paint.Align.CENTER; sharedPaint.isFakeBoldText = true; sharedPaint.setShadowLayer(5f, 0f, 0f, Color.BLACK); c.drawText("BOSS HP", width / 2f, top + 32f, sharedPaint); sharedPaint.setShadowLayer(0f,0f,0f,0) } }
            if (!isGameOver && !isSelectingLevel && !isShowingUpgrade && !isPlacingObstacle) { val bW = 180f; val bH = 80f; debugUpgradeBtnRect.set(20f, height - bH - 180f, 20f + bW, height - 100f); sharedPaint.color = Color.rgb(255, 140, 0); c.drawRoundRect(debugUpgradeBtnRect, 15f, 15f, sharedPaint); sharedPaint.color = Color.WHITE; sharedPaint.style = Paint.Style.STROKE; sharedPaint.strokeWidth = 3f; c.drawRoundRect(debugUpgradeBtnRect, 15f, 15f, sharedPaint); sharedPaint.style = Paint.Style.FILL; sharedPaint.textSize = 30f; sharedPaint.textAlign = Paint.Align.CENTER; sharedPaint.isFakeBoldText = true; c.drawText("DEBUG UP", debugUpgradeBtnRect.centerX(), debugUpgradeBtnRect.centerY() + 10f, sharedPaint) }
            if (isGameOver) {
                sharedPaint.color = Color.RED
                sharedPaint.textSize = 100f
                sharedPaint.textAlign = Paint.Align.CENTER
                c.drawText(context.getString(R.string.game_over), width / 2f, height / 2f, sharedPaint)
                sharedPaint.color = Color.WHITE
                sharedPaint.textSize = 60f
                c.drawText("${context.getString(R.string.final_score)}: $score", width / 2f, height / 2f + 120f, sharedPaint)
                sharedPaint.color = Color.YELLOW
                sharedPaint.textSize = 50f
                c.drawText(context.getString(R.string.tap_to_restart), width / 2f, height / 2f + 240f, sharedPaint)
            }
            if (isTutorialActive) drawTutorialUI(c)
            if (isCaptureTutorialActive) drawCaptureTutorialUI(c)
            if (isShowingNewDronePopup) drawNewDronePopupUI(c)
            if (isShowingCardIntroPopup) drawCardIntroPopupUI(c)
            if (isShowingObstacleIntroPopup) drawObstacleIntroPopupUI(c)
        } finally { try { holder.unlockCanvasAndPost(c) } catch (e: Exception) {} }
    }

    private fun drawObstacleIntroPopupUI(c: Canvas) {
        val centerX = width / 2f
        val centerY = height / 2f
        val maxWidth = width * 0.8f
        drawDynamicTutorialBox(c, listOf(
            TutorialText(context.getString(R.string.obstacle_intro_title), Color.YELLOW, 68f),
            TutorialText(context.getString(R.string.obstacle_intro_desc), Color.WHITE, 68f),
            TutorialText(context.getString(R.string.obstacle_intro_start), Color.GREEN, 53f)
        ), centerX, centerY, maxWidth)
    }

    private fun drawCardIntroPopupUI(c: Canvas) {
        val centerX = width / 2f
        val centerY = height / 2f
        val maxWidth = width * 0.8f
        drawDynamicTutorialBox(c, listOf(
            TutorialText(context.getString(R.string.card_intro_title), Color.YELLOW, 68f),
            TutorialText(context.getString(R.string.card_intro_desc), Color.WHITE, 68f),
            TutorialText(context.getString(R.string.card_intro_start), Color.GREEN, 53f)
        ), centerX, centerY, maxWidth)
    }

    private fun checkNewDroneIntroForWave(w: Int) {
        if (isTutorialActive || lastIntroWave == w) return
        when (w) {
            3, 5, 10, 20, 30 -> {
                lastIntroWave = w
                isShowingNewDronePopup = true
                newDronePopupTitle = when (w) {
                    3 -> context.getString(R.string.drone_intro_title_3)
                    5 -> context.getString(R.string.drone_intro_title_5)
                    10 -> context.getString(R.string.drone_intro_title_10)
                    20 -> context.getString(R.string.drone_intro_title_20)
                    else -> context.getString(R.string.drone_intro_title_30)
                }
                newDronePopupDesc = when (w) {
                    3 -> context.getString(R.string.drone_intro_desc_3)
                    5 -> context.getString(R.string.drone_intro_desc_5)
                    10 -> context.getString(R.string.drone_intro_desc_10)
                    20 -> context.getString(R.string.drone_intro_desc_20)
                    else -> context.getString(R.string.drone_intro_desc_30)
                }
                newDronePopupBitmap = when (w) {
                    3 -> drone1Bitmap
                    5 -> drone2Bitmap
                    10 -> boss2Bitmap
                    20 -> boss1Bitmap
                    else -> boss3Bitmap
                }
            }
        }
    }

    private fun drawNewDronePopupUI(c: Canvas) {
        c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), tutorialOverlayP)
        val centerX = width / 2f
        val centerY = height / 2f
        
        val boxWidth = width * 0.95f
        val boxHeight = height * 0.72f
        val boxRect = RectF(centerX - boxWidth / 2f, centerY - boxHeight / 2f, centerX + boxWidth / 2f, centerY + boxHeight / 2f)
        
        sharedPaint.color = Color.rgb(20, 30, 50)
        sharedPaint.style = Paint.Style.FILL
        c.drawRoundRect(boxRect, 45f, 45f, sharedPaint)
        
        // LED glowing border effect
        val glowAlpha = (sin(System.currentTimeMillis() * 0.01) * 127 + 128).toInt()
        sharedPaint.color = Color.argb(glowAlpha, 0, 255, 255)
        sharedPaint.style = Paint.Style.STROKE
        sharedPaint.strokeWidth = 12f
        sharedPaint.setShadowLayer(35f, 0f, 0f, Color.CYAN)
        c.drawRoundRect(boxRect, 45f, 45f, sharedPaint)
        sharedPaint.setShadowLayer(0f, 0f, 0f, 0)
        sharedPaint.style = Paint.Style.FILL
        
        // Title (20% 축소: 90 -> 72)
        sharedPaint.color = Color.YELLOW
        sharedPaint.textSize = 72f
        sharedPaint.textAlign = Paint.Align.CENTER
        sharedPaint.isFakeBoldText = true
        c.drawText(newDronePopupTitle, centerX, boxRect.top + 110f, sharedPaint)
        
        // Image
        newDronePopupBitmap?.let { bmp ->
            val srcRect = Rect(0, 0, bmp.width / 3, bmp.height / 3)
            val imgSize = 400f
            val imgRect = RectF(centerX - imgSize / 2f, boxRect.top + 140f, centerX + imgSize / 2f, boxRect.top + 140f + imgSize)
            c.drawBitmap(bmp, srcRect, imgRect, null)
        }
        
        // Description (20% 축소: 84 -> 67)
        val textPaint = android.text.TextPaint(sharedPaint).apply {
            textSize = 67f
            color = Color.WHITE
            isFakeBoldText = true
            textAlign = Paint.Align.LEFT
        }
        val textWidth = (boxRect.width() - 140f).toInt()
        val staticLayout = android.text.StaticLayout.Builder.obtain(newDronePopupDesc, 0, newDronePopupDesc.length, textPaint, textWidth)
            .setAlignment(android.text.Layout.Alignment.ALIGN_CENTER)
            .build()
        
        c.save()
        c.translate(centerX - textWidth / 2f, boxRect.top + 580f)
        staticLayout.draw(c)
        c.restore()
        
        // Touch to start (20% 축소: 70 -> 56)
        sharedPaint.color = Color.GREEN
        sharedPaint.textSize = 56f
        sharedPaint.textAlign = Paint.Align.CENTER
        sharedPaint.isFakeBoldText = true
        c.drawText(context.getString(R.string.drone_intro_start), centerX, boxRect.bottom - 80f, sharedPaint)
    }

    private data class TutorialText(val text: String, val color: Int, val size: Float, val isBold: Boolean = true)

    private fun drawDynamicTutorialBox(c: Canvas, texts: List<TutorialText>, centerX: Float, centerY: Float, maxWidth: Float, bgAlpha: Int = 170) {
        val padding = 50f
        val segmentGap = 30f
        val boxPaint = Paint().apply { color = Color.argb(bgAlpha, 0, 0, 0); style = Paint.Style.FILL }
        
        val layouts = mutableListOf<StaticLayout>()
        var totalHeight = 0f
        
        for (tt in texts) {
            val tp = TextPaint().apply {
                color = tt.color
                textSize = tt.size
                isFakeBoldText = tt.isBold
                isAntiAlias = true
                setShadowLayer(10f, 0f, 0f, Color.BLACK)
            }
            val layout = StaticLayout.Builder.obtain(tt.text, 0, tt.text.length, tp, maxWidth.toInt())
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .build()
            layouts.add(layout)
            totalHeight += layout.height + segmentGap
        }
        totalHeight -= segmentGap
        
        val boxRect = RectF(centerX - (maxWidth/2f + padding), centerY - (totalHeight/2f + padding), centerX + (maxWidth/2f + padding), centerY + (totalHeight/2f + padding))
        c.drawRoundRect(boxRect, 35f, 35f, boxPaint)
        
        // LED glowing border effect
        val glowAlpha = (sin(System.currentTimeMillis() * 0.01) * 127 + 128).toInt()
        sharedPaint.color = Color.argb(glowAlpha, 255, 255, 0)
        sharedPaint.style = Paint.Style.STROKE
        sharedPaint.strokeWidth = 8f
        sharedPaint.setShadowLayer(25f, 0f, 0f, Color.YELLOW)
        c.drawRoundRect(boxRect, 35f, 35f, sharedPaint)
        sharedPaint.setShadowLayer(0f, 0f, 0f, 0)
        sharedPaint.style = Paint.Style.FILL
        
        var currentY = boxRect.top + padding
        for (layout in layouts) {
            c.save()
            c.translate(centerX - maxWidth / 2f, currentY)
            layout.draw(c)
            c.restore()
            currentY += layout.height + segmentGap
        }
    }

    private fun drawCaptureTutorialUI(c: Canvas) {
        val alphaVal = if (captureTutorialStep == 2) 110 else 180
        tutorialOverlayP.alpha = alphaVal
        c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), tutorialOverlayP)
        tutorialOverlayP.alpha = 180
        
        val centerX = width / 2f
        val centerY = height / 2f
        val maxWidth = width * 0.75f

        when (captureTutorialStep) {
            0 -> {
                drawDynamicTutorialBox(c, listOf(
                    TutorialText(context.getString(R.string.cap_tut_1), Color.WHITE, 68f),
                    TutorialText(context.getString(R.string.cap_tut_2), Color.WHITE, 68f),
                    TutorialText(context.getString(R.string.tap_to_continue), Color.YELLOW, 53f)
                ), centerX, centerY, maxWidth)
            }
            1 -> {
                // Highlight scope
                val scX = width/2f; val scY = height*0.32f; val scR = width*0.48f
                c.drawCircle(scX, scY, scR, tutorialHighlightP)
                
                drawDynamicTutorialBox(c, listOf(
                    TutorialText(context.getString(R.string.cap_tut_3), Color.WHITE, 68f),
                    TutorialText(context.getString(R.string.cap_tut_4), Color.WHITE, 68f),
                    TutorialText(context.getString(R.string.tap_to_continue), Color.YELLOW, 53f)
                ), centerX, centerY, maxWidth)
            }
            2 -> {
                // Highlight FIRE button
                c.drawCircle(captureBtnRect.centerX(), captureBtnRect.centerY(), captureBtnRect.width()/2f + 10f, tutorialHighlightP)
                
                drawDynamicTutorialBox(c, listOf(
                    TutorialText(context.getString(R.string.cap_tut_5), Color.WHITE, 68f),
                    TutorialText(context.getString(R.string.cap_tut_6), Color.WHITE, 68f),
                    TutorialText(context.getString(R.string.tap_to_continue), Color.YELLOW, 53f)
                ), centerX, centerY, maxWidth, bgAlpha = 110)
            }
            3 -> {
                drawDynamicTutorialBox(c, listOf(
                    TutorialText(context.getString(R.string.cap_tut_7), Color.WHITE, 68f),
                    TutorialText(context.getString(R.string.cap_tut_8), Color.WHITE, 68f),
                    TutorialText(context.getString(R.string.tap_to_start), Color.GREEN, 53f)
                ), centerX, centerY, maxWidth)
            }
        }
    }

    private fun drawTutorialUI(c: Canvas) {
        val centerX = width / 2f
        val centerY = height / 2f
        val maxWidth = width * 0.8f

        when (tutorialStep) {
            0 -> { // 시작
                drawDynamicTutorialBox(c, listOf(
                    TutorialText(context.getString(R.string.tut_welcome), Color.WHITE, 68f),
                    TutorialText(context.getString(R.string.tut_start), Color.YELLOW, 68f)
                ), centerX, centerY, maxWidth)
            }
            1 -> { // HP 설명 (신규)
                // HP 영역 강조 (자주포 왼쪽)
                if (turrets.isNotEmpty()) {
                    val mT = turrets[0]
                    val bW = 35f; val bH = 50f; val s = 15f
                    val sX = mT.x - mT.size / 2f - 60f
                    val sY = mT.y - 40f
                    val topY = sY - 2 * (bH + s)
                    val bottomY = sY + bH
                    tempRectF.set(sX - 10f, topY - 10f, sX + bW + 10f, bottomY + 10f)
                    c.drawRoundRect(tempRectF, 15f, 15f, tutorialHighlightP)
                }

                drawDynamicTutorialBox(c, listOf(
                    TutorialText(context.getString(R.string.tut_hp_1), Color.CYAN, 68f),
                    TutorialText(context.getString(R.string.tut_hp_2), Color.WHITE, 68f),
                    TutorialText(context.getString(R.string.tap_to_continue), Color.YELLOW, 53f)
                ), centerX, centerY, maxWidth)
            }
            2 -> { // 좌로 이동 설명
                // 터치 힌트 원 (애니메이션) - 왼쪽
                val pulse = (sin(System.currentTimeMillis() * 0.01) * 30 + 50).toFloat()
                c.drawCircle(width * 0.2f, height * 0.85f, pulse, tutorialHighlightP)

                drawDynamicTutorialBox(c, listOf(
                    TutorialText(context.getString(R.string.tut_move_1), Color.WHITE, 68f),
                    TutorialText(context.getString(R.string.tut_move_2), Color.WHITE, 68f)
                ), centerX, centerY, maxWidth)
            }
            3 -> { // 좌로 이동 성공 (잘했어요)
                drawDynamicTutorialBox(c, listOf(
                    TutorialText(context.getString(R.string.tut_well_done), Color.GREEN, 90f),
                    TutorialText(context.getString(R.string.tap_to_continue), Color.YELLOW, 53f)
                ), centerX, centerY, maxWidth)
            }
            4 -> { // 우로 이동 설명
                // 터치 힌트 원 (애니메이션) - 오른쪽
                val pulse = (sin(System.currentTimeMillis() * 0.01) * 30 + 50).toFloat()
                c.drawCircle(width * 0.8f, height * 0.85f, pulse, tutorialHighlightP)

                drawDynamicTutorialBox(c, listOf(
                    TutorialText(context.getString(R.string.tut_move_3), Color.WHITE, 68f),
                    TutorialText(context.getString(R.string.tut_move_4), Color.WHITE, 68f)
                ), centerX, centerY, maxWidth)
            }
            5 -> { // 우로 이동 성공 (잘했어요)
                drawDynamicTutorialBox(c, listOf(
                    TutorialText(context.getString(R.string.tut_well_done), Color.GREEN, 90f),
                    TutorialText(context.getString(R.string.tap_to_continue), Color.YELLOW, 53f)
                ), centerX, centerY, maxWidth)
            }
            6 -> { // 업그레이드 설명 (신규)
                // 업그레이드 영역 강조
                val rPW = 240f; val rPX = width - rPW - 15f; val iH = 110f; val nH = 220f; val sY = nH + 20f
                tempRectF.set(rPX - 10f, sY - 10f, width - 5f + 10f, sY + iH * 4 + 40f + 10f)
                c.drawRoundRect(tempRectF, 20f, 20f, tutorialHighlightP)
                chargeLevel = maxCharge // 다음 단계를 위해 충전

                drawDynamicTutorialBox(c, listOf(
                    TutorialText(context.getString(R.string.tut_upg_1), Color.CYAN, 68f),
                    TutorialText(context.getString(R.string.tut_upg_2), Color.WHITE, 68f),
                    TutorialText(context.getString(R.string.tap_to_continue), Color.YELLOW, 53f)
                ), centerX, centerY, maxWidth)
            }
            7 -> { // 필살기 설명
                // 게이지 강조
                val gBW = 40f; val gBH = height * 0.4f; val gBX = 30f; val gBY = height/2f - gBH/2f
                val padding = 20f
                tempRectF.set(gBX - padding, gBY - padding, gBX + gBW + padding, gBY + gBH + padding)
                c.drawRoundRect(tempRectF, 10f, 10f, tutorialHighlightP)
                
                // 스와이프 안내 화살표 추가
                val oldAlpha = hintAlpha
                hintAlpha = 255 // 튜토리얼 중에는 잘 보이게 고정
                drawSwipeHint(c)
                hintAlpha = oldAlpha

                drawDynamicTutorialBox(c, listOf(
                    TutorialText(context.getString(R.string.tut_skill_1), Color.CYAN, 68f),
                    TutorialText(context.getString(R.string.tut_skill_2), Color.WHITE, 68f),
                    TutorialText(context.getString(R.string.tut_skill_3), Color.WHITE, 68f)
                ), centerX, centerY - 150f, maxWidth)
            }
            8 -> { // 완료
                drawDynamicTutorialBox(c, listOf(
                    TutorialText(context.getString(R.string.tut_complete_1), Color.WHITE, 68f),
                    TutorialText(context.getString(R.string.tut_complete_2), Color.WHITE, 68f),
                    TutorialText(context.getString(R.string.tut_begin_wave), Color.GREEN, 68f)
                ), centerX, centerY, maxWidth)
            }
        }
    }

    private fun drawTopNav(c: Canvas) {
        val nH = 220f; c.drawRect(0f, 0f, width.toFloat(), nH, navBarP); val iY = 140f; navTextP.textSize = 42f; navTextP.textAlign = Paint.Align.LEFT; tempRectF.set(20f, iY - 55f, width * 0.75f, iY + 25f); sharedPaint.color = Color.argb(100, 0, 0, 0); c.drawRoundRect(tempRectF, 15f, 15f, sharedPaint); c.drawText("${context.getString(R.string.score)}: $score", 50f, iY, navTextP); c.drawText("FPS: $currentFPS", 50f, iY + 40f, Paint().apply { color = Color.GREEN; textSize = 25f; textAlign = Paint.Align.LEFT; isAntiAlias = true }); c.drawText("${context.getString(R.string.wave)}: $wave / 30", width * 0.45f, iY, navTextP); pauseBtnRect.set(width - 100f, iY - 60f, width - 20f, iY + 10f)
        sharedPaint.color = Color.WHITE; if (isPaused) { tempPath.reset(); tempPath.moveTo(pauseBtnRect.left + 25f, pauseBtnRect.top + 15f); tempPath.lineTo(pauseBtnRect.right - 20f, pauseBtnRect.centerY()); tempPath.lineTo(pauseBtnRect.left + 25f, pauseBtnRect.bottom - 15f); tempPath.close(); c.drawPath(tempPath, sharedPaint) }
        else { c.drawRect(pauseBtnRect.left + 25f, pauseBtnRect.top + 15f, pauseBtnRect.left + 40f, pauseBtnRect.bottom - 15f, sharedPaint); c.drawRect(pauseBtnRect.right - 40f, pauseBtnRect.top + 15f, pauseBtnRect.right - 25f, pauseBtnRect.bottom - 15f, sharedPaint) }
        val rPW = 240f; val rPX = width - rPW - 15f; val iH = 110f; val sY = nH + 20f; tempRectF.set(rPX, sY, width - 5f, sY + iH * 4 + 40f); sharedPaint.color = Color.argb(130, 0, 0, 0); c.drawRoundRect(tempRectF, 15f, 15f, sharedPaint)
        fun dVI(idx: Int, ty: UpgradeType, lvl: Int) { val y = sY + 80f + (idx * iH); drawUpgradeIcon(c, ty, rPX + 60f, y - 15f, 56f); sharedPaint.color = Color.WHITE; sharedPaint.textSize = 38f; sharedPaint.isFakeBoldText = true; sharedPaint.textAlign = Paint.Align.LEFT; c.drawText("Lv.$lvl", rPX + 120f, y, sharedPaint) }
        dVI(0, UpgradeType.COUNT_UP, countLevel); dVI(1, UpgradeType.SPD_UP, spdLevel); dVI(2, UpgradeType.PIERCE_UP, pierceLevel_stat); dVI(3, UpgradeType.ENHANCE_SPLASH, ((splashMultiplier - 1.0f) / 0.2f).toInt())
        c.drawRect(0f, nH - 12f, width.toFloat(), nH, waveGaugeBgP); val pr = if (monstersPerWave > 0) monstersKilledInWave.toFloat() / monstersPerWave else 0f; c.drawRect(0f, nH - 12f, width * pr, nH, waveGaugeFillP); if (isPaused) drawPausePopup(c)
    }

    private fun drawWaveClearUI(c: Canvas) { c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), overlayP); sharedPaint.color = Color.YELLOW; sharedPaint.textSize = 100f; sharedPaint.textAlign = Paint.Align.CENTER; sharedPaint.isFakeBoldText = true; sharedPaint.setShadowLayer(30f, 0f, 0f, Color.WHITE); c.drawText(context.getString(R.string.wave_clear, wave), width / 2f, height / 2f - 50f, sharedPaint); sharedPaint.textSize = 50f; sharedPaint.color = Color.WHITE; sharedPaint.setShadowLayer(0f, 0f, 0f, 0); c.drawText(context.getString(R.string.tap_to_capture), width / 2f, height / 2f + 80f, sharedPaint) }
    private fun drawPausePopup(c: Canvas) { c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), overlayP); val cX = width / 2f; val cY = height / 2f; val pR = RectF(cX - 250f, cY - 200f, cX + 250f, cY + 200f); sharedPaint.color = Color.rgb(40, 45, 60); c.drawRoundRect(pR, 30f, 30f, sharedPaint); val glowAlpha = (sin(System.currentTimeMillis() * 0.01) * 127 + 128).toInt(); sharedPaint.color = Color.argb(glowAlpha, 0, 255, 255); sharedPaint.style = Paint.Style.STROKE; sharedPaint.strokeWidth = 8f; sharedPaint.setShadowLayer(25f, 0f, 0f, Color.CYAN); c.drawRoundRect(pR, 30f, 30f, sharedPaint); sharedPaint.setShadowLayer(0f, 0f, 0f, 0); sharedPaint.style = Paint.Style.FILL; sharedPaint.color = Color.WHITE; sharedPaint.textSize = 60f; sharedPaint.textAlign = Paint.Align.CENTER; c.drawText(context.getString(R.string.paused), cX, cY - 100f, sharedPaint); resumeBtnRect.set(cX - 175f, cY - 20f, cX + 175f, cY + 70f); sharedPaint.color = Color.rgb(50, 100, 200); c.drawRoundRect(resumeBtnRect, 15f, 15f, sharedPaint); sharedPaint.color = Color.WHITE; sharedPaint.textSize = 40f; c.drawText(context.getString(R.string.resume), cX, resumeBtnRect.centerY() + 15f, sharedPaint); quitBtnRect.set(cX - 175f, cY + 100f, cX + 175f, cY + 190f); sharedPaint.color = Color.rgb(180, 50, 50); c.drawRoundRect(quitBtnRect, 15f, 15f, sharedPaint); sharedPaint.color = Color.WHITE; c.drawText(context.getString(R.string.quit), cX, quitBtnRect.centerY() + 15f, sharedPaint) }
    private fun drawLevelSelectionUI(c: Canvas) {
        c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), overlayP)

        // 1. Title Header & Subtitle
        sharedPaint.color = Color.WHITE
        sharedPaint.textSize = 62f
        sharedPaint.textAlign = Paint.Align.CENTER
        sharedPaint.isFakeBoldText = true
        sharedPaint.setShadowLayer(18f, 0f, 0f, Color.CYAN)
        c.drawText(context.getString(R.string.select_wave), width / 2f, height * 0.055f, sharedPaint)
        sharedPaint.setShadowLayer(0f, 0f, 0f, 0)

        sharedPaint.textSize = 28f
        if (isDevMode) {
            sharedPaint.color = Color.rgb(255, 120, 255)
            c.drawText("⚙️ 개발자 모드: 전체 WAVE (1~30) 해금됨", width / 2f, height * 0.095f, sharedPaint)
        } else {
            sharedPaint.color = Color.LTGRAY
            c.drawText("최고 달성 기록: WAVE $maxUnlockedWave (아래에서 위로 진행 ▲)", width / 2f, height * 0.095f, sharedPaint)
        }

        // 2. Map Viewport Clipping Region
        val mapTop = height * 0.11f
        val mapBottom = height * 0.64f
        c.save()
        c.clipRect(0f, mapTop, width.toFloat(), mapBottom)

        val stepY = 160f
        val baseCenterY = mapBottom - 100f
        val centerX = width / 2f
        val curveAmp = width * 0.28f

        // Draw Connecting Path Line (Thick Base Path)
        tempPath.reset()
        for (i in 0 until 30) {
            val y = baseCenterY - i * stepY + roadmapScrollY
            val x = centerX + sin(i * 0.6) * curveAmp
            if (i == 0) tempPath.moveTo(x.toFloat(), y) else tempPath.lineTo(x.toFloat(), y)
        }
        sharedPaint.style = Paint.Style.STROKE
        sharedPaint.strokeWidth = 18f
        sharedPaint.color = Color.rgb(25, 75, 135)
        c.drawPath(tempPath, sharedPaint)
        sharedPaint.style = Paint.Style.FILL

        // 3. Animated Upward Flow Direction Indicators (아래 -> 위 방향 화살표 및 반짝이는 이동 펄스)
        val time = System.currentTimeMillis()
        val pulseScale = sin(time * 0.008).toFloat()
        val flowPhase = (time % 1000) / 1000f

        for (i in 0 until 29) {
            val y1 = baseCenterY - i * stepY + roadmapScrollY
            val x1 = (centerX + sin(i * 0.6) * curveAmp).toFloat()
            val y2 = baseCenterY - (i + 1) * stepY + roadmapScrollY
            val x2 = (centerX + sin((i + 1) * 0.6) * curveAmp).toFloat()

            val midY = (y1 + y2) / 2f
            if (midY < mapTop - 50f || midY > mapBottom + 50f) continue

            for (k in 0..1) {
                val progress = ((k * 0.5f + flowPhase) % 1.0f)
                val arrowX = x1 + (x2 - x1) * progress
                val arrowY = y1 + (y2 - y1) * progress

                val isSegmentUnlocked = isDevMode || (i + 1) <= maxUnlockedWave
                val arrowAlpha = ((1.0f - Math.abs(progress - 0.5f) * 2f) * (if (isSegmentUnlocked) 255 else 100)).toInt().coerceIn(0, 255)

                sharedPaint.color = if (isSegmentUnlocked) Color.argb(arrowAlpha, 0, 240, 255) else Color.argb(arrowAlpha, 120, 130, 150)
                sharedPaint.textSize = 28f
                sharedPaint.isFakeBoldText = true
                sharedPaint.textAlign = Paint.Align.CENTER
                c.drawText("▲", arrowX, arrowY + 8f, sharedPaint)
            }
        }

        // 4. Draw Nodes (1 to 30)
        for (i in 0 until 30) {
            val waveNum = i + 1
            val y = baseCenterY - i * stepY + roadmapScrollY
            val x = (centerX + sin(i * 0.6) * curveAmp).toFloat()

            if (y < mapTop - 150f || y > mapBottom + 150f) {
                roadmapNodeRects[i].setEmpty()
                continue
            }

            val isUnlocked = isDevMode || waveNum <= maxUnlockedWave
            val isBoss = waveNum == 10 || waveNum == 20 || waveNum == 30
            val isSelected = waveNum == selectedRoadmapWave
            val isCurrentPosition = waveNum == maxUnlockedWave

            // Boss nodes are extra large (85f), normal nodes (54f)
            val nodeR = if (isBoss) 85f else 54f
            roadmapNodeRects[i].set(x - nodeR, y - nodeR, x + nodeR, y + nodeR)

            // Sparkle / Glow Effect for Boss Nodes (보스 맵 대형화 및 강렬한 반짝임/오라)
            if (isBoss) {
                val bossPulse = sin(time * 0.010).toFloat()
                val bossAuraR = nodeR + 20f + bossPulse * 12f
                val bossAuraAlpha = (170 + bossPulse * 80).toInt().coerceIn(0, 255)

                sharedPaint.color = Color.argb(bossAuraAlpha, 255, 40, 0)
                c.drawCircle(x, y, bossAuraR + 15f, sharedPaint)

                sharedPaint.color = Color.argb(230, 255, 215, 0)
                sharedPaint.style = Paint.Style.STROKE
                sharedPaint.strokeWidth = 8f
                sharedPaint.setShadowLayer(30f, 0f, 0f, Color.RED)
                c.drawCircle(x, y, bossAuraR, sharedPaint)
                sharedPaint.setShadowLayer(0f, 0f, 0f, 0)
                sharedPaint.style = Paint.Style.FILL
            }

            // Sparkle / Pulse Effect for Current Active Wave Position (내 현재 위치 반짝 빛남)
            if (isCurrentPosition) {
                val auraR = nodeR + 18f + pulseScale * 10f
                val auraAlpha = (160 + pulseScale * 85).toInt().coerceIn(0, 255)

                sharedPaint.color = Color.argb(auraAlpha, 255, 215, 0)
                c.drawCircle(x, y, auraR + 15f, sharedPaint)

                sharedPaint.color = Color.argb(230, 0, 255, 255)
                sharedPaint.style = Paint.Style.STROKE
                sharedPaint.strokeWidth = 8f
                sharedPaint.setShadowLayer(25f, 0f, 0f, Color.YELLOW)
                c.drawCircle(x, y, auraR, sharedPaint)
                sharedPaint.setShadowLayer(0f, 0f, 0f, 0)
                sharedPaint.style = Paint.Style.FILL
            }

            // Node Circle Fill
            sharedPaint.color = when {
                isSelected -> Color.rgb(0, 210, 255)
                !isUnlocked -> Color.rgb(38, 42, 54)
                isBoss -> Color.rgb(200, 25, 25)
                else -> Color.rgb(20, 110, 185)
            }
            c.drawCircle(x, y, nodeR, sharedPaint)

            // Node Circle Border
            sharedPaint.style = Paint.Style.STROKE
            sharedPaint.strokeWidth = if (isBoss || isSelected || isCurrentPosition) 6f else 3f
            sharedPaint.color = when {
                isSelected -> Color.YELLOW
                isBoss -> Color.rgb(255, 215, 0)
                isCurrentPosition -> Color.CYAN
                isUnlocked -> Color.WHITE
                else -> Color.rgb(75, 80, 95)
            }
            c.drawCircle(x, y, nodeR, sharedPaint)
            sharedPaint.style = Paint.Style.FILL

            // Node Text or Lock Icon
            if (isUnlocked) {
                sharedPaint.color = Color.WHITE
                sharedPaint.textSize = if (isBoss) 46f else 36f
                sharedPaint.isFakeBoldText = true
                sharedPaint.textAlign = Paint.Align.CENTER
                val nodeText = if (isBoss) "👑$waveNum" else "$waveNum"
                c.drawText(nodeText, x, y + (if (isBoss) 15f else 12f), sharedPaint)
            } else {
                // 1. 미해금 맵은 자물쇠 아이콘(🔒)으로 표시
                sharedPaint.color = Color.LTGRAY
                sharedPaint.textSize = if (isBoss) 44f else 34f
                sharedPaint.textAlign = Paint.Align.CENTER
                c.drawText("🔒", x, y + (if (isBoss) 14f else 10f), sharedPaint)
            }

            // 3. 실제 보스 비트맵을 맵 옆에 리사이징하여 표시 (Mini Boss Sprite Display)
            if (isBoss) {
                val bossBmp = when (waveNum) {
                    10 -> boss2Bitmap
                    20 -> boss1Bitmap
                    else -> boss3Bitmap // wave 30
                }
                bossBmp?.let { bmp ->
                    val isRightSide = sin(i * 0.6) <= 0
                    val floatY = y + sin(time * 0.005 + i).toFloat() * 8f
                    val bossBoxW = 110f
                    val bossBoxH = 110f
                    val bossX = if (isRightSide) x + nodeR + 25f else x - nodeR - 25f - bossBoxW

                    tempRectF.set(bossX, floatY - bossBoxH / 2f, bossX + bossBoxW, floatY + bossBoxH / 2f)

                    // Mini boss shadow/glow background
                    sharedPaint.color = Color.argb(120, 0, 0, 0)
                    c.drawRoundRect(tempRectF, 15f, 15f, sharedPaint)

                    sharedPaint.style = Paint.Style.STROKE
                    sharedPaint.strokeWidth = 3f
                    sharedPaint.color = Color.RED
                    c.drawRoundRect(tempRectF, 15f, 15f, sharedPaint)
                    sharedPaint.style = Paint.Style.FILL

                    // Draw boss sprite frame
                    val fW = bmp.width / 3
                    val fH = bmp.height / 3
                    val src = Rect(0, 0, fW, fH)
                    c.drawBitmap(bmp, src, tempRectF, null)

                    // Boss Title Badge
                    val bossTitle = when(waveNum) { 10 -> "BOSS 1"; 20 -> "BOSS 2"; else -> "FINAL BOSS" }
                    sharedPaint.color = Color.YELLOW
                    sharedPaint.textSize = 22f
                    sharedPaint.isFakeBoldText = true
                    sharedPaint.textAlign = Paint.Align.CENTER
                    c.drawText(bossTitle, tempRectF.centerX(), tempRectF.bottom + 22f, sharedPaint)
                }
            }
        }

        c.restore() // End clipping

        // 5. Floating Start Game Button
        startRoadmapBtnRect.set(width * 0.12f, height * 0.655f, width * 0.88f, height * 0.725f)
        val isSelectedUnlocked = isDevMode || selectedRoadmapWave <= maxUnlockedWave
        sharedPaint.color = if (isSelectedUnlocked) Color.rgb(0, 160, 80) else Color.rgb(60, 65, 75)
        c.drawRoundRect(startRoadmapBtnRect, 22f, 22f, sharedPaint)

        sharedPaint.color = Color.WHITE
        sharedPaint.textSize = 42f
        sharedPaint.isFakeBoldText = true
        sharedPaint.textAlign = Paint.Align.CENTER
        val startText = if (isSelectedUnlocked) "⚔️ WAVE $selectedRoadmapWave 게임 시작" else "🔒 미해금 WAVE"
        c.drawText(startText, startRoadmapBtnRect.centerX(), startRoadmapBtnRect.centerY() + 14f, sharedPaint)

        // 6. Common Bottom Controls (Tutorial, Continue, Dev Mode Toggle)
        drawCommonBottomControls(c)
    }

    private fun drawCommonBottomControls(c: Canvas) {
        tutorialBtnRect.set(width * 0.12f, height * 0.735f, width * 0.88f, height * 0.795f)
        sharedPaint.color = Color.rgb(180, 130, 0)
        c.drawRoundRect(tutorialBtnRect, 20f, 20f, sharedPaint)
        sharedPaint.color = Color.WHITE
        sharedPaint.textSize = 38f
        sharedPaint.textAlign = Paint.Align.CENTER
        sharedPaint.isFakeBoldText = true
        c.drawText(context.getString(R.string.tutorial_mode), tutorialBtnRect.centerX(), tutorialBtnRect.centerY() + 12f, sharedPaint)

        val prefs = context.getSharedPreferences("GameSave", Context.MODE_PRIVATE)
        if (prefs.getBoolean("hasSave", false)) {
            val sW = prefs.getInt("wave", 1)
            continueBtnRect.set(width * 0.12f, height * 0.805f, width * 0.88f, height * 0.865f)
            sharedPaint.color = Color.rgb(0, 140, 70)
            c.drawRoundRect(continueBtnRect, 20f, 20f, sharedPaint)
            sharedPaint.color = Color.WHITE
            sharedPaint.textSize = 38f
            c.drawText(context.getString(R.string.continue_game, sW), continueBtnRect.centerX(), continueBtnRect.centerY() + 12f, sharedPaint)
        }

        devModeBtnRect.set(width * 0.12f, height * 0.875f, width * 0.88f, height * 0.935f)
        sharedPaint.color = if (isDevMode) Color.rgb(120, 30, 140) else Color.rgb(45, 50, 65)
        c.drawRoundRect(devModeBtnRect, 20f, 20f, sharedPaint)

        sharedPaint.style = Paint.Style.STROKE
        sharedPaint.strokeWidth = 3f
        sharedPaint.color = if (isDevMode) Color.MAGENTA else Color.GRAY
        c.drawRoundRect(devModeBtnRect, 20f, 20f, sharedPaint)
        sharedPaint.style = Paint.Style.FILL

        sharedPaint.color = if (isDevMode) Color.YELLOW else Color.LTGRAY
        sharedPaint.textSize = 34f
        sharedPaint.textAlign = Paint.Align.CENTER
        val devText = if (isDevMode) "⚙️ 개발자 모드: ON (전체 해금됨)" else "⚙️ 개발자 모드: OFF (터치하여 전체 해금)"
        c.drawText(devText, devModeBtnRect.centerX(), devModeBtnRect.centerY() + 12f, sharedPaint)
    }

    private fun drawUpgradeUI(canvas: Canvas) {
        canvas.drawColor(Color.BLACK); if (isMiniGameActive) { val cX = width / 2f; val cY = height * 0.32f; val sR = width * 0.48f; canvas.save(); tempPath.reset(); tempPath.addCircle(cX, cY, sR, Path.Direction.CW); canvas.clipPath(tempPath); backgroundBitmap?.let { val sc = Math.max(width.toFloat() / it.width, height.toFloat() / it.height); val dW = it.width * sc; val dH = it.height * sc; canvas.drawBitmap(it, null, RectF((width - dW) / 2f, (height - dH) / 2f, (width - dW) / 2f + dW, (height - dH) / 2f + dH), null) }; canvas.drawColor(Color.argb(30, 100, 70, 0), PorterDuff.Mode.OVERLAY); val dustP = Paint().apply { color = Color.WHITE; alpha = 50; isAntiAlias = true }; repeat(15) { canvas.drawCircle((Math.random() * width).toFloat(), (Math.random() * height).toFloat(), 2f, dustP) }; val dist = sqrt(((miniGameScrollX - miniGameTargetX)*(miniGameScrollX - miniGameTargetX) + (miniGameScrollY - miniGameTargetY)*(miniGameScrollY - miniGameTargetY)).toDouble()).toFloat(); val dS = 180f; tempRectF.set(miniGameTargetX - dS/2, miniGameTargetY - dS/2, miniGameTargetX + dS/2, miniGameTargetY + dS/2); monsterBitmap?.let { val fW = it.width / 3; val fH = it.height / 3; val src = Rect(0, 0, fW, fH); sharedPaint.alpha = (180 + (1f - (dist / 400f).coerceIn(0f, 1f)) * 75).toInt(); if (dist < 100f) sharedPaint.colorFilter = PorterDuffColorFilter(Color.rgb(255, 150, 150), PorterDuff.Mode.MULTIPLY); else sharedPaint.colorFilter = null; canvas.drawBitmap(it, src, tempRectF, sharedPaint); sharedPaint.alpha = 255; sharedPaint.colorFilter = null }; canvas.restore() }
        if (isMiniGameActive) capturedBgBitmap?.let { val sc = Math.max(width.toFloat() / it.width, height.toFloat() / it.height); val dW = it.width * sc; val dH = it.height * sc; canvas.drawBitmap(it, null, RectF((width - dW) / 2f, (height - dH) / 2f, (width - dW) / 2f + dW, (height - dH) / 2f + dH), null) }
        if (isMiniGameActive) {
            val cX = width / 2f; val cY = height * 0.32f; val sR = width * 0.48f; val holoR = RectF(50f, height * 0.65f, 330f, height * 0.65f + 350f); sharedPaint.color = Color.argb(40, 0, 255, 50); canvas.drawRoundRect(holoR, 10f, 10f, sharedPaint); sharedPaint.color = Color.rgb(0, 200, 50); sharedPaint.style = Paint.Style.STROKE; sharedPaint.strokeWidth = 3f; canvas.drawRoundRect(holoR, 10f, 10f, sharedPaint); sharedPaint.style = Paint.Style.FILL; val hTxtP = Paint().apply { color = Color.rgb(0, 255, 50); textSize = 26f; isFakeBoldText = true; setShadowLayer(8f, 0f, 0f, Color.GREEN); isAntiAlias = true }; canvas.drawText("SYSTEMS READY", holoR.left + 30f, holoR.top + 50f, hTxtP); tempRectF.set(holoR.left + 30f, holoR.top + 80f, holoR.right - 30f, holoR.top + 110f); sharedPaint.color = Color.rgb(0, 50, 10); canvas.drawRect(tempRectF, sharedPaint); val chargeW = (tempRectF.width() * (0.7f + sin(System.currentTimeMillis()*0.002) * 0.05f)).toFloat(); sharedPaint.color = Color.rgb(0, 255, 50); canvas.drawRect(tempRectF.left, tempRectF.top, tempRectF.left + chargeW, tempRectF.bottom, sharedPaint)
            
            // 남은 탄환 표시 (쌓여있는 탄환 2발 + 포구 1발)
            val ammoX = width * 0.1f; val ammoY = height * 0.92f; val shellW = 25f; val shellH = 60f; val spacing = 15f
            for (i in 0 until 3) {
                if (i < miniGameAmmo) {
                    tempRectF.set(ammoX + i * (shellW + spacing), ammoY - shellH, ammoX + i * (shellW + spacing) + shellW, ammoY)
                    sharedPaint.color = Color.rgb(255, 215, 0) // 금색 탄환
                    canvas.drawRoundRect(tempRectF, 5f, 5f, sharedPaint)
                    sharedPaint.color = Color.rgb(180, 160, 0); sharedPaint.style = Paint.Style.STROKE; sharedPaint.strokeWidth = 2f
                    canvas.drawRoundRect(tempRectF, 5f, 5f, sharedPaint); sharedPaint.style = Paint.Style.FILL
                }
            }

            val gunX = width / 2f + (miniGameScrollX - width / 2f) * 0.12f; val recoilY = if (miniGameReloadTimer > 30) (miniGameReloadTimer - 30) * 8f else 0f; val gunY = height * 0.95f + (miniGameScrollY - height * 0.5f) * 0.08f + recoilY; canvas.save(); canvas.translate(gunX, gunY); canvas.rotate((miniGameScrollX - width/2f) / (width/2f) * 15f); sharedPaint.color = Color.rgb(35, 38, 42); canvas.drawRoundRect(RectF(-220f, -120f, 220f, 600f), 40f, 40f, sharedPaint); sharedPaint.color = Color.rgb(50, 55, 62); canvas.drawRoundRect(RectF(-180f, -250f, 180f, 100f), 30f, 30f, sharedPaint); sharedPaint.color = Color.rgb(60, 65, 72); canvas.drawRoundRect(RectF(-130f, -450f, 130f, -200f), 20f, 20f, sharedPaint); sharedPaint.color = Color.rgb(20, 22, 25); canvas.drawCircle(0f, -100f, 110f, sharedPaint); sharedPaint.color = Color.rgb(10, 10, 12); sharedPaint.style = Paint.Style.STROKE; sharedPaint.strokeWidth = 10f; canvas.drawCircle(0f, -100f, 110f, sharedPaint); sharedPaint.style = Paint.Style.FILL; if (miniGameAmmo > 0 && miniGameReloadTimer == 0) { sharedPaint.color = Color.RED; canvas.drawCircle(0f, -100f, 85f, sharedPaint); sharedPaint.color = Color.rgb(200, 0, 0); canvas.drawCircle(0f, -105f, 65f, sharedPaint) }; canvas.restore()
            val mx = cX; val my = height * 0.63f; sharedPaint.color = Color.rgb(0, 255, 50); sharedPaint.textSize = 35f; sharedPaint.textAlign = Paint.Align.CENTER; sharedPaint.isFakeBoldText = true; sharedPaint.setShadowLayer(15f, 0f, 0f, Color.GREEN); canvas.drawText("WAVE $wave", mx, my - 15f, sharedPaint); canvas.drawText("READY?", mx, my + 35f, sharedPaint); sharedPaint.setShadowLayer(0f, 0f, 0f, 0); val btnS = 320f; val bx = width * 0.84f; val by = height * 0.73f; captureBtnRect.set(bx - btnS/2, by - btnS/2, bx + btnS/2, by + btnS/2); sharedPaint.color = Color.rgb(140, 0, 0); sharedPaint.setShadowLayer(20f, 0f, 0f, Color.RED); canvas.drawCircle(bx, by, btnS/2, sharedPaint); sharedPaint.color = Color.rgb(200, 20, 20); sharedPaint.setShadowLayer(0f, 0f, 0f, 0); canvas.drawCircle(bx, by - 15f, btnS/2 * 0.92f, sharedPaint); canvas.drawText("FIRE", bx, by + 40f, Paint().apply { color = Color.WHITE; textSize = 85f; textAlign = Paint.Align.CENTER; isFakeBoldText = true; setShadowLayer(15f, 0f, 4f, Color.BLACK); isAntiAlias = true }); canvas.save(); tempPath.reset(); tempPath.addCircle(cX, cY, width * 0.48f, Path.Direction.CW); canvas.clipPath(tempPath); synchronized(particles) { particles.forEach { if (it.isHeavyShell || (it.sizeScale > 2.0f && !it.isMuzzleFlash && it.color != Color.GRAY && it.color != Color.DKGRAY)) it.draw(canvas) } }; sharedPaint.color = Color.rgb(255, 50, 50); sharedPaint.strokeWidth = 2f; sharedPaint.alpha = 200; canvas.drawLine(0f, miniGameScrollY, width.toFloat(), miniGameScrollY, sharedPaint); canvas.drawLine(miniGameScrollX, 0f, miniGameScrollX, height.toFloat(), sharedPaint); crosshairBitmap?.let { val cs = 292.5f; tempRectF.set(miniGameScrollX - cs/2, miniGameScrollY - cs/2, miniGameScrollX + cs/2, miniGameScrollY + cs/2); canvas.drawBitmap(it, null, tempRectF, null); greenZoneRect.set(tempRectF) }; canvas.restore()
            sharedPaint.color = Color.YELLOW; sharedPaint.textSize = 42f; sharedPaint.textAlign = Paint.Align.CENTER; sharedPaint.isFakeBoldText = true; sharedPaint.setShadowLayer(10f, 0f, 0f, Color.BLACK); 
            val patternName = when (miniGameFlightType % 5) {
                0, 2 -> context.getString(R.string.pattern_o)
                1 -> context.getString(R.string.pattern_8)
                3 -> context.getString(R.string.pattern_z)
                else -> context.getString(R.string.pattern_w)
            }
            val droneSpeedVal = 5.0 * Math.pow(1.02, (wave - 1).toDouble())
            canvas.drawText(context.getString(R.string.drone_speed_pattern, droneSpeedVal, patternName), width/2f, height * 0.12f, sharedPaint);
            if (miniGameAmmo <= 0 && miniGameShellsInFlight <= 0 && !miniGameSuccess) { 
                sharedPaint.color = Color.RED; sharedPaint.textSize = 80f; sharedPaint.setShadowLayer(25f, 0f, 0f, Color.BLACK); 
                canvas.drawText(context.getString(R.string.mission_failed), cX, cY, sharedPaint); 
                sharedPaint.textSize = 40f; canvas.drawText(context.getString(R.string.tap_to_return), cX, cY + 100f, sharedPaint) 
            }; sharedPaint.setShadowLayer(0f, 0f, 0f, 0)
        }
        if (isChoosingCards) {
            sharedPaint.color = Color.WHITE; sharedPaint.textSize = 60f; sharedPaint.textAlign = Paint.Align.CENTER; sharedPaint.isFakeBoldText = true;
            canvas.drawText(context.getString(R.string.mission_complete_pick, maxCardsToPick), width/2f, height * 0.12f, sharedPaint);
            canvas.drawText(context.getString(R.string.remaining_picks, maxCardsToPick - cardsPickedCount), width/2f, height * 0.29f, Paint().apply { color = Color.WHITE; textSize = 35f; textAlign = Paint.Align.CENTER; isAntiAlias = true })
            for (i in 0 until cardSelectionPool.size) { 
                val r = cardBounds[i]; val card = cardSelectionPool[i]; if (isAnimatingCard && selectedCard == card) continue; 
                val isF = flippedCards[i]; sharedPaint.color = Color.BLACK; sharedPaint.alpha = 120; canvas.drawRoundRect(r.left + 8f, r.top + 10f, r.right + 8f, r.bottom + 10f, 30f, 30f, sharedPaint); 
                sharedPaint.color = if (isF) Color.rgb(35, 45, 65) else Color.rgb(65, 90, 160); sharedPaint.alpha = 255; canvas.drawRoundRect(r, 25f, 25f, sharedPaint); 
                sharedPaint.color = if (isF) Color.WHITE else Color.rgb(0, 255, 255); sharedPaint.style = Paint.Style.STROKE; sharedPaint.strokeWidth = 6f; if (!isF) sharedPaint.setShadowLayer(15f, 0f, 0f, Color.CYAN); 
                canvas.drawRoundRect(r, 25f, 25f, sharedPaint); sharedPaint.setShadowLayer(0f, 0f, 0f, 0); sharedPaint.style = Paint.Style.FILL; sharedPaint.color = Color.WHITE; sharedPaint.alpha = 40; 
                tempRectF.set(r.left, r.top, r.right, r.top + r.height() * 0.12f); canvas.drawRoundRect(tempRectF, 25f, 25f, sharedPaint); sharedPaint.alpha = 255; 
                drawUpgradeIcon(canvas, card.type, r.centerX(), r.centerY() - 15f, r.height() * 0.55f); 
                val sum = when(card.type) { 
                    UpgradeType.SPD_UP -> context.getString(R.string.upg_spd_sum); 
                    UpgradeType.COUNT_UP -> context.getString(R.string.upg_count_sum, 1 + countLevel / 5); 
                    UpgradeType.PIERCE_UP -> context.getString(R.string.upg_pierce_sum, 1 + pierceLevel_stat / 5); 
                    UpgradeType.ENHANCE_SPLASH -> context.getString(R.string.upg_splash_sum, ((splashMultiplier - 1.0f) * 100).toInt() + 20); 
                    UpgradeType.ADD_STUN_BULLET -> context.getString(R.string.upg_stun_sum); 
                    UpgradeType.ADD_LASER -> context.getString(R.string.upg_laser_sum); 
                    UpgradeType.ADD_OBSTACLE -> context.getString(R.string.upg_obstacle_sum); 
                    UpgradeType.ADD_MINI_TURRET -> context.getString(R.string.upg_turret_sum); 
                    else -> "" 
                }; 
                sharedPaint.color = Color.WHITE; sharedPaint.textSize = r.height() * 0.09f; sharedPaint.textAlign = Paint.Align.CENTER; sharedPaint.isFakeBoldText = true; canvas.drawText(sum, r.centerX(), r.centerY() + r.height() * 0.38f, sharedPaint) 
            }
            if (isAnimatingCard && selectedCard != null) drawAnimatedCard(canvas, selectedCard!!)
        }
    }

    private fun drawAnimatedCard(canvas: Canvas, card: UpgradeCard) {
        val cX = width / 2f; val cY = height / 2f
        val zS = if (cardFlipProgress >= 1.0f) 1.0f + cardZoomProgress * 0.4f else 1.0f
        val dW = width * 0.65f * zS
        val dH = dW * 1.4f
        
        // 카드 뒤에 어두운 배경 추가 (뒤의 카드들을 가리기 위함)
        sharedPaint.color = Color.BLACK
        sharedPaint.alpha = (cardZoomProgress * 150).toInt().coerceIn(0, 150)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), sharedPaint)
        
        sharedPaint.alpha = 255
        sharedPaint.setShadowLayer(0f, 0f, 0f, 0)
        
        canvas.save()
        canvas.translate(cX, cY)
        
        if (cardZoomProgress > 0) {
            repeat(10) {
                val px = (Math.random() * dW - dW/2).toFloat()
                val py = (Math.random() * dH - dH/2).toFloat()
                sharedPaint.color = if (Math.random() > 0.5) Color.WHITE else Color.CYAN
                sharedPaint.alpha = (255 * (1f - cardZoomProgress)).toInt()
                canvas.drawCircle(px, py, 10f * (1f - cardZoomProgress), sharedPaint)
            }
            sharedPaint.alpha = 255
        }
        
        canvas.scale(if (cardFlipProgress < 0.5f) 1.0f - (cardFlipProgress * 2.0f) else (cardFlipProgress - 0.5f) * 2.0f, 1.0f)
        tempRectF.set(-dW/2, -dH/2, dW/2, dH/2)
        
        if (cardFlipProgress < 0.5f) {
            sharedPaint.color = Color.rgb(30, 40, 60)
            sharedPaint.alpha = 255
            canvas.drawRoundRect(tempRectF, 30f, 30f, sharedPaint)
            sharedPaint.color = Color.WHITE; sharedPaint.style = Paint.Style.STROKE; sharedPaint.strokeWidth = 8f
            canvas.drawRoundRect(tempRectF, 30f, 30f, sharedPaint)
            sharedPaint.style = Paint.Style.FILL
        } else {
            sharedPaint.color = Color.rgb(40, 50, 90)
            sharedPaint.alpha = 255
            canvas.drawRoundRect(tempRectF, 30f, 30f, sharedPaint)
            
            sharedPaint.color = Color.rgb(255, 215, 0); sharedPaint.style = Paint.Style.STROKE; sharedPaint.strokeWidth = (10f + sin(animationTimer * 0.2) * 2).toFloat()
            sharedPaint.setShadowLayer(25f, 0f, 0f, Color.YELLOW)
            canvas.drawRoundRect(tempRectF, 30f, 30f, sharedPaint)
            sharedPaint.setShadowLayer(0f, 0f, 0f, 0)
            sharedPaint.style = Paint.Style.FILL
            
            drawUpgradeIcon(canvas, card.type, 0f, -dH * 0.25f, dH * 0.38f)
            
            sharedPaint.color = Color.WHITE
            sharedPaint.textSize = dH * 0.07f
            sharedPaint.textAlign = Paint.Align.CENTER
            sharedPaint.isFakeBoldText = true
            canvas.drawText(card.title, 0f, 0f, sharedPaint)
            
            sharedPaint.textSize = dH * 0.035f
            sharedPaint.isFakeBoldText = false
            sharedPaint.color = Color.LTGRAY
            val descriptionLines = wrapText(card.description, dW * 0.85f, sharedPaint)
            var currentY = dH * 0.10f
            for (line in descriptionLines) {
                canvas.drawText(line, 0f, currentY, sharedPaint)
                currentY += sharedPaint.textSize * 1.4f
            }
            
            sharedPaint.textSize = dH * 0.06f
            sharedPaint.isFakeBoldText = true
            sharedPaint.color = Color.YELLOW
            sharedPaint.setShadowLayer(20f, 0f, 0f, Color.WHITE)
            canvas.drawText("UPGRADED!", 0f, dH * 0.35f, sharedPaint)
            sharedPaint.setShadowLayer(0f, 0f, 0f, 0)
            
            if (animationTimer > ANIM_DURATION * 2) {
                sharedPaint.textSize = dH * 0.045f
                sharedPaint.color = Color.WHITE
                sharedPaint.alpha = (150 + sin(System.currentTimeMillis() * 0.01) * 105).toInt()
                canvas.drawText("- TAP TO CONTINUE -", 0f, dH * 0.45f, sharedPaint)
            }
        }
        canvas.restore()
    }

    private fun wrapText(text: String, maxWidth: Float, paint: Paint): List<String> {
        val lines = mutableListOf<String>()
        var lineStart = 0
        while (lineStart < text.length) {
            val lineEnd = paint.breakText(text, lineStart, text.length, true, maxWidth, null)
            if (lineEnd <= 0) break
            lines.add(text.substring(lineStart, lineStart + lineEnd))
            lineStart += lineEnd
        }
        return lines
    }

    private fun drawUpgradeIcon(canvas: Canvas, type: UpgradeType, x: Float, y: Float, size: Float) {
        iconP.style = Paint.Style.FILL; when (type) {
            UpgradeType.COUNT_UP -> { sharedPaint.color = Color.RED; val sW = size * 0.35f; val sH = size * 0.55f; fun dSS(sx: Float, sy: Float, sc: Float) { val w = sW * sc; val h = sH * sc; tempRectF.set(sx - w/2, sy - h/2, sx + w/2, sy + h/2); sharedPaint.color = Color.RED; canvas.drawOval(tempRectF, sharedPaint); sharedPaint.color = Color.BLACK; sharedPaint.style = Paint.Style.STROKE; sharedPaint.strokeWidth = size * 0.08f; canvas.drawOval(tempRectF, sharedPaint); sharedPaint.style = Paint.Style.FILL; sharedPaint.color = Color.WHITE; canvas.drawOval(RectF(sx - w/4, sy - h * 0.3f, sx + w/8, sy - h * 0.1f), sharedPaint) }; dSS(x - size * 0.15f, y + size * 0.1f, 0.8f); dSS(x + size * 0.15f, y + size * 0.1f, 0.8f); dSS(x, y - size * 0.1f, 1.0f) }
            UpgradeType.SPD_UP -> { iconP.color = Color.CYAN; tempPath.reset(); tempPath.moveTo(x, y-size*0.4f); tempPath.lineTo(x-size*0.2f, y); tempPath.lineTo(x+size*0.05f, y); tempPath.lineTo(x-size*0.05f, y+size*0.4f); tempPath.lineTo(x+size*0.2f, y); tempPath.lineTo(x-size*0.05f, y); tempPath.close(); canvas.drawPath(tempPath, iconP) }
            UpgradeType.PIERCE_UP -> { iconP.color = Color.WHITE; iconP.style = Paint.Style.STROKE; iconP.strokeWidth = size*0.05f; canvas.drawLine(x-size*0.4f, y, x+size*0.4f, y, iconP); iconP.style = Paint.Style.FILL; canvas.drawCircle(x-size*0.2f, y, size*0.1f, iconP); canvas.drawCircle(x+size*0.2f, y, size*0.1f, iconP) }
            UpgradeType.ADD_STUN_BULLET -> { iconP.color = Color.CYAN; canvas.drawRect(x-size*0.2f, y-size*0.2f, x+size*0.2f, y+size*0.2f, iconP) }
            UpgradeType.ATK_UP -> { iconP.color = Color.RED; canvas.drawCircle(x, y, size*0.25f, iconP); iconP.style = Paint.Style.STROKE; iconP.strokeWidth = size*0.05f; canvas.drawCircle(x, y, size*0.35f, iconP) }
            UpgradeType.ENHANCE_SPLASH -> { iconP.color = Color.rgb(255, 69, 0); tempPath.reset(); tempPath.moveTo(x, y - size * 0.4f); tempPath.lineTo(x - size * 0.2f, y + size * 0.2f); tempPath.lineTo(x, y + size * 0.4f); tempPath.lineTo(x + size * 0.2f, y + size * 0.2f); tempPath.close(); canvas.drawPath(tempPath, iconP); iconP.color = Color.YELLOW; canvas.drawCircle(x, y, size * 0.15f, iconP) }
            UpgradeType.ADD_MINI_TURRET -> { miniTurretTopBitmap?.let { canvas.drawBitmap(it, null, RectF(x - size/2, y - size/2, x + size/2, y + size/2), null) } ?: run { iconP.color = Color.GREEN; canvas.drawRect(x-size*0.25f, y-size*0.2f, x+size*0.25f, y+size*0.25f, iconP) } }
            UpgradeType.ADD_LASER -> { laserTurretBitmap?.let { canvas.drawBitmap(it, null, RectF(x - size/2, y - size/2, x + size/2, y + size/2), null) } ?: run { iconP.color = Color.RED; iconP.strokeWidth = size*0.1f; canvas.drawLine(x-size*0.3f, y, x+size*0.3f, y, iconP) } }
            UpgradeType.ADD_OBSTACLE -> { val b = RectF(x - size*0.4f, y - size*0.4f, x + size*0.4f, y + size*0.4f); sharedPaint.color = Color.argb(100, 0, 255, 255); sharedPaint.style = Paint.Style.FILL; canvas.drawRoundRect(b, 10f, 10f, sharedPaint); sharedPaint.color = Color.CYAN; sharedPaint.style = Paint.Style.STROKE; sharedPaint.strokeWidth = 3f; canvas.drawRoundRect(b, 10f, 10f, sharedPaint); sharedPaint.strokeWidth = 1f; canvas.drawLine(b.left, y, b.right, y, sharedPaint); canvas.drawLine(x, b.top, x, b.bottom, sharedPaint) }
        }
    }

    private fun drawLaser(canvas: Canvas) {
        if (turrets.isEmpty()) return; val r = Math.toRadians(laserAngle.toDouble()); val t = turrets[0]; val lO = t.size / 3.5f; val sX = t.x; val sY = t.y - lO; var eX = sX + (cos(r) * 3000).toFloat(); var eY = sY + (sin(r) * 3000).toFloat(); if (eY < 280f && sin(r) < 0) { val tm = (280f - sY) / sin(r).toFloat(); eX = sX + tm * cos(r).toFloat(); eY = 280f }; canvas.drawLine(sX, sY, eX, eY, laserGuideP); if (laserActiveFrames > 0) { laserMainP.alpha = (laserActiveFrames.toFloat() / 15f * 255).toInt(); canvas.drawLine(sX, sY, eX, eY, laserMainP); laserCoreP.alpha = laserMainP.alpha; canvas.drawLine(sX, sY, eX, eY, laserCoreP) }
    }

    private fun drawChargeGauge(canvas: Canvas) {
        val bW = 40f; val bH = height * 0.4f; val x = 30f; val y = height / 2f - bH / 2f; canvas.drawRect(x, y, x + bW, y + bH, gaugeBgP); canvas.drawRect(x, y, x + bW, y + bH, gaugeBorderP); val fH = bH * (chargeLevel / maxCharge); gaugeFillP.color = if (chargeLevel >= maxCharge) Color.CYAN else Color.GREEN; canvas.drawRect(x, y + bH - fH, x + bW, y + bH, gaugeFillP); canvas.save(); canvas.rotate(-90f, x + bW / 2f, y + bH / 2f); canvas.drawText("ULTIMATE ${chargeLevel.toInt()}%", x + bW / 2f, y + bH / 2f + 10f, textP.apply { textSize = 30f; textAlign = Paint.Align.CENTER }); canvas.restore()
    }

    private fun drawTurretLightning(canvas: Canvas) {
        if (turrets.isEmpty()) return; repeat(4) { val sX = turrets[0].x + (Math.random() * 200 - 100).toFloat(); val sY = turrets[0].y + (Math.random() * 200 - 100).toFloat(); canvas.drawLine(sX, sY, sX + (Math.random() * 60 - 30).toFloat(), sY + (Math.random() * 60 - 30).toFloat(), lightningP); canvas.drawCircle(sX, sY, 5f, lightningP.apply { style = Paint.Style.FILL }) }
    }

    private fun drawSwipeHint(canvas: Canvas) {
        val bW = 40f
        val bH = height * 0.4f
        val gX = 30f
        val gY = height / 2f - bH / 2f
        
        val arrowX = gX + bW + 50f
        val alpha = hintAlpha
        
        sharedPaint.color = Color.CYAN
        sharedPaint.alpha = alpha
        sharedPaint.strokeWidth = 6f
        sharedPaint.style = Paint.Style.STROKE
        
        // 1. 긴 세로 가이드라인 (게이지 전체 높이에 맞춰 조정)
        val startY = gY + bH - 30f
        val endY = gY + 30f
        canvas.drawLine(arrowX, startY, arrowX, endY, sharedPaint)
        
        // 2. 아래에서 위로 움직이는 화살표 머리
        val animProgress = (System.currentTimeMillis() % 1200) / 1200f
        val currentY = startY - (startY - endY) * animProgress
        
        tempPath.reset()
        tempPath.moveTo(arrowX - 25f, currentY + 35f)
        tempPath.lineTo(arrowX, currentY)
        tempPath.lineTo(arrowX + 25f, currentY + 35f)
        canvas.drawPath(tempPath, sharedPaint)
        
        // 시작점 원 표시 (터치 시작 위치 강조)
        sharedPaint.style = Paint.Style.FILL
        canvas.drawCircle(arrowX, startY, 12f, sharedPaint)
        
        // 3. 텍스트 표시
        sharedPaint.textSize = 28f
        sharedPaint.isFakeBoldText = true
        sharedPaint.textAlign = Paint.Align.LEFT
        
        canvas.save()
        canvas.rotate(-90f, arrowX + 35f, gY + bH / 2f)
        canvas.drawText(context.getString(R.string.swipe_up), arrowX + 35f, gY + bH / 2f + 10f, sharedPaint)
        canvas.restore()
        
        sharedPaint.alpha = 255
    }

    override fun performClick(): Boolean = super.performClick()
}

data class UpgradeCard(val title: String, val description: String, val type: UpgradeType)
enum class UpgradeType { ATK_UP, SPD_UP, COUNT_UP, PIERCE_UP, ENHANCE_SPLASH, ADD_MINI_TURRET, ADD_STUN_BULLET, ADD_LASER, ADD_OBSTACLE }
