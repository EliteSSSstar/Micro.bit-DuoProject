package com.example.microbitproject

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View

class Game(
    context: Context,
    private val bluetoothManager: BluetoothManager,
    private val firebaseManager: FirebaseManager
) : View(context) {

    // Game State
    private var lives = 3
    private var gameOver = false
    private var startTime = System.currentTimeMillis()

    // Ball
    private var ballX = 170f
    private var ballY = 170f
    private val ballRadius = 60f

    // Tilt input
    private var tiltX = 0f
    private var tiltY = 0f

    // Maze walls
    private val walls = mutableListOf<RectF>()

    // Goal
    private val goal = RectF(900f, 1700f, 1000f, 1800f)

    private val paint = Paint().apply {
        isAntiAlias = true
        textSize = 60f
    }

    init {
        createMaze()
        bluetoothManager.sendLives(lives)
    }

    private fun createMaze() {
        walls.clear()

        walls.add(RectF(80f, 80f, 1020f, 100f))
        walls.add(RectF(80f, 1800f, 1020f, 1820f))
        walls.add(RectF(80f, 80f, 100f, 1820f))
        walls.add(RectF(1000f, 80f, 1020f, 1820f))

        walls.add(RectF(100f, 400f, 800f, 420f))
        walls.add(RectF(300f, 800f, 1000f, 820f))
        walls.add(RectF(100f, 1200f, 800f, 1220f))
        walls.add(RectF(300f, 1600f, 1000f, 1620f))
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.BLACK)

        if (gameOver) {
            drawGameOverScreen(canvas)
            return
        }

        // Move ball
        ballX += tiltX * 2.0f
        ballY += tiltY * 2.0f

        // Wall collision
        for (wall in walls) {
            if (circleHitsWall(ballX, ballY, ballRadius, wall)) {
                handleCollision()
                break
            }
        }

        // Goal reached
        if (goal.contains(ballX, ballY)) {
            val elapsedTime = System.currentTimeMillis() - startTime
            firebaseManager.updateBestTime(elapsedTime)
            resetBallPosition() // Or move to the next level
            startTime = System.currentTimeMillis() // Reset timer for the next run
        }

        // --- Draw Game Elements ---
        paint.color = Color.GRAY
        for (wall in walls) {
            canvas.drawRect(wall, paint)
        }

        paint.color = Color.GREEN
        canvas.drawRect(goal, paint)

        paint.color = Color.WHITE
        canvas.drawCircle(ballX, ballY, ballRadius, paint)

        drawUI(canvas)

        invalidate()
    }

    private fun drawUI(canvas: Canvas) {
        paint.color = Color.WHITE
        canvas.drawText("Lives: $lives", 50f, 70f, paint)
    }

    private fun drawGameOverScreen(canvas: Canvas) {
        paint.color = Color.WHITE
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("Game Over", canvas.width / 2f, canvas.height / 2f, paint)
        canvas.drawText("Tap to Restart", canvas.width / 2f, (canvas.height / 2f) + 80, paint)
        paint.textAlign = Paint.Align.LEFT // Reset alignment
    }

    private fun handleCollision() {
        lives--
        firebaseManager.incrementResets()
        bluetoothManager.sendLives(lives)
        if (lives <= 0) {
            gameOver = true
        } else {
            resetBallPosition()
        }
    }

    private fun resetBallPosition() {
        ballX = 170f
        ballY = 170f
        tiltX = 0f
        tiltY = 0f
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (gameOver && event.action == MotionEvent.ACTION_DOWN) {
            lives = 3
            gameOver = false
            startTime = System.currentTimeMillis()
            bluetoothManager.sendLives(lives)
            resetBallPosition()
        }
        return true
    }

    private fun circleHitsWall(cx: Float, cy: Float, r: Float, wall: RectF): Boolean {
        val closestX = cx.coerceIn(wall.left, wall.right)
        val closestY = cy.coerceIn(wall.top, wall.bottom)
        val dx = cx - closestX
        val dy = cy - closestY
        return dx * dx + dy * dy <= r * r
    }

    fun updateTilt(x: Float, y: Float) {
        tiltX = x
        tiltY = y
    }
}
