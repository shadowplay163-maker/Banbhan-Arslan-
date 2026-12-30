
package com.example.helloworld

import android.Manifest
import android.content.ContentUris
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Size
import android.view.Gravity
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.VideoView
import androidx.appcompat.app.AppCompatActivity
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    data class MediaItem(
        val uri: Uri,
        val name: String,
        val isVideo: Boolean,
        val date: Long,
        val id: Long
    )

    private val mediaItems = mutableListOf<MediaItem>()
    private val executor = Executors.newFixedThreadPool(3)
    private val handler = Handler(Looper.getMainLooper())

    private var currentPage = "Home"
    private var currentIndex = 0
    private var videoView: VideoView? = null
    private var controls: View? = null
    private var playButton: TextView? = null

    private val bg = Color.rgb(10, 13, 23)
    private val panel = Color.rgb(24, 29, 44)
    private val accent = Color.rgb(105, 137, 255)
    private val white = Color.WHITE
    private val muted = Color.rgb(160, 171, 193)

    private val hideRunnable = Runnable {
        controls?.visibility = View.GONE
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK

        if (hasMediaPermission()) {
            startApp()
        } else {
            requestMediaPermission()
        }
    }

    private fun hasMediaPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= 33) {
            checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES) ==
                PackageManager.PERMISSION_GRANTED ||
            checkSelfPermission(Manifest.permission.READ_MEDIA_VIDEO) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    private fun requestMediaPermission() {
        val permissions = if (Build.VERSION.SDK_INT >= 33) {
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO
            )
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

        requestPermissions(permissions, 100)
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

        if (requestCode == 100) {
            if (hasMediaPermission()) {
                startApp()
            } else {
                showPermissionScreen()
            }
        }
    }

    private fun startApp() {
        loadMedia()
        showPage("Home")
    }

    private fun showPermissionScreen() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(25), dp(25), dp(25), dp(25))
            setBackgroundColor(bg)
        }

        layout.addView(label("BANBHAN GALLERY", 25, white, true))
        layout.addView(space(15))
        layout.addView(label(
            "Allow photo and video access to use your gallery.",
            15,
            muted,
            false
        ))
        layout.addView(space(20))
        layout.addView(button("Grant Permission") {
            requestMediaPermission()
        })

        setContentView(layout)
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

                var count = 0

                while (cursor.moveToNext() && count < 600) {
                    val id = cursor.getLong(idColumn)
                    val name = cursor.getString(nameColumn) ?: "Photo"
                    val date = cursor.getLong(dateColumn)

                    mediaItems.add(
                        MediaItem(
                            ContentUris.withAppendedId(collection, id),
                            name,
                            false,
                            date,
                            id
                        )
                    )
                    count++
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

                var count = 0

                while (cursor.moveToNext() && count < 600) {
                    val id = cursor.getLong(idColumn)
                    val name = cursor.getString(nameColumn) ?: "Video"
                    val date = cursor.getLong(dateColumn)

                    mediaItems.add(
                        MediaItem(
                            ContentUris.withAppendedId(collection, id),
                            name,
                            true,
                            date,
                            id
                        )
                    )
                    count++
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun showPage(page: String) {
        currentPage = page
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
        }

        val content = FrameLayout(this)
        root.addView(
            content,
            LinearLayout.LayoutParams( -1, 0, 1f )
        )

        when (page) {
            "Home" -> content.addView(buildHome())
            "Gallery" -> content.addView(buildGallery(false))
            "Player" -> content.addView(buildGallery(true))
            "Studio" -> content.addView(
                placeholder("Creative Studio", "Your creative space")
            )
            "Safe" -> content.addView(
                placeholder("Safe Folder", "Your private space")
            )
        }

        root.addView(buildNavigation())
        setContentView(root)
    }

    private fun buildHome(): View {
        val scroll = ScrollView(this)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(21), dp(28), dp(21), dp(25))
        }

        layout.addView(label("BANBHAN", 13, accent, true))
        layout.addView(label("Gallery", 34, white, true))
        layout.addView(label(
            "Your memories. Your world.",
            14,
            muted,
            false
        ))

        layout.addView(space(28))

        layout.addView(makeCard(
            "Photos & Videos",
            "${mediaItems.size} items",
            "▦"
        ) {
            showPage("Gallery")
        })

        layout.addView(space(13))

        layout.addView(makeCard(
            "Video Player",
            "Watch your videos",
            "▶"
        ) {
            showPage("Player")
        })

        layout.addView(space(13))

        layout.addView(makeCard(
            "Creative Studio",
            "Your creative space",
            "✦"
        ) {
            showPage("Studio")
        })

        layout.addView(space(13))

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

    private fun buildGallery(videosOnly: Boolean): View {
        val scroll = ScrollView(this)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(15), dp(20), dp(15), dp(20))
        }

        val items = if (videosOnly) {
            mediaItems.filter { it.isVideo }
        } else {
            mediaItems
        }

        layout.addView(label(
            if (videosOnly) "Your Videos" else "Your Gallery",
            27,
            white,
            true
        ))

        layout.addView(label(
            "${items.size} items",
            13,
            muted,
            false
        ))

        layout.addView(space(15))

        if (items.isEmpty()) {
            layout.addView(label(
                "Nothing here yet.",
                16,
                muted,
                false
            ))
        } else {
            val grid = GridLayout(this).apply {
                columnCount = 3
                useDefaultMargins = false
            }

            items.forEach { item ->
                val frame = FrameLayout(this).apply {
                    setBackgroundColor(panel)
                }

                val image = ImageView(this).apply {
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    setBackgroundColor(panel)
                    tag = item.uri.toString()
                }

                frame.addView(
                    image,
                    FrameLayout.LayoutParams(-1, -1)
                )

                if (item.isVideo) {
                    val play = TextView(this).apply {
                        text = "▶"
                        textSize = 18f
                        setTextColor(white)
                        gravity = Gravity.CENTER
                        setBackgroundColor(0x66000000)
                    }

                    frame.addView(
                        play,
                        FrameLayout.LayoutParams(
                            dp(38),
                            dp(38),
                            Gravity.CENTER
                        )
                    )
                }

                frame.setOnClickListener {
                    val index = mediaItems.indexOf(item)
                    if (index >= 0) openViewer(index)
                }

                val params = GridLayout.LayoutParams().apply {
                    width = 0
                    height = dp(125)
                    columnSpec = GridLayout.spec(
                        GridLayout.UNDEFINED,
                        1f
                    )
                    setMargins(dp(3), dp(3), dp(3), dp(3))
                }

                grid.addView(frame, params)
                loadThumbnail(item, image, 320)
            }

            layout.addView(grid)
        }

        scroll.addView(layout)
        return scroll
    }

    private fun loadThumbnail(
        item: MediaItem,
        image: ImageView,
        requestedSize: Int
    ) {
        val key = item.uri.toString()
        image.tag = key

        executor.execute {
            val bitmap = try {
                if (Build.VERSION.SDK_INT >= 29) {
                    contentResolver.loadThumbnail(
                        item.uri,
                        Size(requestedSize, requestedSize),
                        null
                    )
                } else if (item.isVideo) {
                    @Suppress("DEPRECATION")
                    MediaStore.Video.Thumbnails.getThumbnail(
                        contentResolver,
                        item.id,
                        MediaStore.Video.Thumbnails.MINI_KIND,
                        null
                    )
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Thumbnails.getThumbnail(
                        contentResolver,
                        item.id,
                        MediaStore.Images.Thumbnails.MINI_KIND,
                        null
                    )
                }
            } catch (_: Exception) {
                null
            }

            runOnUiThread {
                if (image.tag == key && bitmap != null) {
                    image.setImageBitmap(bitmap)
                }
            }
        }
    }

    private fun placeholder(title: String, subtitle: String): View {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }

        layout.addView(label(title, 27, white, true))
        layout.addView(space(12))
        layout.addView(label(subtitle, 14, muted, false))

        return layout
    }

    private fun buildNavigation(): View {
        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(8), dp(4), dp(8))
            setBackgroundColor(Color.rgb(18, 22, 35))
        }

        val tabs = listOf(
            Triple("Home", "⌂", "Home"),
            Triple("Gallery", "▦", "Gallery"),
            Triple("Studio", "✦", "Studio"),
            Triple("Player", "▶", "Player"),
            Triple("Safe", "◇", "Safe")
        )

        tabs.forEach { tab ->
            val name = tab.first
            val color = if (currentPage == name) accent else muted

            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, dp(55), 1f)
            }

            item.addView(label(tab.second, 21, color, true))
            item.addView(label(name, 10, color, currentPage == name))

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

        handler.removeCallbacks(hideRunnable)
        videoView?.stopPlayback()
        videoView = null

        val item = mediaItems[currentIndex]

        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE

        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
        }

        val media: View

        if (item.isVideo) {
            val player = VideoView(this).apply {
                setBackgroundColor(Color.BLACK)
                setVideoURI(item.uri)

                setOnPreparedListener {
                    start()
                    updatePlayButton()
                    scheduleHide()
                }

                setOnCompletionListener {
                    updatePlayButton()
                    showControls()
                }
            }

            videoView = player
            media = player
        } else {
            val image = ImageView(this).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                setBackgroundColor(Color.BLACK)
            }

            media = image

            executor.execute {
                val bitmap = try {
                    if (Build.VERSION.SDK_INT >= 29) {
                        contentResolver.loadThumbnail(
                            item.uri,
                            Size(1600, 1600),
                            null
                        )
                    } else {
                        if (item.isVideo) null else {
                            @Suppress("DEPRECATION")
                            MediaStore.Images.Thumbnails.getThumbnail(
                                contentResolver,
                                item.id,
                                MediaStore.Images.Thumbnails.MINI_KIND,
                                null
                            )
                        }
                    }
                } catch (_: Exception) {
                    null
                }

                runOnUiThread {
                    if (currentIndex in mediaItems.indices &&
                        mediaItems[currentIndex].uri == item.uri &&
                        bitmap != null
                    ) {
                        image.setImageBitmap(bitmap)
                    }
                }
            }
        }

        root.addView(
            media,
            FrameLayout.LayoutParams(-1, -1)
        )

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            setBackgroundColor(0x88000000.toInt())
        }

        val close = label("‹", 34, white, true).apply {
            setPadding(dp(8), 0, dp(20), 0)
            setOnClickListener { exitViewer() }
        }

        topBar.addView(close)

        val title = label(item.name, 14, white, true)
        topBar.addView(
            title,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        val counter = label(
            "${currentIndex + 1}/${mediaItems.size}",
            12,
            muted,
            false
        )
        topBar.addView(counter)

        root.addView(
            topBar,
            FrameLayout.LayoutParams(
                -1,
                -2,
                Gravity.TOP
            )
        )

        controls = topBar

        if (item.isVideo) {
            val bottomBar = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                setPadding(dp(15), dp(14), dp(15), dp(14))
                setBackgroundColor(0x88000000.toInt())
            }

            val play = label("Ⅱ", 25, white, true).apply {
                gravity = Gravity.CENTER
                setPadding(dp(28), dp(5), dp(28), dp(5))
                setOnClickListener { togglePlayback() }
            }

            playButton = play
            bottomBar.addView(play)

            root.addView(
                bottomBar,
                FrameLayout.LayoutParams(
                    -1,
                    -2,
                    Gravity.BOTTOM
                )
            )
        } else {
            playButton = null
        }

        val detector = GestureDetector(
            this,
            object : GestureDetector.SimpleOnGestureListener() {

                override fun onDown(e: MotionEvent): Boolean = true

                override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                    toggleControls()
                    return true
                }

                override fun onDoubleTap(e: MotionEvent): Boolean {
                    if (item.isVideo) {
                        if (e.x < media.width / 2f) {
                            seekVideo(-5000)
                        } else {
                            seekVideo(5000)
                        }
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

        media.setOnTouchListener { _, event ->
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
        val current = controls ?: return

        if (current.visibility == View.VISIBLE) {
            handler.removeCallbacks(hideRunnable)
            current.visibility = View.GONE
        } else {
            showControls()
        }
    }

    private fun showControls() {
        controls?.visibility = View.VISIBLE

        val item = mediaItems.getOrNull(currentIndex)
        if (item?.isVideo == true) {
            handler.removeCallbacks(hideRunnable)
            scheduleHide()
        }
    }

    private fun scheduleHide() {
        handler.removeCallbacks(hideRunnable)

        if (videoView?.isPlaying == true) {
            handler.postDelayed(hideRunnable, 3500)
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
        scheduleHide()
    }

    private fun updatePlayButton() {
        val player = videoView ?: return
        playButton?.text = if (player.isPlaying) "Ⅱ" else "▶"
    }

    private fun seekVideo(amount: Int) {
        val player = videoView ?: return

        val duration = player.duration
        val position = (player.currentPosition + amount).coerceAtLeast(0)

        if (duration > 0) {
            player.seekTo(position.coerceAtMost(duration))
        } else {
            player.seekTo(position)
        }

        showControls()
    }

    private fun exitViewer() {
        handler.removeCallbacks(hideRunnable)
        videoView?.stopPlayback()
        videoView = null
        controls = null
        playButton = null

        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE
        showPage(currentPage)
    }

    private fun makeCard(
        title: String,
        subtitle: String,
        symbol: String,
        action: () -> Unit
    ): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            setBackgroundColor(panel)
            isClickable = true
            isFocusable = true
        }

        card.addView(
            label(symbol, 28, accent, true),
            LinearLayout.LayoutParams(dp(50), dp(50))
        )

        val textBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), 0, 0, 0)
        }

        textBox.addView(label(title, 17, white, true))
        textBox.addView(label(subtitle, 12, muted, false))

        card.addView(
            textBox,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        card.addView(label("›", 25, muted, false))

        card.setOnClickListener { action() }
        return card
    }

    private fun button(
        text: String,
        action: () -> Unit
    ): View {
        return TextView(this).apply {
            this.text = text
            textSize = 16f
            setTextColor(white)
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(14), dp(20), dp(14))
            setBackgroundColor(accent)
            setOnClickListener { action() }
        }
    }

    private fun label(
        text: String,
        size: Int,
        color: Int,
        bold: Boolean
    ): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = size.toFloat()
            setTextColor(color)
            gravity = Gravity.CENTER_VERTICAL
            if (bold) {
                setTypeface(
                    null,
                    android.graphics.Typeface.BOLD
                )
            }
        }
    }

    private fun space(height: Int): View {
        return View(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                1,
                dp(height)
            )
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (videoView != null || controls != null) {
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
        handler.removeCallbacks(hideRunnable)
    }

    override fun onDestroy() {
        handler.removeCallbacks(hideRunnable)
        videoView?.stopPlayback()
        videoView = null
        executor.shutdownNow()
        super.onDestroy()
    }
}
