package com.example.secretcircle.ui.submission

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Bundle
import android.os.CountDownTimer
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.secretcircle.R
import com.example.secretcircle.databinding.FragmentSubmissionBinding
import com.example.secretcircle.utils.FileUtils
import com.example.secretcircle.utils.showToast
import java.io.File
import java.io.IOException

class SubmissionFragment : Fragment() {

    private var _binding: FragmentSubmissionBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SubmissionViewModel by viewModels()

    private var roomId = ""
    private var roomCode = ""
    private var currentTab = "text"

    // Recording
    private var mediaRecorder: MediaRecorder? = null
    private var audioFile: File? = null
    private var isRecording = false
    private var recordingTimer: CountDownTimer? = null
    private var mediaPlayer: MediaPlayer? = null

    // Video
    private var videoFile: File? = null

    private val videoPickerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val uri = result.data?.data
            uri?.let { processVideoUri(it) }
        }
    }

    private var submissionCountdownTimer: CountDownTimer? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSubmissionBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        roomId = arguments?.getString("roomId") ?: ""
        roomCode = arguments?.getString("roomCode") ?: ""
        val deadline = arguments?.getString("deadline") ?: ""

        viewModel.setupListeners()
        setupTabs()
        setupListeners()
        setupObservers()
        startSubmissionTimer(deadline)
    }

    private fun startSubmissionTimer(deadline: String) {
        if (deadline.isEmpty()) {
            binding.tvTimer.text = "⏱ 2:00"
            return
        }
        try {
            val deadlineMs = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).let {
                it.timeZone = java.util.TimeZone.getTimeZone("UTC")
                it.parse(deadline)?.time ?: System.currentTimeMillis() + 120000L
            }
            val remaining = deadlineMs - System.currentTimeMillis()
            submissionCountdownTimer = object : CountDownTimer(remaining.coerceAtLeast(0), 1000) {
                override fun onTick(ms: Long) {
                    val secs = ms / 1000
                    binding.tvTimer.text = "⏱ %02d:%02d".format(secs / 60, secs % 60)
                }
                override fun onFinish() {
                    binding.tvTimer.text = "⏱ 00:00"
                }
            }.start()
        } catch (e: Exception) {
            binding.tvTimer.text = "⏱ 2:00"
        }
    }

    private fun setupTabs() {
        binding.btnTextTab.setOnClickListener { switchTab("text") }
        binding.btnVoiceTab.setOnClickListener { switchTab("voice") }
        binding.btnVideoTab.setOnClickListener { switchTab("video") }
        switchTab("text")
    }

    private fun switchTab(tab: String) {
        currentTab = tab
        binding.panelText.visibility = if (tab == "text") View.VISIBLE else View.GONE
        binding.panelVoice.visibility = if (tab == "voice") View.VISIBLE else View.GONE
        binding.panelVideo.visibility = if (tab == "video") View.VISIBLE else View.GONE

        val selectedBg = requireContext().getDrawable(R.drawable.bg_button_primary)
        val defaultBg = requireContext().getDrawable(android.R.color.transparent)
        binding.btnTextTab.background = if (tab == "text") selectedBg else defaultBg
        binding.btnVoiceTab.background = if (tab == "voice") selectedBg else defaultBg
        binding.btnVideoTab.background = if (tab == "video") selectedBg else defaultBg
        binding.btnTextTab.setTextColor(if (tab == "text") 0xFFFFFFFF.toInt() else 0xFFB8B3CC.toInt())
        binding.btnVoiceTab.setTextColor(if (tab == "voice") 0xFFFFFFFF.toInt() else 0xFFB8B3CC.toInt())
        binding.btnVideoTab.setTextColor(if (tab == "video") 0xFFFFFFFF.toInt() else 0xFFB8B3CC.toInt())
    }

    private fun setupListeners() {
        binding.etSecretText.addTextChangedListener {
            val len = it?.length ?: 0
            binding.tvCharCount.text = "$len/300"
        }

        binding.btnSubmit.setOnClickListener {
            when (currentTab) {
                "text" -> {
                    val text = binding.etSecretText.text.toString()
                    viewModel.submitTextSecret(roomId, text)
                }
                "voice" -> {
                    val file = audioFile
                    if (file != null && file.exists()) {
                        viewModel.uploadAndSubmitVoice(roomId, file)
                    } else {
                        showToast("Please record a voice message first!")
                    }
                }
                "video" -> {
                    val file = videoFile
                    if (file != null && file.exists()) {
                        viewModel.uploadAndSubmitVideo(roomId, file)
                    } else {
                        showToast("Please record a video first!")
                    }
                }
            }
        }

        // Voice recording
        binding.btnRecord.setOnClickListener {
            if (isRecording) stopRecording() else startRecording()
        }

        binding.btnPlayVoice.setOnClickListener {
            playRecording()
        }

        // Video recording via camera intent
        binding.btnRecordVideo.setOnClickListener {
            launchVideoRecorder()
        }
    }

    private fun startRecording() {
        if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(requireActivity(),
                arrayOf(Manifest.permission.RECORD_AUDIO), 101)
            return
        }

        audioFile = File(requireContext().cacheDir, "voice_secret_${System.currentTimeMillis()}.m4a")
        mediaRecorder = MediaRecorder(requireContext()).apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setOutputFile(audioFile!!.absolutePath)
            setMaxDuration(15000)
            try {
                prepare()
                start()
            } catch (e: IOException) {
                showToast("Recording failed: ${e.message}")
                return
            }
        }

        isRecording = true
        binding.btnRecord.text = "⏹ Stop"
        binding.tvVoiceStatus.text = "Recording... speak your secret!"
        binding.tvRecordingTimer.visibility = View.VISIBLE

        var elapsed = 0
        recordingTimer = object : CountDownTimer(15000, 1000) {
            override fun onTick(ms: Long) {
                elapsed++
                binding.tvRecordingTimer.text = "%02d:%02d".format(elapsed / 60, elapsed % 60)
            }
            override fun onFinish() {
                stopRecording()
            }
        }.start()
    }

    private fun stopRecording() {
        recordingTimer?.cancel()
        try {
            mediaRecorder?.apply { stop(); release() }
        } catch (e: Exception) { /* ignore */ }
        mediaRecorder = null
        isRecording = false
        binding.btnRecord.text = "⏺ Record Again"
        binding.tvVoiceStatus.text = "✅ Voice recorded! Ready to submit."
        binding.btnPlayVoice.visibility = View.VISIBLE
    }

    private fun playRecording() {
        val file = audioFile ?: return
        mediaPlayer?.release()
        mediaPlayer = MediaPlayer().apply {
            setDataSource(file.absolutePath)
            prepare()
            start()
            setOnCompletionListener { it.release() }
        }
    }

    private fun launchVideoRecorder() {
        val intent = Intent(MediaStore.ACTION_VIDEO_CAPTURE).apply {
            putExtra(MediaStore.EXTRA_DURATION_LIMIT, 10)
            putExtra(MediaStore.EXTRA_VIDEO_QUALITY, 0)
        }
        videoPickerLauncher.launch(intent)
    }

    private fun processVideoUri(uri: Uri) {
        val file = FileUtils.getFileFromUri(requireContext(), uri)
        if (file != null) {
            videoFile = file
            binding.tvVideoStatus.text = "✅ Video ready (${file.length() / 1024}kb)"
            binding.tvVideoReady.visibility = View.VISIBLE
        } else {
            showToast("Could not process video")
        }
    }

    private fun setupObservers() {
        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            binding.btnSubmit.isEnabled = !loading
            binding.btnSubmit.alpha = if (loading) 0.5f else 1.0f
        }

        viewModel.error.observe(viewLifecycleOwner) { err ->
            showToast(err)
        }

        viewModel.submitted.observe(viewLifecycleOwner) { submitted ->
            if (submitted) {
                binding.panelText.visibility = View.GONE
                binding.panelVoice.visibility = View.GONE
                binding.panelVideo.visibility = View.GONE
                binding.tabLayout.visibility = View.GONE
                binding.btnSubmit.visibility = View.GONE
                binding.submittedLayout.visibility = View.VISIBLE
            }
        }

        viewModel.submissionCount.observe(viewLifecycleOwner) { (done, total) ->
            binding.tvWaitingCount.text = "Waiting for others... ($done/$total submitted)"
            binding.tvSubmissionProgress.text = "Submitted: $done/$total"
        }

        viewModel.guessingStarted.observe(viewLifecycleOwner) { started ->
            if (started) {
                val bundle = Bundle().apply {
                    putString("roomId", roomId)
                    putString("roomCode", roomCode)
                }
                findNavController().navigate(R.id.action_submission_to_guessing, bundle)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        submissionCountdownTimer?.cancel()
        recordingTimer?.cancel()
        mediaPlayer?.release()
        viewModel.removeListeners()
        _binding = null
    }
}
