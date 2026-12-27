package com.nowman.k9defense

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import com.airbnb.lottie.LottieComposition
import com.airbnb.lottie.LottieDrawable
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

abstract class GameObject(var x: Float, var y: Float) {
    abstract fun update(dt: Float)
    abstract fun draw(canvas: Canvas)
    abstract fun getBounds(): RectF
}

class Turret(
    x: Float, 
    y: Float, 
    private val bottomBitmap: Bitmap?,
    var topBitmap: Bitmap?,
    var size: Float = 467f,
    var shootInterval: Long = 400L,
    var bulletDamage: Float = 1f,
    var topRatio: Float = 1.1875f,
    var isMachineGun: Boolean = false,
    private val secondaryBottomBitmap: Bitmap? = null
) : GameObject(x, y) {
    private val paint = Paint().apply { color = Color.GREEN; isAntiAlias = true }
    private val tempRectF = RectF()
    private var lastShotTime = 0L
    var bulletCount = 1
    var hasSplash = false
    var pierceLevel = 0
    var hasStun = false
    var stunLevel = 1
    private var lastStunShotTime = 0L
    var hasLaser = false
    var laserBitmap: Bitmap? = null
    var laserAngleOverride: Float? = null
    
    // 파괴 및 수리 관련
    var isBroken: Boolean = false
    var repairTimer: Int = 0
    var originalTopBitmap: Bitmap? = topBitmap
    
    // 이동 및 애니메이션 관련
    var targetX: Float = x
    var isMoving: Boolean = false
    private var baseRotation: Float = 0f
    private var targetBaseRotation: Float = 0f
    private val moveSpeed: Float = 150f 
    private var moveAnimTimer = 0f

    private var cannonAngle = -Math.PI / 2

    fun updateTurret(dt: Float, bullets: MutableList<Bullet>, particles: MutableList<Particle>, bulletBitmap: Bitmap?, target: GameObject?, onFire: (() -> Unit)? = null) {
        if (isBroken) return
        val currentTime = System.currentTimeMillis()
        if (target != null) cannonAngle = atan2((target.y - (y - size/8)).toDouble(), (target.x - x).toDouble())
        if (target != null) {
            if (currentTime - lastShotTime > shootInterval) {
                onFire?.invoke(); val spreadAngle = 0.2; val barrelLength = size / 2.2f; val muzzleX = x + cos(cannonAngle).toFloat() * barrelLength; val muzzleY = (y - size/8) + sin(cannonAngle).toFloat() * barrelLength
                for (i in 0 until bulletCount) { val offsetAngle = (i - (bulletCount - 1) / 2.0) * spreadAngle; val finalAngle = cannonAngle + offsetAngle; val bullet = Bullet.obtain(muzzleX, muzzleY, bulletBitmap, finalAngle); bullet.isSplash = hasSplash; bullet.damage = bulletDamage; bullet.pierceCount = pierceLevel; bullet.isMachineGunBullet = isMachineGun; bullets.add(bullet) }
                if (isMachineGun) { val p = Particle.obtain(x, y - size/8); p.isShell = true; val shellAngle = cannonAngle + Math.PI/2 + (Math.random() * 0.4 - 0.2); val speed = (Math.random() * 8 + 5).toFloat(); p.vx = (cos(shellAngle) * speed).toFloat(); p.vy = (sin(shellAngle) * speed).toFloat() - 5f; p.lifeSpan = 40f; p.maxLife = 40f; p.color = Color.rgb(218, 165, 32); p.sizeScale = 1.0f; particles.add(p) }
                else { repeat(15) { val p = Particle.obtain(muzzleX, muzzleY); val spread = 0.8; val pAngle = cannonAngle + (Math.random() * spread - spread / 2); val speed = (Math.random() * 20 + 10).toFloat(); p.vx = (cos(pAngle) * speed).toFloat(); p.vy = (sin(pAngle) * speed).toFloat(); p.lifeSpan = (Math.random() * 12 + 8).toFloat(); p.maxLife = p.lifeSpan; p.color = when { Math.random() > 0.6 -> Color.WHITE; Math.random() > 0.3 -> Color.rgb(255, 255, 100); else -> Color.rgb(255, 150, 50) }; p.sizeScale = (Math.random() * 1.5 + 1.0).toFloat(); particles.add(p) } }
                lastShotTime = currentTime
            }
            if (hasStun && !isMachineGun && currentTime - lastStunShotTime > 2000L) { val barrelLength = size / 2.2f; val muzzleX = x + cos(cannonAngle).toFloat() * barrelLength; val muzzleY = (y - size/8) + sin(cannonAngle).toFloat() * barrelLength; val stunBullet = Bullet.obtain(muzzleX, muzzleY, null, cannonAngle); stunBullet.isStunBullet = true; stunBullet.stunLevel = stunLevel; stunBullet.color = Color.CYAN; stunBullet.bulletSize = 40f; bullets.add(stunBullet); lastStunShotTime = currentTime }
        }
    }
    override fun update(dt: Float) {
        // 1. 좌우 이동 로직
        val dx = targetX - x
        isMoving = Math.abs(dx) > 1f
        
        if (isMoving) {
            // 이동 중 애니메이션 타이머 업데이트
            moveAnimTimer += dt * 10f
            
            // 이동 중일 때는 이동 방향으로 90도 회전
            targetBaseRotation = if (dx > 0) 90f else -90f
            val moveDist = moveSpeed * dt
            if (Math.abs(dx) <= moveDist) {
                x = targetX
            } else {
                x += if (dx > 0) moveDist else -moveDist
            }
        } else {
            // 목적지 도달 시 다시 정면(0도)을 바라봄
            targetBaseRotation = 0f
            x = targetX
            moveAnimTimer = 0f
        }

        // 2. 부드러운 회전 보간 (지터 방지)
        val rotationSpeed = 360f * dt 
        var diff = (targetBaseRotation - baseRotation) % 360f
        
        // 최단 경로 회전
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        
        if (Math.abs(diff) > rotationSpeed) {
            baseRotation += if (diff > 0) rotationSpeed else -rotationSpeed
        } else {
            baseRotation = targetBaseRotation
        }
        
        // 정규화
        baseRotation %= 360f
        if (baseRotation > 180f) baseRotation -= 360f
        if (baseRotation < -180f) baseRotation += 360f
    }

    override fun draw(canvas: Canvas) {
        val b = getBounds()
        
        // 1. 하판(Base) 그리기 - 이동 방향(baseRotation)으로 회전
        canvas.save()
        canvas.rotate(baseRotation, x, y)
        
        // 움직이는 애니메이션 효과를 위해 비트맵 교차 출력
        val currentBottom = if (secondaryBottomBitmap != null && (moveAnimTimer.toInt() % 2 != 0)) {
            secondaryBottomBitmap
        } else {
            bottomBitmap
        }
        
        if (currentBottom != null) {
            canvas.drawBitmap(currentBottom, null, b, null)
        } else {
            canvas.drawRect(b, paint)
        }
        canvas.restore()

        // 2. 상판(Cannon/Top) 그리기
        canvas.save()
        canvas.rotate(Math.toDegrees(cannonAngle).toFloat() + 90f, x, y - size/8)
        val topOffset = -size * 0.16f; val topSize = size * topRatio
        if (topBitmap != null) { val it = topBitmap!!; val bW = it.width.toFloat(); val bH = it.height.toFloat(); val ratio = bW / bH; val drawW = if (bW > bH) topSize else topSize * ratio; val drawH = if (bW > bH) topSize / ratio else topSize; tempRectF.set(x - drawW / 2, (y - size/8) - drawH / 2 + topOffset, x + drawW / 2, (y - size/8) + drawH / 2 + topOffset); canvas.drawBitmap(it, null, tempRectF, null) }
        else canvas.drawRect(x - topSize/20, (y - size/8) - topSize/2.5f + topOffset, x + topSize/20, (y - size/8) + topOffset, paint)
        canvas.restore()
        if (hasLaser && laserBitmap != null && laserAngleOverride != null) { canvas.save(); val laserYOffset = size / 3.5f; canvas.rotate(laserAngleOverride!! + 90f, x, y - laserYOffset); val laserSize = size * 0.5f; val lW = laserBitmap!!.width.toFloat(); val lH = laserBitmap!!.height.toFloat(); val ratio = lW / lH; val drawW = if (lW > lH) laserSize else laserSize * ratio; val drawH = if (lW > lH) laserSize / ratio else laserSize; tempRectF.set(x - drawW / 2, (y - laserYOffset) - drawH / 2, x + drawW / 2, (y - laserYOffset) + drawH / 2); canvas.drawBitmap(laserBitmap!!, null, tempRectF, null); canvas.restore() }
        
        // 3. 수리 게이지 (고장 시에만 표시)
        if (isBroken && repairTimer > 0) {
            val barW = size * 0.5f
            val barH = 12f
            val left = x - barW / 2
            val top = y + size / 2 + 10f
            val progress = repairTimer.toFloat() / (40 * 60)
            
            // 배경
            paint.color = Color.DKGRAY
            canvas.drawRect(left, top, left + barW, top + barH, paint)
            // 게이지
            paint.color = Color.GREEN
            canvas.drawRect(left, top, left + barW * progress, top + barH, paint)
            // 테두리
            paint.style = Paint.Style.STROKE
            paint.color = Color.WHITE
            paint.strokeWidth = 2f
            canvas.drawRect(left, top, left + barW, top + barH, paint)
            paint.style = Paint.Style.FILL
        }
    }
    override fun getBounds(): RectF { tempRectF.set(x - size/2, y - size/2, x + size/2, y + size/2); return tempRectF }
}

