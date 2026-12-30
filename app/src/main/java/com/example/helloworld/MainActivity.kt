
package com.example.helloworld

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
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

    data class MediaItem(
        val id: Long,
        val uri: Uri,
        val isVideo: Boolean,
        val dateAdded: Long
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(bg)

        content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(24, 28, 24, 20)

        val scroll = android.widget.ScrollView(this)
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
                    "Player" -> showPage(
                        "Banbhan Player",
                        "Your music and video player."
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
            if (grantResults.isNotEmpty() &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED
            ) {
                showGallery()
            } else {
                Toast.makeText(
                    this,
                    "Gallery permission is needed to show your media.",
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
        addText("Photos and videos on your phone", 14f, muted, false)
        addSpace(20)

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

        val grid = GridLayout(this)
        grid.columnCount = 3

        val screenWidth = resources.displayMetrics.widthPixels
        val itemSize = (screenWidth - 48) / 3

        for (item in mediaItems) {
            val imageView = ImageView(this)

            imageView.scaleType = ImageView.ScaleType.CENTER_CROP
            imageView.setBackgroundColor(cardBg)

            try {
                if (item.isVideo) {
                    @Suppress("DEPRECATION")
                    imageView.setImageBitmap(
                        MediaStore.Video.Thumbnails.getThumbnail(
                            contentResolver,
                            item.id,
                            MediaStore.Video.Thumbnails.MINI_KIND,
                            null
                        )
                    )
                } else {
                    @Suppress("DEPRECATION")
                    imageView.setImageBitmap(
                        MediaStore.Images.Thumbnails.getThumbnail(
                            contentResolver,
                            item.id,
                            MediaStore.Images.Thumbnails.MINI_KIND,
                            null
                        )
                    )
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
                try {
                    val intent = Intent(Intent.ACTION_VIEW)
                    intent.setDataAndType(
                        item.uri,
                        if (item.isVideo) "video/*" else "image/*"
                    )
                    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    startActivity(intent)
                } catch (e: Exception) {
                    Toast.makeText(
                        this,
                        "Unable to open this media.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        content.addView(grid)
    }

    private fun loadMedia(): ArrayList<MediaItem> {
        val mediaList = ArrayList<MediaItem>()

        val imageUri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI

        val imageProjection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DATE_ADDED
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

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                val date = cursor.getLong(dateColumn)

                val uri = Uri.withAppendedPath(
                    imageUri,
                    id.toString()
                )

                mediaList.add(
                    MediaItem(id, uri, false, date)
                )
            }
        }

        val videoUri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI

        val videoProjection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DATE_ADDED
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

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                val date = cursor.getLong(dateColumn)

                val uri = Uri.withAppendedPath(
                    videoUri,
                    id.toString()
                )

                mediaList.add(
                    MediaItem(id, uri, true, date)
                )
            }
        }

        mediaList.sortByDescending { it.dateAdded }

        return mediaList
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
        )

        addCard(
            "🔒  Safe Folder",
            "Your private space"
        )

        addSpace(28)
        addText("RECENTLY PLAYED", 12f, muted, true)
        addSpace(12)

        addCard(
            "No media played yet",
            "Your recent videos will appear here"
        )
    }

    private fun showPage(title: String, message: String) {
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

        if (onClick != null) {
    card.setOnClickListener {
        onClick()
    }
        }
