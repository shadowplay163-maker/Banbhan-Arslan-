
package com.example.helloworld

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.PlaybackParams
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
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout

    private val bg = Color.rgb(13, 13, 20)
    private val cardBg = Color.rgb(29, 29, 43)
    private val accent = Color.rgb(185, 165, 255)
    private val white = Color.WHITE
    private val muted = Color.rgb(160, 158, 180)

    private val permissionCode = 100

    private var mediaList = ArrayList<MediaItem>()
    private var selectedFolder = "All media"
    private var currentIndex = 0

    private var videoView: VideoView? = null
    private var preparedPlayer: MediaPlayer? = null
    private var seekBar: SeekBar? = null

    private var playbackSpeed = 1f
    private var longPressActive = false
    private var isSeeking = false
    private var isFullscreen = false

    private val handler = Handler(Looper.getMainLooper())

    data class MediaItem(
        val id: Long,
        val uri: Uri,
        val isVideo: Boolean,
        val folder: String,
        val name: String
    )

    private val progressRunnable = object : Runnable {
        override fun run() {
            val video = videoView
            val bar = seekBar

            if (video != null && bar != null && !isSeeking) {
                try {
                    val duration = video.duration

                    if (duration > 0) {
                        bar.max = duration
                        bar.progress = video.currentPosition
                    }
                } catch (_: Exception) {
                }
            }

            handler.postDelayed(this, 500)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(bg)

        content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(18, 24, 18, 20)

        val scroll = ScrollView(this)
        scroll.addView(content)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        val nav = LinearLayout(this)
        nav.orientation = LinearLayout.HORIZONTAL
        nav.gravity = Gravity.CENTER
        nav.setBackgroundColor(cardBg)

        root.addView(nav, LinearLayout.LayoutParams(-1, 65))

        setContentView(root)

        showHome()

        val tabs = listOf("Home", "Gallery", "Studio", "Player", "Safe")

        for (tab in tabs) {
            val button = TextView(this)

            button.text = tab
            button.textSize = 11f
            button.setTextColor(accent)
            button.gravity = Gravity.CENTER

            nav.addView(button, LinearLayout.LayoutParams(0, 65, 1f))

            button.setOnClickListener {
                when (tab) {
                    "Home" -> showHome()
                    "Gallery" -> openGallery()
                    "Player" -> openGallery()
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
        }
    }

    private fun loadMedia(): ArrayList<MediaItem> {
        val list = ArrayList<MediaItem>()

        val folderColumn =
            if (Build.VERSION.SDK_INT >= 29) {
                MediaStore.MediaColumns.RELATIVE_PATH
            } else {
                MediaStore.MediaColumns.DATA
            }

        try {
            val imageUri =
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI

            val imageProjection = arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                folderColumn
            )

            contentResolver.query(
                imageUri,
                imageProjection,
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

                val folderIndex =
                    cursor.getColumnIndexOrThrow(folderColumn)

                var count = 0

                while (cursor.moveToNext() && count < 300) {
                    val id = cursor.getLong(idColumn)
                    val name =
                        cursor.getString(nameColumn) ?: "Photo"

                    val path =
                        cursor.getString(folderIndex) ?: ""

                    val folder =
                        path.trimEnd('/').substringAfterLast('/')

                    list.add(
                        MediaItem(
                            id,
                            Uri.withAppendedPath(
                                imageUri,
                                id.toString()
                            ),
                            false,
                            if (folder.isEmpty()) "Other" else folder,
                            name
                        )
                    )

                    count++
                }
            }
        } catch (_: Exception) {
        }

        try {
            val videoUri =
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI

            val videoProjection = arrayOf(
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.DISPLAY_NAME,
                folderColumn
            )

            contentResolver.query(
                videoUri,
                videoProjection,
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

                val folderIndex =
                    cursor.getColumnIndexOrThrow(folderColumn)

                var count = 0

                while (cursor.moveToNext() && count < 300) {
                    val id = cursor.getLong(idColumn)
                    val name =
                        cursor.getString(nameColumn) ?: "Video"

                    val path =
                        cursor.getString(folderIndex) ?: ""

                    val folder =
                        path.trimEnd('/').substringAfterLast('/')

                    list.add(
                        MediaItem(
                            id,
                            Uri.withAppendedPath(
                                videoUri,
                                id.toString()
                            ),
                            true,
                            if (folder.isEmpty()) "Other" else folder,
                            name
                        )
                    )

                    count++
                }
            }
        } catch (_: Exception) {
        }

        return list
    }

    private fun showGallery() {
        stopCurrentVideo()
        content.removeAllViews()

        addText("BANBHAN GALLERY", 14f, accent, true)
        addSpace(12)
        addText("Your Memories", 28f, white, true)
        addSpace(12)

        mediaList = loadMedia()

        if (mediaList.isEmpty()) {
            addText(
                "No photos or videos found.",
                16f,
                muted,
                false
            )
            return
        }

        val folderScroll = HorizontalScrollView(this)
        folderScroll.isHorizontalScrollBarEnabled = false

        val folderRow = LinearLayout(this)
        folderRow.orientation = LinearLayout.HORIZONTAL

        val folders = mutableListOf("All media")
        folders.addAll(
            mediaList.map { it.folder }.distinct().sorted()
        )

        for (folder in folders) {
            val button = TextView(this)

            button.text = folder
            button.textSize = 13f
            button.setPadding(18, 12, 18, 12)

            button.setTextColor(
                if (folder == selectedFolder) bg else white
            )

            val shape = GradientDrawable()
            shape.cornerRadius = 40f
            shape.setColor(
                if (folder == selectedFolder) accent else cardBg
            )

            button.background = shape

            val params = LinearLayout.LayoutParams(-2, -2)
            params.rightMargin = 8

            folderRow.addView(button, params)

            button.setOnClickListener {
                selectedFolder = folder
                showGallery()
            }
        }

        folderScroll.addView(folderRow)
        content.addView(folderScroll)

        addSpace(14)

        val filtered =
            if (selectedFolder == "All media") {
                mediaList
            } else {
                mediaList.filter {
                    it.folder == selectedFolder
                }
            }

        addText(
            "$selectedFolder (${filtered.size})",
            16f,
            white,
            true
        )

        addSpace(10)

        val grid = GridLayout(this)
        grid.columnCount = 3

        val size =
            (resources.displayMetrics.widthPixels - 50) / 3

        for (item in filtered) {
            val image = ImageView(this)

            image.scaleType =
                ImageView.ScaleType.CENTER_CROP

            image.setBackgroundColor(cardBg)

            try {
                val bitmap =
                    if (item.isVideo) {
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

                if (bitmap != null) {
                    image.setImageBitmap(bitmap)
                }
            } catch (_: Exception) {
            }

            val params = GridLayout.LayoutParams()
            params.width = size
            params.height = size
            params.setMargins(2, 2, 2, 2)

            grid.addView(image, params)

            image.setOnClickListener {
                currentIndex = mediaList.indexOf(item)

                if (item.isVideo) {
                    showVideoPlayer()
                } else {
                    showPhotoViewer()
                }
            }
        }

        content.addView(grid)
    }

    private fun showPhotoViewer() {
        stopCurrentVideo()
        content.removeAllViews()

        addBackButton {
            showGallery()
        }

        addText("Banbhan Photo Viewer", 22f, white, true)
        addSpace(12)

        val item = mediaList[currentIndex]

        val image = ImageView(this)
        image.setImageURI(item.uri)
        image.scaleType = ImageView.ScaleType.FIT_CENTER

        content.addView(
            image,
            LinearLayout.LayoutParams(-1, dp(450))
        )

        addSpace(14)
        addText(item.name, 14f, muted, false)
        addSpace(12)

        val controls = LinearLayout(this)
        controls.gravity = Gravity.CENTER

        addControl(controls, "Previous") {
            currentIndex =
                (currentIndex - 1 + mediaList.size) % mediaList.size

            while (mediaList[currentIndex].isVideo) {
                currentIndex =
                    (currentIndex - 1 + mediaList.size) % mediaList.size
            }

            showPhotoViewer()
        }

        addControl(controls, "Rotate") {
            image.rotation = (image.rotation + 90f) % 360f
        }

        addControl(controls, "Next") {
            currentIndex = (currentIndex + 1) % mediaList.size

            while (mediaList[currentIndex].isVideo) {
                currentIndex =
                    (currentIndex + 1) % mediaList.size
            }

            showPhotoViewer()
        }

        addControl(controls, "Share") {
            shareMedia(item.uri, "image/*")
        }

        content.addView(controls)
    }

    private fun showVideoPlayer() {
        stopCurrentVideo()
        content.removeAllViews()

        val item = mediaList[currentIndex]

        addBackButton {
            showGallery()
        }

        addText("BANBHAN PLAYER", 14f, accent, true)
        addSpace(8)

        addText(item.name, 18f, white, true)
        addSpace(10)

        val video = VideoView(this)
        videoView = video

        video.setBackgroundColor(Color.BLACK)

        content.addView(
            video,
            LinearLayout.LayoutParams(-1, dp(240))
        )

        video.setVideoURI(item.uri)

        video.setOnPreparedListener { player ->
            preparedPlayer = player

            if (Build.VERSION.SDK_INT >= 23) {
                try {
                    player.setPlaybackParams(
                        PlaybackParams().setSpeed(playbackSpeed)
                    )
                } catch (_: Exception) {
                }
            }

            video.start()

            seekBar?.max = video.duration

            handler.removeCallbacks(progressRunnable)
            handler.post(progressRunnable)
        }

        video.setOnErrorListener { _, _, _ ->
            Toast.makeText(
                this,
                "This video could not be played.",
                Toast.LENGTH_LONG
            ).show()

            true
        }

        addSpace(10)

        val seek = SeekBar(this)
        seekBar = seek

        content.addView(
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
                    if (fromUser) {
                        video.seekTo(progress)
                    }
                }
            }
        )

        addSpace(8)

        val controls = LinearLayout(this)
        controls.gravity = Gravity.CENTER

        addControl(controls, "-5 sec") {
            video.seekTo(
                (video.currentPosition - 5000).coerceAtLeast(0)
            )
        }

        addControl(controls, "Play/Pause") {
            if (video.isPlaying) {
                video.pause()
            } else {
                video.start()
            }
        }

        addControl(controls, "+5 sec") {
            video.seekTo(
                (video.currentPosition + 5000)
                    .coerceAtMost(video.duration)
            )
        }

        content.addView(controls)

        addSpace(8)

        val speedRow = LinearLayout(this)
        speedRow.gravity = Gravity.CENTER

        for (speed in listOf(0.5f, 1f, 1.5f, 2f)) {
            addControl(speedRow, "${speed}x") {
                playbackSpeed = speed
                applyPlaybackSpeed(speed)

                Toast.makeText(
                    this,
                    "Speed: ${speed}x",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        content.addView(speedRow)

        addSpace(8)

        val gestureDetector = GestureDetector(
            this,
            object : GestureDetector.SimpleOnGestureListener() {

                override fun onDown(event: MotionEvent): Boolean {
                    return true
                }

                override fun onDoubleTap(event: MotionEvent): Boolean {
                    if (event.x < video.width / 2) {
                        video.seekTo(
                            (video.currentPosition - 5000)
                                .coerceAtLeast(0)
                        )
                    } else {
                        video.seekTo(
                            (video.currentPosition + 5000)
                                .coerceAtMost(video.duration)
                        )
                    }

                    return true
                }

                override fun onLongPress(event: MotionEvent) {
                    longPressActive = true
                    applyPlaybackSpeed(2f)

                    Toast.makeText(
                        this@MainActivity,
                        "2x speed",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )

        video.setOnTouchListener { _, event ->
            gestureDetector.onTouchEvent(event)

            if (event.action == MotionEvent.ACTION_UP ||
                event.action == MotionEvent.ACTION_CANCEL
            ) {
                if (longPressActive) {
                    longPressActive = false
                    applyPlaybackSpeed(playbackSpeed)
                }
            }

            true
        }

        addSpace(8)

        val displayControls = LinearLayout(this)
        displayControls.gravity = Gravity.CENTER

        addControl(displayControls, "Brightness -") {
            setBrightness(
                (getBrightness() - 0.1f).coerceAtLeast(0.05f)
            )
        }

       
