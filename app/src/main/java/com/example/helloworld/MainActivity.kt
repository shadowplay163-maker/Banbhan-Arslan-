
package com.example.helloworld

import android.Manifest
import android.content.ContentUris
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.SurfaceTexture
import android.media.AudioManager
import android.media.MediaPlayer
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
import android.view.Surface
import android.view.TextureView
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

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
    private var viewerOpen = false

    private var mediaPlayer: MediaPlayer? = null
    private var videoSurface: Surface? = null
    private var prepared = false
    private var videoDuration = 0

    private var controls: View? = null
    private var playButton: TextView? = null
    private var timeline: TimelineView? = null
    private var elapsedLabel: TextView? = null
    private var remainingLabel: TextView? = null
    private var viewerMessage: TextView? = null

    private var gestureStartX = 0f
    private var gestureStartY = 0f
    private var lastGestureY = 0f
    private var verticalGesture = false
    private var brightnessGesture = false
    private var initialBrightness = 0.5f
    private var initialVolume = 0
    private var maximumVolume = 1

    private val audioManager by lazy {
        getSystemService(AUDIO_SERVICE) as AudioManager
    }

    private val bg = Color.rgb(10, 13, 23)
    private val panel = Color.rgb(24, 29, 44)
    private val accent = Color.rgb(65, 190, 255)
    private val white = Color.WHITE
    private val muted = Color.rgb(160, 171, 193)

    private val hideRunnable = Runnable {
        controls?.visibility = View.GONE
    }

    private val progressRunnable = object : Runnable {
        override fun run() {
            val player = mediaPlayer

            if (viewerOpen && prepared && player != null) {
                try {
                    val position = player.currentPosition
                    timeline?.setProgress(position.toLong())

                    elapsedLabel?.text = formatTime(position)
                    remainingLabel?.text =
                        "-" + formatTime(max(0, videoDuration - position))

                    updatePlayButton()
                } catch (_: Exception) {
                }

                handler.postDelayed(this, 200)
            }
        }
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
        viewerOpen = false
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
        }

        val content = FrameLayout(this)
        root.addView(
            content,
            LinearLayout.LayoutParams(-1, 0, 1f)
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
        handler.removeCallbacks(progressRunnable)
        releaseVideoPlayer()

        viewerOpen = true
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
            val texture = TextureView(this).apply {
                setBackgroundColor(Color.BLACK)

                surfaceTextureListener =
                    object : TextureView.SurfaceTextureListener {

                        override fun onSurfaceTextureAvailable(
                            surface: SurfaceTexture,
                            width: Int,
                            height: Int
                        ) {
                            startVideo(item.uri, surface)
                        }

                        override fun onSurfaceTextureSizeChanged(
                            surface: SurfaceTexture,
                            width: Int,
                            height: Int
                        ) {
                        }

                        override fun onSurfaceTextureDestroyed(
                            surface: SurfaceTexture
                        ): Boolean {
                            releaseVideoPlayer()
                            return true
                        }

                        override fun onSurfaceTextureUpdated(
                            surface: SurfaceTexture
                        ) {
                        }
                    }
            }

            media = texture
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
                    if (viewerOpen &&
                        currentIndex in mediaItems.indices &&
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

        viewerMessage = label("", 14, white, true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(12), dp(20), dp(12))
            setBackgroundColor(0x99000000.toInt())
            visibility = View.GONE
        }

        root.addView(
            viewerMessage,
            FrameLayout.LayoutParams(
                -1,
                -2,
                Gravity.CENTER
            )
        )

        val overlay = FrameLayout(this).apply {
            isClickable = false
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            setBackgroundColor(0x99000000.toInt())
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

        topBar.addView(label(
            "${currentIndex + 1}/${mediaItems.size}",
            12,
            muted,
            false
        ))

        overlay.addView(
            topBar,
            FrameLayout.LayoutParams(
                -1,
                -2,
                Gravity.TOP
            )
        )

        if (item.isVideo) {
            val bottomBar = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(18), dp(14), dp(18), dp(16))
                setBackgroundColor(0xCC080D18.toInt())
            }

            val timeRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            elapsedLabel = label("00:00", 12, white, true)
            remainingLabel = label("-00:00", 12, muted, true)

            timeRow.addView(
                elapsedLabel,
                LinearLayout.LayoutParams(0, -2, 1f)
            )
            timeRow.addView(remainingLabel)

            bottomBar.addView(
                timeRow,
                LinearLayout.LayoutParams(-1, -2)
            )

            val seekLine = TimelineView(this).apply {
                setDuration(1L)
                setProgress(0L)
                onSeek = { position ->
                    seekToPosition(position)
                }
            }

            timeline = seekLine

            bottomBar.addView(
                seekLine,
                LinearLayout.LayoutParams(-1, dp(34))
            )

            val buttonRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }

            val previous = label("⏮", 25, white, true).apply {
                gravity = Gravity.CENTER
                setPadding(dp(28), dp(8), dp(28), dp(8))
                setOnClickListener { moveMedia(-1) }
            }

            val play = label("Ⅱ", 28, white, true).apply {
                gravity = Gravity.CENTER
                setPadding(dp(25), dp(8), dp(25), dp(8))
                setOnClickListener { togglePlayback() }
            }

            val next = label("⏭", 25, white, true).apply {
                gravity = Gravity.CENTER
                setPadding(dp(28), dp(8), dp(28), dp(8))
                setOnClickListener { moveMedia(1) }
            }

            playButton = play

            buttonRow.addView(previous)
            buttonRow.addView(play)
            buttonRow.addView(next)

            bottomBar.addView(
                buttonRow,
                LinearLayout.LayoutParams(-1, -2)
            )

            overlay.addView(
                bottomBar,
                FrameLayout.LayoutParams(
                    -1,
                    -2,
                    Gravity.BOTTOM
                )
            )
        } else {
            playButton = null
            timeline = null
            elapsedLabel = null
            remainingLabel = null
        }

        root.addView(
            overlay,
            FrameLayout.LayoutParams(-1, -1)
        )

        controls = overlay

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
                        abs(velocityX) > 450 &&
                        abs(velocityX) > abs(velocityY)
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

        media.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    gestureStartX = event.x
                    gestureStartY = event.y
                    lastGestureY = event.y
                    verticalGesture = false

                    brightnessGesture =
                        item.isVideo && event.x < view.width / 2f

                    initialBrightness =
                        window.attributes.screenBrightness.let {
                            if (it < 0f) 0.5f else it
                        }

                    initialVolume =
                        audioManager.getStreamVolume(
                            AudioManager.STREAM_MUSIC
                        )

                    maximumVolume =
                        max(1, audioManager.getStreamMaxVolume(
                            AudioManager.STREAM_MUSIC
                        ))

                    detector.onTouchEvent(event)
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = abs(event.x - gestureStartX)
                    val dy = abs(event.y - gestureStartY)

                    if (item.isVideo &&
                        !verticalGesture &&
                        dy > dp(18) &&
                        dy > dx
                    ) {
                        verticalGesture = true
                        detector.cancelGesture()
                    }

                    if (verticalGesture) {
                        val delta = lastGestureY - event.y
                        adjustBrightnessOrVolume(delta, view.height)
                        lastGestureY = event.y
                    } else {
                        detector.onTouchEvent(event)
                    }
                    true
                }

                MotionEvent.ACTION_UP,
                MotionEvent.ACTION_CANCEL -> {
                    if (!verticalGesture) {
                        detector.onTouchEvent(event)
                    }
                    true
                }

                else -> {
                    detector.onTouchEvent(event)
                    true
                }
            }
        }

        setContentView(root)
        showControls()
    }

    private fun startVideo(uri: Uri, surfaceTexture: SurfaceTexture) {
        releaseVideoPlayer()

        try {
            val player = MediaPlayer()
            mediaPlayer = player
            prepared = false

            val surface = Surface(surfaceTexture)
            videoSurface = surface

            player.setSurface(surface)
            player.setAudioStreamType(AudioManager.STREAM_MUSIC)
            player.setDataSource(this, uri)

            player.setOnPreparedListener { mp ->
                if (!viewerOpen || mediaPlayer !== mp) return@setOnPreparedListener

                prepared = true
                videoDuration = mp.duration.coerceAtLeast(0)

                timeline?.setDuration(videoDuration.toLong())
                timeline?.setProgress(0L)

                elapsedLabel?.text = "00:00"
                remainingLabel?.text = "-" + formatTime(videoDuration)

                viewerMessage?.visibility = View.GONE

                mp.start()
                updatePlayButton()
                handler.removeCallbacks(progressRunnable)
                handler.post(progressRunnable)
                scheduleHide()
            }

            player.setOnCompletionListener {
                updatePlayButton()
                showControls()
            }

            player.setOnErrorListener { _, _, _ ->
                prepared = false
                viewerMessage?.text =
                    "This video format could not be played."
                viewerMessage?.visibility = View.VISIBLE
                updatePlayButton()
                true
            }

            player.prepareAsync()

        } catch (_: Exception) {
            releaseVideoPlayer()
            viewerMessage?.text = "Unable to open this video."
            viewerMessage?.visibility = View.VISIBLE
        }
    }

    private fun releaseVideoPlayer() {
        handler.removeCallbacks(progressRunnable)

        prepared = false

        try {
            mediaPlayer?.setOnPreparedListener(null)
            mediaPlayer?.setOnCompletionListener(null)
            mediaPlayer?.setOnErrorListener(null)
            mediaPlayer?.release()
        } catch (_: Exception) {
        }

        mediaPlayer = null

        try {
            videoSurface?.release()
        } catch (_: Exception) {
        }

        videoSurface = null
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

        if (mediaItems.getOrNull(currentIndex)?.isVideo == true) {
            scheduleHide()
        }
    }

    private fun scheduleHide() {
        handler.removeCallbacks(hideRunnable)

        if (prepared && mediaPlayer?.isPlaying == true) {
            handler.postDelayed(hideRunnable, 3500)
        }
    }

    private fun togglePlayback() {
        val player = mediaPlayer ?: return
        if (!prepared) return

        try {
            if (player.isPlaying) {
                player.pause()
            } else {
                player.start()
                handler.removeCallbacks(progressRunnable)
                handler.post(progressRunnable)
            }
        } catch (_: Exception) {
        }

        updatePlayButton()
        showControls()
        scheduleHide()
    }

    private fun updatePlayButton() {
        val player = mediaPlayer ?: return

        val playing = try {
            player.isPlaying
        } catch (_: Exception) {
            false
        }

        playButton?.text = if (playing) "Ⅱ" else "▶"
    }

    private fun seekVideo(amount: Int) {
        val player = mediaPlayer ?: return
        if (!prepared) return

        try {
            val position = (player.currentPosition + amount)
                .coerceIn(0, videoDuration)

            player.seekTo(position)
            timeline?.setProgress(position.toLong())
            elapsedLabel?.text = formatTime(position)
            remainingLabel?.text =
                "-" + formatTime(max(0, videoDuration - position))
        } catch (_: Exception) {
        }

        showControls()
    }

    private fun seekToPosition(position: Long) {
        val player = mediaPlayer ?: return
        if (!prepared) return

        try {
            val safePosition = position.coerceIn(0L, videoDuration.toLong())
            player.seekTo(safePosition.toInt())
            showControls()
        } catch (_: Exception) {
        }
    }

    private fun adjustBrightnessOrVolume(delta: Float, screenHeight: Int) {
        val fraction = -delta / max(1, screenHeight).toFloat()

        if (brightnessGesture) {
            val newBrightness =
                (initialBrightness + fraction * 1.8f).coerceIn(0.02f, 1f)

            val params = window.attributes
            params.screenBrightness = newBrightness
            window.attributes = params
        } else {
            val change = (fraction * maximumVolume * 2.5f).toInt()
            val newVolume = (initialVolume + change)
                .coerceIn(0, maximumVolume)

            audioManager.setStreamVolume(
                AudioManager.STREAM_MUSIC,
                newVolume,
                0
            )
        }
    }

    private fun formatTime(milliseconds: Int): String {
        val totalSeconds = max(0, milliseconds / 1000)
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60

        return if (hours > 0) {
            String.format("%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format("%02d:%02d", minutes, seconds)
        }
    }

    private fun exitViewer() {
        handler.removeCallbacks(hideRunnable)
        handler.removeCallbacks(progressRunnable)

        viewerOpen = false
        releaseVideoPlayer()

        controls = null
        playButton = null
        timeline = null
        elapsedLabel = null
        remainingLabel = null
        viewerMessage = null

        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE

        val params = window.attributes
        params.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        window.attributes = params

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

    override fun onPause() {
        super.onPause()

        try {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
                updatePlayButton()
            }
        } catch (_: Exception) {
        }

        handler.removeCallbacks(hideRunnable)
        handler.removeCallbacks(progressRunnable)
    }

    override fun onResume() {
        super.onResume()

        if (viewerOpen && prepared && mediaPlayer?.isPlaying == true) {
            handler.post(progressRunnable)
            scheduleHide()
        }
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (viewerOpen) {
            exitViewer()
        } else if (currentPage != "Home") {
            showPage("Home")
        } else {
            super.onBackPressed()
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(hideRunnable)
        handler.removeCallbacks(progressRunnable)
        viewerOpen = false
        releaseVideoPlayer()
        executor.shutdownNow()
        super.onDestroy()
    }

    inner class TimelineView(context: android.content.Context) : View(context) {

        private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(65, 75, 100)
            style = Paint.Style.FILL
        }

        private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            style = Paint.Style.FILL
        }

        private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x553BBEFF
            style = Paint.Style.FILL
        }

        private val knobPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }

        private var durationMs = 1L
        private var progressMs = 0L
        private var dragging = false

        var onSeek: ((Long) -> Unit)? = null

        fun setDuration(value: Long) {
            durationMs = max(1L, value)
            invalidate()
        }

        fun setProgress(value: Long) {
            if (!dragging) {
                progressMs = value.coerceIn(0L, durationMs)
                invalidate()
            }
        }

        private fun positionFromX(x: Float): Long {
            val left = dp(12).toFloat()
            val right = width - dp(12).toFloat()
            val usable = max(1f, right - left)
            val fraction = ((x - left) / usable).coerceIn(0f, 1f)
            return (durationMs * fraction).toLong()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val left = dp(12).toFloat()
            val right = width - dp(12).toFloat()
            val centerY = height / 2f
            val trackHeight = dp(4).toFloat()
            val usable = max(1f, right - left)

            val fraction =
                (progressMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)

            val progressX = left + usable * fraction

            canvas.drawRoundRect(
                RectF(left, centerY - trackHeight / 2,
                    right, centerY + trackHeight / 2),
                trackHeight,
                trackHeight,
                trackPaint
            )

            canvas.drawRoundRect(
                RectF(left, centerY - trackHeight / 2,
                    progressX, centerY + trackHeight / 2),
                trackHeight,
                trackHeight,
                progressPaint
            )

            canvas.drawCircle(
                progressX,
                centerY,
                dp(10).toFloat(),
                glowPaint
            )

            canvas.drawCircle(
                progressX,
                centerY,
                dp(5).toFloat(),
                knobPaint
            )
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    dragging = true
                    progressMs = positionFromX(event.x)
                    invalidate()
                    parent?.requestDisallowInterceptTouchEvent(true)
                    return true
                }

                MotionEvent.ACTION_MOVE -> {
                    if (dragging) {
                        progressMs = positionFromX(event.x)
                        invalidate()
                    }
                    return true
                }

                MotionEvent.ACTION_UP -> {
                    if (dragging) {
                        progressMs = positionFromX(event.x)
                        dragging = false
                        invalidate()
                        onSeek?.invoke(progressMs)
                    }
                    performClick()
                    return true
                }

                MotionEvent.ACTION_CANCEL -> {
                    dragging = false
                    return true
                }
            }
            return true
        }

        override fun performClick(): Boolean {
            super.performClick()
            return true
        }
    }
}