class Bullet private constructor() : GameObject(0f, 0f) {
    var bulletSize = 80f; var isSplash = false; var damage = 1f; var color = Color.YELLOW; var isStunBullet = false; var isMachineGunBullet = false; var isEnemyBullet = false; var stunLevel = 1; var pierceCount = 0; var angle = 0.0; var bitmap: Bitmap? = null; val hitMonsterIds = mutableSetOf<Int>(); var isHoming = false; var homingTarget: GameObject? = null
    companion object {
        private val pool = mutableListOf<Bullet>(); private val paint = Paint().apply { style = Paint.Style.FILL; isAntiAlias = true }; private val tempRectF = RectF(); private val path = Path()
        fun obtain(x: Float, y: Float, bitmap: Bitmap?, angle: Double): Bullet { synchronized(pool) { val b = if (pool.isNotEmpty()) pool.removeAt(0) else Bullet(); b.x = x; b.y = y; b.bitmap = bitmap; b.angle = angle; b.bulletSize = 50f; b.isSplash = false; b.damage = 1f; b.color = Color.YELLOW; b.isStunBullet = false; b.isMachineGunBullet = false; b.isEnemyBullet = false; b.stunLevel = 1; b.pierceCount = 0; b.hitMonsterIds.clear(); b.isHoming = false; b.homingTarget = null; return b } }
        fun recycle(b: Bullet) { synchronized(pool) { if (pool.size < 1000) pool.add(b) } }
    }
    override fun update(dt: Float) {
        val frameScale = dt * 60f
        if (isHoming && homingTarget != null) {
            val dx = homingTarget!!.x - x
            val dy = homingTarget!!.y - y
            val targetAngle = atan2(dy.toDouble(), dx.toDouble())
            var diff = (targetAngle - angle) % (2 * Math.PI)
            
            if (diff > Math.PI) diff -= 2 * Math.PI
            if (diff < -Math.PI) diff += 2 * Math.PI
            
            val rotationSpeed = 3.0 * dt
            if (Math.abs(diff) < rotationSpeed) angle = targetAngle else angle += if (diff > 0) rotationSpeed else -rotationSpeed
            
            angle %= (2 * Math.PI)
        }
        val baseSpeed = if (isStunBullet) 10f else if (isEnemyBullet) 5f else 25f; val speed = baseSpeed * 1.3f * frameScale; x += (cos(angle) * speed).toFloat(); y += (sin(angle) * speed).toFloat()
    }
    override fun draw(canvas: Canvas) {
        if (isMachineGunBullet) { paint.color = Color.rgb(255, 255, 150); paint.strokeWidth = 8f; val length = 40f; canvas.drawLine(x, y, (x + cos(angle) * length).toFloat(), (y + sin(angle) * length).toFloat(), paint) }
        else if (isStunBullet) { paint.color = color; canvas.drawCircle(x, y, bulletSize / 2, paint) }
        else if (isEnemyBullet) { canvas.save(); canvas.translate(x, y); canvas.rotate(Math.toDegrees(angle).toFloat() + 90f); paint.color = Color.rgb(255, 120, 0); canvas.drawRect(-15f, 0f, 15f, 60f, paint); paint.color = Color.YELLOW; canvas.drawRect(-8f, 0f, 8f, 40f, paint); paint.color = Color.RED; tempRectF.set(-25f, -50f, 25f, 20f); canvas.drawOval(tempRectF, paint); paint.color = Color.WHITE; tempRectF.set(-12f, -40f, 6f, -15f); canvas.drawOval(tempRectF, paint); paint.color = Color.BLACK; paint.style = Paint.Style.STROKE; paint.strokeWidth = 6f; tempRectF.set(-25f, -50f, 25f, 20f); canvas.drawOval(tempRectF, paint); paint.style = Paint.Style.FILL; canvas.restore() }
        else { canvas.save(); canvas.translate(x, y); canvas.rotate(Math.toDegrees(angle).toFloat() + 90f); paint.color = Color.rgb(255, 100, 0); path.reset(); path.moveTo(-18f, 0f); path.lineTo(0f, 85f); path.lineTo(18f, 0f); path.close(); canvas.drawPath(path, paint); paint.color = Color.YELLOW; canvas.drawRect(-7f, 0f, 7f, 42f, paint); paint.color = Color.RED; tempRectF.set(-25f, -40f, 25f, 25f); canvas.drawOval(tempRectF, paint); paint.color = Color.BLACK; paint.style = Paint.Style.STROKE; paint.strokeWidth = 7f; canvas.drawOval(tempRectF, paint); paint.style = Paint.Style.FILL; canvas.restore() }
    }
    override fun getBounds(): RectF { tempRectF.set(x - bulletSize/2, y - bulletSize/2, x + bulletSize/2, y + bulletSize/2); return tempRectF }
    fun collidesWith(monster: Monster) = !hitMonsterIds.contains(monster.id) && RectF.intersects(getBounds(), monster.getBounds())
}

