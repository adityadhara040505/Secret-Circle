package com.example.secretcircle.ui.login

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.widget.TextView
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.secretcircle.R
import com.example.secretcircle.databinding.FragmentLoginBinding

class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!
    private val viewModel: LoginViewModel by viewModels()

    private var selectedAvatar = "avatar_1"
    private val avatarMap = mapOf(
        R.id.avatar1 to "avatar_1",
        R.id.avatar2 to "avatar_2",
        R.id.avatar3 to "avatar_3",
        R.id.avatar4 to "avatar_4",
        R.id.avatar5 to "avatar_5",
        R.id.avatar6 to "avatar_6",
        R.id.avatar7 to "avatar_7",
        R.id.avatar8 to "avatar_8"
    )

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupAvatarPicker()
        setupObservers()
        setupListeners()
    }

    private fun setupAvatarPicker() {
        // Set initial selection
        binding.avatar1.background = requireContext().getDrawable(R.drawable.bg_button_primary)
        binding.avatar1.scaleX = 1.2f
        binding.avatar1.scaleY = 1.2f

        avatarMap.forEach { (viewId, avatarKey) ->
            view?.findViewById<TextView>(viewId)?.setOnClickListener {
                deselectAll()
                it.background = requireContext().getDrawable(R.drawable.bg_button_primary)
                it.scaleX = 1.2f
                it.scaleY = 1.2f
                selectedAvatar = avatarKey
            }
        }
    }

    private fun deselectAll() {
        avatarMap.keys.forEach { viewId ->
            view?.findViewById<TextView>(viewId)?.apply {
                background = requireContext().getDrawable(R.drawable.bg_card)
                scaleX = 1.0f
                scaleY = 1.0f
            }
        }
    }

    private fun setupListeners() {
        binding.etUsername.addTextChangedListener {
            binding.tvError.visibility = View.GONE
        }

        binding.btnJoinCircle.setOnClickListener {
            val username = binding.etUsername.text.toString()
            viewModel.register(username, selectedAvatar)
        }
    }

    private fun setupObservers() {
        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
            binding.btnJoinCircle.visibility = if (loading) View.INVISIBLE else View.VISIBLE
        }

        viewModel.loginState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is LoginViewModel.LoginState.Success -> {
                    findNavController().navigate(R.id.action_login_to_home)
                }
                is LoginViewModel.LoginState.Error -> {
                    binding.tvError.visibility = View.VISIBLE
                    binding.tvError.text = state.message
                    binding.btnJoinCircle.startAnimation(
                        AnimationUtils.loadAnimation(context, android.R.anim.cycle_interpolator)
                    )
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
