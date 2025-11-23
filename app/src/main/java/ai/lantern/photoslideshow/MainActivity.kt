package ai.lantern.photoslideshow

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.Window
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import ai.lantern.photoslideshow.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: SharedPreferences
    private val imageUris = mutableListOf<Uri>()
    private var currentImageIndex = 0
    private val handler = Handler(Looper.getMainLooper())
    private var slideShowInterval = 15000L // Default 15 seconds (will be loaded from settings)
    private var isTransitioning = false
    private var currentImageView: ImageView? = null
    private var nextImageView: ImageView? = null
    private lateinit var gestureDetector: GestureDetector
    private var scheduledRunnable: Runnable? = null
    private var mediaPlayer: MediaPlayer? = null
    private var musicFadeHandler: Handler? = null
    
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            loadGalleryImages()
        } else {
            showMessage(getString(R.string.permission_denied))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize SharedPreferences
        prefs = getSharedPreferences(SettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
        
        // Initialize music handler (before loadSettings which may start music)
        musicFadeHandler = Handler(Looper.getMainLooper())

        // Load settings
        loadSettings()

        // Setup settings button
        binding.settingsButton.setOnClickListener {
            val intent = Intent(this, SettingsActivity::class.java)
            startActivity(intent)
        }

        // Initialize image views for transitions
        currentImageView = binding.imageView
        nextImageView = binding.imageViewTransition
        currentImageView?.alpha = 1f
        nextImageView?.alpha = 0f

        // Setup swipe gesture detection
        setupGestureDetector()

        // Enable fullscreen and immersive mode
        setupFullscreen()
        
        // Keep screen on during slideshow
        keepScreenOn()

        // Check and request permission
        checkAndRequestPermission()
    }
    
    private fun setupGestureDetector() {
        gestureDetector = GestureDetector(this, object : GestureDetector.OnGestureListener {
            override fun onDown(e: MotionEvent): Boolean = true
            
            override fun onShowPress(e: MotionEvent) {}
            
            override fun onSingleTapUp(e: MotionEvent): Boolean = false
            
            override fun onScroll(
                e2: MotionEvent?,
                p1: MotionEvent,
                distanceY: Float,
                p3: Float
            ): Boolean = false
            
            override fun onLongPress(e: MotionEvent) {}
            
            override fun onFling(
                e1: MotionEvent?,
                e2: MotionEvent,
                velocityX: Float,
                velocityY: Float
            ): Boolean {
                if (imageUris.isEmpty() || isTransitioning || e1 == null) return false
                
                val deltaX = e2.x - e1.x
                val deltaY = e2.y - e1.y
                
                // Check if horizontal swipe is dominant
                if (Math.abs(deltaX) > Math.abs(deltaY) && Math.abs(deltaX) > 100) {
                    if (deltaX > 0) {
                        // Swipe right - previous image
                        goToPreviousImage()
                    } else {
                        // Swipe left - next image
                        goToNextImage()
                    }
                    return true
                }
                return false
            }
        })
        
        // Set touch listener on the root layout
        binding.root.setOnTouchListener { _, event ->
            gestureDetector.onTouchEvent(event) || false
        }
    }
    
    private fun goToNextImage() {
        if (imageUris.isEmpty() || isTransitioning) return
        
        // Cancel scheduled next image
        scheduledRunnable?.let { handler.removeCallbacks(it) }
        
        // Move to next image
        currentImageIndex++
        if (currentImageIndex >= imageUris.size) {
            // Loop back to start and reshuffle
            imageUris.shuffle()
            currentImageIndex = 0
        }
        
        displayCurrentImage()
        
        // Reschedule next automatic transition
        scheduleNextImage()
    }
    
    private fun goToPreviousImage() {
        if (imageUris.isEmpty() || isTransitioning) return
        
        // Cancel scheduled next image
        scheduledRunnable?.let { handler.removeCallbacks(it) }
        
        // Move to previous image
        currentImageIndex--
        if (currentImageIndex < 0) {
            // Loop to end
            currentImageIndex = imageUris.size - 1
        }
        
        displayCurrentImage()
        
        // Reschedule next automatic transition
        scheduleNextImage()
    }

    private fun loadSettings() {
        // Load display duration (default 15 seconds)
        val durationSeconds = prefs.getInt(
            SettingsActivity.KEY_DISPLAY_DURATION,
            SettingsActivity.DEFAULT_DURATION
        )
        slideShowInterval = (durationSeconds * 1000).toLong()
        
        // Load and apply music settings
        val musicEnabled = prefs.getBoolean(SettingsActivity.KEY_MUSIC_ENABLED, false)
        if (musicEnabled) {
            startMusic()
        } else {
            stopMusic()
        }
    }
    
    private fun startMusic() {
        if (mediaPlayer?.isPlaying == true) return
        
        try {
            // Release existing player if any
            stopMusic()
            
            // Try to create MediaPlayer - will return null if resource doesn't exist
            val player = MediaPlayer.create(this, R.raw.background_music)
            if (player == null) {
                // Music file doesn't exist - silently fail
                return
            }
            
            mediaPlayer = player
            player.isLooping = true
            
            // Set volume from settings
            val volume = prefs.getInt(
                SettingsActivity.KEY_MUSIC_VOLUME,
                SettingsActivity.DEFAULT_MUSIC_VOLUME
            )
            val volumeFloat = (volume / 100f)
            
            // Fade in
            player.setVolume(0f, 0f)
            player.start()
            fadeInMusic(volumeFloat)
        } catch (e: Exception) {
            // Music file not found or error - silently fail
            mediaPlayer = null
        }
    }
    
    private fun stopMusic() {
        mediaPlayer?.let { player ->
            if (player.isPlaying) {
                fadeOutMusic {
                    player.stop()
                    player.release()
                }
            } else {
                player.release()
            }
        }
        mediaPlayer = null
    }
    
    private fun fadeInMusic(targetVolume: Float, currentVolume: Float = 0f, step: Float = 0.05f) {
        mediaPlayer?.let { player ->
            if (currentVolume < targetVolume) {
                val newVolume = (currentVolume + step).coerceAtMost(targetVolume)
                player.setVolume(newVolume, newVolume)
                musicFadeHandler?.postDelayed({
                    fadeInMusic(targetVolume, newVolume, step)
                }, 50)
            }
        }
    }
    
    private fun fadeOutMusic(currentVolume: Float = 1f, step: Float = 0.05f, onComplete: () -> Unit = {}) {
        mediaPlayer?.let { player ->
            if (currentVolume > 0f) {
                val newVolume = (currentVolume - step).coerceAtLeast(0f)
                player.setVolume(newVolume, newVolume)
                musicFadeHandler?.postDelayed({
                    fadeOutMusic(newVolume, step, onComplete)
                }, 50)
            } else {
                onComplete()
            }
        } ?: onComplete()
    }
    
    private fun updateMusicVolume() {
        mediaPlayer?.let { player ->
            val volume = prefs.getInt(
                SettingsActivity.KEY_MUSIC_VOLUME,
                SettingsActivity.DEFAULT_MUSIC_VOLUME
            )
            val volumeFloat = (volume / 100f)
            player.setVolume(volumeFloat, volumeFloat)
        }
    }

    private fun setupFullscreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.insetsController?.let { controller ->
                controller.hide(WindowInsets.Type.systemBars())
                controller.systemBarsBehavior = 
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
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
    }

    private fun keepScreenOn() {
        // Keep screen on while activity is visible
        // This prevents device from sleeping during slideshow
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun checkAndRequestPermission() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        when {
            ContextCompat.checkSelfPermission(
                this,
                permission
            ) == PackageManager.PERMISSION_GRANTED -> {
                loadGalleryImages()
            }
            else -> {
                permissionLauncher.launch(permission)
            }
        }
    }

    private fun loadGalleryImages() {
        binding.progressBar.visibility = View.VISIBLE
        binding.messageText.visibility = View.GONE

        Thread {
            try {
                val images = fetchAllImages()
                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    if (images.isEmpty()) {
                        showMessage(getString(R.string.no_images_found))
                    } else {
                        imageUris.clear()
                        imageUris.addAll(images)
                        imageUris.shuffle() // Randomize the order
                        startSlideshow()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    showMessage("Error loading images: ${e.message}")
                }
            }
        }.start()
    }

    private fun fetchAllImages(): List<Uri> {
        val images = mutableListOf<Uri>()
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_ADDED
        )

        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"

        val cursor: Cursor? = contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            sortOrder
        )

        cursor?.use {
            val idColumn = it.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            
            while (it.moveToNext()) {
                val id = it.getLong(idColumn)
                val contentUri = Uri.withAppendedPath(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    id.toString()
                )
                images.add(contentUri)
            }
        }

        return images
    }

    private fun startSlideshow() {
        if (imageUris.isEmpty()) return

        currentImageIndex = 0
        displayFirstImage()
        scheduleNextImage()
    }
    
    private fun displayFirstImage() {
        if (imageUris.isEmpty()) return
        
        val imageUri = imageUris[0]
        
        // Load first image without transition
        currentImageView?.let { imageView ->
            Glide.with(this)
                .load(imageUri)
                .fitCenter()
                .into(imageView)
            imageView.alpha = 1f
        }
        
        // Update counter
        binding.imageCounter.text = "1 / ${imageUris.size}"
        binding.imageCounter.visibility = View.VISIBLE
    }

    private fun displayCurrentImage() {
        if (currentImageIndex >= imageUris.size) {
            // Loop back to start and reshuffle
            imageUris.shuffle()
            currentImageIndex = 0
        }

        val imageUri = imageUris[currentImageIndex]
        
        // Update counter
        binding.imageCounter.text = "${currentImageIndex + 1} / ${imageUris.size}"
        binding.imageCounter.visibility = View.VISIBLE
        
        // Perform crossfade transition
        transitionToNextImage(imageUri)
    }
    
    private fun transitionToNextImage(imageUri: Uri) {
        if (isTransitioning) return
        
        isTransitioning = true
        
        // Swap image views
        val fadeOut = currentImageView
        val fadeIn = nextImageView
        
        // Load new image into the fade-in ImageView
        fadeIn?.visibility = View.VISIBLE
        Glide.with(this)
            .load(imageUri)
            .fitCenter()
            .into(fadeIn!!)
        
        // Create fade animations
        val fadeOutAnim = ObjectAnimator.ofFloat(fadeOut, "alpha", 1f, 0f)
        fadeOutAnim.duration = 800 // 800ms fade duration
        
        val fadeInAnim = ObjectAnimator.ofFloat(fadeIn, "alpha", 0f, 1f)
        fadeInAnim.duration = 800
        
        // Create animator set
        val animatorSet = AnimatorSet()
        animatorSet.playTogether(fadeOutAnim, fadeInAnim)
        animatorSet.interpolator = AccelerateDecelerateInterpolator()
        
        animatorSet.addListener(object : android.animation.AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: android.animation.Animator) {
                // Swap references after animation completes
                val temp = currentImageView
                currentImageView = nextImageView
                nextImageView = temp
                
                // Reset alpha values
                currentImageView?.alpha = 1f
                nextImageView?.alpha = 0f
                nextImageView?.visibility = View.GONE
                
                isTransitioning = false
            }
        })
        
        animatorSet.start()
    }

    private fun scheduleNextImage() {
        // Cancel any existing scheduled transition
        scheduledRunnable?.let { handler.removeCallbacks(it) }
        
        // Create new runnable
        scheduledRunnable = Runnable {
            currentImageIndex++
            if (currentImageIndex >= imageUris.size) {
                // Loop back to start and reshuffle
                imageUris.shuffle()
                currentImageIndex = 0
            }
            displayCurrentImage()
            scheduleNextImage()
        }
        
        // Schedule it
        handler.postDelayed(scheduledRunnable!!, slideShowInterval)
    }

    private fun showMessage(message: String) {
        binding.messageText.text = message
        binding.messageText.visibility = View.VISIBLE
        binding.imageView.visibility = View.GONE
        binding.imageCounter.visibility = View.GONE
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        stopMusic()
        musicFadeHandler?.removeCallbacksAndMessages(null)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacksAndMessages(null)
        // Pause music when app is paused
        mediaPlayer?.pause()
    }
    
    override fun onResume() {
        super.onResume()
        setupFullscreen()
        
        // Reload settings in case they changed
        loadSettings()
        updateMusicVolume() // Update volume if changed
        
        // Resume music if it was playing
        val musicEnabled = prefs.getBoolean(SettingsActivity.KEY_MUSIC_ENABLED, false)
        if (musicEnabled && mediaPlayer != null) {
            try {
                mediaPlayer?.start()
            } catch (e: Exception) {
                // If resume fails, restart music
                startMusic()
            }
        }
        
        // Restart slideshow with new settings if images are loaded
        if (imageUris.isNotEmpty()) {
            handler.removeCallbacksAndMessages(null)
            startSlideshow()
        }
    }
}
