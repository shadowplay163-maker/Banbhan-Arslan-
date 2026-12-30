
package com.example.helloworld

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.Gravity
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import kotlin.math.abs

class MainActivity : AppCompatActivity() {

    private val backgroundColor = Color.rgb(10, 11, 18)
    private val cardColor = Color.rgb(29, 31, 45)
    private val accentColor = Color.rgb(166, 145, 255)
    private val textColor = Color.WHITE
    private val mutedColor = Color.rgb(165, 166, 185)

    private val permissionCode = 100

    private lateinit var mainRoot: LinearLayout
    private lateinit var galleryContent: LinearLayout

    private var mediaList = ArrayList<MediaItem>()
    private var currentIndex = 0
    private var selectedFolder = "All media"

    private var videoView: VideoView? = null
    private var seekBar: SeekBar? = null
    private var playButton: TextView? = null
    private var viewerControls: LinearLayout? = null
    private var viewerRoot: FrameLayout? = null

    private var isVideo = false
    private var isFullscreen = false
    private var isSeeking = false
    private var playbackSpeed = 1f

    private val handler = Handler(Looper.getMainLooper())

    data class MediaItem(
        val id: Long,
        val uri: Uri,
        val isVideo: Boolean,
        val folder: String,
        val name: String,
        val date: Long
    )

    private val hideControlsRunnable = Runnable {
        if (isVideo) {
            viewerControls?.visibility = View.GONE
        }
    }

