package com.example.secretcircle.ui.lobby

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.secretcircle.R
import com.example.secretcircle.data.model.Player

class PlayerAdapter : ListAdapter<Player, PlayerAdapter.PlayerVH>(Diff()) {

    private val avatarEmojiMap = mapOf(
        "avatar_1" to "🐺", "avatar_2" to "🦊", "avatar_3" to "🐱",
        "avatar_4" to "🦁", "avatar_5" to "🐸", "avatar_6" to "🐼",
        "avatar_7" to "🐯", "avatar_8" to "🦋"
    )

    inner class PlayerVH(view: View) : RecyclerView.ViewHolder(view) {
        val tvAvatar: TextView = view.findViewById(R.id.tvPlayerAvatar)
        val tvName: TextView = view.findViewById(R.id.tvPlayerName)
        val tvHost: TextView = view.findViewById(R.id.tvHostBadge)
        val tvScore: TextView = view.findViewById(R.id.tvPlayerScore)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PlayerVH {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_player, parent, false)
        return PlayerVH(view)
    }

    override fun onBindViewHolder(holder: PlayerVH, position: Int) {
        val player = getItem(position)
        val rank = when (position) {
            0 -> "🥇 "
            1 -> "🥈 "
            2 -> "🥉 "
            else -> ""
        }
        holder.tvAvatar.text = avatarEmojiMap[player.avatar] ?: "🐺"
        holder.tvName.text = "$rank${player.username}"
        holder.tvHost.visibility = if (player.isHost) View.VISIBLE else View.GONE
        holder.tvScore.text = "${player.score} pts"
    }

    class Diff : DiffUtil.ItemCallback<Player>() {
        override fun areItemsTheSame(oldItem: Player, newItem: Player) = oldItem.userId == newItem.userId
        override fun areContentsTheSame(oldItem: Player, newItem: Player) = oldItem == newItem
    }
}