class Monster private constructor(x: Float, y: Float, private var spriteSheet: Bitmap?) : GameObject(x, y) {
    val id = System.identityHashCode(this); var hp = 3f; var maxHp = 3f; var isRecycled = false; var flameHitTimer = 0; val size = 195f; var targetTurret: Turret? = null; var stunTimer = 0; private var hitFlashTimer = 0; var growth = 0f; var lottieComposition: LottieComposition? = null; private val lottieDrawable = LottieDrawable(); private var lottieStartTime = 0L; var isTanker = false; private var shieldAlpha = 150; private var shieldDirection = 1; var moveSpeed = 1.6f; var isMissileDrone = false; private var lastInterceptTime = 0L; private val interceptCooldown = 1500L; private var lastBombTime = 0L; private val bombCooldown = 3500L;    var droneDirection = 1f; var missilesToDrop = 1; var isSuicideDrone = false; var isBoss = false; var bossState = 0; var bossDirection = 1f; var bossAttackTimer = 0; var isLevel20Boss = false; var isLevel30Boss = false; var laserChargeTimer = 0f; var isFiringLaser = false; var laserFireTimer = 0f; var laserTargetX = 0f; var isChargingDash = false; var chargeDashTimer = 0f; var isDashing = false; var dashTargetX = 0f; var dashTargetY = 0f; var isCurvedPath = false; var curveSeed = (Math.random() * Math.PI * 2).toFloat(); private var currentFrame = 0; private var frameCounter = 0; private val frameDelay = 5; private val totalFrames = 9
    companion object {
        private val pool = mutableListOf<Monster>(); private val paint = Paint().apply { isAntiAlias = true }; val hpBarPaint = Paint().apply { color = Color.RED; style = Paint.Style.FILL }; val hpBarBgPaint = Paint().apply { color = Color.DKGRAY; style = Paint.Style.FILL }; private val stunFilter = PorterDuffColorFilter(Color.CYAN, PorterDuff.Mode.SRC_ATOP); private val hitFilter = PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_ATOP); private val flameFilter = PorterDuffColorFilter(Color.RED, PorterDuff.Mode.SRC_ATOP); private val shieldPaint = Paint().apply { color = Color.argb(150, 0, 191, 255); style = Paint.Style.STROKE; strokeWidth = 10f }; private val laserChargePaint = Paint().apply { color = Color.GREEN; style = Paint.Style.STROKE; strokeWidth = 5f; isAntiAlias = true; setShadowLayer(15f, 0f, 0f, Color.GREEN) }; private val laserAttackPaint = Paint().apply { color = Color.rgb(0, 255, 100); style = Paint.Style.FILL; isAntiAlias = true; setShadowLayer(40f, 0f, 0f, Color.GREEN) }; private val dashChargePaint = Paint().apply { color = Color.RED; style = Paint.Style.STROKE; strokeWidth = 12f; isAntiAlias = true; setShadowLayer(30f, 0f, 0f, Color.RED) }; private val tempRectF = RectF(); private val localRect = Rect()
        fun obtain(x: Float, y: Float, spriteSheet: Bitmap?, hp: Int, isTanker: Boolean, lottieComp: LottieComposition? = null): Monster { synchronized(pool) { val m = if (pool.isNotEmpty()) pool.removeAt(0) else Monster(x, y, spriteSheet); m.x = x; m.y = y; m.hp = hp.toFloat(); m.maxHp = hp.toFloat(); m.isTanker = isTanker; m.spriteSheet = spriteSheet; m.stunTimer = 0; m.hitFlashTimer = 0; m.flameHitTimer = 0; m.targetTurret = null; m.currentFrame = 0; m.frameCounter = 0; m.growth = 0f; m.moveSpeed = 1.6f; m.isMissileDrone = false; m.isSuicideDrone = false; m.isBoss = false; m.bossState = 0; m.bossDirection = 1f; m.bossAttackTimer = 0; m.isLevel20Boss = false; m.isLevel30Boss = false; m.laserChargeTimer = 0f; m.isFiringLaser = false; m.laserFireTimer = 0f; m.laserTargetX = 0f; m.isChargingDash = false; m.chargeDashTimer = 0f; m.isDashing = false; m.dashTargetX = 0f; m.dashTargetY = 0f; m.isCurvedPath = false; m.curveSeed = (Math.random() * Math.PI * 2).toFloat(); m.lastInterceptTime = 0L; m.lastBombTime = 0L; m.missilesToDrop = 1; m.droneDirection = if (x < 0) 1f else -1f; m.isRecycled = false; m.lottieComposition = lottieComp; if (lottieComp != null) { m.lottieDrawable.composition = lottieComp; m.lottieDrawable.repeatCount = LottieDrawable.INFINITE; m.lottieStartTime = System.currentTimeMillis() }; return m } }
        fun recycle(m: Monster) { synchronized(pool) { if (!m.isRecycled && pool.size < 100) { m.isRecycled = true; pool.add(m) } } }
    }
    fun updateDrone1Attack(bullets: MutableList<Bullet>, particles: MutableList<Particle>, currentWave: Int, screenWidth: Int, onMissileFire: (() -> Unit)? = null) {
        if (!isMissileDrone) return; val currentTime = System.currentTimeMillis(); val hasReachedCenter = if (droneDirection > 0) x >= screenWidth / 2f else x <= screenWidth / 2f
        if (hasReachedCenter && currentTime - lastBombTime > bombCooldown) { synchronized(bullets) { repeat(missilesToDrop) { i -> val offset = if (missilesToDrop > 1) (i * 50f - 25f) else 0f; val tx = targetTurret?.x ?: x; val ty = targetTurret?.y ?: 2000f; val dx = tx - (x + offset); val dy = ty - y; val angle = atan2(dy.toDouble(), dx.toDouble()); val bomb = Bullet.obtain(x + offset, y, null, angle); bomb.color = Color.RED; bomb.bulletSize = 85f; bomb.damage = 1f; bomb.isEnemyBullet = true; bullets.add(bomb) } }; onMissileFire?.invoke(); lastBombTime = currentTime; missilesToDrop = if (currentWave > 10 && Math.random() > 0.5) 2 else 1 }
    }
    fun updateBossAttack(bullets: MutableList<Bullet>, particles: MutableList<Particle>, target: GameObject?, onLaserFire: (() -> Unit)? = null, onSearchStart: (() -> Unit)? = null, onMissileFire: (() -> Unit)? = null) {
        if (!isBoss || hp <= 0) return; val hpRatio = hp / maxHp
        if (hpRatio < 0.8f) { val smokeChance = when { hpRatio < 0.2f -> 0.5f; hpRatio < 0.4f -> 0.3f; hpRatio < 0.6f -> 0.15f; else -> 0.05f }; if (Math.random() < smokeChance) { val p = Particle.obtain(x + (Math.random() * 100 - 50).toFloat(), y + (Math.random() * 100 - 50).toFloat()); p.color = if (hpRatio < 0.3f && Math.random() < 0.3) Color.RED else Color.DKGRAY; p.vx = (Math.random() * 4 - 2).toFloat(); p.vy = -(Math.random() * 3 + 1).toFloat(); p.lifeSpan = (30 + Math.random() * 40).toFloat(); p.maxLife = p.lifeSpan; p.sizeScale = (1.5f + Math.random() * 2.0f).toFloat(); synchronized(particles) { particles.add(p) } } }
        if (bossState == 0) return;
        if (isLevel30Boss) {
            bossAttackTimer++
            if (isDashing) {
                // 돌격 중에는 별도의 총알 발사 없음
            } else if (isChargingDash) {
                // 충전 중
            } else {
                if (bossAttackTimer % 150 == 0) { // 2.5초마다 유도탄 발사
                    val leftX = x - 100f; val rightX = x + 100f
                    val angleL = atan2(((target?.y ?: 2000f) - y).toDouble(), ((target?.x ?: (1080/2f)) - leftX).toDouble())
                    val angleR = atan2(((target?.y ?: 2000f) - y).toDouble(), ((target?.x ?: (1080/2f)) - rightX).toDouble())
                    
                    val bL = Bullet.obtain(leftX, y, null, angleL)
                    bL.isEnemyBullet = true; bL.isHoming = true; bL.homingTarget = target; bL.color = Color.CYAN; bL.bulletSize = 40f; bullets.add(bL)
                    
                    val bR = Bullet.obtain(rightX, y, null, angleR)
                    bR.isEnemyBullet = true; bR.isHoming = true; bR.homingTarget = target; bR.color = Color.CYAN; bR.bulletSize = 40f; bullets.add(bR)
                    
                    onMissileFire?.invoke()
                }
                
                if (bossAttackTimer >= 400) { // 약 6.6초마다 돌격 패턴 시작
                    bossAttackTimer = 0
                    isChargingDash = true
                    chargeDashTimer = 4.0f
                    dashTargetX = target?.x ?: x
                    dashTargetY = target?.y ?: 2000f
                    onSearchStart?.invoke()
                }
            }
        } else if (isLevel20Boss) {
            if (isFiringLaser) {
                laserFireTimer -= (1f/60f)
                if (laserFireTimer <= 0) { isFiringLaser = false; bossAttackTimer = 0 }
            } else if (laserChargeTimer > 0) {
                laserChargeTimer -= (1f/60f)
                if (laserChargeTimer <= 0) {
                    isFiringLaser = true
                    laserFireTimer = 1.0f
                    onLaserFire?.invoke()
                }
            } else {
                bossAttackTimer++; if (bossAttackTimer >= 180) {
                    laserChargeTimer = 3.0f; laserTargetX = target?.x ?: (1080/2f)
                    onSearchStart?.invoke()
                }
            }
        } else {
            bossAttackTimer++; if (bossAttackTimer >= 100) { bossAttackTimer = 0; val angle = atan2(((target?.y ?: 2000f) - y).toDouble(), ((target?.x ?: (1080/2f)) - x).toDouble()); val b = Bullet.obtain(x, y, null, angle); b.isEnemyBullet = true; b.isHoming = false; b.homingTarget = null; b.color = Color.RED; b.bulletSize = 60f; b.damage = 1f; bullets.add(b) }
        }
    }
    fun triggerHit() { hitFlashTimer = 3 }; fun triggerFlameHit() { flameHitTimer = 15 }
    override fun update(dt: Float) {
        val frameScale = dt * 60f; if (hitFlashTimer > 0) hitFlashTimer = (hitFlashTimer - 1 * frameScale).toInt().coerceAtLeast(0); if (flameHitTimer > 0) flameHitTimer = (flameHitTimer - 1 * frameScale).toInt().coerceAtLeast(0)
        if (isTanker) { shieldAlpha += (5 * shieldDirection * frameScale).toInt(); if (shieldAlpha >= 200 || shieldAlpha <= 100) shieldDirection *= -1 }
        if (stunTimer > 0) { stunTimer = (stunTimer - 1 * frameScale).toInt().coerceAtLeast(0); return }; if (growth < 1.0f) { growth += 0.012f * frameScale; if (growth > 1.0f) growth = 1.0f; return }
        
        if (isLevel30Boss) {
            if (isDashing) {
                val dx = dashTargetX - x; val dy = dashTargetY - y; val dist = sqrt((dx * dx + dy * dy).toDouble()).toFloat()
                if (dist > 20f) { x += (dx / dist) * 25f * frameScale; y += (dy / dist) * 25f * frameScale }
                else { isDashing = false; bossState = 0; y = -200f } // 대시 종료 후 위에서 다시 내려옴
                return
            } else if (isChargingDash) {
                chargeDashTimer -= (1f/60f) * frameScale
                if (chargeDashTimer <= 0) { isChargingDash = false; isDashing = true }
                return
            }
        }

        val moveDist = moveSpeed * frameScale; if (isBoss) { if (bossState == 0) { y += moveDist; if (y >= 750f) bossState = 1 } else { x += moveDist * bossDirection; if (x < 150f) bossDirection = 1f; if (x > 930f) bossDirection = -1f } }
        else if (isMissileDrone) { x += (droneDirection * moveDist); if (x < -150f) droneDirection = 1f; if (x > 1200f) droneDirection = -1f }
        else {
            val target = targetTurret;
            if (target != null) {
                val dx = target.x - x; val dy = target.y - y; val dist = sqrt((dx * dx + dy * dy).toDouble()).toFloat()
                if (dist > 1f) {
                    val vx = (dx / dist) * moveDist
                    val vy = (dy / dist) * moveDist
                    x += vx
                    y += vy
                } else y += moveDist
            } else y += moveDist
            
            if (isCurvedPath) {
                // 곡선 형태 이동 (사인파 추가)
                x += sin(y * 0.01 + curveSeed).toFloat() * 2.0f * frameScale
            }
        }
        if (++frameCounter >= frameDelay) { val loopSize = if (isTanker) 7 else totalFrames; currentFrame = (currentFrame + 1) % loopSize; frameCounter = 0 }
    }
    fun updateWithObstacles(dt: Float, obstacles: List<Obstacle>, onObstacleTouch: (() -> Unit)? = null) {
        val frameScale = dt * 60f; if (hitFlashTimer > 0) hitFlashTimer = (hitFlashTimer - 1 * frameScale).toInt().coerceAtLeast(0); if (stunTimer > 0) { stunTimer = (stunTimer - 1 * frameScale).toInt().coerceAtLeast(0); return }; if (growth < 0.8f) { growth += 0.012f * frameScale; return }; if (growth < 1.0f) { growth += 0.012f * frameScale; if (growth > 1.0f) growth = 1.0f }
        
        if (isLevel30Boss) {
            if (isDashing) {
                val dx = dashTargetX - x; val dy = dashTargetY - y; val dist = sqrt((dx * dx + dy * dy).toDouble()).toFloat()
                if (dist > 20f) { x += (dx / dist) * 25f * frameScale; y += (dy / dist) * 25f * frameScale }
                else { isDashing = false; bossState = 0; y = -200f }
                return
            } else if (isChargingDash) {
                chargeDashTimer -= (1f/60f) * frameScale
                if (chargeDashTimer <= 0) { isChargingDash = false; isDashing = true }
                return
            }
        }

        var currentSpeedMultiplier = 1.0f; for (obs in obstacles) { val dx = obs.x - x; val dy = obs.y - y; val distSq = dx * dx + dy * dy; if (distSq < 62500f) { currentSpeedMultiplier = 0.9f; hp = (hp - (maxHp * 0.05f / 150f) * frameScale).coerceAtLeast(0f); if (Math.random() < 0.1) { triggerHit(); onObstacleTouch?.invoke() } } }
        val moveDist = moveSpeed * currentSpeedMultiplier * frameScale; if (isBoss) { if (bossState == 0) { y += moveDist; if (y >= 750f) bossState = 1 } else { x += moveDist * bossDirection; if (x < 150f) bossDirection = 1f; if (x > 930f) bossDirection = -1f } }
        else if (isMissileDrone) { x += (moveDist * droneDirection); if (x < -150f) droneDirection = 1f; if (x > 1200f) droneDirection = -1f }
        else {
            val target = targetTurret;
            if (target != null) {
                val dx = target.x - x; val dy = target.y - y; val dist = sqrt((dx * dx + dy * dy).toDouble()).toFloat()
                if (dist > 1f) {
                    val vx = (dx / dist) * moveDist
                    val vy = (dy / dist) * moveDist
                    x += vx
                    y += vy
                } else y += moveDist
            } else y += moveDist
            
            if (isCurvedPath) {
                x += sin(y * 0.01 + curveSeed).toFloat() * 2.0f * frameScale
            }
        }
        if (++frameCounter >= frameDelay) { val loopSize = if (isTanker) 7 else totalFrames; currentFrame = (currentFrame + 1) % loopSize; frameCounter = 0 }
    }
    override fun draw(canvas: Canvas) {
        val baseScale = when {
            isLevel30Boss -> 2.88f
            isLevel20Boss -> 3.6f
            isBoss -> 4.5f
            isTanker -> 1.43f
            else -> 1.0f
        }
        val currentScale = (0.5f + (growth * 0.5f)) * baseScale; val halfSize = size / 2f; canvas.save(); canvas.translate(x, y); canvas.scale(currentScale, currentScale); localRect.set(-halfSize.toInt(), -halfSize.toInt(), halfSize.toInt(), halfSize.toInt()); tempRectF.set(-halfSize, -halfSize, halfSize, halfSize)
        val composition = lottieComposition; val sheet = spriteSheet
        if (composition != null) { val duration = composition.duration; if (duration > 0) lottieDrawable.progress = ((System.currentTimeMillis() - lottieStartTime) % duration.toLong()) / duration.toFloat(); lottieDrawable.bounds = localRect; lottieDrawable.colorFilter = when { hitFlashTimer > 0 -> hitFilter; flameHitTimer > 0 && (flameHitTimer / 3) % 2 == 0 -> flameFilter; stunTimer > 0 -> stunFilter; else -> null }; lottieDrawable.draw(canvas) }
        else if (sheet != null) { val actualFrame = if (isTanker) (2 + (currentFrame % 7)) else (currentFrame % totalFrames); val fW = sheet.width / 3; val fH = sheet.height / 3; val src = Rect((actualFrame % 3) * fW, (actualFrame / 3) * fH, (actualFrame % 3 + 1) * fW, (actualFrame / 3 + 1) * fH); paint.colorFilter = when { hitFlashTimer > 0 -> hitFilter; flameHitTimer > 0 && (flameHitTimer / 3) % 2 == 0 -> flameFilter; stunTimer > 0 -> stunFilter; else -> null }; paint.alpha = if (stunTimer > 0) 200 else 255; canvas.drawBitmap(sheet, src, tempRectF, paint) }
        else { paint.color = if (hitFlashTimer > 0) Color.WHITE else if (stunTimer > 0) Color.CYAN else Color.RED; canvas.drawRect(tempRectF, paint) }
        if (isTanker && hp > 0) { shieldPaint.alpha = 150; canvas.drawCircle(0f, 0f, size / 1.5f, shieldPaint) }; canvas.restore()
        if (isLevel20Boss && isBoss) {
            if (laserChargeTimer > 0) {
                laserChargePaint.alpha = ((3.0f - laserChargeTimer) / 3.0f * 255).toInt().coerceIn(0, 255)
                canvas.drawLine(x, y, laserTargetX, 2500f, laserChargePaint)
                canvas.drawCircle(x, y, 40f * (3.0f - laserChargeTimer), laserChargePaint)
            } else if (isFiringLaser) {
                laserAttackPaint.alpha = (laserFireTimer * 255).toInt().coerceIn(0, 255)
                canvas.save(); val angle = atan2(2500f - y, laserTargetX - x); canvas.rotate(Math.toDegrees(angle.toDouble()).toFloat() - 90f, x, y)
                canvas.drawRect(x - 70f, y, x + 70f, y + 3000f, laserAttackPaint); canvas.restore()
            }
        }
        if (isLevel30Boss && isBoss) {
            if (isChargingDash) {
                val warningAlpha = (sin(System.currentTimeMillis() * 0.015) * 127 + 128).toInt()
                dashChargePaint.alpha = warningAlpha
                // 돌격 경로 빨간색 가이드라인
                canvas.drawLine(x, y, dashTargetX, dashTargetY, dashChargePaint)
                // 충전 에너지를 시각화하는 빨간색 원
                canvas.drawCircle(x, y, 220f * (1.0f - chargeDashTimer / 4.0f), dashChargePaint)
                
                // 경고 텍스트
                paint.color = Color.RED
                paint.alpha = warningAlpha
                paint.textSize = 60f
                paint.textAlign = Paint.Align.CENTER
                paint.isFakeBoldText = true
                canvas.drawText("DASH WARNING!", x, y - 100f, paint)
                paint.alpha = 255
            }
        }
        if (!isBoss && growth > 0.8f) { val bW = size * 0.8f * currentScale; val bL = x - bW / 2; val bT = (y - (size / 2) * currentScale) - 30f; canvas.drawRect(bL, bT, bL + bW, bT + 15f, hpBarBgPaint); canvas.drawRect(bL, bT, bL + bW * (hp / maxHp.coerceAtLeast(1f)), bT + 15f, hpBarPaint) }
    }
    override fun getBounds(): RectF {
        val baseScale = when {
            isLevel30Boss -> 2.88f
            isLevel20Boss -> 3.6f
            isBoss -> 4.5f
            isTanker -> 1.43f
            else -> 1.0f
        }
        val currentScale = (0.5f + (growth * 0.5f)) * baseScale; val halfSize = (size / 2f) * currentScale; tempRectF.set(x - halfSize, y - halfSize, x + halfSize, y + halfSize); return tempRectF
    }
}

