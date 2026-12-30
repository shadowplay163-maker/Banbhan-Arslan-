
package com.example.helloworld

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import kotlin.math.abs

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
    private var isFullscreen = false
    private var brightness = 0.5f
    private var playbackSpeed = 1f

    data class MediaItem(
        val id: Long,
        val uri: Uri,
        val isVideo: Boolean,
        val folder: String,
        val name: String
    )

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
            LinearLayout.LayoutParams(
                -1, 0, 1f
            )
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
                    "Studio" -> showPage("Banbhan Studio", "Your creative workspace.")
                    "Safe" -> showPage("Safe Folder", "Your private media space.")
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
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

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
            if (Build.VERSION.SDK_INT >= 29)
                MediaStore.MediaColumns.RELATIVE_PATH
            else
                MediaStore.MediaColumns.DATA

        try {
            val imageUri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI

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

                val folderIndex = cursor.getColumnIndexOrThrow(folderColumn)

                var count = 0

                while (cursor.moveToNext() && count < 300) {
                    val id = cursor.getLong(idColumn)
                    val name = cursor.getString(nameColumn) ?: "Photo"
                    val path = cursor.getString(folderIndex) ?: ""
                    val folder = path.trimEnd('/').substringAfterLast('/')

                    list.add(
                        MediaItem(
                            id,
                            Uri.withAppendedPath(imageUri, id.toString()),
                            false,
                            if (folder.isEmpty()) "Other" else folder,
                            name
                        )
                    )

                    count++
                }
            }
        } catch (_: Exception) {}

        try {
            val videoUri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI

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

                val folderIndex = cursor.getColumnIndexOrThrow(folderColumn)

                var count = 0

                while (cursor.moveToNext() && count < 300) {
                    val id = cursor.getLong(idColumn)
                    val name = cursor.getString(nameColumn) ?: "Video"
                    val path = cursor.getString(folderIndex) ?: ""
                    val folder = path.trimEnd('/').substringAfterLast('/')

                    list.add(
                        MediaItem(
                            id,
                            Uri.withAppendedPath(videoUri, id.toString()),
                            true,
                            if (folder.isEmpty()) "Other" else folder,
                            name
                        )
                    )

                    count++
                }
            }
        } catch (_: Exception) {}

        return list
    }

    private fun showGallery() {
        content.removeAllViews()

        addText("BANBHAN GALLERY", 14f, accent, true)
        addSpace(12)
        addText("Your Memories", 28f, white, true)
        addSpace(12)

        mediaList = loadMedia()

        if (mediaList.isEmpty()) {
            addText("No photos or videos found.", 16f, muted, false)
            return
        }

        val folderScroll = HorizontalScrollView(this)
        folderScroll.isHorizontalScrollBarEnabled = false

        val folderRow = LinearLayout(this)
        folderRow.orientation = LinearLayout.HORIZONTAL

        val folders = mutableListOf("All media")
        folders.addAll(mediaList.map { it.folder }.distinct().sorted())

        for (folder in folders) {
            val button = TextView(this)
            button.text = folder
            button.textSize = 13f
            button.setPadding(18, 12, 18, 12)
            button.setTextColor(if (folder == selectedFolder) bg else white)

            val shape = GradientDrawable()
            shape.cornerRadius = 40f
            shape.setColor(if (folder == selectedFolder) accent else cardBg)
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

        val filtered = if (selectedFolder == "All media") {
            mediaList
        } else {
            mediaList.filter { it.folder == selectedFolder }
        }

        addText("${selectedFolder} (${filtered.size})", 16f, white, true)
        addSpace(10)

        val grid = GridLayout(this)
        grid.columnCount = 3

        val size = (resources.displayMetrics.widthPixels - 50) / 3

        for (item in filtered) {
            val image = ImageView(this)
            image.scaleType = ImageView.ScaleType.CENTER_CROP
            image.setBackgroundColor(cardBg)

            try {
                val bitmap: Bitmap? =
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

                if (bitmap != null) image.setImageBitmap(bitmap)
            } catch (_: Exception) {}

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

        content.addView(image, LinearLayout.LayoutParams(-1, dp(450)))

        addSpace(14)
        addText(item.name, 14f, muted, false)
        addSpace(12)

        val controls = LinearLayout(this)
        controls.gravity = Gravity.CENTER

        addControl(controls, "Previous") {
            currentIndex =
                (currentIndex - 1 + mediaList.size) % mediaList.size
            showPhotoViewer()
        }

        addControl(controls, "Rotate") {
            image.rotation = (image.rotation + 90f) % 360f
        }

        addControl(controls, "Next") {
            currentIndex = (currentIndex + 1) % mediaList.size
            showPhotoViewer()
        }

        addControl(controls, "Share") {
            shareMedia(item.uri, "image/*")
        }

        content.addView(controls)
    }

    private fun showVideoPlayer() {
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

        val controller = MediaController(this)
        controller.setAnchorView(video)
        video.setMediaController(controller)
        video.setVideoURI(item.uri)

        video.setOnPreparedListener {
            it.setPlaybackSpeed(playbackSpeed)
            video.start()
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

        val controls = LinearLayout(this)
        controls.gravity = Gravity.CENTER
        controls.orientation = LinearLayout.HORIZONTAL

        addControl(controls, "Previous") {
            playNextVideo(-1)
        }

        addControl(controls, "Play/Pause") {
            if (video.isPlaying) video.pause() else video.start()
        }

        addControl(controls, "Next") {
            playNextVideo(1)
        }

        content.addView(controls)

        addSpace(12)

        val speedRow = LinearLayout(this)
        speedRow.gravity = Gravity.CENTER

        for (speed in listOf(0.5f, 1f, 1.5f, 2f)) {
            addControl(speedRow, "${speed}x") {
                playbackSpeed = speed

                if (Build.VERSION.SDK_INT >= 23) {
                    videoView?.setOnPreparedListener {
                        it.setPlaybackSpeed(playbackSpeed)
                        video.start()
                    }
                    try {
                        videoView?.setPlaybackSpeed(speed)
                    } catch (_: Exception) {}
                }

                Toast.makeText(
                    this,
                    "Speed: ${speed}x",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        content.addView(speedRow)

        addSpace(12)

        val displayControls = LinearLayout(this)
        displayControls.gravity = Gravity.CENTER

        addControl(displayControls, "Brightness -") {
            brightness = (brightness - 0.1f).coerceAtLeast(0.05f)
            setBrightness(brightness)
        }

        addControl(displayControls, "Brightness +") {
            brightness = (brightness + 0.1f).coerceAtMost(1f)
            setBrightness(brightness)
        }

        addControl(displayControls, "Volume -") {
            changeVolume(-1)
        }

        addControl(displayControls, "Volume +") {
            changeVolume(1)
        }

        content.addView(displayControls)

        addSpace(16)

        addText("PLAYLIST • Tap to play", 16f, accent, true)
        addSpace(8)

        for (index in mediaList.indices) {
            val playlistItem = mediaList[index]

            if (playlistItem.isVideo) {
                val row = TextView(this)

                row.text = (if (index == currentIndex) "▶  " else "   ") +
                    playlistItem.name

                row.textSize = 14f
                row.setTextColor(
                    if (index == currentIndex) accent else white
                )

                row.setPadding(12, 16, 12, 16)
                row.setBackgroundColor(cardBg)

                val params = LinearLayout.LayoutParams(-1, -2)
                params.bottomMargin = 5
                content.addView(row, params)

                row.setOnClickListener {
                    currentIndex = index
                    showVideoPlayer()
                }
            }
        }

        addSpace(10)

        addControl(content, "Share Video") {
            shareMedia(item.uri, "video/*")
        }
    }

    private fun playNextVideo(direction: Int) {
        if (mediaList.isEmpty()) return

        var index = currentIndex

        do {
            index = (index + direction + mediaList.size) % mediaList.size
        } while (!mediaList[index].isVideo && index != currentIndex)

        if (mediaList[index].isVideo) {
            currentIndex = index
            showVideoPlayer()
        }
    }

    private fun setBrightness(value: Float) {
        val params = window.attributes
        params.screenBrightness = value
        window.attributes = params
    }

    private fun changeVolume(direction: Int) {
        val audio = getSystemService(AUDIO_SERVICE) as AudioManager

        audio.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            if (direction > 0)
                AudioManager.ADJUST_RAISE
            else
                AudioManager.ADJUST_LOWER,
            AudioManager.FLAG_SHOW_UI
        )
    }

    private fun shareMedia(uri: Uri, type: String) {
        val intent = Intent(Intent.ACTION_SEND)
        intent.type = type
        intent.putExtra(Intent.EXTRA_STREAM, uri)
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

        startActivity(Intent.createChooser(intent, "Share with"))
    }

    private fun showHome() {
        content.removeAllViews()

        addText("BANBHAN", 14f, accent, true)
        addSpace(12)

        addText("Your Media Universe", 28f, white, true)
        addSpace(24)

        addCard("Your Gallery", "Browse your photos and videos") {
            openGallery()
        }

        addCard("Banbhan Studio", "Your editing workspace") {
            showPage("Banbhan Studio", "Your creative workspace.")
        }

        addCard("Safe Folder", "Your private media space") {
            showPage("Safe Folder", "Your private media space.")
        }
    }

    private fun showPage(title: String, message: String) {
        content.removeAllViews()

        addText("BANBHAN", 14f, accent, true)
        addSpace(24)
        addText(title, 28f, white, true)
        addSpace(12)
        addText(message, 16f, muted, false)
        addSpace(20)
        addText("Coming Soon", 18f, accent, true)
    }

    private fun addBackButton(action: () -> Unit) {
        val button = TextView(this)
        button.text = "← Back to Gallery"
        button.textSize = 16f
        button.setTextColor(accent)
        button.setPadding(0, 8, 0, 16)

        content.addView(button)

        button.setOnClickListener { action() }
    }

    private fun addControl(
        parent: LinearLayout,
        label: String,
        action: () -> Unit
    ) {
        val button = TextView(this)
        button.text = label
        button.textSize = 12f
        button.gravity = Gravity.CENTER
        button.setTextColor(white)
        button.setPadding(10, 14, 10, 14)

        val shape = GradientDrawable()
        shape.setColor(cardBg)
        shape.cornerRadius = 22f
        button.background = shape

        val params = LinearLayout.LayoutParams(-2, -2)
        params.setMargins(4, 4, 4, 4)

        parent.addView(button, params)

        button.setOnClickListener { action() }
    }

    private fun addCard(
        title: String,
        subtitle: String,
        action: () -> Unit
    ) {
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.setPadding(18, 18, 18, 18)

        val shape = GradientDrawable()
        shape.setColor(cardBg)
        shape.cornerRadius = 28f
        card.background = shape

        val titleView = TextView(this)
        titleView.text = title
        titleView.textSize = 18f
        titleView.setTextColor(white)
        titleView.typeface = Typeface.DEFAULT_BOLD

        val subtitleView = TextView(this)
        subtitleView.text = subtitle
        subtitleView.textSize = 13f
        subtitleView.setTextColor(muted)

        card.addView(titleView)
        card.addView(subtitleView)

        val params = LinearLayout.LayoutParams(-1, -2)
        params.bottomMargin = 12

        content.addView(card, params)

        card.setOnClickListener { action() }
    }

    private fun addText(
        text: String,
        size: Float,
        color: Int,
        bold: Boolean
    ) {
        val view = TextView(this)
        view.text = text
        view.textSize = size
        view.setTextColor(color)

        if (bold) view.typeface = Typeface.DEFAULT_BOLD

        content.addView(view)
    }

    private fun addSpace(height: Int) {
        val space = View(this)
        content.addView(space, LinearLayout.LayoutParams(1, height))
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
