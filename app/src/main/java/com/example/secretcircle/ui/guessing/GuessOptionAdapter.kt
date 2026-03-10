package com.example.secretcircle.ui.guessing

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.secretcircle.R
import com.example.secretcircle.ui.submission.SubmissionViewModel

class GuessOptionAdapter(
    private val options: List<SubmissionViewModel.GuessOptionData>,
    private val onSelected: (SubmissionViewModel.GuessOptionData) -> Unit
) : RecyclerView.Adapter<GuessOptionAdapter.OptionVH>() {

    private val avatarEmojiMap = mapOf(
        "avatar_1" to "🐺", "avatar_2" to "🦊", "avatar_3" to "🐱",
        "avatar_4" to "🦁", "avatar_5" to "🐸", "avatar_6" to "🐼",
        "avatar_7" to "🐯", "avatar_8" to "🦋", "avatar_ai" to "🤖"
    )

    private var selectedIndex = -1

    inner class OptionVH(view: View) : RecyclerView.ViewHolder(view) {
        val tvAvatar: TextView = view.findViewById(R.id.tvOptionAvatar)
        val tvName: TextView = view.findViewById(R.id.tvOptionName)
        val tvCheck: TextView = view.findViewById(R.id.tvCheckmark)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OptionVH {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_guess_option, parent, false)
        return OptionVH(view)
    }

    override fun onBindViewHolder(holder: OptionVH, position: Int) {
        val opt = options[position]
        holder.tvAvatar.text = avatarEmojiMap[opt.avatar] ?: "👤"
        holder.tvName.text = opt.username
        val isSelected = selectedIndex == position
        holder.tvCheck.text = if (isSelected) "✅" else "⬜"
        holder.itemView.background = holder.itemView.context.getDrawable(
            if (isSelected) R.drawable.bg_guess_option_selected else R.drawable.bg_guess_option
        )
        holder.itemView.setOnClickListener {
            val prev = selectedIndex
            selectedIndex = position
            notifyItemChanged(prev)
            notifyItemChanged(position)
            onSelected(opt)
        }
    }

    override fun getItemCount() = options.size

    fun getSelectedOption(): SubmissionViewModel.GuessOptionData? =
        if (selectedIndex >= 0) options[selectedIndex] else null
}