class Particle private constructor() : GameObject(0f, 0f) {
    var vx = 0f; var vy = 0f; var lifeSpan = 25f; var maxLife = 25f; var color = Color.rgb(255, 165, 0); var sizeScale = 1.0f; var isShell = false; var isHeavyShell = false; var isSpark = false; var isMuzzleFlash = false; var rotation = 0f; var isRecycled = false; var startX = 0f; var startY = 0f; var targetX = 0f; var targetY = 0f
    companion object {
        private val pool = mutableListOf<Particle>(); private val paint = Paint().apply { style = Paint.Style.FILL; isAntiAlias = true }; private val tempRectF = RectF(); private val path = Path()
        fun obtain(x: Float, y: Float): Particle { synchronized(pool) { val p = if (pool.isNotEmpty()) pool.removeAt(0) else Particle(); p.x = x; p.y = y; p.vx = (Math.random() * 12 - 6).toFloat(); p.vy = (Math.random() * 12 - 6).toFloat(); p.lifeSpan = 25f; p.maxLife = 25f; p.color = Color.rgb(255, 165, 0); p.sizeScale = 1.0f; p.isShell = false; p.isHeavyShell = false; p.isSpark = false; p.isMuzzleFlash = false; p.rotation = (Math.random() * 360).toFloat(); p.isRecycled = false; return p } }
        fun recycle(p: Particle) { synchronized(pool) { if (!p.isRecycled && pool.size < 500) { p.isRecycled = true; pool.add(p) } } }
    }
    override fun update(dt: Float) { 
        val frameScale = dt * 60f; if (isHeavyShell) { val ratio = 1f - (lifeSpan / maxLife); x = startX + (targetX - startX) * ratio; y = startY + (targetY - startY) * ratio + (-250f * sin(Math.PI * ratio).toFloat()) }
        else if (isMuzzleFlash) { vx *= 0.8f; vy *= 0.8f; x += vx * frameScale; y += vy * frameScale }
        else { x += vx * frameScale; y += vy * frameScale; if (isShell) { vy += 0.5f * frameScale; rotation += 15f * frameScale }; if (isSpark) { vx *= 0.94f; vy *= 0.94f } }
        lifeSpan -= 1f * frameScale
    }
    override fun draw(canvas: Canvas) {
        val ratio = lifeSpan / maxLife; paint.alpha = (ratio * 255).toInt().coerceIn(0, 255); paint.color = color
        if (isHeavyShell) { val ratioFlight = 1f - ratio; val zScale = 1.0f - ratioFlight * 0.7f; canvas.save(); canvas.translate(x, y); canvas.scale(zScale * sizeScale, zScale * sizeScale); canvas.rotate(Math.toDegrees(atan2((targetY - startY).toDouble(), (targetX - startX).toDouble())).toFloat() + 90f); paint.color = Color.rgb(255, 100, 0); path.reset(); path.moveTo(-20f, 0f); path.lineTo(0f, 100f); path.lineTo(20f, 0f); path.close(); canvas.drawPath(path, paint); paint.color = Color.YELLOW; canvas.drawRect(-8f, 0f, 8f, 50f, paint); paint.color = Color.RED; tempRectF.set(-28f, -45f, 28f, 30f); canvas.drawOval(tempRectF, paint); paint.color = Color.BLACK; paint.style = Paint.Style.STROKE; paint.strokeWidth = 8f; canvas.drawOval(tempRectF, paint); paint.style = Paint.Style.FILL; canvas.restore() }
        else if (isMuzzleFlash) { path.reset(); val points = 8; val outerRadius = 120f * sizeScale * (0.4f + ratio * 0.6f); val innerRadius = 40f * sizeScale * ratio; for (i in 0 until points * 2) { val r = if (i % 2 == 0) outerRadius else innerRadius; val a = Math.toRadians(i * 360.0 / (points * 2)).toFloat(); if (i == 0) path.moveTo(x + cos(a) * r, y + sin(a) * r) else path.lineTo(x + cos(a) * r, y + sin(a) * r) }; path.close(); paint.style = Paint.Style.FILL; paint.color = Color.rgb(255, 120, 0); canvas.drawPath(path, paint); paint.color = Color.rgb(255, 255, 150); canvas.save(); canvas.scale(0.6f, 0.6f, x, y); canvas.drawPath(path, paint); canvas.restore() }
        else if (isSpark) { paint.strokeWidth = 4f * sizeScale * ratio; val len = 30f * sizeScale * ratio; canvas.save(); canvas.translate(x, y); canvas.rotate(Math.toDegrees(atan2(vy.toDouble(), vx.toDouble())).toFloat()); canvas.drawLine(-len, 0f, len, 0f, paint); paint.alpha = (paint.alpha * 0.6f).toInt(); canvas.drawLine(0f, -len/2f, 0f, len/2f, paint); canvas.restore() }
        else if (isShell) { canvas.save(); canvas.translate(x, y); canvas.rotate(rotation); canvas.drawRect(-6f * sizeScale, -3f * sizeScale, 6f * sizeScale, 3f * sizeScale, paint); canvas.restore() }
        else if (color == Color.GRAY || color == Color.DKGRAY || color == Color.rgb(100, 100, 100) || color == Color.rgb(60, 60, 60)) { paint.alpha = (ratio * 120).toInt().coerceIn(0, 255); canvas.drawCircle(x, y, 35f * sizeScale * (0.8f + (1.0f - ratio) * 1.5f), paint) }
        else { canvas.drawCircle(x, y, 15f * sizeScale * (0.8f + ratio * 1.2f), paint) }
    }
    override fun getBounds() = RectF(x-5f, y-5f, x+5f, y+5f)
}

