package ai.lantern.photoslideshow

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {

    private lateinit var prefs: SharedPreferences
    private lateinit var durationSeekBar: SeekBar
    private lateinit var durationValue: TextView
    private lateinit var galleryLocationGroup: RadioGroup
    private lateinit var closeButton: Button
    private lateinit var musicToggleButton: Button
    private lateinit var volumeSeekBar: SeekBar
    private lateinit var volumeLabel: TextView
    private lateinit var volumeValue: TextView

    companion object {
        const val PREFS_NAME = "PhotoSlideshowPrefs"
        const val KEY_DISPLAY_DURATION = "display_duration_seconds"
        const val KEY_GALLERY_LOCATION = "gallery_location"
        const val KEY_MUSIC_ENABLED = "music_enabled"
        const val KEY_MUSIC_VOLUME = "music_volume"
        const val DEFAULT_DURATION = 15
        const val DEFAULT_MUSIC_VOLUME = 50
        const val GALLERY_LOCATION_GALLERY = "gallery"
        const val GALLERY_LOCATION_ALL = "all"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        durationSeekBar = findViewById(R.id.durationSeekBar)
        durationValue = findViewById(R.id.durationValue)
        galleryLocationGroup = findViewById(R.id.galleryLocationGroup)
        closeButton = findViewById(R.id.closeButton)
        musicToggleButton = findViewById(R.id.musicToggleButton)
        volumeSeekBar = findViewById(R.id.volumeSeekBar)
        volumeLabel = findViewById(R.id.volumeLabel)
        volumeValue = findViewById(R.id.volumeValue)

        setupDurationSeekBar()
        setupGalleryLocation()
        setupMusicControls()
        setupCloseButton()
    }

    private fun setupDurationSeekBar() {
        // Load saved duration or use default (15 seconds)
        val savedDuration = prefs.getInt(KEY_DISPLAY_DURATION, DEFAULT_DURATION)
        durationSeekBar.progress = savedDuration
        updateDurationText(savedDuration)

        durationSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    val seconds = progress.coerceAtLeast(1) // Minimum 1 second
                    updateDurationText(seconds)
                    // Save immediately
                    prefs.edit().putInt(KEY_DISPLAY_DURATION, seconds).apply()
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
    }

    private fun updateDurationText(seconds: Int) {
        durationValue.text = if (seconds == 1) {
            "$seconds second"
        } else {
            "$seconds seconds"
        }
    }

    private fun setupGalleryLocation() {
        val savedLocation = prefs.getString(KEY_GALLERY_LOCATION, GALLERY_LOCATION_GALLERY)
        
        val radioGallery: RadioButton = findViewById(R.id.radioGallery)
        val radioAllImages: RadioButton = findViewById(R.id.radioAllImages)

        when (savedLocation) {
            GALLERY_LOCATION_GALLERY -> radioGallery.isChecked = true
            GALLERY_LOCATION_ALL -> radioAllImages.isChecked = true
            else -> radioGallery.isChecked = true
        }

        galleryLocationGroup.setOnCheckedChangeListener { _, checkedId ->
            val location = when (checkedId) {
                R.id.radioGallery -> GALLERY_LOCATION_GALLERY
                R.id.radioAllImages -> GALLERY_LOCATION_ALL
                else -> GALLERY_LOCATION_GALLERY
            }
            prefs.edit().putString(KEY_GALLERY_LOCATION, location).apply()
        }
    }

    private fun setupMusicControls() {
        // Load saved music settings
        val musicEnabled = prefs.getBoolean(KEY_MUSIC_ENABLED, false)
        val savedVolume = prefs.getInt(KEY_MUSIC_VOLUME, DEFAULT_MUSIC_VOLUME)
        
        // Update toggle button
        updateMusicToggleButton(musicEnabled)
        
        // Setup volume controls visibility
        if (musicEnabled) {
            volumeLabel.visibility = View.VISIBLE
            volumeSeekBar.visibility = View.VISIBLE
            volumeValue.visibility = View.VISIBLE
        } else {
            volumeLabel.visibility = View.GONE
            volumeSeekBar.visibility = View.GONE
            volumeValue.visibility = View.GONE
        }
        
        // Setup volume seekbar
        volumeSeekBar.progress = savedVolume
        updateVolumeText(savedVolume)
        
        volumeSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    updateVolumeText(progress)
                    prefs.edit().putInt(KEY_MUSIC_VOLUME, progress).apply()
                }
            }
            
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
        
        // Setup toggle button
        musicToggleButton.setOnClickListener {
            val newState = !musicEnabled
            prefs.edit().putBoolean(KEY_MUSIC_ENABLED, newState).apply()
            updateMusicToggleButton(newState)
            
            // Show/hide volume controls
            if (newState) {
                volumeLabel.visibility = View.VISIBLE
                volumeSeekBar.visibility = View.VISIBLE
                volumeValue.visibility = View.VISIBLE
            } else {
                volumeLabel.visibility = View.GONE
                volumeSeekBar.visibility = View.GONE
                volumeValue.visibility = View.GONE
            }
        }
    }
    
    private fun updateMusicToggleButton(enabled: Boolean) {
        musicToggleButton.text = if (enabled) {
            getString(R.string.music_disable)
        } else {
            getString(R.string.music_enable)
        }
    }
    
    private fun updateVolumeText(volume: Int) {
        volumeValue.text = "$volume%"
    }

    private fun setupCloseButton() {
        closeButton.setOnClickListener {
            // Return to MainActivity
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
            finish()
        }
    }
}

