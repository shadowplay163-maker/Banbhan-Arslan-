
package com.example.helloworld

import android.Manifest
import android.app.AlertDialog
import android.content.ContentUris
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.Gravity
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.VideoView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private data class MediaItem(
        val uri: Uri,
        val name: String,
        val isVideo: Boolean,
        val date: Long
    )

    private val mediaItems = mutableListOf<MediaItem>()
    private var currentPage = "Home"
    private var currentIndex = 0
    private var videoView: VideoView? = null
    private var viewerControls: LinearLayout? = null
    private var viewerTitle: TextView? = null
    private var playButton: TextView? = null

    private val handler = Handler(Looper.getMainLooper())

    private val hideControls = Runnable {
        viewerControls?.visibility = View.GONE
    }

    private val backgroundColor = Color.rgb(12, 15, 25)
    private val cardColor = Color.rgb(25, 30, 45)
    private val accentColor = Color.rgb(95, 130, 255)
    private val whiteColor = Color.WHITE
    private val grayColor = Color.rgb(170, 180, 200)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK

        if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE),
                100
            )
        } else {
            loadMedia()
            showPage("Home")
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == 100) {
            if (grantResults.isNotEmpty() &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED
            ) {
                loadMedia()
                showPage("Home")
            } else {
                showPermissionMessage()
            }
        }
    }

    private fun showPermissionMessage() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(24), dp(24), dp(24))
            setBackgroundColor(backgroundColor)
        }

        root.addView(makeText(
            "Banbhan Gallery",
            27,
            whiteColor,
            true
        ))

        root.addView(makeText(
            "Storage permission is needed to display your photos and videos.",
            15,
            grayColor,
            false
        ))

        root.addView(makeButton("Try Again") {
            requestPermissions(
                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE),
                100
            )
        })

        setContentView(root)
    }

    private fun loadMedia() {
        mediaItems.clear()

        loadImages()
        loadVideos()

        mediaItems.sortByDescending { it.date }
    }

    private fun loadImages() {
        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI

        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_ADDED
        )

        try {
            contentResolver.query(
                collection,
                projection,
                null,
                null,
                "${MediaStore.Images.Media.DATE_ADDED} DESC"
            )?.use { cursor ->

                val idColumn = cursor.getColumnIndexOrThrow(
                    MediaStore.Images.Media._ID
                )
                val nameColumn = cursor.getColumnIndexOrThrow(
                    MediaStore.Images.Media.DISPLAY_NAME
                )
                val dateColumn = cursor.getColumnIndexOrThrow(
                    MediaStore.Images.Media.DATE_ADDED
                )

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)
                    val name = cursor.getString(nameColumn) ?: "Photo"
                    val date = cursor.getLong(dateColumn)

                    val uri = ContentUris.withAppendedId(
                        collection,
                        id
                    )

                    mediaItems.add(
                        MediaItem(uri, name, false, date)
                    )
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun loadVideos() {
        val collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI

        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DATE_ADDED
        )

        try {
            contentResolver.query(
                collection,
                projection,
                null,
                null,
                "${MediaStore.Video.Media.DATE_ADDED} DESC"
            )?.use { cursor ->

                val idColumn = cursor.getColumnIndexOrThrow(
                    MediaStore.Video.Media._ID
                )
                val nameColumn = cursor.getColumnIndexOrThrow(
                    MediaStore.Video.Media.DISPLAY_NAME
                )
                val dateColumn = cursor.getColumnIndexOrThrow(
                    MediaStore.Video.Media.DATE_ADDED
                )

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)
                    val name = cursor.getString(nameColumn) ?: "Video"
                    val date = cursor.getLong(dateColumn)

                    val uri = ContentUris.withAppendedId(
                        collection,
                        id
                    )

                    mediaItems.add(
                        MediaItem(uri, name, true, date)
                    )
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun showPage(page: String) {
        currentPage = page

        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_VISIBLE

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(backgroundColor)
        }

        val content = FrameLayout(this)
        content.layoutParams = LinearLayout.LayoutParams(
            -1, 0, 1f
        )

        when (page) {
            "Home" -> content.addView(buildHome())
            "Gallery" -> content.addView(buildGallery())
            "Studio" -> content.addView(
                buildPlaceholder(
                    "Creative Studio",
                    "Your creative space"
                )
            )
            "Player" -> content.addView(
                buildPlaceholder(
                    "Media Player",
                    "Choose a video from your gallery"
                )
            )
            "Safe" -> content.addView(
                buildPlaceholder(
                    "Safe Folder",
                    "Your private space"
                )
            )
        }

        root.addView(content)
        root.addView(buildNavigation())

        setContentView(root)
    }

    private fun buildHome(): View {
        val scroll = ScrollView(this)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(25), dp(20), dp(20))
        }

        layout.addView(makeText(
            "BANBHAN",
            13,
            accentColor,
            true
        ))

        layout.addView(makeText(
            "Gallery",
            32,
            whiteColor,
            true
        ))

        layout.addView(makeText(
            "Your memories, beautifully organized.",
            14,
            grayColor,
            false
        ))

        layout.addView(makeSpace(25))

        layout.addView(makeCard(
            "Photos & Videos",
            "${mediaItems.size} items in your gallery",
            "▦"
        ) {
            showPage("Gallery")
        })

        layout.addView(makeSpace(14))

        layout.addView(makeCard(
            "Creative Studio",
            "Explore your creative space",
            "✦"
        ) {
            showPage("Studio")
        })

        layout.addView(makeSpace(14))

        layout.addView(makeCard(
            "Media Player",
            "Watch your videos",
            "▶"
        ) {
            val index = mediaItems.indexOfFirst { it.isVideo }
            if (index >= 0) {
                openViewer(index)
            } else {
                showPage("Gallery")
            }
        })

        layout.addView(makeSpace(14))

        layout.addView(makeCard(
            "Safe Folder",
            "Private space",
            "◇"
        ) {
            showPage("Safe")
        })

        scroll.addView(layout)
        return scroll
    }

    private fun buildGallery(): View {
        val scroll = ScrollView(this)

        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(20), dp(16), dp(20))
        }

        outer.addView(makeText(
            "Your Gallery",
            27,
            whiteColor,
            true
        ))

        outer.addView(makeText(
            "${mediaItems.size} photos and videos",
            14,
            grayColor,
            false
        ))

        outer.addView(makeSpace(18))

        if (mediaItems.isEmpty()) {
            outer.addView(makeText(
                "No photos or videos found.",
                16,
                grayColor,
                false
            ))
        } else {
            val grid = GridLayout(this).apply {
                columnCount = 3
                useDefaultMargins = false
            }

            mediaItems.forEachIndexed { index, item ->
                val frame = FrameLayout(this).apply {
                    setBackgroundColor(cardColor)
                }

                val image = ImageView(this).apply {
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    setImageURI(item.uri)
                    layoutParams = FrameLayout.LayoutParams(
                        -1, -1
                    )
                }

                frame.addView(image)

                if (item.isVideo) {
                    val videoLabel = TextView(this).apply {
                        text = "▶"
                        textSize = 17f
                        setTextColor(whiteColor)
                        gravity = Gravity.CENTER
                        setBackgroundColor(0x66000000)
                        layoutParams = FrameLayout.LayoutParams(
                            dp(34), dp(34), Gravity.CENTER
                        )
                    }
                    frame.addView(videoLabel)
                }

                frame.setOnClickListener {
                    openViewer(index)
                }

                val params = GridLayout.LayoutParams().apply {
                    width = 0
                    height = dp(125)
                    columnSpec = GridLayout.spec(
                        GridLayout.UNDEFINED, 1f
                    )
                    setMargins(dp(3), dp(3), dp(3), dp(3))
                }

                grid.addView(frame, params)
            }

            outer.addView(grid)
        }

        scroll.addView(outer)
        return scroll
    }

    private fun buildPlaceholder(
        heading: String,
        description: String
    ): View {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(24), dp(24), dp(24))
        }

        layout.addView(makeText(
            heading,
            27,
            whiteColor,
            true
        ))

        layout.addView(makeSpace(12))

        layout.addView(makeText(
            description,
            15,
            grayColor,
            false
        ))

        return layout
    }

    private fun buildNavigation(): View {
        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(5), dp(9), dp(5), dp(9))
            setBackgroundColor(Color.rgb(19, 23, 36))
        }

        val tabs = listOf(
            "Home" to "⌂",
            "Gallery" to "▦",
            "Studio" to "✦",
            "Player" to "▶",
            "Safe" to "◇"
        )

        tabs.forEach { (name, symbol) ->
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(4), dp(5), dp(4), dp(5))
                layoutParams = LinearLayout.LayoutParams(
                    0, dp(55), 1f
                )
            }

            val color = if (currentPage == name) {
                accentColor
            } else {
                grayColor
            }

            item.addView(makeText(
                symbol,
                21,
                color,
                true
            ))

            item.addView(makeText(
                name,
                10,
                color,
                currentPage == name
            ))

            item.setOnClickListener {
                showPage(name)
            }

            nav.addView(item)
        }

        return nav
    }

    private fun openViewer(index: Int) {
        if (index !in mediaItems.indices) return

        currentIndex = index
        showViewer()
    }

    private fun showViewer() {
        if (currentIndex !in mediaItems.indices) return

        handler.removeCallbacks(hideControls)
        videoView?.stopPlayback()
        videoView = null

        val item = mediaItems[currentIndex]

        window.decorView.systemUiVisibility =
            (View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION)

        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
        }

        val mediaView: View

        if (item.isVideo) {
            val player = VideoView(this).apply {
                setBackgroundColor(Color.BLACK)
                setVideoURI(item.uri)
                setOnPreparedListener { mediaPlayer ->
                    mediaPlayer.isLooping = false
                    start()
                    updatePlayButton()
                    scheduleHideControls()
                }
                setOnCompletionListener {
                    updatePlayButton()
                    showControls()
                }
            }

            videoView = player
            mediaView = player

            root.addView(
                player,
                FrameLayout.LayoutParams(-1, -1)
            )
        } else {
            val image = ImageView(this).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                setBackgroundColor(Color.BLACK)
                setImageURI(item.uri)
            }

            mediaView = image

            root.addView(
                image,
                FrameLayout.LayoutParams(-1, -1)
            )
        }

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0x99000000.toInt())
        }

        viewerControls = controls

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }

        val close = makeText("‹", 32, whiteColor, true)
        close.setPadding(dp(8), 0, dp(18), 0)
        close.setOnClickListener {
            exitViewer()
        }

        top.addView(close)

        viewerTitle = makeText(
            item.name,
            14,
            whiteColor,
            true
        )

        top.addView(
            viewerTitle,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        controls.addView(top)

        if (item.isVideo) {
            val bottom = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                setPadding(dp(10), dp(12), dp(10), dp(12))
            }

            playButton = makeText(
                "Ⅱ",
                24,
                whiteColor,
                true
            )

            playButton?.setPadding(
                dp(22), dp(8), dp(22), dp(8)
            )

            playButton?.setOnClickListener {
                togglePlayback()
            }

            bottom.addView(playButton)

            controls.addView(bottom)
        }

        val controlParams = FrameLayout.LayoutParams(
            -1,
            -2,
            Gravity.TOP
        )

        root.addView(controls, controlParams)

        if (item.isVideo) {
            val bottomControls = controls.getChildAt(1)
            val params = bottomControls.layoutParams as FrameLayout.LayoutParams
            params.gravity = Gravity.BOTTOM
            bottomControls.layoutParams = params
        }

        val detector = GestureDetector(
            this,
            object : GestureDetector.SimpleOnGestureListener() {

                override fun onDown(e: MotionEvent): Boolean {
                    return true
                }

                override fun onSingleTapConfirmed(
                    e: MotionEvent
                ): Boolean {
                    toggleControls()
                    return true
                }

                override fun onDoubleTap(
                    e: MotionEvent
                ): Boolean {
                    if (item.isVideo) {
                        val half = mediaView.width / 2f
                        if (e.x < half) {
                            seekVideo(-5000)
                        } else {
                            seekVideo(5000)
                        }
                    } else {
                        toggleControls()
                    }
                    return true
                }

                override fun onFling(
                    e1: MotionEvent?,
                    e2: MotionEvent,
                    velocityX: Float,
                    velocityY: Float
                ): Boolean {
                    if (e1 != null &&
                        kotlin.math.abs(velocityX) > 450 &&
                        kotlin.math.abs(velocityX) >
                        kotlin.math.abs(velocityY)
                    ) {
                        if (velocityX < 0) {
                            moveMedia(1)
                        } else {
                            moveMedia(-1)
                        }
                        return true
                    }
                    return false
                }
            }
        )

        mediaView.setOnTouchListener { _, event ->
            detector.onTouchEvent(event)
            true
        }

        setContentView(root)
        showControls()
    }

    private fun moveMedia(direction: Int) {
        val next = currentIndex + direction

        if (next in mediaItems.indices) {
            currentIndex = next
            showViewer()
        }
    }

    private fun toggleControls() {
        val controls = viewerControls ?: return

        if (controls.visibility == View.VISIBLE) {
            handler.removeCallbacks(hideControls)
            controls.visibility = View.GONE
        } else {
            showControls()
        }
    }

    private fun showControls() {
        viewerControls?.visibility = View.VISIBLE
        updatePlayButton()
        scheduleHideControls()
    }

    private fun scheduleHideControls() {
        handler.removeCallbacks(hideControls)

        if (videoView?.isPlaying == true) {
            handler.postDelayed(hideControls, 3500)
        }
    }

    private fun togglePlayback() {
        val player = videoView ?: return

        if (player.isPlaying) {
            player.pause()
        } else {
            player.start()
        }

        updatePlayButton()
        scheduleHideControls()
    }

    private fun updatePlayButton() {
        val player = videoView ?: return
        playButton?.text = if (player.isPlaying) "Ⅱ" else "▶"
    }

    private fun seekVideo(amount: Int) {
        val player = videoView ?: return

        val newPosition = (
            player.currentPosition + amount
        ).coerceAtLeast(0)

        val duration = player.duration

        if (duration > 0) {
            player.seekTo(newPosition.coerceAtMost(duration))
        } else {
            player.seekTo(newPosition)
        }

        showControls()
    }

    private fun exitViewer() {
        handler.removeCallbacks(hideControls)
        videoView?.stopPlayback()
        videoView = null
        viewerControls = null
        playButton = null
        viewerTitle = null

        showPage(currentPage)
    }

    private fun makeText(
        value: String,
        size: Int,
        color: Int,
        bold: Boolean
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size.toFloat()
            setTextColor(color)
            if (bold) {
                setTypeface(null, android.graphics.Typeface.BOLD)
            }
            gravity = Gravity.CENTER_VERTICAL
        }
    }

    private fun makeButton(
        value: String,
        action: () -> Unit
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = 16f
            setTextColor(whiteColor)
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(14), dp(20), dp(14))
            setBackgroundColor(accentColor)
            setOnClickListener { action() }
        }
    }

    private fun makeCard(
        heading: String,
        description: String,
        symbol: String,
        action: () -> Unit
    ): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(17), dp(17), dp(17), dp(17))
            setBackgroundColor(cardColor)
            isClickable = true
            isFocusable = true
        }

        val icon = makeText(
            symbol,
            27,
            accentColor,
            true
        )

        icon.gravity = Gravity.CENTER
        card.addView(
            icon,
            LinearLayout.LayoutParams(dp(48), dp(48))
        )

        val textLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), 0, 0, 0)
        }

        textLayout.addView(makeText(
            heading,
            17,
            whiteColor,
            true
        ))

        textLayout.addView(makeText(
            description,
            12,
            grayColor,
            false
        ))

        card.addView(
            textLayout,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        card.setOnClickListener { action() }

        return card
    }

    private fun makeSpace(height: Int): View {
        return View(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                1, dp(height)
            )
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    override fun onBackPressed() {
        if (videoView != null || viewerControls != null) {
            exitViewer()
        } else if (currentPage != "Home") {
            showPage("Home")
        } else {
            super.onBackPressed()
        }
    }

    override fun onPause() {
        super.onPause()
        videoView?.pause()
        handler.removeCallbacks(hideControls)
    }

    override fun onDestroy() {
        handler.removeCallbacks(hideControls)
        videoView?.stopPlayback()
        videoView = null
        super.onDestroy()
    }
}