class Obstacle(x: Float, y: Float) : GameObject(x, y) {
    val size = 150f; private val gridPaint = Paint().apply { color = Color.CYAN; style = Paint.Style.STROKE; strokeWidth = 3f; isAntiAlias = true }; private val glowPaint = Paint().apply { color = Color.argb(100, 0, 255, 255); style = Paint.Style.FILL; isAntiAlias = true }; private val tempRectF = RectF()
    override fun update(dt: Float) {}
    override fun draw(canvas: Canvas) { val b = getBounds(); val pulse = (sin(System.currentTimeMillis() / 200.0) * 30 + 70).toInt(); glowPaint.alpha = pulse; canvas.drawRoundRect(b, 20f, 20f, glowPaint); gridPaint.color = Color.CYAN; gridPaint.strokeWidth = 5f; canvas.drawRoundRect(b, 20f, 20f, gridPaint); gridPaint.strokeWidth = 2f; gridPaint.alpha = pulse + 50; val step = size / 4; for (i in 1 until 4) { canvas.drawLine(b.left, b.top + i * step, b.right, b.top + i * step, gridPaint); canvas.drawLine(b.left + i * step, b.top, b.left + i * step, b.bottom, gridPaint) }; gridPaint.strokeWidth = 4f; canvas.drawCircle(x, y, 15f, gridPaint) }
    override fun getBounds(): RectF { tempRectF.set(x - size/2, y - size/2, x + size/2, y + size/2); return tempRectF }
}
