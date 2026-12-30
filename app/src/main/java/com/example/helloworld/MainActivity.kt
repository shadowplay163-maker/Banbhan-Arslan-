
package com.example.helloworld

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.MediaController
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.widget.VideoView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout

    private val bg = Color.rgb(13, 13, 20)
    private val cardBg = Color.rgb(28, 28, 42)
    private val accent = Color.rgb(185, 165, 255)
    private val white = Color.WHITE
    private val muted = Color.rgb(155, 153, 175)

    private val permissionCode = 100

    private var selectedFolder = "All media"

    data class MediaItem(
        val id: Long,
        val uri: Uri,
        val isVideo: Boolean,
        val dateAdded: Long,
        val folder: String
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(bg)

        content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(24, 28, 24, 20)

        val scroll = ScrollView(this)
        scroll.addView(content)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        val nav = LinearLayout(this)
        nav.orientation = LinearLayout.HORIZONTAL
        nav.gravity = Gravity.CENTER
        nav.setBackgroundColor(cardBg)

        root.addView(
            nav,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                68
            )
        )

        setContentView(root)

        showHome()

        val tabs = listOf("Home", "Gallery", "Studio", "Player", "Safe")

        for (tab in tabs) {
            val button = TextView(this)

            button.text = tab
            button.textSize = 11f
            button.setTextColor(accent)
            button.gravity = Gravity.CENTER
            button.setPadding(4, 8, 4, 8)

            nav.addView(
                button,
                LinearLayout.LayoutParams(0, 68, 1f)
            )

            button.setOnClickListener {
                when (tab) {
                    "Home" -> showHome()
                    "Gallery" -> openGallery()
                    "Studio" -> showPage(
                        "Banbhan Studio",
                        "Your video editing workspace."
                    )
                    "Player" -> openGallery()
                    "Safe" -> showPage(
                        "Safe Folder",
                        "Your private media space."
                    )
                }
            }
        }
    }

    private fun openGallery() {
        val permission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.READ_EXTERNAL_STORAGE
        )

        if (permission == PackageManager.PERMISSION_GRANTED) {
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

        if (requestCode == permissionCode) {
            if (
                grantResults.isNotEmpty() &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED
            ) {
                showGallery()
            } else {
                Toast.makeText(
                    this,
                    "Gallery permission is needed.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun showGallery() {
        content.removeAllViews()

        addText("BANBHAN", 14f, accent, true)
        addSpace(20)
        addText("Your Gallery", 28f, white, true)
        addSpace(8)
        addText(
            "Browse photos and videos by folder",
            14f,
            muted,
            false
        )
        addSpace(16)

        val mediaItems = loadMedia()

        if (mediaItems.isEmpty()) {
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
            mediaItems.map { it.folder }.distinct().sorted()
        )

        for (folder in folders) {
            val folderButton = TextView(this)

            folderButton.text = folder
            folderButton.textSize = 13f
            folderButton.setTextColor(
                if (folder == selectedFolder) bg else white
            )
            folderButton.gravity = Gravity.CENTER
            folderButton.setPadding(18, 12, 18, 12)

            val shape = GradientDrawable()
            shape.cornerRadius = 40f
            shape.setColor(
                if (folder == selectedFolder) accent else cardBg
            )

            folderButton.background = shape

            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.rightMargin = 10

            folderRow.addView(folderButton, params)

            folderButton.setOnClickListener {
                selectedFolder = folder
                showGallery()
            }
        }

        folderScroll.addView(folderRow)

        content.addView(
            folderScroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        addSpace(16)

        val filteredItems =
            if (selectedFolder == "All media") {
                mediaItems
            } else {
                mediaItems.filter {
                    it.folder == selectedFolder
                }
            }

        addText(
            "$selectedFolder (${filteredItems.size})",
            16f,
            white,
            true
        )

        addSpace(12)

        val grid = GridLayout(this)
        grid.columnCount = 3

        val screenWidth = resources.displayMetrics.widthPixels
        val itemSize = (screenWidth - 48) / 3

        for (item in filteredItems) {
            val imageView = ImageView(this)

            imageView.scaleType = ImageView.ScaleType.CENTER_CROP
            imageView.setBackgroundColor(cardBg)

            try {
                val bitmap = if (item.isVideo) {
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

                if (bitmap != null) {
                    imageView.setImageBitmap(bitmap)
                }
            } catch (e: Exception) {
                imageView.setBackgroundColor(cardBg)
            }

            val params = GridLayout.LayoutParams()
            params.width = itemSize
            params.height = itemSize
            params.setMargins(2, 2, 2, 2)

            grid.addView(imageView, params)

            imageView.setOnClickListener {
                if (item.isVideo) {
                    openVideo(item.uri)
                } else {
                    openPhoto(item.uri)
                }
            }
        }

        content.addView(grid)
    }

    private fun loadMedia(): ArrayList<MediaItem> {
        val mediaList = ArrayList<MediaItem>()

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
                MediaStore.Images.Media.DATE_ADDED,
                folderColumn
            )

            val imageCursor = contentResolver.query(
                imageUri,
                imageProjection,
                null,
                null,
                "${MediaStore.Images.Media.DATE_ADDED} DESC"
            )

            imageCursor?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(
                    MediaStore.Images.Media._ID
                )

                val dateColumn = cursor.getColumnIndexOrThrow(
                    MediaStore.Images.Media.DATE_ADDED
                )

                val folderIndex = cursor.getColumnIndexOrThrow(
                    folderColumn
                )

                var count = 0

                while (cursor.moveToNext() && count < 200) {
                    val id = cursor.getLong(idColumn)
                    val date = cursor.getLong(dateColumn)
                    val path = cursor.getString(folderIndex) ?: ""
                    val folder = getFolderName(path)

                    val uri = Uri.withAppendedPath(
                        imageUri,
                        id.toString()
                    )

                    mediaList.add(
                        MediaItem(
                            id,
                            uri,
                            false,
                            date,
                            folder
                        )
                    )

                    count++
                }
            }
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Unable to load photos.",
                Toast.LENGTH_SHORT
            ).show()
        }

        try {
            val videoUri =
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI

            val videoProjection = arrayOf(
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.DATE_ADDED,
                folderColumn
            )

            val videoCursor = contentResolver.query(
                videoUri,
                videoProjection,
                null,
                null,
                "${MediaStore.Video.Media.DATE_ADDED} DESC"
            )

            videoCursor?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(
                    MediaStore.Video.Media._ID
                )

                val dateColumn = cursor.getColumnIndexOrThrow(
                    MediaStore.Video.Media.DATE_ADDED
                )

                val folderIndex = cursor.getColumnIndexOrThrow(
                    folderColumn
                )

                var count = 0

                while (cursor.moveToNext() && count < 200) {
                    val id = cursor.getLong(idColumn)
                    val date = cursor.getLong(dateColumn)
                    val path = cursor.getString(folderIndex) ?: ""
                    val folder = getFolderName(path)

                    val uri = Uri.withAppendedPath(
                        videoUri,
                        id.toString()
                    )

                    mediaList.add(
                        MediaItem(
                            id,
                            uri,
                            true,
                            date,
                            folder
                        )
                    )

                    count++
                }
            }
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Unable to load videos.",
                Toast.LENGTH_SHORT
            ).show()
        }

        mediaList.sortByDescending { it.dateAdded }

        return mediaList
    }

    private fun getFolderName(path: String): String {
        val cleanedPath = path.trimEnd('/')

        return if (cleanedPath.isEmpty()) {
            "Other"
        } else {
            cleanedPath.substringAfterLast('/')
        }
    }

    private fun openPhoto(uri: Uri) {
        content.removeAllViews()

        addBackButton("← Back to Gallery") {
            showGallery()
        }

        addText("Banbhan Photo Viewer", 24f, white, true)
        addSpace(12)

        val imageView = ImageView(this)
        imageView.setImageURI(uri)
        imageView.scaleType = ImageView.ScaleType.FIT_CENTER

        content.addView(
            imageView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(500)
            )
        )
    }

    private fun openVideo(uri: Uri) {
        content.removeAllViews()

        addBackButton("← Back to Gallery") {
            showGallery()
        }

        addText("Banbhan Video Player", 24f, white, true)
        addSpace(12)

        val videoView = VideoView(this)

        val controller = MediaController(this)
        controller.setAnchorView(videoView)
        videoView.setMediaController(controller)

        videoView.setVideoURI(uri)

        content.addView(
            videoView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(420)
            )
        )

        videoView.setOnPreparedListener {
            videoView.start()
        }

        videoView.setOnErrorListener { _, _, _ ->
            Toast.makeText(
                this,
                "This video format could not be played.",
                Toast.LENGTH_LONG
            ).show()
            true
        }
    }

    private fun addBackButton(
        label: String,
        action: () -> Unit
    ) {
        val button = TextView(this)

        button.text = label
        button.textSize = 16f
        button.setTextColor(accent)
        button.setPadding(0, 8, 0, 16)

        content.addView(button)

        button.setOnClickListener {
            action()
        }
    }

    private fun showHome() {
        content.removeAllViews()

        addText("BANBHAN", 14f, accent, true)
        addText("Your media universe.", 28f, white, true)

        addSpace(28)

        addText("EXPLORE", 12f, muted, true)
        addSpace(12)

        addCard(
            "▣  Your Gallery",
            "Memories, organized beautifully"
        ) {
            openGallery()
        }

        addCard(
            "▶  Banbhan Studio",
            "Create something amazing"
        ) {
            showPage(
                "Banbhan Studio",
                "Your video editing workspace."
            )
        }

        addCard(
            "🔒  Safe Folder",
            "Your private space"
        ) {
            showPage(
                "Safe Folder",
                "Your private media space."
            )
        }

        addSpace(28)

        addText("RECENTLY PLAYED", 12f, muted, true)
        addSpace(12)

        addCard(
            "No media played yet",
            "Your recent videos will appear here"
        )
    }

    private fun showPage(
        title: String,
        message: String
    ) {
        content.removeAllViews()

        addText("BANBHAN", 14f, accent, true)
        addSpace(30)

        addText(title, 28f, white, true)
        addSpace(16)

        addText(message, 16f, muted, false)
        addSpace(30)

        addCard(
            "Coming Soon",
            "This feature will be added in the next update."
        )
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

        if (bold) {
            view.typeface = Typeface.DEFAULT_BOLD
        }

        content.addView(view)
    }

    private fun addSpace(height: Int) {
        val space = View(this)

        content.addView(
            space,
            LinearLayout.LayoutParams(1, height)
        )
    }

    private fun addCard(
        title: String,
        subtitle: String,
        onClick: (() -> Unit)? = null
    ) {
        val card = LinearLayout(this)

        card.orientation = LinearLayout.VERTICAL
        card.setPadding(18, 18, 18, 18)

        val shape = GradientDrawable()
        shape.setColor(cardBg)
        shape.cornerRadius = 32f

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

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        params.bottomMargin = 14

        content.addView(card, params)

        if (onClick != null) {
            card.setOnClickListener {
                onClick()
            }
        }
    }

    private fun dp(value: Int): Int {
        return (
            value * resources.displayMetrics.density
        ).toInt()
    }
}