    private val progressRunnable = object : Runnable {
        override fun run() {
            val video = videoView
            val bar = seekBar

            if (video != null && bar != null && !isSeeking) {
                try {
                    if (video.duration > 0) {
                        bar.max = video.duration
                        bar.progress = video.currentPosition
                    }
                } catch (_: Exception) {
                }
            }

            if (videoView != null) {
                handler.postDelayed(this, 400)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        createMainLayout()
        showHome()
    }

    private fun createMainLayout() {
        mainRoot = LinearLayout(this)
        mainRoot.orientation = LinearLayout.VERTICAL
        mainRoot.setBackgroundColor(backgroundColor)

        galleryContent = LinearLayout(this)
        galleryContent.orientation = LinearLayout.VERTICAL
        galleryContent.setPadding(dp(18), dp(24), dp(18), dp(20))

        val scroll = ScrollView(this)
        scroll.addView(galleryContent)

        mainRoot.addView(
            scroll,
            LinearLayout.LayoutParams( -1, 0, 1f)
        )

        val navigation = LinearLayout(this)
        navigation.gravity = Gravity.CENTER
        navigation.setBackgroundColor(cardColor)

        mainRoot.addView(
            navigation,
            LinearLayout.LayoutParams(-1, dp(64))
        )

        val tabs = listOf("Home", "Gallery", "Studio", "Player", "Safe")

        for (tab in tabs) {
            val button = TextView(this)
            button.text = tab
            button.textSize = 12f
            button.gravity = Gravity.CENTER
            button.setTextColor(accentColor)

            navigation.addView(
                button,
                LinearLayout.LayoutParams(0, -1, 1f)
            )

            button.setOnClickListener {
                when (tab) {
                    "Home" -> showHome()
                    "Gallery", "Player" -> openGallery()
                    "Studio" -> showPage(
                        "Banbhan Studio",
                        "Your creative workspace."
                    )
                    "Safe" -> showPage(
                        "Safe Folder",
                        "Your private media space."
                    )
                }
            }
        }

        setContentView(mainRoot)
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun addText(
        parent: LinearLayout,
        text: String,
        size: Float,
        color: Int,
        bold: Boolean = false
    ) {
        val view = TextView(this)
        view.text = text
        view.textSize = size
        view.setTextColor(color)

        if (bold) {
            view.setTypeface(null, android.graphics.Typeface.BOLD)
        }

        parent.addView(
            view,
            LinearLayout.LayoutParams(-1, -2)
        )
    }

    private fun addSpace(parent: LinearLayout, height: Int) {
        parent.addView(
            View(this),
            LinearLayout.LayoutParams(-1, dp(height))
        )
    }

    private fun makeButton(
        text: String,
        action: () -> Unit
    ): TextView {
        val button = TextView(this)
        button.text = text
        button.textSize = 14f
        button.gravity = Gravity.CENTER
        button.setTextColor(textColor)
        button.setPadding(dp(15), dp(12), dp(15), dp(12))

        val shape = GradientDrawable()
        shape.cornerRadius = dp(16).toFloat()
        shape.setColor(cardColor)
        button.background = shape

        button.setOnClickListener {
            action()
        }

        return button
    }

    private fun showHome() {
        stopVideo()
        restoreSystemBars()
        setContentView(mainRoot)
        galleryContent.removeAllViews()

        addText(galleryContent, "BANBHAN", 14f, accentColor, true)
        addSpace(galleryContent, 24)
        addText(galleryContent, "Your world.", 32f, textColor, true)
        addText(
            galleryContent,
            "Every photo. Every video. One place.",
            15f,
            mutedColor
        )

        addSpace(galleryContent, 30)

        galleryContent.addView(
            makeButton("Open Gallery  →") {
                openGallery()
            }
        )

        addSpace(galleryContent, 12)

        galleryContent.addView(
            makeButton("Open Media Player  →") {
                openGallery()
            }
        )

        addSpace(galleryContent, 12)

        galleryContent.addView(
            makeButton("Banbhan Studio") {
                showPage("Banbhan Studio", "Your creative workspace.")
            }
        )

        addSpace(galleryContent, 12)

        galleryContent.addView(
            makeButton("Safe Folder") {
                showPage("Safe Folder", "Your private media space.")
            }
        )
    }

    private fun showPage(title: String, description: String) {
        stopVideo()
        restoreSystemBars()
        setContentView(mainRoot)
        galleryContent.removeAllViews()

        addText(galleryContent, "BANBHAN", 13f, accentColor, true)
        addSpace(galleryContent, 24)
        addText(galleryContent, title, 28f, textColor, true)
        addSpace(galleryContent, 12)
        addText(galleryContent, description, 16f, mutedColor)
        addSpace(galleryContent, 24)

        galleryContent.addView(
            makeButton("← Home") {
                showHome()
            }
        )
    }

    private fun openGallery() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            showGallery()
        } else {
            requestPermissions(
                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE),
                permissionCode
            )
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        if (requestCode == permissionCode &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            showGallery()
        } else {
            Toast.makeText(
                this,
                "Storage permission is required.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun loadMedia(): ArrayList<MediaItem> {
        val result = ArrayList<MediaItem>()

        val folderColumn = if (android.os.Build.VERSION.SDK_INT >= 29) {
            MediaStore.MediaColumns.RELATIVE_PATH
        } else {
            MediaStore.MediaColumns.DATA
        }

        try {
            val imageUri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI

            val imageProjection = arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                folderColumn,
                MediaStore.Images.Media.DATE_ADDED
            )

            contentResolver.query(
                imageUri,
                imageProjection,
                null,
                null,
                "${MediaStore.Images.Media.DATE_ADDED} DESC"
            )?.use { cursor ->

                val idIndex = cursor.getColumnIndexOrThrow(
                    MediaStore.Images.Media._ID
                )
                val nameIndex = cursor.getColumnIndexOrThrow(
                    MediaStore.Images.Media.DISPLAY_NAME
                )
                val folderIndex = cursor.getColumnIndexOrThrow(folderColumn)
                val dateIndex = cursor.getColumnIndexOrThrow(
                    MediaStore.Images.Media.DATE_ADDED
                )

                var count = 0

                while (cursor.moveToNext() && count < 500) {
                    val id = cursor.getLong(idIndex)
                    val name = cursor.getString(nameIndex) ?: "Photo"
                    val path = cursor.getString(folderIndex) ?: ""
                    val folder = path.trimEnd('/').substringAfterLast('/')
                    val date = cursor.getLong(dateIndex)

                    result.add(
                        MediaItem(
                            id,
                            Uri.withAppendedPath(imageUri, id.toString()),
                            false,
                            folder.ifEmpty { "Other" },
                            name,
                            date
                        )
                    )

                    count++
                }
            }
        } catch (_: Exception) {
        }

        try {
            val videoUri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI

            val videoProjection = arrayOf(
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.DISPLAY_NAME,
                folderColumn,
                MediaStore.Video.Media.DATE_ADDED
            )

            contentResolver.query(
                videoUri,
                videoProjection,
                null,
                null,
                "${MediaStore.Video.Media.DATE_ADDED} DESC"
            )?.use { cursor ->

                val idIndex = cursor.getColumnIndexOrThrow(
                    MediaStore.Video.Media._ID
                )
                val nameIndex = cursor.getColumnIndexOrThrow(
                    MediaStore.Video.Media.DISPLAY_NAME
                )
                val folderIndex = cursor.getColumnIndexOrThrow(folderColumn)
                val dateIndex = cursor.getColumnIndexOrThrow(
                    MediaStore.Video.Media.DATE_ADDED
                )

                var count = 0

                while (cursor.moveToNext() && count < 500) {
                    val id = cursor.getLong(idIndex)
                    val name = cursor.getString(nameIndex) ?: "Video"
                    val path = cursor.getString(folderIndex) ?: ""
                    val folder = path.trimEnd('/').substringAfterLast('/')
                    val date = cursor.getLong(dateIndex)

                    result.add(
                        MediaItem(
                            id,
                            Uri.withAppendedPath(videoUri, id.toString()),
                            true,
                            folder.ifEmpty { "Other" },
                            name,
                            date
                        )
                    )

                    count++
                }
            }
        } catch (_: Exception) {
        }

        result.sortByDescending { it.date }
        return result
    }

    private fun showGallery() {
        stopVideo()
        restoreSystemBars()
        setContentView(mainRoot)
        galleryContent.removeAllViews()

        addText(galleryContent, "BANBHAN / GALLERY", 13f, accentColor, true)
        addSpace(galleryContent, 18)
        addText(galleryContent, "Your memories.", 28f, textColor, true)
        addSpace(galleryContent, 16)

        mediaList = loadMedia()

        if (mediaList.isEmpty()) {
            addText(
                galleryContent,
                "No photos or videos found.",
                16f,
                mutedColor
            )
            return
        }

        val folders = mutableListOf("All media")
        folders.addAll(mediaList.map { it.folder }.distinct().sorted())

        val folderScroll = HorizontalScrollView(this)
        folderScroll.isHorizontalScrollBarEnabled = false

        val folderRow = LinearLayout(this)

        for (folder in folders) {
            val button = TextView(this)
            button.text = folder
            button.textSize = 13f
            button.gravity = Gravity.CENTER
            button.setPadding(dp(16), dp(12), dp(16), dp(12))

            val shape = GradientDrawable()
            shape.cornerRadius = dp(30).toFloat()
            shape.setColor(
                if (selectedFolder == folder) accentColor else cardColor
            )

            button.background = shape
            button.setTextColor(
                if (selectedFolder == folder) backgroundColor else textColor
            )

            val params = LinearLayout.LayoutParams(-2, -2)
            params.rightMargin = dp(8)
            folderRow.addView(button, params)

            button.setOnClickListener {
                selectedFolder = folder
                showGallery()
            }
        }

        folderScroll.addView(folderRow)
        galleryContent.addView(folderScroll)

        addSpace(galleryContent, 16)

        val filtered = if (selectedFolder == "All media") {
            mediaList
        } else {
            mediaList.filter { it.folder == selectedFolder }
        }

        addText(
            galleryContent,
            "${selectedFolder}  ·  ${filtered.size} items",
            14f,
            mutedColor
        )

        addSpace(galleryContent, 10)

        val grid = GridLayout(this)
        grid.columnCount = 3

        val size = (resources.displayMetrics.widthPixels - dp(44)) / 3

        for (item in filtered) {
            val tile = FrameLayout(this)
            tile.setBackgroundColor(cardColor)

            val image = ImageView(this)
            image.scaleType = ImageView.ScaleType.CENTER_CROP

            tile.addView(
                image,
                FrameLayout.LayoutParams(-1, -1)
            )

            try {
                val thumbnail = if (item.isVideo) {
                    MediaStore.Video.Thumbnails.getThumbnail(
                        contentResolver,
                        item.id,
                        MediaStore.Video.Thumbnails.MINI_KIND,
                        null
                    )
                } else {
                    MediaStore.Images.Thumbnails.getThumbnail(
                        contentResolver,
                        item.id,
                        MediaStore.Images.Thumbnails.MINI_KIND,
                        null
                    )
                }

                if (thumbnail != null) {
                    image.setImageBitmap(thumbnail)
                }
            } catch (_: Exception) {
            }

            if (item.isVideo) {
                val videoLabel = TextView(this)
                videoLabel.text = "▶"
                videoLabel.textSize = 19f
                videoLabel.gravity = Gravity.CENTER
                videoLabel.setTextColor(Color.WHITE)
                videoLabel.setBackgroundColor(0x66000000)

                val labelParams = FrameLayout.LayoutParams(
                    dp(42),
                    dp(42),
                    Gravity.CENTER
                )

                tile.addView(videoLabel, labelParams)
            }

            val params = GridLayout.LayoutParams()
            params.width = size
            params.height = size
            params.setMargins(dp(2), dp(2), dp(2), dp(2))

            grid.addView(tile, params)

            tile.setOnClickListener {
                currentIndex = mediaList.indexOf(item)
                openSelectedMedia()
            }
        }

        galleryContent.addView(grid)
    }

    private fun openSelectedMedia() {
        if (currentIndex !in mediaList.indices) return

        val item = mediaList[currentIndex]

        if (item.isVideo) {
            showVideoViewer()
        } else {
            showPhotoViewer()
        }
    }

    private fun showPhotoViewer() {
        stopVideo()
        isVideo = false
        enterFullscreen()

        val item = mediaList[currentIndex]

        val frame = FrameLayout(this)
        frame.setBackgroundColor(Color.BLACK)
        viewerRoot = frame

        val image = ImageView(this)
        image.setBackgroundColor(Color.BLACK)
        image.scaleType = ImageView.ScaleType.FIT_CENTER
        image.setImageURI(item.uri)

        frame.addView(
            image,
            FrameLayout.LayoutParams(-1, -1)
        )

        val topBar = createViewerBar(item.name, "Photo")
        val topParams = FrameLayout.LayoutParams(
            -1,
            dp(65),
            Gravity.TOP
        )
        frame.addView(topBar, topParams)

        val bottomBar = LinearLayout(this)
        bottomBar.orientation = LinearLayout.HORIZONTAL
        bottomBar.gravity = Gravity.CENTER
        bottomBar.setPadding(dp(12), dp(8), dp(12), dp(8))
        bottomBar.setBackgroundColor(0x99000000)

        val previous = makeViewerButton("‹") {
            moveMedia(-1)
        }
        val next = makeViewerButton("›") {
            moveMedia(1)
        }
        val share = makeViewerButton("Share") {
            shareMedia(item.uri, "image/*")
        }

        bottomBar.addView(previous)
        bottomBar.addView(share)
        bottomBar.addView(next)

        frame.addView(
            bottomBar,
            FrameLayout.LayoutParams(
                -1,
                dp(65),
                Gravity.BOTTOM
            )
        )

        val detector = createGestureDetector(image.width)

        image.setOnTouchListener { _, event ->
            detector.onTouchEvent(event)
            true
        }

        frame.setOnTouchListener { _, event ->
            detector.onTouchEvent(event)
            true
        }

        setContentView(frame)
    }

    private fun showVideoViewer() {
        stopVideo()
        isVideo = true
        enterFullscreen()

        val item = mediaList[currentIndex]

        val frame = FrameLayout(this)
        frame.setBackgroundColor(Color.BLACK)
        viewerRoot = frame

        val video = VideoView(this)
        videoView = video
        video.setBackgroundColor(Color.BLACK)

        frame.addView(
            video,
            FrameLayout.LayoutParams(-1, -1)
        )

        val controls = LinearLayout(this)
        controls.orientation = LinearLayout.VERTICAL
        controls.setPadding(dp(16), dp(12), dp(16), dp(16))
        controls.setBackgroundColor(0xAA080910.toInt())
        viewerControls = controls

        val topRow = LinearLayout(this)
        topRow.gravity = Gravity.CENTER_VERTICAL

        val title = TextView(this)
        title.text = item.name
        title.textSize = 14f
        title.setTextColor(Color.WHITE)
        title.maxLines = 1

        topRow.addView(
            title,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        val close = makeViewerButton("×") {
            showGallery()
        }
        topRow.addView(close)
        controls.addView(topRow)

        addControlSpace(controls, 12)

        val seek = SeekBar(this)
        seekBar = seek
        controls.addView(
            seek,
            LinearLayout.LayoutParams(-1, -2)
        )

        seek.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {
                override fun onStartTrackingTouch(bar: SeekBar?) {
                    isSeeking = true
                }

                override fun onStopTrackingTouch(bar: SeekBar?) {
                    isSeeking = false
                    if (bar != null) {
                        video.seekTo(bar.progress)
                    }
                }

                override fun onProgressChanged(
                    bar: SeekBar?,
                    progress: Int,
                    fromUser: Boolean
                ) {
                    if (fromUser) video.seekTo(progress)
                }
            }
        )

        addControlSpace(controls, 8)

        val bottomRow = LinearLayout(this)
        bottomRow.gravity = Gravity.CENTER

        val previous = makeViewerButton("‹") {
            moveMedia(-1)
        }

        val play = makeViewerButton("Ⅱ") {
            if (video.isPlaying) {
                video.pause()
                playButton?.text = "▶"
            } else {
                video.start()
                playButton?.text = "Ⅱ"
            }
        }

        playButton = play

        val next = makeViewerButton("›") {
            moveMedia(1)
        }

        val speed = makeViewerButton("1×") {
            playbackSpeed = when (playbackSpeed) {
                1f -> 1.5f
                1.5f -> 2f
                2f -> 0.5f
                else -> 1f
            }

            applySpeed(playbackSpeed)
            itText(speed, "${playbackSpeed}×")
        }

        bottomRow.addView(previous)
        bottomRow.addView(play)
        bottomRow.addView(next)
        bottomRow.addView(speed)

        controls.addView(bottomRow)

        frame.addView(
            controls,
            FrameLayout.LayoutParams(
                -1,
                -2,
                Gravity.BOTTOM
            )
        )

        val detector = createGestureDetector(0)

        video.setOnTouchListener { _, event ->
            detector.onTouchEvent(event)
            true
        }

        video.setVideoURI(item.uri)

        video.setOnPreparedListener { player ->
            try {
                player.setVolume(1f, 1f)
                applySpeed(playbackSpeed)
                video.start()
                play.text = "Ⅱ"
                seek.max = video.duration
                handler.removeCallbacks(progressRunnable)
                handler.post(progressRunnable)
                scheduleHideControls()
            } catch (_: Exception) {
                Toast.makeText(
                    this,
                    "Unable to start this video.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        video.setOnCompletionListener {
            play.text = "▶"
            controls.visibility = View.VISIBLE
        }

        video.setOnErrorListener { _, _, _ ->
            Toast.makeText(
                this,
                "This video format could not be played.",
                Toast.LENGTH_LONG
            ).show()
            true
        }

        setContentView(frame)
    }

    private fun createGestureDetector(width: Int): GestureDetector {
        return GestureDetector(
            this,
            object : GestureDetector.SimpleOnGestureListener() {

                override fun onDown(event: MotionEvent): Boolean {
                    return true
                }

                override fun onSingleTapConfirmed(event: MotionEvent): Boolean {
                    if (isVideo) {
                        val controls = viewerControls
                        if (controls?.visibility == View.VISIBLE) {
                            controls.visibility = View.GONE
                            handler.removeCallbacks(hideControlsRunnable)
                        } else {
                            controls?.visibility = View.VISIBLE
                            scheduleHideControls()
                        }
                    }
                    return true
                }

                override fun onDoubleTap(event: MotionEvent): Boolean {
                    if (isVideo) {
                        val video = videoView ?: return true
                        val half = resources.displayMetrics.widthPixels / 2

                        if (event.x < half) {
                            video.seekTo(
                                (video.currentPosition - 5000).coerceAtLeast(0)
                            )
                        } else {
                            video.seekTo(
                                (video.currentPosition + 5000)
                                    .coerceAtMost(video.duration)
                            )
                        }

                        viewerControls?.visibility = View.VISIBLE
                        scheduleHideControls()
                    }

                    return true
                }

                override fun onFling(
                    first: MotionEvent?,
                    second: MotionEvent,
                    velocityX: Float,
                    velocityY: Float
                ): Boolean {
                    val start = first ?: return false

                    val differenceX = second.x - start.x
                    val differenceY = second.y - start.y

                    if (abs(differenceX) > abs(differenceY) &&
                        abs(differenceX) > dp(65) &&
                        abs(velocityX) > 150
                    ) {
                        moveMedia(if (differenceX < 0) 1 else -1)
                        return true
                    }

                    return false
                }
            }
        )
    }

    private fun scheduleHideControls() {
        handler.removeCallbacks(hideControlsRunnable)
        handler.postDelayed(hideControlsRunnable, 3500)
    }

    private fun moveMedia(direction: Int) {
        if (mediaList.isEmpty()) return

        currentIndex = (currentIndex + direction + mediaList.size) % mediaList.size
        openSelectedMedia()
    }

    private fun applySpeed(speed: Float) {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 23) {
                videoView?.setOnPreparedListener { player ->
                    player.playbackParams =
                        android.media.PlaybackParams().setSpeed(speed)
                    videoView?.start()
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun itText(view: TextView, text: String) {
        view.text = text
    }

    private fun createViewerBar(name: String, type: String): LinearLayout {
        val bar = LinearLayout(this)
        bar.gravity = Gravity.CENTER_VERTICAL
        bar.setPadding(dp(16), dp(10), dp(16), dp(10))
        bar.setBackgroundColor(0x99000000.toInt())

        val label = TextView(this)
        label.text = name
        label.textSize = 14f
        label.setTextColor(Color.WHITE)
        label.maxLines = 1

        bar.addView(
            label,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        bar.addView(
            makeViewerButton("×") {
                showGallery()
            }
        )

        return bar
    }

    private fun makeViewerButton(
        text: String,
        action: () -> Unit
    ): TextView {
        val button = TextView(this)
        button.text = text
        button.textSize = 22f
        button.gravity = Gravity.CENTER
        button.setTextColor(Color.WHITE)
        button.setPadding(dp(15), dp(8), dp(15), dp(8))

        button.setOnClickListener {
            action()
        }

        return button
    }

    private fun addControlSpace(parent: LinearLayout, height: Int) {
        parent.addView(
            View(this),
            LinearLayout.LayoutParams(-1, dp(height))
        )
    }

    private fun shareMedia(uri: Uri, type: String) {
        try {
            val intent = android.content.Intent(
                android.content.Intent.ACTION_SEND
            )
            intent.type = type
            intent.putExtra(android.content.Intent.EXTRA_STREAM, uri)
            intent.addFlags(
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
            )

            startActivity(
                android.content.Intent.createChooser(intent, "Share")
            )
        } catch (_: Exception) {
            Toast.makeText(
                this,
                "Unable to share.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun enterFullscreen() {
        isFullscreen = true

        window.setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        )

        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            )
    }

    private fun restoreSystemBars() {
        isFullscreen = false

        window.clearFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        )

        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE
    }

    private fun stopVideo() {
        handler.removeCallbacks(progressRunnable)
        handler.removeCallbacks(hideControlsRunnable)

        try {
            videoView?.stopPlayback()
        } catch (_: Exception) {
        }

        videoView = null
        seekBar = null
        playButton = null
        viewerControls = null
        viewerRoot = null
        isSeeking = false
        isVideo = false
        playbackSpeed = 1f
    }

    override fun onBackPressed() {
        if (isFullscreen) {
            showGallery()
        } else {
            super.onBackPressed()
        }
    }

    override fun onPause() {
        super.onPause()

        try {
            videoView?.pause()
            playButton?.text = "▶"
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        stopVideo()
        super.onDestroy()
    }
}
